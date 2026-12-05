package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEscape
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.format.formatRelative
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_edit
import nl.komenzie.pms.app.resources.action_save
import nl.komenzie.pms.app.resources.task_comment_deleted
import nl.komenzie.pms.app.resources.task_comment_edited
import nl.komenzie.pms.app.resources.task_comment_reply
import nl.komenzie.pms.app.richtext.AsciiDocText
import nl.komenzie.pms.app.richtext.mention.MentionTextField
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.comment.CommentDto
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CommentView(
    comment: CommentDto,
    canComment: Boolean,
    isManager: Boolean,
    model: TaskModel,
    onReply: () -> Unit,
) {
    val mine = comment.authorId == model.graph.me.user.id
    var editing by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val author = model.graph.users.name(comment.authorId)
    Row {
        Avatar(author, 32.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(author, style = PmsTheme.type.label)
                Spacer(Modifier.width(8.dp))
                Text(
                    formatRelative(comment.createdAt) +
                        if (comment.editedAt != null) " · " + stringResource(Res.string.task_comment_edited) else "",
                    style = PmsTheme.type.caption,
                    color = PmsTheme.colors.contentSubtle,
                    modifier = Modifier.weight(1f),
                )
                if (comment.deletedAt == null && canComment) {
                    Box {
                        IconButton(
                            onClick = { menu = true },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(PmsIcons.More, null, Modifier.size(18.dp)) }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(Res.string.task_comment_reply)) }, onClick = {
                                menu = false
                                onReply()
                            })
                            if (mine) {
                                DropdownMenuItem(text = {
                                    Text(
                                        stringResource(Res.string.action_edit),
                                    )
                                }, leadingIcon = { Icon(PmsIcons.Edit, null) }, onClick = {
                                    menu = false
                                    editing = true
                                })
                            }
                            if (mine || isManager) {
                                DropdownMenuItem(text = {
                                    Text(
                                        stringResource(Res.string.action_delete),
                                    )
                                }, leadingIcon = { Icon(PmsIcons.Delete, null) }, onClick = {
                                    menu = false
                                    model.comments.delete(comment.id)
                                })
                            }
                        }
                    }
                }
            }
            when {
                comment.deletedAt != null -> {
                    Text(
                        stringResource(Res.string.task_comment_deleted),
                        style = PmsTheme.type.body,
                        fontStyle = FontStyle.Italic,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }

                editing -> {
                    var draft by remember { mutableStateOf(TextFieldValue(comment.body, TextRange(comment.body.length))) }
                    val mentionable by model.comments.mentionable.state
                        .collectAsState()
                    MentionTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        mentionable = mentionable.valueOrNull.orEmpty(),
                        placeholder = "",
                        onSubmit = {
                            editing = false
                            model.comments.edit(comment.id, draft.text)
                        },
                        modifier = Modifier.fillMaxWidth().onEscape { editing = false },
                    )
                    Row {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { editing = false }) { Text(stringResource(Res.string.action_cancel)) }
                        TextButton(onClick = {
                            editing = false
                            model.comments.edit(comment.id, draft.text)
                        }) { Text(stringResource(Res.string.action_save)) }
                    }
                }

                else -> {
                    AsciiDocText(comment.body, model.files::open)
                }
            }
        }
    }
}
