package dev.mobileide.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.mobileide.core.storage.AllFilesAccess
import dev.mobileide.core.storage.ProjectRootStore
import dev.mobileide.di.container
import dev.mobileide.domain.repository.DeleteProjectResult
import dev.mobileide.domain.repository.OpenProjectResult
import dev.mobileide.domain.repository.ProjectRepository
import dev.mobileide.domain.repository.RelinkProjectResult
import dev.mobileide.domain.repository.RenameProjectResult
import dev.mobileide.feature.home.model.HomeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ProjectRepository = application.container.projectRepository
    private val rootStore: ProjectRootStore = application.container.projectRootStore
    private val allFilesAccess: AllFilesAccess = application.container.allFilesAccess
    private val tabManager = application.container.editorTabManager
    private val lsp = application.container.lspRepository
    private val query = MutableStateFlow("")

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeRecentProjects(RECENT_PROJECT_LIMIT),
        repository.observeProjects(),
        query
    ) { recent, all, currentQuery ->
        HomeUiState(
            isLoading = false,
            recentProjects = recent,
            allProjects = all,
            query = currentQuery
        )
    }
        .catch { emit(HomeUiState(isLoading = false, loadFailed = true)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = HomeUiState()
        )

    fun onQueryChanged(value: String) {
        query.value = value
    }

    suspend fun rename(projectId: Long, newName: String): RenameProjectResult =
        repository.renameProject(projectId, newName)

    suspend fun deleteFiles(projectId: Long): DeleteProjectResult {
        val result = repository.deleteProjectFiles(projectId)
        if (result is DeleteProjectResult.Success) {
            tabManager.onProjectRemoved(projectId)
            lsp.stopProject(projectId)
        }
        return result
    }

    fun projectRootPath(): String = rootStore.rootPath()

    fun externalStorageRoot(): String = allFilesAccess.externalStorageRoot()

    fun ensureProjectRoot() {
        viewModelScope.launch { rootStore.ensureRoot() }
    }

    suspend fun openProject(path: String): OpenProjectResult = repository.openProject(path)

    suspend fun checkAccess(projectId: Long): Boolean =
        repository.checkAccess(projectId).available

    suspend fun relinkProject(projectId: Long, path: String): RelinkProjectResult =
        repository.relinkProject(projectId, path)

    fun removeProject(projectId: Long) {
        viewModelScope.launch {
            val result = repository.removeProject(projectId)
            if (result is DeleteProjectResult.Success) {
                tabManager.onProjectRemoved(projectId)
                lsp.stopProject(projectId)
            }
        }
    }

    private companion object {
        const val RECENT_PROJECT_LIMIT = 4
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
