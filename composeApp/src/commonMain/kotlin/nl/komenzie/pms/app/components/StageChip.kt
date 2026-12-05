package nl.komenzie.pms.app.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.designsystem.feedback.Tag
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.stageColor
import nl.komenzie.pms.shared.workflow.StageDto

/** A stage as a small tag with its colour; colour changes animate. */
@Composable
fun StageChip(
    stage: StageDto?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val color = stage?.let { stageColor(it.color, it.category) } ?: PmsTheme.colors.borderInput
    Tag(stage?.name ?: "…", color, modifier, onClick)
}
