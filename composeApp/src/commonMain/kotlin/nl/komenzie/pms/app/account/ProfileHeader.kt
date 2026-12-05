package nl.komenzie.pms.app.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.designsystem.chip.AssistChip
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.account_admin
import nl.komenzie.pms.shared.user.MeDto
import org.jetbrains.compose.resources.stringResource

/** Who is logged in: avatar, name, e-mail and whether they are an administrator. */
@Composable
internal fun ProfileHeader(me: MeDto) {
    Row(Modifier.padding(vertical = 16.dp).widthIn(max = ReadableWidth), verticalAlignment = Alignment.CenterVertically) {
        Avatar(me.user.displayName, 56.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(me.user.displayName, style = PmsTheme.type.heading)
            me.email?.let { Text(it, style = PmsTheme.type.body, color = PmsTheme.colors.contentSubtle) }
        }
        if (me.isAdmin) AssistChip(onClick = {}, label = { Text(stringResource(Res.string.account_admin)) })
    }
}
