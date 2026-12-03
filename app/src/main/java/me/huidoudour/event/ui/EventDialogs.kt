package me.huidoudour.event.ui

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.jeziellago.compose.markdowntext.MarkdownText
import me.huidoudour.event.R
import me.huidoudour.event.data.Event
import me.huidoudour.event.data.EventStatus
import me.huidoudour.event.data.isFinal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 添加/编辑事件对话框 - 对齐 dialog_event.xml (TextInputLayout OutlinedBox)
 */
@Composable
fun AddEventDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String) -> Unit
) {
    val titleState = rememberTextFieldState()
    val descriptionState = rememberTextFieldState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_event)) },
        text = {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    state = titleState,
                    label = { Text(stringResource(R.string.event_title)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    state = descriptionState,
                    label = { Text(stringResource(R.string.event_description)) },
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.MultiLine(1, 10)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val title = titleState.text.toString()
                    if (title.isNotBlank()) {
                        onConfirm(title, descriptionState.text.toString())
                        onDismiss()
                    }
                },
                enabled = titleState.text.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                colors = confirmButtonColors()
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** 编辑对话框的初始聚焦字段：长按菜单把编辑拆成「标题」「正文」两个入口 */
enum class EventEditField { TITLE, DESCRIPTION }

@Composable
fun EditEventDialog(
    event: Event,
    focusField: EventEditField? = null,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String) -> Unit
) {
    val titleState = rememberTextFieldState(event.title)
    val descriptionState = rememberTextFieldState(event.description ?: "")
    // 从拆分后的入口进入时，直接聚焦到对应输入框
    val titleFocus = remember { FocusRequester() }
    val descriptionFocus = remember { FocusRequester() }
    // 标题与正文入口相互独立：只允许改本次入口对应的字段；
    // 另一个字段禁用（不可点击、不可编辑），文字与边框自动置灰淡化，仅作参考查看
    val titleEditable = focusField != EventEditField.DESCRIPTION
    val descriptionEditable = focusField != EventEditField.TITLE
    LaunchedEffect(focusField) {
        when (focusField) {
            EventEditField.TITLE -> titleFocus.requestFocus()
            EventEditField.DESCRIPTION -> descriptionFocus.requestFocus()
            null -> Unit
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_event)) },
        text = {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    state = titleState,
                    enabled = titleEditable,
                    label = { Text(stringResource(R.string.event_title)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocus)
                )
                OutlinedTextField(
                    state = descriptionState,
                    enabled = descriptionEditable,
                    label = { Text(stringResource(R.string.event_description)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(descriptionFocus),
                    lineLimits = TextFieldLineLimits.MultiLine(1, 10)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val title = titleState.text.toString()
                    if (title.isNotBlank()) {
                        onConfirm(title, descriptionState.text.toString())
                        onDismiss()
                    }
                },
                enabled = titleState.text.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                colors = confirmButtonColors()
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/**
 * 删除确认对话框 - 对齐 dialog_confirm_delete.xml
 */
@Composable
fun DeleteConfirmDialog(
    eventTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val inputState = rememberTextFieldState()
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        },
        title = { Text(stringResource(R.string.confirm_delete), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                Text(
                    stringResource(R.string.delete_event_message, eventTitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    state = inputState,
                    label = { Text(stringResource(R.string.please_type_del)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // 确认按钮始终可点：输入正确才真正删除；无论输入是否正确，点击后都关闭对话框
                    if (inputState.text.toString() == "d") {
                        onConfirm()
                    } else {
                        Toast.makeText(context, R.string.invalid_input, Toast.LENGTH_SHORT).show()
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                colors = confirmButtonColors()
            ) { Text(stringResource(R.string.delete)) }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/**
 * 事件详情对话框 - 对齐 dialog_event_detail.xml
 */
@Composable
fun EventDetailDialog(
    event: Event,
    onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                if (!event.description.isNullOrBlank()) {
                    val desc = event.description
                    if (containsMarkdown(desc)) {
                        // 含 Markdown 语法：按 Markdown 渲染
                        MarkdownText(
                            markdown = desc,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    } else {
                        // 普通文本：仅显示纯文本
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左下角：创建时间；每次修改逐条追加修改时间；已完成时额外显示完成时间（默认列表视图不展示）
                // eventTime 可被“修改日期时间”改写，createdAt 是不可变的真实创建时间。
                // 事件时间被修改后：旧的“创建于”保持正常文案与样式，仅加删除线；
                // 下方再以“创建于”格式显示修改后的时间，作为新的创建时间。
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val timeModified = event.eventTime != event.createdAt
                    Text(
                        text = stringResource(
                            R.string.event_created_at_format,
                            dateFormat.format(Date(event.createdAt))
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        textDecoration = if (timeModified) TextDecoration.LineThrough else null
                    )
                    if (timeModified) {
                        Text(
                            text = stringResource(
                                R.string.event_created_at_format,
                                dateFormat.format(Date(event.eventTime))
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    // 到达于：只是时间戳数据，不参与处理方式与卡片标识，固定紧跟在创建时间下方。
                    // 撤销过的旧时间以删除线保留，当前时间正常显示在最后（与状态记录同一套规则）。
                    if (event.arrivedHistory.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 120.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            event.arrivedHistory.forEach { revokedAt ->
                                Text(
                                    text = stringResource(
                                        R.string.arrived_at_detail_format,
                                        dateFormat.format(Date(revokedAt))
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                        }
                    }
                    event.arrivedAt?.let { arrivedAt ->
                        Text(
                            text = stringResource(
                                R.string.arrived_at_detail_format,
                                dateFormat.format(Date(arrivedAt))
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    // 修改记录跟随创建时间逐条展示；数量多时限制高度并内部滚动，避免撑高按钮行
                    val editHistory = event.editHistory
                    if (editHistory.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 120.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            editHistory.forEach { modifiedAt ->
                                Text(
                                    text = stringResource(
                                        R.string.event_updated_at_format,
                                        dateFormat.format(Date(modifiedAt))
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                    val status = event.status
                    val statusAt = event.statusAt
                    // 状态变更记录：被替换掉的旧状态逐条展示并加删除线（如「已完成」后又取消），
                    // 当前状态保持正常样式显示在最后。与修改记录一样限制高度并内部滚动，避免撑高按钮行。
                    // 状态名与创建/修改时间同列：三字状态名 + 空格 + 时间戳，保证时间戳起始位置一致
                    val statusHistory = event.statusHistory
                    if (statusHistory.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 120.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            statusHistory.forEach { change ->
                                Text(
                                    text = stringResource(
                                        R.string.event_status_detail_format,
                                        stringResource(change.status.labelRes()),
                                        dateFormat.format(Date(change.at))
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = change.status.tint(),
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                        }
                    }
                    Text(
                        text = if (statusAt != null) {
                            stringResource(
                                R.string.event_status_detail_format,
                                stringResource(status.labelRes()),
                                dateFormat.format(Date(statusAt))
                            )
                        } else {
                            stringResource(
                                R.string.event_status_value_format,
                                stringResource(status.labelRes())
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = status.tint()
                    )
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    border = cancelButtonBorder(),
                    colors = softOutlinedButtonColors(),
                ) { Text(stringResource(R.string.close)) }
            }
        }
    )
}

/**
 * 长按菜单 — MD3 风格操作列表：图标 + 圆角操作行，删除项使用 error 配色
 */
@Composable
fun EventLongClickMenu(
    event: Event,
    notificationActive: Boolean,
    onDismiss: () -> Unit,
    onChangeTime: () -> Unit,
    onEditTitle: () -> Unit,
    onEditDescription: () -> Unit,
    onChangeStatus: () -> Unit,
    onToggleNotification: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // API 29 的对话框窗口宽度固定为屏幕宽度的一部分，内容窄于此宽度时会被左对齐，
        // 导致卡片偏左、右侧菜单项贴边；用 fillMaxWidth 撑满窗口保证水平居中
        modifier = Modifier.fillMaxWidth(),
        title = {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // 终态（已完成/他人完成/未计划/不相干）且已锁定：日期、标题、正文都不再允许修改，
                // 入口保留但置灰不可点
                val contentLocked = event.status.isFinal() && event.statusLocked
                LongClickMenuItem(
                    icon = Icons.Outlined.Schedule,
                    label = stringResource(R.string.change_datetime),
                    enabled = !contentLocked,
                    onClick = { onDismiss(); onChangeTime() }
                )
                // 编辑：拆成左右对半两个入口，左侧只聚焦标题、右侧只聚焦正文
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LongClickMenuItem(
                        icon = Icons.Outlined.Title,
                        label = stringResource(R.string.edit_title),
                        modifier = Modifier.weight(1f),
                        enabled = !contentLocked,
                        onClick = { onDismiss(); onEditTitle() }
                    )
                    LongClickMenuItem(
                        icon = Icons.AutoMirrored.Outlined.Subject,
                        label = stringResource(R.string.edit_description),
                        modifier = Modifier.weight(1f),
                        enabled = !contentLocked,
                        onClick = { onDismiss(); onEditDescription() }
                    )
                }
                // 卡片视图与列表视图共用此菜单：处理方式统一在这里切换，
                // 右侧显示当前状态，点开后再选择具体处理方式
                LongClickMenuItem(
                    icon = event.status.icon(),
                    label = stringResource(R.string.mark_status),
                    trailing = stringResource(event.status.labelRes()),
                    onClick = { onDismiss(); onChangeStatus() }
                )
                // 常驻通知：同一时间只保留一条，已发起时再次点击可取消；
                // 终态（已完成/他人完成/未计划/不相干）的事件不再需要提醒
                // （状态变为终态时通知已自动取消），按钮保留但置为禁用，不提供发起操作
                LongClickMenuItem(
                    icon = if (notificationActive) {
                        Icons.Outlined.NotificationsOff
                    } else {
                        Icons.Outlined.NotificationsActive
                    },
                    label = stringResource(
                        if (notificationActive) {
                            R.string.cancel_ongoing_notification
                        } else {
                            R.string.start_ongoing_notification
                        }
                    ),
                    trailing = if (notificationActive) {
                        stringResource(R.string.ongoing_notification_active)
                    } else {
                        null
                    },
                    enabled = notificationActive || !event.status.isFinal(),
                    onClick = { onDismiss(); onToggleNotification() }
                )
                LongClickMenuItem(
                    icon = Icons.Outlined.Delete,
                    label = stringResource(R.string.delete_event),
                    containerColor = longClickMenuDeleteContainerColor(),
                    contentColor = MaterialTheme.colorScheme.error,
                    iconTint = MaterialTheme.colorScheme.error,
                    onClick = { onDismiss(); onDelete() }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** 长按菜单操作行：左侧图标 + 标签，整行可点击的圆角 Surface；可选右侧说明文字；禁用时置灰不可点 */
@Composable
private fun LongClickMenuItem(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    trailing: String? = null,
    containerColor: Color = longClickMenuContainerColor(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .alpha(if (enabled) 1f else 0.38f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = iconTint
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 长按菜单项底色：固定博客风淡蓝，不随主题动态取色变化。
 * secondaryContainer 在 API 31+ 取系统壁纸色（淡蓝），而 API<31 由 materialkolor 生成（接近白色），
 * 直接用主题色会导致同一菜单在不同系统版本上底色不一致。
 */
@Composable
private fun longClickMenuContainerColor(): Color =
    if (isDarkColorScheme()) Color(0xFF303030)
    else lerp(Color.White, BlogBtnBlue, 0.35f)

/** 长按菜单中的删除项底色：同样固定色值，避免 errorContainer 在各系统版本上的差异 */
@Composable
private fun longClickMenuDeleteContainerColor(): Color =
    if (isDarkColorScheme()) Color(0xFF4A2A29)
    else lerp(Color.White, Color(0xFFB3261E), 0.12f)

/**
 * 清空所有确认对话框 - 对齐 dialog_confirm_clear.xml
 */
@Composable
fun ClearAllConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val inputState = rememberTextFieldState()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        },
        title = {
            Text(stringResource(R.string.confirm_clear), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column {
                Text(
                    stringResource(R.string.confirm_clear_all_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    state = inputState,
                    label = { Text(stringResource(R.string.please_type_clear)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (inputState.text.toString() == "clear") {
                        onConfirm()
                        onDismiss()
                    }
                },
                enabled = inputState.text.toString() == "clear",
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                colors = confirmButtonColors()
            ) { Text(stringResource(R.string.clear)) }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun BatchDeleteConfirmDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.confirm_delete_selected)) },
        text = { Text(stringResource(R.string.confirm_delete_selected_message, count)) },
        confirmButton = {
            Button(
                onClick = { onConfirm(); onDismiss() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                colors = confirmButtonColors()
            ) { Text(stringResource(R.string.delete)) }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** 批量锁定二次确认：锁定不可逆，确认后固定所选事件的处理方式 */
@Composable
fun BatchLockConfirmDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.confirm_lock_selected)) },
        text = {
            Text(
                stringResource(R.string.confirm_lock_selected_message, count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(); onDismiss() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                colors = confirmButtonColors()
            ) { Text(stringResource(R.string.lock_status)) }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/**
 * 处理方式选择对话框：单选一种状态，点击即生效。
 * 末行为“到达于”时间戳：点击标记当前时间，再次点击撤销；
 * 只做时间记录，不参与处理方式与卡片标识。
 */
@Composable
fun EventStatusDialog(
    currentStatus: EventStatus,
    arrivedAt: Long?,
    statusLocked: Boolean,
    onDismiss: () -> Unit,
    onStatusSelected: (EventStatus) -> Unit,
    onMarkArrivedAt: () -> Unit,
    onClearArrivedAt: () -> Unit,
    onLockStatus: () -> Unit,
    @StringRes titleRes: Int = R.string.mark_status
) {
    // 锁定不可逆，点击后先弹二次确认，避免误触
    var showLockConfirm by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        // 与长按菜单一致：撑满对话框窗口，避免 API 29 上内容偏左
        modifier = Modifier.fillMaxWidth(),
        title = {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                eventStatusPickerOrder.forEach { status ->
                    StatusOptionRow(
                        status = status,
                        selected = status == currentStatus,
                        // 已锁定：不再允许切换处理方式，所有选项右侧统一显示锁图标
                        enabled = !statusLocked,
                        locked = statusLocked,
                        onClick = {
                            onStatusSelected(status)
                            onDismiss()
                        }
                    )
                }
                // 到达于：与其它处理方式同一套按钮样式、同一列排布，不用分隔线隔开；
                // 未标记时点击记录当前时间，已标记时再次点击撤销（原时间转入删除线记录）。
                // 与选择处理方式一致：点击后关闭对话框；状态已锁定时同样不可再改动
                ArrivedAtOptionRow(
                    marked = arrivedAt != null,
                    enabled = !statusLocked,
                    locked = statusLocked,
                    onMark = {
                        onMarkArrivedAt()
                        onDismiss()
                    },
                    onClear = {
                        onClearArrivedAt()
                        onDismiss()
                    }
                )
            }
        },
        // 锁定：锁定当前处理方式，锁定后不再允许切换；未标记或已锁定时不可用。
        // M3 中 dismissButton 排在 confirmButton 之前，因此放在「取消」左侧；
        // 只需普通描边样式，不用高亮底色；点击后先弹二次确认。
        dismissButton = {
            OutlinedButton(
                onClick = { showLockConfirm = true },
                enabled = !statusLocked && currentStatus != EventStatus.NONE,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.lock_status)) }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                border = cancelButtonBorder(),
                colors = softOutlinedButtonColors(),
            ) { Text(stringResource(R.string.cancel)) }
        }
    )

    // 锁定二次确认：确认后才真正写入锁定，取消则回到处理方式选择
    if (showLockConfirm) {
        AlertDialog(
            onDismissRequest = { showLockConfirm = false },
            title = { Text(stringResource(R.string.lock_status_confirm_title)) },
            text = {
                Text(
                    stringResource(R.string.lock_status_confirm_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLockConfirm = false
                        onLockStatus()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    colors = confirmButtonColors()
                ) { Text(stringResource(R.string.lock_status)) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showLockConfirm = false },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    border = cancelButtonBorder(),
                    colors = softOutlinedButtonColors(),
                ) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

/** 处理方式选项行：状态色圆底图标 + 名称，当前状态右侧显示对勾（已锁定时显示锁图标） */
@Composable
private fun StatusOptionRow(
    status: EventStatus,
    selected: Boolean,
    enabled: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    PickerOptionRow(
        icon = status.icon(),
        tint = status.tint(),
        containerTint = status.containerTint(),
        label = stringResource(status.labelRes()),
        selected = selected,
        enabled = enabled,
        locked = locked,
        onClick = onClick
    )
}

/**
 * 到达于选项行：与处理方式共用同一套按钮样式，并排在同一列。
 * 未标记时点击记录当前时间；已标记时再次点击撤销，原时间转入删除线记录。
 * 状态锁定后不可再标记或撤销。
 */
@Composable
private fun ArrivedAtOptionRow(
    marked: Boolean,
    enabled: Boolean = true,
    locked: Boolean = false,
    onMark: () -> Unit,
    onClear: () -> Unit
) {
    val tint = MaterialTheme.colorScheme.primary
    PickerOptionRow(
        icon = Icons.Outlined.Schedule,
        tint = tint,
        containerTint = tint.copy(alpha = if (isDarkColorScheme()) 0.24f else 0.14f),
        label = stringResource(R.string.arrived_at),
        selected = marked,
        enabled = enabled,
        locked = locked,
        onClick = { if (marked) onClear() else onMark() }
    )
}

/** 选项行基础布局：圆底图标 + 名称，选中时右侧显示对勾；锁定后右侧统一显示锁图标，禁用项置灰不可点 */
@Composable
private fun PickerOptionRow(
    icon: ImageVector,
    tint: Color,
    containerTint: Color,
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    locked: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            longClickMenuContainerColor()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .alpha(if (enabled || selected) 1f else 0.38f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(containerTint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = tint
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            if (locked) {
                // 已锁定：用锁图标代替对勾，表示当前选项不可再切换
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            } else if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * 简单检测文本是否包含 Markdown 语法（用于详情对话框决定是否按 Markdown 渲染）：
 * - 行级结构标记：# 标题、- 或 * 或 + 无序列表、1. 有序列表、> 引用、``` 代码块
 * - 成对标记：**粗体**、__粗体__、`行内代码`、[链接](url)
 * - 分割线：*** 或 --- 或 ___
 * 普通文本（无上述语法）返回 false，仍按纯文本显示。
 */
private val MARKDOWN_STRUCTURE = Regex("(?m)^\\s{0,3}(#{1,6}\\s|[-*+]\\s|\\d+\\.\\s|>\\s?|`{3})")
private val MARKDOWN_PAIRED = Regex("\\*\\*.+?\\*\\*|__.+?__|`[^`\\n]+`|\\[[^]]+]\\([^)]+\\)")
private val MARKDOWN_DIVIDER = Regex("(?m)^\\s{0,3}(\\*{3,}|-{3,}|_{3,})\\s*$")

private fun containsMarkdown(text: String): Boolean {
    if (text.isBlank()) return false
    // 行级结构标记
    if (MARKDOWN_STRUCTURE.containsMatchIn(text)) return true
    // 成对标记
    if (MARKDOWN_PAIRED.containsMatchIn(text)) return true
    // 分割线
    if (MARKDOWN_DIVIDER.containsMatchIn(text)) return true
    return false
}
