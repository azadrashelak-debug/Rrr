package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FarmerRecord
import com.example.ui.FarmerUiState
import com.example.ui.RecordsViewMode
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun FarmerListContent(
    state: FarmerUiState,
    onSearchChange: (String) -> Unit,
    onViewModeChange: (RecordsViewMode) -> Unit,
    onToggleSelectAll: (Boolean) -> Unit,
    onToggleSelection: (FarmerRecord, Boolean) -> Unit,
    onEditRecord: (FarmerRecord) -> Unit,
    onAddClick: () -> Unit,
    onOcrClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "hero") {
            HeaderHeroBanner(
                totalCount = state.totalCount,
                selectedCount = state.selectedCount,
                duplicateCount = state.duplicateGroupCount
            )
        }

        if (state.duplicateGroupCount > 0) {
            item(key = "dup_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = stringResource(R.string.content_desc_duplicate_icon),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "তালিকায় ${state.duplicateGroupCount}টি ডুপ্লিকেট NID পাওয়া গেছে — যাচাই বা এডিট করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.testTag("clear_search_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.content_desc_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input")
            )
        }

        item(key = "controls_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = { onToggleSelectAll(!state.allSelected) },
                    enabled = state.records.isNotEmpty(),
                    modifier = Modifier.testTag("toggle_select_all_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (state.allSelected) R.string.action_deselect_all else R.string.action_select_all
                        ),
                        maxLines = 1
                    )
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.testTag("view_mode_toggle")
                ) {
                    SegmentedButton(
                        selected = state.viewMode == RecordsViewMode.CARDS,
                        onClick = { onViewModeChange(RecordsViewMode.CARDS) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    ) {
                        Text(stringResource(R.string.view_cards), maxLines = 1)
                    }
                    SegmentedButton(
                        selected = state.viewMode == RecordsViewMode.TABLE,
                        onClick = { onViewModeChange(RecordsViewMode.TABLE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.TableRows,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    ) {
                        Text(stringResource(R.string.view_table), maxLines = 1)
                    }
                }
            }
        }

        if (state.filteredRecords.isEmpty()) {
            item(key = "empty") {
                EmptyRecordsView(
                    isSearching = state.searchQuery.isNotBlank() && state.records.isNotEmpty(),
                    onAddClick = onAddClick,
                    onOcrClick = onOcrClick
                )
            }
        } else if (state.viewMode == RecordsViewMode.CARDS) {
            items(
                items = state.filteredRecords,
                key = { it.id }
            ) { record ->
                val isDuplicate = record.normalizedNid().isNotEmpty() &&
                    record.normalizedNid() in state.duplicateNids
                FarmerRecordCard(
                    record = record,
                    isDuplicate = isDuplicate,
                    onToggleSelect = { checked -> onToggleSelection(record, checked) },
                    onEdit = { onEditRecord(record) }
                )
            }
        } else {
            item(key = "data_table") {
                FarmerDataTable(
                    records = state.filteredRecords,
                    duplicateNids = state.duplicateNids,
                    onToggleSelect = onToggleSelection,
                    onEdit = onEditRecord
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FarmerRecordCard(
    record: FarmerRecord,
    isDuplicate: Boolean,
    onToggleSelect: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    val borderColor = when {
        isDuplicate -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
        record.selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (record.selected) 2.dp else 0.dp,
        border = BorderStroke(if (record.selected || isDuplicate) 1.3.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("farmer_card_${record.id}")
    ) {
        Column(modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 8.dp, bottom = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = record.selected,
                    onCheckedChange = onToggleSelect,
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("farmer_chk_${record.id}")
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.displayName(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val parents = buildString {
                        if (record.fatherName.isNotBlank()) append("পিতা: ${record.fatherName}")
                        if (record.motherName.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append("মাতা: ${record.motherName}")
                        }
                    }
                    if (parents.isNotEmpty()) {
                        Text(
                            text = parents,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("farmer_edit_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.content_desc_edit_record),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (record.nid.isNotBlank()) {
                    NidBadge(nid = record.nid, isDuplicate = isDuplicate)
                }
                if (record.dob.isNotBlank()) {
                    MetaPill(
                        icon = Icons.Rounded.DateRange,
                        text = record.dob,
                        mono = true
                    )
                }
                if (record.mobile.isNotBlank()) {
                    MetaPill(
                        icon = Icons.Rounded.Phone,
                        text = record.mobile,
                        mono = true
                    )
                }
                val location = listOf(record.village, record.union)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                if (location.isNotBlank()) {
                    MetaPill(
                        icon = Icons.Rounded.LocationOn,
                        text = location
                    )
                }
                if (record.landSize.isNotBlank()) {
                    TextBadge(text = "জমি: ${record.landSize}")
                }
                if (record.fertilizerQty.isNotBlank()) {
                    TextBadge(text = "সার: ${record.fertilizerQty}")
                }
            }

            AnimatedVisibility(visible = record.dealerDate.isNotBlank()) {
                Text(
                    text = "ডিলার/তারিখ: ${record.dealerDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun MetaPill(
    icon: ImageVector,
    text: String,
    mono: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TextBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            maxLines = 1
        )
    }
}

@Composable
private fun FarmerDataTable(
    records: List<FarmerRecord>,
    duplicateNids: Set<String>,
    onToggleSelect: (FarmerRecord, Boolean) -> Unit,
    onEdit: (FarmerRecord) -> Unit
) {
    val hScroll = rememberScrollState()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.horizontalScroll(hScroll)) {
            // Table Header
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("বাছাই", 54.dp)
                TableHeaderCell(stringResource(R.string.col_farmer_name), 150.dp)
                TableHeaderCell(stringResource(R.string.col_father_name), 140.dp)
                TableHeaderCell(stringResource(R.string.col_mother_name), 140.dp)
                TableHeaderCell(stringResource(R.string.col_dob), 115.dp)
                TableHeaderCell(stringResource(R.string.col_nid), 165.dp)
                TableHeaderCell(stringResource(R.string.col_mobile), 125.dp)
                TableHeaderCell(stringResource(R.string.col_village), 110.dp)
                TableHeaderCell(stringResource(R.string.col_union), 110.dp)
                TableHeaderCell(stringResource(R.string.col_land_size), 95.dp)
                TableHeaderCell(stringResource(R.string.col_fertilizer_qty), 95.dp)
                TableHeaderCell(stringResource(R.string.col_dealer_date), 130.dp)
                TableHeaderCell(stringResource(R.string.action_edit), 76.dp)
            }

            records.forEachIndexed { idx, rec ->
                val isDup = rec.normalizedNid().isNotEmpty() && rec.normalizedNid() in duplicateNids
                val rowBg = when {
                    isDup -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    idx % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    else -> MaterialTheme.colorScheme.surface
                }

                Row(
                    modifier = Modifier
                        .background(rowBg)
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(54.dp), contentAlignment = Alignment.Center) {
                        Checkbox(
                            checked = rec.selected,
                            onCheckedChange = { onToggleSelect(rec, it) }
                        )
                    }
                    TableCell(rec.farmerName, 150.dp, bold = true)
                    TableCell(rec.fatherName, 140.dp)
                    TableCell(rec.motherName, 140.dp)
                    TableCell(rec.dob, 115.dp, mono = true)
                    TableCell(rec.nid, 165.dp, mono = true)
                    TableCell(rec.mobile, 125.dp, mono = true)
                    TableCell(rec.village, 110.dp)
                    TableCell(rec.union, 110.dp)
                    TableCell(rec.landSize, 95.dp)
                    TableCell(rec.fertilizerQty, 95.dp)
                    TableCell(rec.dealerDate, 130.dp)
                    Box(modifier = Modifier.width(76.dp), contentAlignment = Alignment.Center) {
                        TextButton(onClick = { onEdit(rec) }) {
                            Text(stringResource(R.string.action_edit))
                        }
                    }
                }
                if (idx < records.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, width: Dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp)
    )
}

@Composable
private fun TableCell(
    text: String,
    width: Dp,
    mono: Boolean = false,
    bold: Boolean = false
) {
    Text(
        text = text.ifBlank { "—" },
        fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
        fontSize = 12.5.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        color = if (text.isBlank()) {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    )
}
