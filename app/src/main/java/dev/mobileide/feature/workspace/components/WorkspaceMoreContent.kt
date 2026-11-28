package dev.mobileide.feature.workspace.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.mobileide.R
import dev.mobileide.core.designsystem.theme.MobileIdeSpacing

/** Low-frequency project actions that do not deserve a permanent tab. */
@Composable
fun WorkspaceMoreContent(
    onBuild: () -> Unit,
    onGit: () -> Unit,
    onTerminal: () -> Unit,
    onLanguageServers: () -> Unit,
    onRuntimes: () -> Unit,
    onProjectInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.workspace_more_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(
                start = MobileIdeSpacing.lg,
                end = MobileIdeSpacing.lg,
                top = MobileIdeSpacing.sm,
                bottom = MobileIdeSpacing.sm
            )
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        MoreRow(
            iconRes = R.drawable.ic_build,
            labelRes = R.string.build_project_action,
            onClick = onBuild
        )
        MoreRow(
            iconRes = R.drawable.ic_git,
            labelRes = R.string.git_title,
            onClick = onGit
        )
        MoreRow(
            iconRes = R.drawable.ic_terminal,
            labelRes = R.string.terminal_open,
            onClick = onTerminal
        )
        MoreRow(
            iconRes = R.drawable.ic_file_code,
            labelRes = R.string.workspace_more_lsp,
            onClick = onLanguageServers
        )
        MoreRow(
            iconRes = R.drawable.ic_package,
            labelRes = R.string.runtimes_title,
            onClick = onRuntimes
        )
        MoreRow(
            iconRes = R.drawable.ic_info,
            labelRes = R.string.explorer_project_info,
            onClick = onProjectInfo
        )
    }
}

@Composable
private fun MoreRow(
    iconRes: Int,
    labelRes: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = MobileIdeSpacing.lg,
                vertical = 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(MobileIdeSpacing.md))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
