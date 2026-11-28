package dev.mobileide.feature.workspace.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.mobileide.R
import dev.mobileide.core.designsystem.theme.MobileIdeSpacing
import dev.mobileide.core.ui.fileTypeIcon
import dev.mobileide.domain.git.GitChangeKind
import dev.mobileide.domain.repository.ProjectFileEntry
import dev.mobileide.feature.fileexplorer.model.FileExplorerUiState
import dev.mobileide.core.ui.projectFileErrorMessage

private data class TreeRow(
    val entry: ProjectFileEntry,
    val depth: Int
)

/**
 * Project tree for the workspace panel. Only expanded folders have loaded
 * children, so a large project is never walked up front.
 */
@Composable
fun FileTreePanel(
    state: FileExplorerUiState,
    activePath: String?,
    openPaths: Set<String>,
    dirtyPaths: Set<String>,
    onToggleFolder: (String) -> Unit,
    onOpenFile: (ProjectFileEntry) -> Unit,
    onRename: (ProjectFileEntry) -> Unit,
    onInfo: (ProjectFileEntry) -> Unit,
    onDelete: (ProjectFileEntry) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCollapseAll: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(state.treeChildren, state.treeExpanded) {
        flattenTree(state.treeChildren, state.treeExpanded)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = MobileIdeSpacing.lg,
                    end = MobileIdeSpacing.sm,
                    top = MobileIdeSpacing.sm
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.workspace_files_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = state.project?.name ?: stringResource(R.string.explorer_subtitle_root),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { onCreateFile("") }) {
                Icon(
                    painter = painterResource(R.drawable.ic_file_plus),
                    contentDescription = stringResource(R.string.explorer_new_file),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { onCreateFolder("") }) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = stringResource(R.string.explorer_new_folder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onCollapseAll) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_up),
                    contentDescription = stringResource(R.string.workspace_files_collapse_all),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(
                    painter = painterResource(R.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.explorer_refresh),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        val treeError = state.treeError
        if (treeError != null && rows.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(MobileIdeSpacing.lg)
            ) {
                Text(
                    text = stringResource(projectFileErrorMessage(treeError)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                TextButton(onClick = onRefresh) {
                    Text(stringResource(R.string.explorer_refresh))
                }
            }
            return@Column
        }

        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = MobileIdeSpacing.xxl),
                contentAlignment = Alignment.Center
            ) {
                if (state.treeLoading.isNotEmpty() || state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.explorer_empty_title),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        ) {
            items(items = rows, key = { it.entry.path }) { row ->
                FileTreeRow(
                    entry = row.entry,
                    depth = row.depth,
                    expanded = row.entry.path in state.treeExpanded,
                    loading = row.entry.path in state.treeLoading,
                    isActive = row.entry.path == activePath,
                    isOpen = row.entry.path in openPaths,
                    isDirty = row.entry.path in dirtyPaths,
                    gitChange = state.gitChanges[row.entry.path],
                    onClick = {
                        if (row.entry.isDirectory) onToggleFolder(row.entry.path)
                        else onOpenFile(row.entry)
                    },
                    onRename = { onRename(row.entry) },
                    onInfo = { onInfo(row.entry) },
                    onDelete = { onDelete(row.entry) },
                    onCreateFile = { onCreateFile(row.entry.path) },
                    onCreateFolder = { onCreateFolder(row.entry.path) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileTreeRow(
    entry: ProjectFileEntry,
    depth: Int,
    expanded: Boolean,
    loading: Boolean,
    isActive: Boolean,
    isOpen: Boolean,
    isDirty: Boolean,
    gitChange: GitChangeKind?,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
    onCreateFile: () -> Unit,
    onCreateFolder: () -> Unit
) {
    var menuOpen by remember(entry.path) { mutableStateOf(false) }
    val background = when {
        isActive -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        isOpen -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        else -> Color.Transparent
    }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuOpen = true }
                )
                .padding(
                    start = (MobileIdeSpacing.sm + 14.dp * depth),
                    end = MobileIdeSpacing.sm,
                    top = 7.dp,
                    bottom = 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (entry.isDirectory) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(14.dp)
                        .rotate(if (expanded) 0f else -90f)
                )
                Spacer(Modifier.width(2.dp))
            } else {
                Spacer(Modifier.width(16.dp))
            }
            Icon(
                painter = painterResource(fileTypeIcon(entry.name, entry.isDirectory)),
                contentDescription = null,
                tint = if (entry.isDirectory) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(MobileIdeSpacing.sm))
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isActive) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (isDirty) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            if (gitChange != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(gitStatusColor(gitChange))
                )
            }
            Spacer(Modifier.weight(1f))
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (entry.isDirectory) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.explorer_new_file)) },
                    onClick = {
                        menuOpen = false
                        onCreateFile()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.explorer_new_folder)) },
                    onClick = {
                        menuOpen = false
                        onCreateFolder()
                    }
                )
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.project_menu_rename)) },
                onClick = {
                    menuOpen = false
                    onRename()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.explorer_info_title)) },
                onClick = {
                    menuOpen = false
                    onInfo()
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.explorer_delete_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    menuOpen = false
                    onDelete()
                }
            )
        }
    }
}

/**
 * Depth-first flatten of the loaded part of the tree. Folders without loaded
 * children still render (with a spinner) so expansion feels immediate.
 */
private fun flattenTree(
    children: Map<String, List<ProjectFileEntry>>,
    expanded: Set<String>
): List<TreeRow> {
    val out = mutableListOf<TreeRow>()

    fun visit(path: String, depth: Int) {
        children[path].orEmpty().forEach { entry ->
            out += TreeRow(entry, depth)
            if (entry.isDirectory && entry.path in expanded) {
                visit(entry.path, depth + 1)
            }
        }
    }

    visit("", 0)
    return out
}

@Composable
private fun gitStatusColor(kind: GitChangeKind): Color = when (kind) {
    GitChangeKind.CONFLICTED,
    GitChangeKind.DELETED -> MaterialTheme.colorScheme.error

    GitChangeKind.UNTRACKED,
    GitChangeKind.ADDED -> MaterialTheme.colorScheme.tertiary

    GitChangeKind.RENAMED,
    GitChangeKind.COPIED -> MaterialTheme.colorScheme.secondary

    else -> MaterialTheme.colorScheme.primary
}
