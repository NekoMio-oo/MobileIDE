package dev.mobileide.feature.home.model

import dev.mobileide.domain.model.Project

data class HomeUiState(
    val isLoading: Boolean = true,
    val recentProjects: List<Project> = emptyList(),
    val allProjects: List<Project> = emptyList(),
    val query: String = "",
    val loadFailed: Boolean = false
) {
    val isSearching: Boolean
        get() = query.isNotBlank()

    /** Search filters the full project list, not only the recents. */
    val searchResults: List<Project>
        get() = if (!isSearching) {
            emptyList()
        } else {
            allProjects.filter { project ->
                project.name.contains(query, ignoreCase = true) ||
                    project.locationName.contains(query, ignoreCase = true) ||
                    project.type.label.contains(query, ignoreCase = true)
            }
        }

    val hasProjects: Boolean
        get() = allProjects.isNotEmpty()
}
