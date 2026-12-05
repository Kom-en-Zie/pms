package nl.komenzie.pms.app.manage

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.layout.PrimaryScrollableTabRow
import nl.komenzie.pms.app.designsystem.layout.Scaffold
import nl.komenzie.pms.app.designsystem.layout.Tab
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.manage.access.AccessTab
import nl.komenzie.pms.app.manage.defaults.SettingsTab
import nl.komenzie.pms.app.manage.files.FilesTab
import nl.komenzie.pms.app.manage.general.GeneralTab
import nl.komenzie.pms.app.manage.properties.PropertiesTab
import nl.komenzie.pms.app.manage.workflows.WorkflowsTab
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.manage_access
import nl.komenzie.pms.app.resources.manage_files
import nl.komenzie.pms.app.resources.manage_general
import nl.komenzie.pms.app.resources.manage_properties
import nl.komenzie.pms.app.resources.manage_settings
import nl.komenzie.pms.app.resources.manage_workflows
import nl.komenzie.pms.app.resources.nav_settings
import nl.komenzie.pms.app.shell.rememberModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

private enum class ManageTab(
    val label: StringResource,
) {
    GENERAL(Res.string.manage_general),
    ACCESS(Res.string.manage_access),
    WORKFLOWS(Res.string.manage_workflows),
    PROPERTIES(Res.string.manage_properties),
    SETTINGS(Res.string.manage_settings),
    FILES(Res.string.manage_files),
}

@Composable
fun ManageSpaceScreen(id: Uuid) {
    val graph = LocalGraph.current
    val model = rememberModel(id) { ManageModel(graph, id, it) }
    val spaces by model.spaces.state.collectAsState()
    val space = spaces.valueOrNull?.firstOrNull { it.id == id }
    var tab by rememberSaveable(id) { mutableStateOf(ManageTab.GENERAL) }
    val tabs = ManageTab.entries

    Scaffold(
        topBar = { PmsCenteredTopBar(stringResource(Res.string.nav_settings)) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = tabs.indexOf(tab).coerceAtLeast(0)) {
                tabs.forEach { option ->
                    Tab(selected = tab == option, onClick = { tab = option }, text = { Text(stringResource(option.label)) })
                }
            }
            AnimatedContent(tab, transitionSpec = {
                fadeIn(Motion.fast()) togetherWith fadeOut(Motion.fast())
            }, modifier = Modifier.fillMaxSize()) { current ->
                when (current) {
                    ManageTab.GENERAL -> space?.let { GeneralTab(it, model) }
                    ManageTab.ACCESS -> AccessTab(model.access)
                    ManageTab.WORKFLOWS -> WorkflowsTab(model.workflows)
                    ManageTab.PROPERTIES -> PropertiesTab(model.properties)
                    ManageTab.SETTINGS -> SettingsTab(model.defaults)
                    ManageTab.FILES -> FilesTab(model.files)
                }
            }
        }
    }
}
