package dev.mobileide.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.mobileide.MobileIdeApplication
import dev.mobileide.R
import dev.mobileide.core.designsystem.component.EmptyState
import dev.mobileide.core.designsystem.component.MobileIdeLogo
import dev.mobileide.core.designsystem.component.ProjectListItem
import dev.mobileide.core.designsystem.component.SectionHeader
import dev.mobileide.core.designsystem.theme.MobileIdeDimens
import dev.mobileide.core.designsystem.theme.MobileIdeSpacing
import dev.mobileide.core.ui.DeleteProjectFilesDialog
import dev.mobileide.core.ui.ProjectAccessErrorDialog
import dev.mobileide.core.ui.ProjectRelinkDialog
import dev.mobileide.core.ui.RemoveProjectDialog
import dev.mobileide.core.ui.RenameProjectDialog
import dev.mobileide.core.ui.projectNameErrorMessage
import dev.mobileide.core.ui.StoragePermissionBanner
import dev.mobileide.core.ui.rememberStoragePermissionState
import dev.mobileide.core.util.copyToClipboard
import dev.mobileide.domain.model.Project
import dev.mobileide.domain.repository.DeleteProjectResult
import dev.mobileide.domain.repository.OpenProjectResult
import dev.mobileide.domain.repository.ProjectFailure
import dev.mobileide.domain.repository.RelinkProjectResult
import dev.mobileide.domain.repository.RenameProjectResult
import dev.mobileide.feature.files.FolderPickerDialog
import dev.mobileide.feature.home.components.QuickActions
import dev.mobileide.feature.home.components.WelcomeSection
import dev.mobileide.feature.home.model.HomeUiState
import kotlinx.coroutines.launch
import java.io.File

private sealed interface PickerPurpose {
    data object OpenProject : PickerPurpose
    data class Relink(val project: Project) : PickerPurpose
}

@Composable
fun HomeScreen(
    onNewProject: () -> Unit,
    onOpenWorkspace: (Long) -> Unit,
    onOpenGit: (Long) -> Unit,
    onViewAllProjects: () -> Unit,
    onOpenGitRepositories: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val container = remember(context) {
        (context.applicationContext as MobileIdeApplication).container
    }
    val permission = rememberStoragePermissionState(container.allFilesAccess)

    var removeTarget by remember { mutableStateOf<Project?>(null) }
    var accessTarget by remember { mutableStateOf<Project?>(null) }
    var relinkTarget by remember { mutableStateOf<Project?>(null) }
    var renameTarget by remember { mutableStateOf<Project?>(null) }
    var deleteFilesTarget by remember { mutableStateOf<Project?>(null) }
    var pickerPurpose by remember { mutableStateOf<PickerPurpose?>(null) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }

    LaunchedEffect(permission.granted) {
        if (permission.granted) viewModel.ensureProjectRoot()
    }

    fun openProject(project: Project) {
        if (project.needsRelink) {
            relinkTarget = project
            return
        }
        if (!permission.granted) {
            showPermissionDialog = true
            return
        }
        scope.launch {
            if (viewModel.checkAccess(project.id)) {
                onOpenWorkspace(project.id)
            } else {
                accessTarget = project
            }
        }
    }

    fun startPicker(purpose: PickerPurpose) {
        if (!permission.granted) {
            showPermissionDialog = true
            return
        }
        pickerPurpose = purpose
    }

    fun renameProject(project: Project, newName: String) {
        if (isWorking) return
        isWorking = true
        scope.launch {
            when (val result = viewModel.rename(project.id, newName)) {
                RenameProjectResult.Success -> {
                    renameTarget = null
                    onShowMessage(context.getString(R.string.message_project_renamed, newName))
                }

                is RenameProjectResult.InvalidName -> {
                    onShowMessage(context.getString(projectNameErrorMessage(result.error)))
                }

                RenameProjectResult.NotFound -> {
                    renameTarget = null
                    onShowMessage(context.getString(R.string.remove_error))
                }

                is RenameProjectResult.Failure -> {
                    onShowMessage(context.getString(R.string.rename_error))
                }
            }
            isWorking = false
        }
    }

    fun deleteProjectFiles(project: Project) {
        if (isWorking) return
        isWorking = true
        scope.launch {
            when (viewModel.deleteFiles(project.id)) {
                is DeleteProjectResult.Success -> {
                    deleteFilesTarget = null
                    onShowMessage(context.getString(R.string.message_project_deleted, project.name))
                }

                is DeleteProjectResult.Failure -> {
                    deleteFilesTarget = null
                    onShowMessage(context.getString(R.string.delete_files_error))
                }
            }
            isWorking = false
        }
    }

    HomeContent(
        uiState = uiState,
        storageGranted = permission.granted,
        onGrantStorage = permission.request,
        onNewProject = onNewProject,
        onOpenProject = { startPicker(PickerPurpose.OpenProject) },
        onViewAllProjects = onViewAllProjects,
        onOpenGitRepositories = onOpenGitRepositories,
        onOpenSettings = onOpenSettings,
        onQueryChange = viewModel::onQueryChanged,
        onProjectClick = { project -> openProject(project) },
        onOpenGit = onOpenGit,
        onCopyPath = { project ->
            project.path?.let { path ->
                context.copyToClipboard(project.name, path)
                onShowMessage(context.getString(R.string.message_location_copied))
            }
        },
        onRenameProject = { renameTarget = it },
        onDeleteFiles = { deleteFilesTarget = it },
        onRemoveProject = { removeTarget = it },
        onRelinkProject = { relinkTarget = it },
        modifier = modifier
    )

    pickerPurpose?.let { purpose ->
        val rootPath = viewModel.projectRootPath()
        val startPath = remember(rootPath) {
            if (File(rootPath).isDirectory) rootPath else viewModel.externalStorageRoot()
        }
        FolderPickerDialog(
            browser = container.storageBrowser,
            startPath = startPath,
            title = stringResource(
                if (purpose is PickerPurpose.Relink) {
                    R.string.relink_picker_title
                } else {
                    R.string.folder_picker_open_title
                }
            ),
            onDismiss = { pickerPurpose = null },
            onSelect = { path ->
                pickerPurpose = null
                scope.launch {
                    when (purpose) {
                        PickerPurpose.OpenProject -> when (val result = viewModel.openProject(path)) {
                            is OpenProjectResult.Success -> onOpenWorkspace(result.projectId)
                            is OpenProjectResult.Failure -> {
                                onShowMessage(context.getString(openErrorMessage(result.reason)))
                            }
                        }

                        is PickerPurpose.Relink -> {
                            when (val result = viewModel.relinkProject(purpose.project.id, path)) {
                                RelinkProjectResult.Success -> {
                                    onShowMessage(
                                        context.getString(
                                            R.string.message_project_relocated,
                                            purpose.project.name
                                        )
                                    )
                                }

                                RelinkProjectResult.AlreadyRegistered -> {
                                    onShowMessage(context.getString(R.string.relink_error_registered))
                                }

                                RelinkProjectResult.NotFound -> {
                                    onShowMessage(context.getString(R.string.remove_error))
                                }

                                is RelinkProjectResult.Failure -> {
                                    onShowMessage(context.getString(R.string.relink_error))
                                }
                            }
                        }
                    }
                }
            }
        )
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text(stringResource(R.string.storage_permission_title)) },
            text = { Text(stringResource(R.string.storage_permission_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        permission.request()
                    }
                ) {
                    Text(stringResource(R.string.storage_permission_grant))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    removeTarget?.let { project ->
        RemoveProjectDialog(
            project = project,
            allowFileDeletion = !project.needsRelink,
            onDismiss = { removeTarget = null },
            onRemoveOnly = {
                removeTarget = null
                viewModel.removeProject(project.id)
                onShowMessage(context.getString(R.string.message_project_removed, project.name))
            },
            onDeleteFiles = {
                removeTarget = null
                deleteFilesTarget = project
            }
        )
    }

    renameTarget?.let { project ->
        RenameProjectDialog(
            project = project,
            isWorking = isWorking,
            onDismiss = { renameTarget = null },
            onConfirm = { newName -> renameProject(project, newName) }
        )
    }

    deleteFilesTarget?.let { project ->
        DeleteProjectFilesDialog(
            project = project,
            isWorking = isWorking,
            onDismiss = { deleteFilesTarget = null },
            onConfirm = { deleteProjectFiles(project) }
        )
    }

    relinkTarget?.let { project ->
        ProjectRelinkDialog(
            project = project,
            onDismiss = { relinkTarget = null },
            onLocate = {
                relinkTarget = null
                startPicker(PickerPurpose.Relink(project))
            },
            onRemove = {
                relinkTarget = null
                viewModel.removeProject(project.id)
                onShowMessage(context.getString(R.string.message_project_removed, project.name))
            }
        )
    }

    accessTarget?.let { project ->
        ProjectAccessErrorDialog(
            project = project,
            onDismiss = { accessTarget = null },
            onRemove = {
                accessTarget = null
                viewModel.removeProject(project.id)
                onShowMessage(context.getString(R.string.message_project_removed, project.name))
            }
        )
    }
}

private fun openErrorMessage(reason: ProjectFailure): Int = when (reason) {
    ProjectFailure.PERMISSION_DENIED -> R.string.open_error_permission
    ProjectFailure.INVALID_PATH -> R.string.open_error_invalid_path
    else -> R.string.open_error_io
}

@Composable
private fun HomeContent(
    uiState: HomeUiState,
    storageGranted: Boolean,
    onGrantStorage: () -> Unit,
    onNewProject: () -> Unit,
    onOpenProject: () -> Unit,
    onViewAllProjects: () -> Unit,
    onOpenGitRepositories: () -> Unit,
    onOpenSettings: () -> Unit,
    onQueryChange: (String) -> Unit,
    onProjectClick: (Project) -> Unit,
    onOpenGit: (Long) -> Unit,
    onCopyPath: (Project) -> Unit,
    onRenameProject: (Project) -> Unit,
    onDeleteFiles: (Project) -> Unit,
    onRemoveProject: (Project) -> Unit,
    onRelinkProject: (Project) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        HomeTopBar(
            onOpenSettings = onOpenSettings,
            onOpenGitRepositories = onOpenGitRepositories,
            onOpenProjects = onViewAllProjects
        )

        if (!storageGranted) {
            StoragePermissionBanner(onGrant = onGrantStorage)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = MobileIdeDimens.contentMaxWidth)
                    .fillMaxWidth()
                    .fillMaxHeight(),
                contentPadding = PaddingValues(
                    start = MobileIdeDimens.screenHorizontalPadding,
                    end = MobileIdeDimens.screenHorizontalPadding,
                    top = MobileIdeSpacing.sm,
                    bottom = MobileIdeSpacing.xxxl
                )
            ) {
                item(key = "welcome") {
                    Spacer(Modifier.height(MobileIdeSpacing.md))
                    WelcomeSection()
                    Spacer(Modifier.height(MobileIdeSpacing.xxl))
                    QuickActions(
                        onNewProject = onNewProject,
                        onOpenProject = onOpenProject
                    )
                    if (uiState.hasProjects) {
                        Spacer(Modifier.height(MobileIdeSpacing.xl))
                        OutlinedTextField(
                            value = uiState.query,
                            onValueChange = onQueryChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.home_search_hint)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_search),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (uiState.isSearching) {
                                    IconButton(onClick = { onQueryChange("") }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_close),
                                            contentDescription = stringResource(
                                                R.string.explorer_clear_search
                                            ),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(MobileIdeSpacing.xxl))
                    if (uiState.isSearching) {
                        SectionHeader(
                            title = stringResource(R.string.home_search_results)
                        )
                    } else {
                        SectionHeader(
                            title = stringResource(R.string.home_recent_title),
                            actionLabel = stringResource(R.string.action_view_all),
                            onAction = onViewAllProjects
                        )
                    }
                }

                when {
                    uiState.isLoading -> item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = MobileIdeSpacing.xxxl),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    uiState.loadFailed -> item(key = "error") {
                        Text(
                            text = stringResource(R.string.home_load_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = MobileIdeSpacing.xxl)
                        )
                    }

                    uiState.isSearching && uiState.searchResults.isEmpty() -> item(key = "no-results") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = MobileIdeSpacing.xxl),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.projects_search_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.projects_search_empty_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    !uiState.isSearching && uiState.recentProjects.isEmpty() -> item(key = "empty") {
                        EmptyState(
                            iconRes = R.drawable.ic_folder,
                            title = stringResource(R.string.home_recent_empty_title),
                            description = stringResource(R.string.home_recent_empty_description)
                        )
                    }

                    else -> {
                        val projects = if (uiState.isSearching) {
                            uiState.searchResults
                        } else {
                            uiState.recentProjects
                        }
                        itemsIndexed(
                            items = projects,
                            key = { _, project -> project.id }
                        ) { index, project ->
                            ProjectListItem(
                                project = project,
                                onClick = { onProjectClick(project) },
                                onOpen = { onProjectClick(project) },
                                onCopyPath = if (project.needsRelink) {
                                    null
                                } else {
                                    { onCopyPath(project) }
                                },
                                onRename = if (project.needsRelink) {
                                    null
                                } else {
                                    { onRenameProject(project) }
                                },
                                onGit = if (project.needsRelink) {
                                    null
                                } else {
                                    { onOpenGit(project.id) }
                                },
                                onDeleteFiles = if (project.needsRelink) {
                                    null
                                } else {
                                    { onDeleteFiles(project) }
                                },
                                onRemove = { onRemoveProject(project) },
                                onRelink = if (project.needsRelink) {
                                    { onRelinkProject(project) }
                                } else {
                                    null
                                }
                            )
                            if (index < projects.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 60.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    onOpenSettings: () -> Unit,
    onOpenGitRepositories: () -> Unit,
    onOpenProjects: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = MobileIdeDimens.contentMaxWidth)
                .fillMaxWidth()
                .padding(
                    start = MobileIdeDimens.screenHorizontalPadding,
                    end = MobileIdeSpacing.sm,
                    top = MobileIdeSpacing.sm,
                    bottom = MobileIdeSpacing.xs
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MobileIdeLogo(size = MobileIdeDimens.topBarIconSize)
            Spacer(Modifier.width(MobileIdeSpacing.md))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert),
                        contentDescription = stringResource(R.string.action_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.git_title)) },
                        onClick = {
                            menuOpen = false
                            onOpenGitRepositories()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.nav_projects)) },
                        onClick = {
                            menuOpen = false
                            onOpenProjects()
                        }
                    )
                }
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_tune),
                    contentDescription = stringResource(R.string.nav_settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
