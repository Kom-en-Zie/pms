package nl.komenzie.pms.app.designsystem.theme

import androidx.compose.ui.graphics.Color
import nl.komenzie.pms.shared.workflow.StageCategory

/** Colour of a stage tag: the stage's own colour, else one per category (Tractie's status colours). */
fun stageColor(
    color: String?,
    category: StageCategory,
): Color =
    parseHexColor(color) ?: when (category) {
        StageCategory.NOT_STARTED -> Color(0xFF75767C)
        StageCategory.IN_PROGRESS -> Color(0xFF0062D1)
        StageCategory.DONE -> Color(0xFF3E7F67)
        StageCategory.CANCELLED -> Color(0xFF919197)
    }

fun parseHexColor(hex: String?): Color? =
    hex
        ?.takeIf { it.length == 7 && it.startsWith("#") }
        ?.substring(1)
        ?.toLongOrNull(16)
        ?.let { Color(0xFF000000 or it) }
