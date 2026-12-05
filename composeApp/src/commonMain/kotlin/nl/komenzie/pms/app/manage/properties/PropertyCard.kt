package nl.komenzie.pms.app.manage.properties

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.NameDialog
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEnter
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.input.Switch
import nl.komenzie.pms.app.designsystem.layout.Card
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_archive
import nl.komenzie.pms.app.resources.action_unarchive
import nl.komenzie.pms.app.resources.archived
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.app.resources.property_all_lists
import nl.komenzie.pms.app.resources.property_option_add
import nl.komenzie.pms.app.resources.type_ATTACHMENTS
import nl.komenzie.pms.app.resources.type_CHECKBOX
import nl.komenzie.pms.app.resources.type_DATE
import nl.komenzie.pms.app.resources.type_DATE_TIME
import nl.komenzie.pms.app.resources.type_EMAIL
import nl.komenzie.pms.app.resources.type_MULTI_SELECT
import nl.komenzie.pms.app.resources.type_NUMBER
import nl.komenzie.pms.app.resources.type_PHONE
import nl.komenzie.pms.app.resources.type_RICH_TEXT
import nl.komenzie.pms.app.resources.type_SELECT
import nl.komenzie.pms.app.resources.type_TEXT
import nl.komenzie.pms.app.resources.type_URL
import nl.komenzie.pms.app.resources.type_USERS
import nl.komenzie.pms.app.resources.workflow_inherited
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.property.PropertyType
import nl.komenzie.pms.shared.property.UpdatePropertyRequest
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun typeLabel(type: PropertyType) =
    stringResource(
        when (type) {
            PropertyType.TEXT -> Res.string.type_TEXT
            PropertyType.RICH_TEXT -> Res.string.type_RICH_TEXT
            PropertyType.NUMBER -> Res.string.type_NUMBER
            PropertyType.CHECKBOX -> Res.string.type_CHECKBOX
            PropertyType.DATE -> Res.string.type_DATE
            PropertyType.DATE_TIME -> Res.string.type_DATE_TIME
            PropertyType.SELECT -> Res.string.type_SELECT
            PropertyType.MULTI_SELECT -> Res.string.type_MULTI_SELECT
            PropertyType.USERS -> Res.string.type_USERS
            PropertyType.URL -> Res.string.type_URL
            PropertyType.EMAIL -> Res.string.type_EMAIL
            PropertyType.PHONE -> Res.string.type_PHONE
            PropertyType.ATTACHMENTS -> Res.string.type_ATTACHMENTS
        },
    )

@Composable
internal fun PropertyCard(
    property: PropertyDefinitionDto,
    own: Boolean,
    model: PropertiesModel,
    modifier: Modifier = Modifier,
) {
    var renaming by remember { mutableStateOf(false) }
    val archived = property.archivedAt != null
    Card(modifier.widthIn(max = ReadableWidth).fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(property.name, style = PmsTheme.type.subheading)
                    Text(
                        typeLabel(property.type) + if (archived) " · " + stringResource(Res.string.archived) else "",
                        style = PmsTheme.type.bodySmall,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }
                if (own) {
                    IconButton(onClick = { renaming = true }) { Icon(PmsIcons.Edit, null) }
                    TextButton(onClick = { model.updateProperty(property, UpdatePropertyRequest(archived = !archived)) }) {
                        Text(stringResource(if (archived) Res.string.action_unarchive else Res.string.action_archive))
                    }
                } else {
                    Text(
                        stringResource(Res.string.workflow_inherited),
                        style = PmsTheme.type.bodySmall,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.property_all_lists),
                    modifier = Modifier.weight(1f),
                    style = PmsTheme.type.body,
                )
                Switch(property.appliesToAllLists, onCheckedChange = {
                    model.updateProperty(property, UpdatePropertyRequest(appliesToAllLists = it))
                }, enabled = own)
            }
            if (property.type == PropertyType.SELECT || property.type == PropertyType.MULTI_SELECT) {
                property.options.forEach { option ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("• " + option.label, modifier = Modifier.weight(1f))
                        if (own) IconButton(onClick = { model.deleteOption(property, option.id) }) { Icon(PmsIcons.Close, null) }
                    }
                }
                if (own) {
                    var label by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(Res.string.property_option_add)) },
                        modifier =
                            Modifier.fillMaxWidth().onEnter {
                                if (label.isNotBlank()) {
                                    model.addOption(property, label.trim())
                                    label = ""
                                }
                            },
                    )
                }
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(Res.string.name), property.name, onDismiss = {
            renaming = false
        }) { model.updateProperty(property, UpdatePropertyRequest(name = it)) }
    }
}
