package nl.komenzie.pms.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.input.Switch
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.account_user_active
import nl.komenzie.pms.app.resources.account_user_admin
import nl.komenzie.pms.shared.user.UpdateUserRequest
import nl.komenzie.pms.shared.user.UserAccountDto
import org.jetbrains.compose.resources.stringResource

/** A user, for administrators: make them an administrator, or (de)activate them. Not for yourself. */
@Composable
internal fun UserRow(
    account: UserAccountDto,
    isSelf: Boolean,
    onChange: (UpdateUserRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .widthIn(max = ReadableWidth)
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Avatar(account.user.displayName, 32.dp)
        Column(Modifier.weight(1f)) {
            Text(account.user.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            account.email?.let { Text(it, style = PmsTheme.type.caption, color = PmsTheme.colors.contentSubtle, maxLines = 1) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.account_user_admin), style = PmsTheme.type.caption)
            Switch(account.isAdmin, onCheckedChange = { onChange(UpdateUserRequest(isAdmin = it)) }, enabled = !isSelf)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.account_user_active), style = PmsTheme.type.caption)
            Switch(account.user.isActive, onCheckedChange = { onChange(UpdateUserRequest(isActive = it)) }, enabled = !isSelf)
        }
    }
}
