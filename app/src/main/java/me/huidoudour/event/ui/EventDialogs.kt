package me.huidoudour.event.ui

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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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

@Composable
fun EditEventDialog(
    event: Event,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String) -> Unit
) {
    val titleState = rememberTextFieldState(event.title)
    val descriptionState = rememberTextFieldState(event.description ?: "")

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
                    if (inputState.text.toString() == "d") {
                        onConfirm()
                        onDismiss()
                    }
                },
                enabled = inputState.text.toString() == "d",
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
                    // 到达于：单独一行展示；用户取消清除后这一行随之消失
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
    onEdit: () -> Unit,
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
                LongClickMenuItem(
                    icon = Icons.Outlined.Schedule,
                    label = stringResource(R.string.change_datetime),
                    onClick = { onDismiss(); onChangeTime() }
                )
                LongClickMenuItem(
                    icon = Icons.Outlined.Edit,
                    label = stringResource(R.string.edit),
                    onClick = { onDismiss(); onEdit() }
                )
                // 卡片视图与列表视图共用此菜单：处理方式统一在这里切换，
                // 右侧显示当前状态，点开后再选择具体处理方式
                LongClickMenuItem(
                    icon = event.status.icon(),
                    label = stringResource(R.string.mark_status),
                    trailing = stringResource(event.status.labelRes()),
                    onClick = { onDismiss(); onChangeStatus() }
                )
                // 常驻通知：同一时间只保留一条，已发起时再次点击可取消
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
                    onClick = { onDismiss(); onToggleNotification() }
                )
                LongClickMenuItem(
                    icon = Icons.Outlined.Delete,
                    label = stringResource(R.string.delete),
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

/** 长按菜单操作行：左侧图标 + 标签，整行可点击的圆角 Surface；可选右侧说明文字 */
@Composable
private fun LongClickMenuItem(
    icon: ImageVector,
    label: String,
    trailing: String? = null,
    containerColor: Color = longClickMenuContainerColor(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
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

/**
 * 处理方式选择对话框：单选一种状态，点击即生效。
 * 单个事件与批量标记共用同一套选项，仅标题不同。
 */
@Composable
fun EventStatusDialog(
    currentStatus: EventStatus,
    arrivedAt: Long?,
    onDismiss: () -> Unit,
    onStatusSelected: (EventStatus) -> Unit,
    onMarkArrivedAt: () -> Unit,
    onClearArrivedAt: () -> Unit,
    @StringRes titleRes: Int = R.string.mark_status
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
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
                        onClick = {
                            onStatusSelected(status)
                            onDismiss()
                        }
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                // 到达于：与其它状态按钮同一套视觉样式，点击即记录当前时间；也可取消后彻底消除
                val arrivedTint = MaterialTheme.colorScheme.primary
                val arrivedContainer =
                    arrivedTint.copy(alpha = if (isDarkColorScheme()) 0.24f else 0.14f)
                Surface(
                    onClick = onMarkArrivedAt,
                    shape = RoundedCornerShape(14.dp),
                    color = if (arrivedAt != null) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        longClickMenuContainerColor()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(arrivedContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = arrivedTint
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.arrived_at),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (arrivedAt != null) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (arrivedAt != null) {
                                dateFormat.format(Date(arrivedAt))
                            } else {
                                stringResource(R.string.arrived_at_not_set)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        // 已标记时才显示清除按钮：取消后时间戳随之消除
                        if (arrivedAt != null) {
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = onClearArrivedAt,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.clear_arrived_at),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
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

/** 处理方式选项行：状态色圆底图标 + 名称，当前状态右侧显示对勾 */
@Composable
private fun StatusOptionRow(
    status: EventStatus,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = status.tint()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            longClickMenuContainerColor()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(status.containerTint(), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = status.icon(),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = tint
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(status.labelRes()),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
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
