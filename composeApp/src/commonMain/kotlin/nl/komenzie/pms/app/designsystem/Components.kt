package nl.komenzie.pms.app.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import nl.komenzie.pms.app.data.Load
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_back
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_retry
import nl.komenzie.pms.app.resources.date_today
import nl.komenzie.pms.app.resources.date_tomorrow
import nl.komenzie.pms.app.resources.error_server_unreachable
import nl.komenzie.pms.app.resources.months_short
import nl.komenzie.pms.app.resources.priority_HIGH
import nl.komenzie.pms.app.resources.priority_LOW
import nl.komenzie.pms.app.resources.priority_NORMAL
import nl.komenzie.pms.app.resources.priority_URGENT
import nl.komenzie.pms.app.resources.time_hours
import nl.komenzie.pms.app.resources.time_minutes
import nl.komenzie.pms.app.resources.time_now
import nl.komenzie.pms.app.resources.time_yesterday
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.task.TaskPriority
import nl.komenzie.pms.shared.workflow.StageDto
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Text and forms stay readable on wide screens. */
val ReadableWidth = 760.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmsTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = {
            Column {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(PmsIcons.Back, stringResource(Res.string.action_back)) }
            }
        },
        actions = { actions() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PmsCenteredTopBar(
    title: String,
    actions: @Composable () -> Unit = {},
) {
    CenterAlignedTopAppBar(title = { Text(title) }, actions = { actions() })
}

/**
 * Shows loading, error or content. Switching is a quick cross-fade; once content is shown, later
 * refreshes update it in place without flashing back to a spinner.
 */
@Composable
fun <T> LoadContent(
    load: Load<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = load,
        contentKey = { it::class },
        transitionSpec = { fadeIn(Motion.fast()) togetherWith fadeOut(Motion.fast()) },
        modifier = modifier,
    ) { state ->
        when (state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is Load.Failed -> ErrorState(onRetry)
            is Load.Ready -> content(state.value)
        }
    }
}

@Composable
fun ErrorState(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(Res.string.error_server_unreachable), textAlign = TextAlign.Center)
        AccentButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
    }
}

@Composable
fun EmptyState(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Initials in a coloured circle; the colour is stable per person. */
@Composable
fun Avatar(
    name: String,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    // Muted tones that sit quietly next to the black, white and gold; white initials stay readable on each.
    val palette = listOf(0xFF3F5A6B, 0xFF5E6B45, 0xFF8A4B38, 0xFF6B4E71, 0xFF2F6B5E, 0xFF4B5584, 0xFF7A3E4E, 0xFF4A4A48)
    val color = Color(palette[(name.hashCode() and 0x7fffffff) % palette.size])
    val initials =
        name
            .split(' ', '-')
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }
    Box(modifier.size(size).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(initials, color = Color.White, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun AvatarStack(
    names: List<String>,
    size: Dp = 24.dp,
) {
    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
        names.take(3).forEach { name ->
            Avatar(name, size, Modifier.border(2.dp, MaterialTheme.colorScheme.surface, CircleShape))
        }
    }
}

/** A stage as a small coloured chip; colour changes animate. */
@Composable
fun StageChip(
    stage: StageDto?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val base = stage?.let { stageColor(it.color, it.category) } ?: MaterialTheme.colorScheme.outline
    val color by animateColorAsState(base, Motion.fast())
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        contentColor = color,
        modifier = modifier.clip(RoundedCornerShape(50)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(stage?.name ?: "…", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 6.dp), maxLines = 1)
        }
    }
}

@Composable
fun priorityColor(priority: TaskPriority): Color =
    when (priority) {
        TaskPriority.URGENT -> Color(0xFFE53935)
        TaskPriority.HIGH -> Color(0xFFFB8C00)
        TaskPriority.NORMAL -> MaterialTheme.colorScheme.primary
        TaskPriority.LOW -> MaterialTheme.colorScheme.outline
    }

@Composable
fun priorityLabel(priority: TaskPriority): String =
    stringResource(
        when (priority) {
            TaskPriority.URGENT -> Res.string.priority_URGENT
            TaskPriority.HIGH -> Res.string.priority_HIGH
            TaskPriority.NORMAL -> Res.string.priority_NORMAL
            TaskPriority.LOW -> Res.string.priority_LOW
        },
    )

/** A flag in the priority colour (urgent and high only, to keep rows calm). */
@Composable
fun PriorityFlag(priority: TaskPriority?) {
    if (priority == TaskPriority.URGENT || priority == TaskPriority.HIGH) {
        Icon(PmsIcons.Flag, priorityLabel(priority), tint = priorityColor(priority), modifier = Modifier.size(16.dp))
    }
}

fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** "vandaag", "morgen", "5 dec" or "5 dec 2027". */
@Composable
fun formatDate(date: LocalDate): String {
    val months = stringArrayResource(Res.array.months_short)
    val now = today()
    return when (now.daysUntil(date)) {
        0 -> stringResource(Res.string.date_today)
        1 -> stringResource(Res.string.date_tomorrow)
        else -> "${date.day} ${months.getOrElse(date.month.ordinal) { "" }}" + if (date.year != now.year) " ${date.year}" else ""
    }
}

/** A due date; red when overdue. */
@Composable
fun DueDate(
    date: LocalDate,
    done: Boolean,
) {
    val overdue = !done && date < today()
    Text(
        formatDate(date),
        style = MaterialTheme.typography.labelMedium,
        color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "zojuist", "5 min geleden", "gisteren", "5 dec". */
@Composable
fun formatRelative(instant: Instant): String {
    val seconds = (Clock.System.now() - instant).inWholeSeconds
    return when {
        seconds < 60 -> stringResource(Res.string.time_now)
        seconds < 3600 -> stringResource(Res.string.time_minutes, (seconds / 60).toInt())
        seconds < 24 * 3600 -> stringResource(Res.string.time_hours, (seconds / 3600).toInt())
        seconds < 48 * 3600 -> stringResource(Res.string.time_yesterday)
        else -> formatDate(instant.toLocalDateTime(TimeZone.currentSystemDefault()).date)
    }
}

fun formatSize(bytes: Long): String =
    when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "${(bytes * 10 / (1024 * 1024)) / 10.0} MB"
    }

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            val confirm = {
                onDismiss()
                onConfirm()
            }
            if (destructive) {
                Button(
                    onClick = confirm,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(confirmLabel) }
            } else {
                AccentButton(onClick = confirm) { Text(confirmLabel) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** An image attachment, loaded once per session and cached. */
@Composable
fun AttachmentImage(
    id: Uuid,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 240.dp,
    onClick: (() -> Unit)? = null,
    /** Fill [modifier]'s size and crop, for fixed-size thumbnails. */
    crop: Boolean = false,
) {
    val graph = LocalGraph.current
    val key = "image:$id"
    var bitmap by remember(id) { mutableStateOf(graph.cache.get<ImageBitmap>(key)) }
    LaunchedEffect(id) {
        if (bitmap == null) {
            runCatching { graph.api.bytes(ApiPaths.attachmentContent(id)).decodeToImageBitmap() }
                .onSuccess {
                    graph.cache.put(key, it)
                    bitmap = it
                }
        }
    }
    val image = bitmap
    Box(
        modifier
            .heightIn(max = maxHeight)
            .widthIn(max = ReadableWidth)
            .clip(MaterialTheme.shapes.medium)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        if (image == null) {
            Box(Modifier.size(120.dp, 80.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh))
        } else {
            if (crop) {
                Image(image, contentDescription, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            } else {
                Image(image, contentDescription, contentScale = ContentScale.Fit, modifier = Modifier.heightIn(max = maxHeight))
            }
        }
    }
}
