package nl.komenzie.pms.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.ApiClient
import nl.komenzie.pms.app.data.LiveConnection
import nl.komenzie.pms.app.data.LiveUpdates
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_logout
import nl.komenzie.pms.app.resources.action_retry
import nl.komenzie.pms.app.resources.app_name
import nl.komenzie.pms.app.resources.error_server_unreachable
import nl.komenzie.pms.app.resources.home_logged_in_as
import nl.komenzie.pms.app.resources.home_no_spaces
import nl.komenzie.pms.app.resources.home_spaces
import nl.komenzie.pms.app.resources.live_connected
import nl.komenzie.pms.app.resources.live_connecting
import nl.komenzie.pms.app.resources.live_disconnected
import nl.komenzie.pms.app.resources.permission_comment
import nl.komenzie.pms.app.resources.permission_edit
import nl.komenzie.pms.app.resources.permission_manage
import nl.komenzie.pms.app.resources.permission_view
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import nl.komenzie.pms.shared.user.MeDto
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

sealed interface SpacesState {
    data object Loading : SpacesState

    data object Failed : SpacesState

    /** Spaces in tree order, each with its depth for indentation. */
    data class Loaded(
        val rows: List<Pair<SpaceDto, Int>>,
    ) : SpacesState
}

class HomeViewModel(
    private val api: ApiClient,
) : ViewModel() {
    private val live = LiveUpdates(api)
    val connection: StateFlow<LiveConnection> = live.connection

    private val _spaces = MutableStateFlow<SpacesState>(SpacesState.Loading)
    val spaces: StateFlow<SpacesState> = _spaces

    init {
        load()
        live.start(viewModelScope)
        viewModelScope.launch {
            live.changes.filter { it.entityType == EntityType.SPACE || it.entityType == EntityType.SPACE_GRANT }.collect { load() }
        }
        viewModelScope.launch { live.resyncRequired.collect { load() } }
    }

    fun load() {
        viewModelScope.launch {
            _spaces.value =
                try {
                    SpacesState.Loaded(treeRows(api.spaces()))
                } catch (_: Exception) {
                    SpacesState.Failed
                }
        }
    }

    /**
     * Depth-first order for display. The GLOBAL space is not shown; a space whose parent isn't
     * visible to the user is shown at the top level.
     */
    private fun treeRows(spaces: List<SpaceDto>): List<Pair<SpaceDto, Int>> {
        val visible = spaces.filter { it.kind == SpaceKind.SPACE && it.archivedAt == null }
        val ids = visible.mapTo(HashSet()) { it.id }
        val children = visible.groupBy { it.parentId?.takeIf { parent -> parent in ids } }
        val rows = ArrayList<Pair<SpaceDto, Int>>()

        fun visit(
            parent: Uuid?,
            depth: Int,
        ) {
            children[parent].orEmpty().sortedWith(compareBy({ it.position }, { it.name.lowercase() })).forEach {
                rows += it to depth
                visit(it.id, depth + 1)
            }
        }
        visit(null, 0)
        return rows
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    me: MeDto,
    viewModel: HomeViewModel,
    onLogout: () -> Unit,
) {
    val spaces by viewModel.spaces.collectAsState()
    val connection by viewModel.connection.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.app_name)) },
                actions = {
                    LiveIndicator(connection)
                    TextButton(
                        onClick = onLogout,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(Res.string.action_logout)) }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 700.dp).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.home_logged_in_as, me.user.displayName), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(Res.string.home_spaces), style = MaterialTheme.typography.titleLarge)
                when (val state = spaces) {
                    SpacesState.Loading -> {
                        CircularProgressIndicator()
                    }

                    SpacesState.Failed -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(Res.string.error_server_unreachable))
                            Button(
                                onClick = viewModel::load,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text(stringResource(Res.string.action_retry)) }
                        }
                    }

                    is SpacesState.Loaded -> {
                        if (state.rows.isEmpty()) {
                            Text(stringResource(Res.string.home_no_spaces))
                        } else {
                            LazyColumn {
                                items(state.rows, key = { it.first.id.toString() }) { (space, depth) ->
                                    SpaceRow(space, depth)
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpaceRow(
    space: SpaceDto,
    depth: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = (depth * 24).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(space.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        space.myPermission?.let { Text(permissionLabel(it), style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
private fun permissionLabel(level: PermissionLevel): String =
    stringResource(
        when (level) {
            PermissionLevel.VIEW -> Res.string.permission_view
            PermissionLevel.COMMENT -> Res.string.permission_comment
            PermissionLevel.EDIT -> Res.string.permission_edit
            PermissionLevel.MANAGE -> Res.string.permission_manage
        },
    )

/** Connection state as text (never colour alone). */
@Composable
private fun LiveIndicator(connection: LiveConnection) {
    AssistChip(
        onClick = {},
        label = {
            Text(
                stringResource(
                    when (connection) {
                        LiveConnection.CONNECTED -> Res.string.live_connected
                        LiveConnection.CONNECTING -> Res.string.live_connecting
                        LiveConnection.DISCONNECTED -> Res.string.live_disconnected
                    },
                ),
            )
        },
    )
}
