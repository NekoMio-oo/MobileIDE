package dev.mobileide.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.mobileide.R
import dev.mobileide.domain.model.ProjectType

/**
 * Project type names are user-visible text, so they come from resources once
 * a composable is rendering them. Language names stay untranslated (C, Go,
 * Kotlin…), only the "Project" suffix and the two generic types change.
 */
@Composable
fun projectTypeName(type: ProjectType): String = when (type) {
    ProjectType.EMPTY -> stringResource(R.string.project_type_empty)
    ProjectType.FOLDER -> stringResource(R.string.project_type_folder)
    else -> stringResource(R.string.project_type_named, type.label)
}

/** Short form used next to the project location ("C · AndroidProjects"). */
@Composable
fun projectTypeLabel(type: ProjectType): String = when (type) {
    ProjectType.EMPTY -> stringResource(R.string.project_type_label_empty)
    ProjectType.FOLDER -> stringResource(R.string.project_type_label_folder)
    else -> type.label
}
