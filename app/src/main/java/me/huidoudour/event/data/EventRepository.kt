package me.huidoudour.event.data

import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData

class EventRepository(context: Context, private val eventDao: EventDao) {
    private val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val allEvents: LiveData<List<Event>> = eventDao.getAllEvents()

    private val sortedEvents = MediatorLiveData<List<Event>>()
    private var currentSource: LiveData<List<Event>>? = null

    /** 当前搜索关键词（已转义 LIKE 通配符），空串表示不搜索 */
    private var searchQuery: String = ""

    var isAscending: Boolean = preferences.getBoolean(KEY_SORT_ASCENDING, false)
        private set

    init {
        reloadSource()
    }

    /**
     * 根据当前排序方向与搜索关键词重建数据源。
     * 有搜索词时切换为搜索结果查询，否则恢复常规排序查询。
     */
    private fun reloadSource() {
        val newSource = when {
            searchQuery.isNotBlank() -> if (isAscending) {
                eventDao.searchEventsByTimeAscending(searchQuery)
            } else {
                eventDao.searchEventsByTimeDescending(searchQuery)
            }
            isAscending -> eventDao.getEventsByTimeAscending()
            else -> eventDao.getEventsByTimeDescending()
        }
        currentSource?.let { sortedEvents.removeSource(it) }
        currentSource = newSource
        // Room 在主线程回调 LiveData；直接赋值可避免 postValue 再排一次主线程消息，
        // 并确保每次数据库失效都会让 Compose 立即收到新地列表实例。
        sortedEvents.addSource(newSource) { sortedEvents.value = it }
    }

    fun insert(event: Event): Long = eventDao.insert(event)

    /** 批量插入（用于导入等场景），Room 会在单个事务中完成 */
    fun insertAll(events: List<Event>) = eventDao.insertAll(events)

    /** 更新事件内容，返回实际写库的副本（供调用方刷新常驻通知等）；终态且已锁定时不再允许修改日期/标题/正文 */
    fun update(event: Event): Event {
        if (event.status.isFinal() && event.statusLocked) return event
        val now = System.currentTimeMillis()
        val updated = event.copy(
            updatedAt = now,
            // 每编辑一次追加一条修改记录，详情页按顺序逐条展示
            editHistory = event.editHistory + now
        )
        eventDao.update(updated)
        return updated
    }

    /**
     * 标记/撤销“到达于”时间：标记时传当前时间，撤销时传 null。
     * 撤销时把原时间移入撤销记录（详情页以删除线展示）；重新标记后新时间正常显示。
     * 状态已锁定时与处理方式一致，不再允许改动。
     */
    fun setArrivedAt(event: Event, arrivedAt: Long?) {
        if (event.statusLocked) return
        val current = event.arrivedAt
        val history = if (arrivedAt == null && current != null) {
            event.arrivedHistory + current
        } else {
            event.arrivedHistory
        }
        eventDao.update(
            event.copy(
                arrivedAt = arrivedAt,
                arrivedHistory = history,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * 最终确认当前处理方式：锁定后不再允许切换状态。
     * 已锁定或仍未标记（没有可确认的状态）时不重复写入。
     */
    fun lockStatus(event: Event) {
        if (event.statusLocked || event.status == EventStatus.NONE) return
        eventDao.update(
            event.copy(
                statusLocked = true,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * 批量最终确认处理方式：锁定后不再允许切换状态。
     * 同一批操作共用同一个更新时间；未标记或已锁定的跳过。
     */
    fun lockStatus(events: List<Event>) {
        val targets = events.filterNot { it.statusLocked || it.status == EventStatus.NONE }
        if (targets.isEmpty()) return
        val now = System.currentTimeMillis()
        eventDao.updateAll(
            targets.map {
                it.copy(
                    statusLocked = true,
                    updatedAt = now
                )
            }
        )
    }

    /** 设置处理方式：切换时把旧状态连同设置时间追加进变更记录，恢复为「未标记」时清空当前设置时间；已锁定的状态不允许再切换 */
    fun setStatus(event: Event, status: EventStatus) {
        if (event.statusLocked) return
        val now = System.currentTimeMillis()
        eventDao.update(
            event.copy(
                status = status,
                statusAt = if (status == EventStatus.NONE) null else now,
                statusHistory = event.statusHistoryAfter(status),
                updatedAt = now
            )
        )
    }

    /** 批量设置处理方式：同一批操作共用同一个设置时间；已锁定的状态跳过 */
    fun setStatus(events: List<Event>, status: EventStatus) {
        val targets = events.filterNot { it.statusLocked }
        if (targets.isEmpty()) return
        val now = System.currentTimeMillis()
        eventDao.updateAll(
            targets.map {
                it.copy(
                    status = status,
                    statusAt = if (status == EventStatus.NONE) null else now,
                    statusHistory = it.statusHistoryAfter(status),
                    updatedAt = now
                )
            }
        )
    }

    /**
     * 状态真正发生变化且旧状态不是「未标记」时，把旧状态与它的设置时间追加到变更记录；
     * 旧状态为「未标记」没有展示价值，不记录。
     */
    private fun Event.statusHistoryAfter(newStatus: EventStatus): List<StatusChange> =
        if (status != newStatus && status != EventStatus.NONE) {
            statusHistory + StatusChange(status, statusAt ?: updatedAt)
        } else {
            statusHistory
        }

    fun delete(event: Event) = eventDao.delete(event)

    fun deleteAll() {
        eventDao.deleteAll()
        eventDao.resetAutoIncrement()
    }

    fun deleteByIds(ids: List<Long>) = eventDao.deleteByIds(ids)

    /** 同步查询所有事件，必须在后台线程调用 */
    fun getAllEventsSync(): List<Event> = eventDao.getAllEventsSync()

    fun getSortedEvents(): LiveData<List<Event>> = sortedEvents

    /** 重新订阅当前查询，供用户主动刷新时立即读取数据库中的最新快照。 */
    fun refresh() = reloadSource()

    fun setSearchQuery(query: String) {
        val normalized = escapeLike(query.trim())
        if (normalized == searchQuery) return
        searchQuery = normalized
        reloadSource()
    }

    @Suppress("unused")
    fun toggleSortOrder() {
        isAscending = !isAscending
        preferences.edit { putBoolean(KEY_SORT_ASCENDING, isAscending) }
        reloadSource()
    }

    /** 同步排序状态（从SharedPreferences读取） */
    fun syncSortOrder() {
        val savedAscending = preferences.getBoolean(KEY_SORT_ASCENDING, false)
        if (savedAscending != isAscending) {
            isAscending = savedAscending
            reloadSource()
        }
    }

    /** 转义 LIKE 通配符（配合 DAO 的 ESCAPE '\\'，用于执行字面关键词匹配） */
    private fun escapeLike(query: String): String =
        query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    companion object {
        private const val PREFS_NAME = "sort_prefs"
        private const val KEY_SORT_ASCENDING = "sort_ascending"
    }
}
