package me.huidoudour.event.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import me.huidoudour.event.R
import me.huidoudour.event.data.Event
import me.huidoudour.event.data.EventStatus
import me.huidoudour.event.util.ViewModeHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/**
 * 主界面 Compose 组件：对齐原 XML 布局 activity_main.xml
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContent(
    events: List<Event>,
    isMultiSelectMode: Boolean,
    selectedIds: Set<Long>,
    viewMode: Int,
    isSearchActive: Boolean,
    searchQuery: String,
    newlyAddedEventId: Long?,
    newlyAddedEventCreatedAt: Long?,
    onNewEventDisplayed: () -> Unit,
    onSearchToggle: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSettings: () -> Unit,
    // 长按设置按钮的快捷操作（快速切换条目/列表视图），为 null 时长按无效
    onSettingsLongClick: (() -> Unit)?,
    onRefresh: () -> Unit,
    onClearAll: () -> Unit,
    onToggleMultiSelect: () -> Unit,
    onSelectAll: () -> Unit,
    onCompleteSelected: () -> Unit,
    onLockSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onAddEvent: () -> Unit,
    onEventClick: (Event) -> Unit,
    onEventLongClick: (Event) -> Unit,
    onToggleSelection: (Long) -> Unit,
    // 事件内容区是否可见：视图切换过渡期间整块淡出，等“假加载”结束、新模式生效后再显示
    contentVisible: Boolean = true
) {
    val context = LocalContext.current
    val cardListState = rememberLazyListState()
    val tableListState = rememberLazyListState()
    // 整个主界面复用一个日期格式实例，避免每个卡片/行都创建 SimpleDateFormat
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    // 表格视图时间列精确到秒；旧数据若本身未记录秒（如旧版导入/改时间产生的整分时间）会自然显示为 00 秒
    val tableDateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    // Room 发出包含新 ID 的列表后，才执行滚动，确保无论当前排序方向如何都能看到新条目。
    LaunchedEffect(newlyAddedEventId, events, viewMode) {
        val eventId = newlyAddedEventId ?: return@LaunchedEffect
        val index = events.indexOfFirst { it.id == eventId }
        if (index >= 0) {
            if (viewMode == ViewModeHelper.VIEW_MODE_CARD) {
                cardListState.animateScrollToItem(index)
            } else {
                tableListState.animateScrollToItem(index)
            }
            // 保留目标状态直至卡片完成首帧进入，避免首项滚动无需位移时动画被立即取消。
            delay(300.milliseconds)
            onNewEventDisplayed()
        }
    }
    Scaffold(
        // 博客风格淡蓝→淡粉渐变背景（深色模式回退默认背景色）
        modifier = Modifier
            .fillMaxSize()
            .blogBackground(),
        containerColor = Color.Transparent,
        topBar = {
            // ── Toolbar ── 对齐 XML：btnMultiSelect, btnClearAll, btnRefresh, btnSettings
            // actions 从左到右排列，顺序：多选 → 清空 → 刷新 → 设置
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        SearchField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange
                        )
                    } else {
                        Text(stringResource(R.string.app_name))
                    }
                },
                colors = topAppBarColors(),
                actions = {
                    // ── Toolbar actions ── 搜索模式下仅显示关闭；普通模式：搜索 → 多选 → 清空 → 刷新 → 设置
                    if (isSearchActive) {
                        // 关闭搜索按钮
                        IconButton(
                            onClick = onSearchToggle,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(softIconButtonBg(), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.close_search)
                                )
                            }
                        }
                    } else {
                    // 搜索按钮（最左）— 进入搜索模式
                    IconButton(
                        onClick = onSearchToggle,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(softIconButtonBg(), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_search),
                                contentDescription = stringResource(R.string.search)
                            )
                        }
                    }
                    // 多选按钮（最左）— 对齐XML：btnMultiSelect（最后一个ImageButton，最左）
                    // 底色圆 40dp，触摸区域保持 48dp
                    IconButton(
                        onClick = {
                            onToggleMultiSelect()
                        },
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(softIconButtonBg(), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_multi_select),
                                contentDescription = stringResource(R.string.multi_select)
                            )
                        }
                    }
                    // 清空按钮（长按触发）— 对齐XML：btnClearAll（Clear All Button Long Press）
                    // 底色圆 40dp，触摸区域保持 48dp
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(48.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(softIconButtonBg(), CircleShape)
                                .combinedClickable(
                                    onClick = {
                                        Toast.makeText(context, R.string.long_press_to_clear, Toast.LENGTH_SHORT).show()
                                    },
                                    onLongClick = onClearAll
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.clear_all))
                        }
                    }
                    // 刷新按钮 — 底色圆 40dp，触摸区域保持 48dp
                    IconButton(
                        onClick = {
                            onRefresh()
                        },
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(softIconButtonBg(), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(painterResource(R.drawable.ic_refresh), contentDescription = stringResource(R.string.refresh))
                        }
                    }
                    // 设置按钮（最右）— 对齐XML：btnSettings（第一个ImageButton，最右）
                    // 底色圆 40dp，触摸区域保持 48dp；长按快捷切换条目/列表视图（Release 版本同样可用）
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(48.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(softIconButtonBg(), CircleShape)
                                .combinedClickable(
                                    onClick = onSettings,
                                    onLongClick = onSettingsLongClick
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings))
                        }
                    }
                    }
                }
            )
        },
        floatingActionButton = {
            // ── FAB ── 多选模式下不隐藏、外观不变，点击提示退出批量管理
            FloatingActionButton(
                onClick = {
                    if (isMultiSelectMode) {
                        Toast.makeText(context, R.string.exit_multi_select_first, Toast.LENGTH_SHORT).show()
                    } else {
                        onAddEvent()
                    }
                },
                containerColor = fabContainerColor(),
                contentColor = fabContentColor(),
                elevation = FloatingActionButtonDefaults.elevation(0.dp)
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.add_event), tint = fabContentColor())
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            // ── 主内容 ──
            // 视图切换过渡期间整块淡出：遮罩后不显示旧视图的卡片/表格，
            // 等“假加载”走完、新模式生效后再淡入新内容
            AnimatedVisibility(
                visible = contentVisible,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(animationSpec = tween(durationMillis = 220)),
                exit = fadeOut(animationSpec = tween(durationMillis = 180))
            ) {
                if (events.isEmpty()) {
                    EmptyView(modifier = Modifier.fillMaxSize(), isSearchActive = isSearchActive)
                } else {
                    if (viewMode == ViewModeHelper.VIEW_MODE_CARD) {
                        // ── 卡片视图 ── 对齐 fragment_event_list.xml padding
                        LazyColumn(
                            state = cardListState,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            items(events, key = { it.id }) { event ->
                                EventCard(
                                    event = event,
                                    animateIn = event.createdAt == newlyAddedEventCreatedAt,
                                    isMultiSelectMode = isMultiSelectMode,
                                    isSelected = selectedIds.contains(event.id),
                                    onClick = {
                                        if (isMultiSelectMode) onToggleSelection(event.id)
                                        else onEventClick(event)
                                    },
                                    onLongClick = { onEventLongClick(event) },
                                    dateFormat = dateFormat
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    } else {
                        // ── 表格视图 ── 保留卡片边框，左右保留 6dp 边距，横向可滑动查看完整数据
                        val colWidths = remember(events) {
                            calculateColumnWidths(events, tableDateFormat) { event ->
                                if (event.status == EventStatus.NONE) "-"
                                else context.getString(event.status.labelRes())
                            }
                        }
                        val horizontalScrollState = rememberScrollState()
                        // 内容宽度取「各列之和」与视口宽度中的较大值：行宽跟随它后，
                        // 整行（含右侧留白）都能响应点击，而不是只有文字所在的窄条可点。
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 6.dp, end = 6.dp, bottom = 16.dp)
                        ) {
                            val contentWidth = calculateTableContentWidth(colWidths, isMultiSelectMode)
                                .coerceAtLeast(maxWidth)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .horizontalScroll(horizontalScrollState)
                            ) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(contentWidth),
                                    shape = RoundedCornerShape(12.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(12.dp))
                                    ) {
                                        // 表头 — primary 背景，跟随主题色
                                        TableHeaderRow(
                                            isMultiSelectMode = isMultiSelectMode,
                                            isAllSelected = selectedIds.size == events.size && events.isNotEmpty(),
                                            onToggleSelectAll = { onSelectAll() },
                                            colWidths = colWidths,
                                            modifier = Modifier.width(contentWidth)
                                        )
                                        // 数据行 — 交替背景；weight 占满表头之外的剩余高度，
                                        // 否则 fillMaxHeight 会按整个父高度测量、底部被裁掉一截，滑到底也看不到最后几行
                                        LazyColumn(
                                            state = tableListState,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                        ) {
                                            itemsIndexed(events, key = { _, event -> event.id }) { index, event ->
                                                TableRow(
                                                    event = event,
                                                    isMultiSelectMode = isMultiSelectMode,
                                                    isSelected = selectedIds.contains(event.id),
                                                    isEvenRow = index % 2 == 0,
                                                    onClick = {
                                                        if (isMultiSelectMode) onToggleSelection(event.id)
                                                        else onEventClick(event)
                                                    },
                                                    onLongClick = { onEventLongClick(event) },
                                                    colWidths = colWidths,
                                                    dateFormat = tableDateFormat,
                                                    modifier = Modifier.width(contentWidth)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 批量操作按钮组 ── 对齐 XML: 悬浮在FAB位置上方
            if (isMultiSelectMode) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 88.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 全选按钮 - 56dp 圆形
                    FloatingActionButton(
                        onClick = {
                            onSelectAll()
                        },
                        modifier = Modifier.size(56.dp),
                        containerColor = selectAllFabContainerColor(),
                        contentColor = selectAllFabContentColor(),
                        elevation = FloatingActionButtonDefaults.elevation(0.dp)
                    ) {
                        Icon(
                            Icons.Outlined.SelectAll,
                            contentDescription = stringResource(R.string.select_all)
                        )
                    }
                    // 批量完成按钮 - 56dp 圆形，与完成标记同粉色系
                    FloatingActionButton(
                        onClick = {
                            onCompleteSelected()
                        },
                        modifier = Modifier.size(56.dp),
                        containerColor = completeFabContainerColor(),
                        contentColor = completeFabContentColor(),
                        elevation = FloatingActionButtonDefaults.elevation(0.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = stringResource(R.string.complete_selected)
                        )
                    }
                    // 批量锁定按钮 - 56dp 圆形，紫色系，与单个锁定的语义呼应
                    FloatingActionButton(
                        onClick = {
                            onLockSelected()
                        },
                        modifier = Modifier.size(56.dp),
                        containerColor = lockFabContainerColor(),
                        contentColor = lockFabContentColor(),
                        elevation = FloatingActionButtonDefaults.elevation(0.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = stringResource(R.string.lock_selected)
                        )
                    }
                    // 删除所选按钮 - 56dp 圆形
                    FloatingActionButton(
                        onClick = {
                            onDeleteSelected()
                        },
                        modifier = Modifier.size(56.dp),
                        containerColor = deleteFabContainerColor(),
                        contentColor = deleteFabContentColor(),
                        elevation = FloatingActionButtonDefaults.elevation(0.dp)
                    ) {
                        Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.delete_selected))
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════
// 事件卡片 - 对齐 item_event.xml
// ═══════════════════════════════════════════════════

@Composable
private fun EventCard(
    event: Event,
    animateIn: Boolean,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    dateFormat: SimpleDateFormat
) {
    var isVisible by remember(event.id) { mutableStateOf(!animateIn) }
    LaunchedEffect(animateIn) {
        if (animateIn) isVisible = true
    }
    // 亮色下用博客风淡蓝卡片底，深色回退默认 surface；
    // 选中时：用不透明的混合色填充（半透明色会透出卡片阴影，在边缘形成一圈深色"粗框"）
    val base = if (isDarkColorScheme()) MaterialTheme.colorScheme.surface else BlogCardBlue
    val containerColor by animateColorAsState(
        targetValue = if (isSelected)
            lerp(base, MaterialTheme.colorScheme.primaryContainer, 0.5f)
        else
            base,
        label = "eventCardColor"
    )

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(animationSpec = tween(220)) + expandVertically(animationSpec = tween(280))
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            shape = MaterialTheme.shapes.medium, // 12dp
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = if (isSelected) null else BorderStroke(1.dp, cardBorderColor())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 多选 CheckBox
                if (isMultiSelectMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onClick() },
                        // padding 必须在 size 外层：反过来写会把内容区压窄，复选框变形且难点击
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(24.dp)
                    )
                }
                // 标题和时间保持稳定；只有描述区增减时播放展开/收起，并让卡片高度同步过度。
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .animateContentSize(animationSpec = tween(260))
                ) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val desc = event.description
                    AnimatedVisibility(
                        visible = !desc.isNullOrBlank(),
                        enter = fadeIn(animationSpec = tween(180)) + expandVertically(animationSpec = tween(260)),
                        exit = fadeOut(animationSpec = tween(80)) + shrinkVertically(animationSpec = tween(160))
                    ) {
                        if (!desc.isNullOrBlank()) {
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 4.dp),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = dateFormat.format(Date(event.eventTime)),
                        style = MaterialTheme.typography.bodySmall,
                        color = cardSubTextColor(),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                // 处理方式标记 — 未标记时不显示，位于卡片右侧，不改变卡片高度
                if (event.status != EventStatus.NONE) {
                    Spacer(Modifier.width(12.dp))
                    StatusMark(status = event.status)
                }
            }
        }
    }
}

/**
 * 处理方式标记：状态色圆底 + 对应图标（完成 / 他人完成 / 未计划 / 不相干），
 * 复用工具栏图标的圆形尺寸，不改变卡片高度。
 */
@Composable
private fun StatusMark(status: EventStatus, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(22.dp)
            .background(status.containerTint(), CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = status.icon(),
            contentDescription = stringResource(status.labelRes()),
            tint = status.tint(),
            modifier = Modifier.fillMaxSize()
        )
    }
}

// ═══════════════════════════════════════════════════
// 表格表头 — 使用 primary 背景 + 统一列宽
// ═══════════════════════════════════════════════════

@Composable
private fun TableHeaderRow(
    isMultiSelectMode: Boolean,
    isAllSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    colWidths: TableColumnWidths,
    modifier: Modifier = Modifier
) {
    val headerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val headerFg = MaterialTheme.colorScheme.onPrimaryContainer
    Surface(
        color = headerBg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                Checkbox(
                    checked = isAllSelected,
                    onCheckedChange = { onToggleSelectAll() },
                    // padding 必须在 size 外层：反过来写会把内容区压成 0，复选框不可见也点不到
                    modifier = Modifier
                        .padding(start = 8.dp, end = 8.dp)
                        .size(20.dp),
                    colors = CheckboxDefaults.colors(
                        checkmarkColor = headerFg,
                        uncheckedColor = headerFg.copy(alpha = 0.7f)
                    )
                )
            }
            // ID
            Text(
                text = stringResource(R.string.table_id),
                modifier = Modifier
                    .width(colWidths.id)
                    .padding(start = 12.dp, end = 12.dp),
                textAlign = TextAlign.Center,
                color = headerFg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            // 标题
            Text(
                text = stringResource(R.string.event_title),
                modifier = Modifier
                    .width(colWidths.title)
                    .padding(start = 12.dp, end = 12.dp),
                textAlign = TextAlign.Center,
                color = headerFg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            // 描述
            Text(
                text = stringResource(R.string.event_description),
                modifier = Modifier
                    .width(colWidths.desc)
                    .padding(start = 12.dp, end = 12.dp),
                textAlign = TextAlign.Center,
                color = headerFg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            // 时间
            Text(
                text = stringResource(R.string.event_time),
                modifier = Modifier
                    .width(colWidths.time)
                    .padding(start = 12.dp, end = 12.dp),
                textAlign = TextAlign.Center,
                color = headerFg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            // 完成状态
            Text(
                text = stringResource(R.string.event_status),
                modifier = Modifier
                    .width(colWidths.status)
                    .padding(start = 12.dp, end = 12.dp),
                textAlign = TextAlign.Center,
                color = headerFg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }
    }
}

// ═══════════════════════════════════════════════════
// 表格行 — 统一列宽，分号内容换行
// ═══════════════════════════════════════════════════

@Composable
private fun TableRow(
    event: Event,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    isEvenRow: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    colWidths: TableColumnWidths,
    dateFormat: SimpleDateFormat,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // 交替行背景：亮色为中性白/灰条纹（图 2 效果），深色为深灰/稍亮深灰。
    // 使用固定色而非 surface/surfaceContainerHigh，避免受主题色、壁纸影响而各设备不一致。
    val rowBackground = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        isPressed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        isEvenRow -> if (isDarkColorScheme()) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
        else -> if (isDarkColorScheme()) Color(0xFF2C2D31) else Color(0xFFECEEF1)
    }

    Surface(
        modifier = modifier
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            ),
        color = rowBackground
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    // padding 必须在 size 外层：反过来写会把内容区压成 0，复选框不可见也点不到
                    modifier = Modifier
                        .padding(start = 8.dp, end = 8.dp)
                        .size(20.dp)
                )
            }
            // ID — 居中对齐
            Text(
                text = "${event.id}",
                modifier = Modifier
                    .width(colWidths.id)
                    .padding(start = 12.dp, end = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            // 标题 — 含"；"则允许换行
            EventTableCell(
                text = event.title,
                modifier = Modifier
                    .width(colWidths.title)
                    .padding(start = 12.dp, end = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // 描述 — 含"；"则允许换行
            EventTableCell(
                text = event.description?.takeIf { it.isNotBlank() } ?: "-",
                modifier = Modifier
                    .width(colWidths.desc)
                    .padding(start = 12.dp, end = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // 时间 — 居中对齐
            Text(
                text = dateFormat.format(Date(event.eventTime)),
                modifier = Modifier
                    .width(colWidths.time)
                    .padding(start = 12.dp, end = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            // 状态 — 未标记显示 -，其余显示对应的处理方式名称
            val status = event.status
            Text(
                text = if (status == EventStatus.NONE) "-" else stringResource(status.labelRes()),
                modifier = Modifier
                    .width(colWidths.status)
                    .padding(start = 12.dp, end = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (status != EventStatus.NONE) FontWeight.Bold else FontWeight.Normal,
                color = if (status != EventStatus.NONE) status.tint() else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** 表格数据单元格：含中文分号"；"则允许多行换行，否则限制 2 行省略 */
@Composable
private fun EventTableCell(
    text: String,
    modifier: Modifier,
    style: TextStyle,
    color: Color,
) {
    val hasSemicolon = text.contains("；")
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = if (hasSemicolon) Int.MAX_VALUE else 2,
        overflow = if (hasSemicolon) TextOverflow.Clip else TextOverflow.Ellipsis,
    )
}

/** 表格统一列宽 */
data class TableColumnWidths(
    val id: Dp,
    val title: Dp,
    val desc: Dp,
    val time: Dp,
    val status: Dp,
)

/** 表格内容总宽：各列之和；多选模式下再加上行首复选框（20dp + 左右各 8dp 内边距，共 36dp） */
private fun calculateTableContentWidth(
    colWidths: TableColumnWidths,
    isMultiSelectMode: Boolean
): Dp {
    val columns = colWidths.id + colWidths.title + colWidths.desc + colWidths.time + colWidths.status
    return if (isMultiSelectMode) columns + 36.dp else columns
}

/** 根据数据内容计算各列宽度（每字符 ≈8dp，取 min 下限 + 数据最长值，并以 max 上限截断）
 *  单元格本身已有 2 行省略/分号换行，列宽无需随最长文本无限增长 */
private fun calculateColumnWidths(
    events: List<Event>,
    dateFormat: SimpleDateFormat,
    statusText: (Event) -> String
): TableColumnWidths {
    fun maxLen(selector: (Event) -> String): Int =
        if (events.isEmpty()) 1 else events.maxOf { selector(it).length }
    fun toDp(n: Int): Dp = (n * 8).coerceAtLeast(0).dp
    // 列宽上下限：下限保证表头/短内容可读，上限防止长描述撑爆横向空间
    fun clamp(len: Int, min: Dp, max: Dp): Dp = toDp(len).coerceIn(min, max)

    return TableColumnWidths(
        id    = clamp(maxLen { "${it.id}" }, 60.dp, 100.dp),
        title = clamp(maxLen { it.title }, 140.dp, 240.dp),
        desc  = clamp(maxLen { it.description?.takeIf { d -> d.isNotBlank() } ?: "-" }, 120.dp, 260.dp),
        // 时间列含秒共 19 字符（≈152dp），再预留左右各 12dp 内边距，避免被压缩换行
        time  = clamp(maxLen { dateFormat.format(Date(it.eventTime)) }, 176.dp, 200.dp),
        // 状态列可能显示"未计划/他人完成/不相干"等较长文案，上限放宽到 160dp（俄语等长文案）
        status = clamp(maxLen(statusText), 72.dp, 160.dp),
    )
}

// ═══════════════════════════════════════════════════
// 顶部搜索框 — 搜索模式下占据 TopAppBar 标题区域
// ═══════════════════════════════════════════════════

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isDarkColorScheme()
    val textColor = if (dark) MaterialTheme.colorScheme.onSurface else Color.Black
    val hintColor = if (dark) MaterialTheme.colorScheme.onSurfaceVariant else Color.Black.copy(alpha = 0.5f)
    val bgColor = if (dark) MaterialTheme.colorScheme.surfaceContainerHigh else BlogCardBlue
    // 进入搜索即刻唤起输入法
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    // 搜索框内部状态：内部编辑上报父层，父层重置（清空/退出搜索）时回写内部
    val currentQuery by rememberUpdatedState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    val textState = rememberTextFieldState(query)
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }
            .collect { text -> if (text != currentQuery) currentOnQueryChange(text) }
    }
    LaunchedEffect(currentQuery) {
        if (textState.text.toString() != currentQuery) {
            textState.edit {
                replace(0, length, currentQuery)
                selection = TextRange(currentQuery.length)
            }
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = hintColor,
            modifier = Modifier.size(20.dp)
        )
        BasicTextField(
            state = textState,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
                .focusRequester(focusRequester),
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            textStyle = TextStyle(color = textColor, fontSize = 16.sp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            decorator = object : TextFieldDecorator {
                @Composable
                override fun Decoration(innerTextField: @Composable () -> Unit) {
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (textState.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = TextStyle(color = hintColor, fontSize = 16.sp)
                            )
                        }
                        innerTextField()
                    }
                }
            }
        )
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.clear_search),
                    tint = hintColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════
// 空视图
// ═══════════════════════════════════════════════════

@Composable
fun EmptyView(modifier: Modifier = Modifier, isSearchActive: Boolean = false) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(if (isSearchActive) R.string.no_search_results else R.string.no_events),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
