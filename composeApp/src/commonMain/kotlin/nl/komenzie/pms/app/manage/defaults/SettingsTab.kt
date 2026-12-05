package nl.komenzie.pms.app.manage.defaults

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DayOfWeek
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.days
import nl.komenzie.pms.app.resources.setting_default_workflow
import nl.komenzie.pms.app.resources.setting_inherited
import nl.komenzie.pms.app.resources.setting_reset
import nl.komenzie.pms.app.resources.setting_week_start
import nl.komenzie.pms.shared.settings.SpaceSettings
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun SettingsTab(model: DefaultsModel) {
    val settings by model.settings.state.collectAsState()
    val workflows by model.workflows.state.collectAsState()
    val days = stringArrayResource(Res.array.days)
    val current = settings.valueOrNull ?: return

    fun effective(key: String) = current.effective.firstOrNull { it.key == key }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Column(Modifier.widthIn(max = ReadableWidth)) {
                val workflowSetting = effective(SpaceSettings.DEFAULT_WORKFLOW.key)
                val workflowId = (workflowSetting?.value as? JsonPrimitive)?.contentOrNull?.let { Uuid.parseOrNull(it) }
                SettingRow(
                    label = stringResource(Res.string.setting_default_workflow),
                    value = workflows.valueOrNull?.firstOrNull { it.id == workflowId }?.name ?: "—",
                    inherited = workflowSetting?.sourceSpaceId != model.id,
                    options = workflows.valueOrNull.orEmpty().map { it.name to JsonPrimitive(it.id.toString()) },
                    onSelect = { model.putSetting(SpaceSettings.DEFAULT_WORKFLOW.key, it) },
                    onReset = { model.resetSetting(SpaceSettings.DEFAULT_WORKFLOW.key) },
                )
                val weekSetting = effective(SpaceSettings.WEEK_STARTS_ON.key)
                val day = (weekSetting?.value as? JsonPrimitive)?.contentOrNull?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }
                SettingRow(
                    label = stringResource(Res.string.setting_week_start),
                    value = day?.let { d -> days.getOrElse(d.ordinal) { d.name } } ?: "—",
                    inherited = weekSetting?.sourceSpaceId != model.id,
                    options = DayOfWeek.entries.map { d -> days.getOrElse(d.ordinal) { d.name } to JsonPrimitive(d.name) },
                    onSelect = { model.putSetting(SpaceSettings.WEEK_STARTS_ON.key, it) },
                    onReset = { model.resetSetting(SpaceSettings.WEEK_STARTS_ON.key) },
                )
            }
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    value: String,
    inherited: Boolean,
    options: List<Pair<String, JsonElement>>,
    onSelect: (JsonElement) -> Unit,
    onReset: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label)
            if (inherited) {
                Text(
                    stringResource(Res.string.setting_inherited),
                    style = PmsTheme.type.caption,
                    color = PmsTheme.colors.contentSubtle,
                )
            }
        }
        Box {
            TextButton(onClick = { menu = true }) { Text(value) }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                options.forEach { (text, json) ->
                    DropdownMenuItem(text = { Text(text) }, onClick = {
                        menu = false
                        onSelect(json)
                    })
                }
                if (!inherited) {
                    DropdownMenuItem(text = { Text(stringResource(Res.string.setting_reset)) }, onClick = {
                        menu = false
                        onReset()
                    })
                }
            }
        }
    }
}
