package dev.mobileide.navigation

import java.util.Base64

/**
 * Route table.
 *
 * The app has no bottom navigation: Home is the only entry point and every
 * project lives inside one workspace destination. `editor/...` and
 * `workspace/...` are kept as deep-link aliases of the workspace so builds,
 * Git and older shortcuts keep working.
 */
object Routes {
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val GIT = "git"
    const val SETTINGS = "settings"
    const val CREATE_PROJECT = "create_project"
    const val GIT_PROJECT = "git/{projectId}"
    const val RUNTIMES = "runtimes"
    const val LSP = "lsp"
    const val BUILD = "build/{projectId}"
    const val BUILD_CONFIG = "build/{projectId}/config"
    const val TERMINAL = "terminal/{projectId}"

    /** Workspace: optional file to open and optional folder to reveal. */
    const val PROJECT = "project/{projectId}?path={path}&dir={dir}"

    /** Legacy deep links, both render the workspace. */
    const val WORKSPACE = "workspace/{projectId}?dir={dir}"
    const val EDITOR = "editor/{projectId}?path={path}"

    fun project(projectId: Long, path: String? = null, directory: String? = null): String {
        val query = mutableListOf<String>()
        if (!path.isNullOrBlank()) query += "path=${encode(path)}"
        if (!directory.isNullOrBlank()) query += "dir=${encode(directory)}"
        return if (query.isEmpty()) {
            "project/$projectId"
        } else {
            "project/$projectId?${query.joinToString("&")}"
        }
    }

    /** Opens the workspace with the file browser panel on [directory]. */
    fun workspace(projectId: Long, directory: String? = null): String {
        if (directory.isNullOrBlank()) return "workspace/$projectId"
        return "workspace/$projectId?dir=${encode(directory)}"
    }

    fun editor(projectId: Long, path: String): String = "editor/$projectId?path=${encode(path)}"

    fun gitProject(projectId: Long): String = "git/$projectId"

    fun build(projectId: Long): String = "build/$projectId"

    fun buildConfig(projectId: Long): String = "build/$projectId/config"

    fun terminal(projectId: Long): String = "terminal/$projectId"

    /**
     * Paths may contain slashes, spaces and non-ASCII characters. Base64 keeps
     * the route unambiguous and independent of Navigation's URI decoding.
     */
    private fun encode(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))
}
