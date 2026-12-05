package nl.komenzie.pms.app.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.shared.api.ApiPaths
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.uuid.Uuid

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
            .clip(PmsTheme.shapes.medium)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        if (image == null) {
            Box(Modifier.size(120.dp, 80.dp).background(PmsTheme.colors.emphasisSecondary))
        } else {
            if (crop) {
                Image(image, contentDescription, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            } else {
                Image(image, contentDescription, contentScale = ContentScale.Fit, modifier = Modifier.heightIn(max = maxHeight))
            }
        }
    }
}
