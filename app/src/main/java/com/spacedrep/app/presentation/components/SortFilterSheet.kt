package com.spacedrep.app.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spacedrep.app.R
import com.spacedrep.app.core.algorithm.MasteryLevel
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.presentation.localization.labelResId

enum class SortMode(val label: String) {
    A_TO_Z("A to Z"),
    DUE_DATE("Due Date"),
    CREATED_DATE("Created Date")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortFilterSheet(
    currentSort: SortMode,
    currentStatusFilter: MasteryLevel?,
    onSortSelected: (SortMode) -> Unit,
    onStatusSelected: (MasteryLevel?) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val useSideBySide = adaptive.windowWidthDp >= 560.dp && !adaptive.isExtremeFontScale

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 640.dp,
        contentWindowInsets = { WindowInsets(0) },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptive.horizontalGutter, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.topics_sort_filter),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                TextButton(onClick = {
                    onClearFilters()
                    onDismiss()
                }) {
                    Text(stringResource(R.string.action_clear_filters), color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            @Composable
            fun SortSection(modifier: Modifier = Modifier) {
                Column(modifier = modifier) {
                    Text(
                        text = stringResource(R.string.sort_section_label),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    SortMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSortSelected(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(mode.labelResId),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (currentSort == mode) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                            RadioButton(
                                selected = (currentSort == mode),
                                onClick = { onSortSelected(mode) }
                            )
                        }
                    }
                }
            }

            @Composable
            fun FilterSection(modifier: Modifier = Modifier) {
                Column(modifier = modifier) {
                    Text(
                        text = stringResource(R.string.filter_section_label),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onStatusSelected(null) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.filter_all_statuses),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (currentStatusFilter == null) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                        RadioButton(
                            selected = (currentStatusFilter == null),
                            onClick = { onStatusSelected(null) }
                        )
                    }

                    MasteryLevel.entries.forEach { level ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onStatusSelected(level) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(level.labelResId),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (currentStatusFilter == level) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                            RadioButton(
                                selected = (currentStatusFilter == level),
                                onClick = { onStatusSelected(level) }
                            )
                        }
                    }
                }
            }

            if (useSideBySide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    SortSection(modifier = Modifier.weight(1f))
                    FilterSection(modifier = Modifier.weight(1f))
                }
            } else {
                SortSection(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(14.dp))
                FilterSection(modifier = Modifier.fillMaxWidth())
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
