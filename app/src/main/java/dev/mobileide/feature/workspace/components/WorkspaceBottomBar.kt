package dev.mobileide.feature.workspace.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.mobileide.R
import dev.mobileide.core.designsystem.theme.MobileIdeSpacing

/** Panels the workspace can show above the editor. */
enum class WorkspacePanel {
    FILES,
    SEARCH,
    MORE
}

private data class WorkspaceTool(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val panel: WorkspacePanel?
)

private val tools = listOf(
    WorkspaceTool(R.string.workspace_files, R.drawable.ic_folder, WorkspacePanel.FILES),
    WorkspaceTool(R.string.workspace_search, R.drawable.ic_search, WorkspacePanel.SEARCH),
    WorkspaceTool(R.string.workspace_terminal, R.drawable.ic_terminal, null),
    WorkspaceTool(R.string.workspace_more, R.drawable.ic_more_vert, WorkspacePanel.MORE)
)

/**
 * Four high-frequency entries under the editor. Terminal is an action (it
 * navigates to the session screen) while the other three toggle panels, so a
 * second tap on an open panel closes it.
 */
@Composable
fun WorkspaceBottomBar(
    activePanel: WorkspacePanel?,
    terminalOpen: Boolean,
    onOpenPanel: (WorkspacePanel) -> Unit,
    onToggleTerminal: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tools.forEach { tool ->
                    val selected = if (tool.panel == null) {
                        terminalOpen
                    } else {
                        tool.panel == activePanel
                    }
                    WorkspaceToolItem(
                        tool = tool,
                        selected = selected,
                        onClick = {
                            if (tool.panel == null) onToggleTerminal() else onOpenPanel(tool.panel)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceToolItem(
    tool: WorkspaceTool,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(MobileIdeSpacing.sm))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(width = 18.dp, height = 2.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        } else {
            Spacer(Modifier.height(2.dp))
        }
        Spacer(Modifier.height(4.dp))
        Icon(
            painter = painterResource(tool.iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(tool.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
