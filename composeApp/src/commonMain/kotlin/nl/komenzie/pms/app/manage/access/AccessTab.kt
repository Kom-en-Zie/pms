package nl.komenzie.pms.app.manage.access

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.grant_add
import nl.komenzie.pms.app.resources.grant_everyone
import nl.komenzie.pms.app.resources.grant_inherited
import nl.komenzie.pms.app.resources.grant_pick
import nl.komenzie.pms.app.resources.permission_comment
import nl.komenzie.pms.app.resources.permission_edit
import nl.komenzie.pms.app.resources.permission_manage
import nl.komenzie.pms.app.resources.permission_view
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.Principal
import nl.komenzie.pms.shared.access.SpaceGrantDto
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun levelLabel(level: PermissionLevel) =
    stringResource(
        when (level) {
            PermissionLevel.VIEW -> Res.string.permission_view
            PermissionLevel.COMMENT -> Res.string.permission_comment
            PermissionLevel.EDIT -> Res.string.permission_edit
            PermissionLevel.MANAGE -> Res.string.permission_manage
        },
    )

@Composable
internal fun principalName(
    grant: SpaceGrantDto,
    model: AccessModel,
): String =
    when (val principal = grant.principal) {
        is Principal.User -> grant.user?.displayName ?: model.graph.users.name(principal.userId)
        is Principal.Group -> grant.group?.name ?: "?"
        Principal.AllUsers -> stringResource(Res.string.grant_everyone)
    }

@Composable
internal fun AccessTab(model: AccessModel) {
    val access by model.access.state.collectAsState()
    val groups by model.groups.state.collectAsState()
    val users by model.graph.users.users
        .collectAsState()
    var query by remember { mutableStateOf("") }
    val everyone = stringResource(Res.string.grant_everyone)
    val candidates: List<Pair<String, Principal>> =
        remember(query, users, groups) {
            if (query.isBlank()) {
                emptyList()
            } else {
                (
                    listOf(everyone to (Principal.AllUsers as Principal)) +
                        users.values.map { it.displayName to Principal.User(it.id) } +
                        groups.valueOrNull.orEmpty().map { it.name to Principal.Group(it.id) }
                ).filter { it.first.contains(query.trim(), ignoreCase = true) }
                    .take(8)
            }
        }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item(key = "add") {
            Column(Modifier.widthIn(max = ReadableWidth)) {
                SectionHeader(stringResource(Res.string.grant_add))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(PmsIcons.Person, null) },
                    placeholder = { Text(stringResource(Res.string.grant_pick)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(Modifier.animateContentSize(Motion.fast())) {
                    candidates.forEach { (label, principal) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    model.grant(principal, PermissionLevel.VIEW)
                                    query = ""
                                }.heightIn(min = 48.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (principal is Principal.User) Avatar(label, 24.dp) else Icon(PmsIcons.Group, null)
                            Spacer(Modifier.width(12.dp))
                            Text(label)
                        }
                    }
                }
            }
        }
        val current = access.valueOrNull
        items(
            current?.grants.orEmpty(),
            key = { it.id.toString() },
        ) { grant -> GrantRow(grant, model, editable = true, Modifier.animateItem()) }
        if (!current?.inherited.isNullOrEmpty()) {
            item(key = "inherited") { SectionHeader(stringResource(Res.string.grant_inherited)) }
            items(current.inherited, key = { "i-${it.id}" }) { grant -> GrantRow(grant, model, editable = false, Modifier.animateItem()) }
        }
    }
}
