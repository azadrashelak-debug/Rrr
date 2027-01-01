package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.FarmerRecord
import com.example.domain.NidOcrParser

@Composable
fun FarmerEditDialog(
    initialRecord: FarmerRecord,
    hasDuplicateNid: (nid: String, excludeId: Long) -> Boolean,
    onSave: (FarmerRecord) -> Unit,
    onDeleteRequest: (FarmerRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = initialRecord.id != 0L

    var farmerName by remember(initialRecord) { mutableStateOf(initialRecord.farmerName) }
    var fatherName by remember(initialRecord) { mutableStateOf(initialRecord.fatherName) }
    var motherName by remember(initialRecord) { mutableStateOf(initialRecord.motherName) }
    var dob by remember(initialRecord) { mutableStateOf(initialRecord.dob) }
    var nid by remember(initialRecord) { mutableStateOf(initialRecord.nid) }
    var village by remember(initialRecord) { mutableStateOf(initialRecord.village) }
    var union by remember(initialRecord) { mutableStateOf(initialRecord.union) }
    var mobile by remember(initialRecord) { mutableStateOf(initialRecord.mobile) }
    var landSize by remember(initialRecord) { mutableStateOf(initialRecord.landSize) }
    var fertilizerQty by remember(initialRecord) { mutableStateOf(initialRecord.fertilizerQty) }
    var dealerDate by remember(initialRecord) { mutableStateOf(initialRecord.dealerDate) }

    var showOcrBox by remember { mutableStateOf(false) }
    var rawOcr by remember { mutableStateOf("") }

    val isDuplicate = remember(nid, initialRecord.id) {
        hasDuplicateNid(nid, initialRecord.id)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp)
                .testTag("nid_verify_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.modal_title_edit else R.string.modal_title_add
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_edit_modal_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Scrollable Form Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Collapsible Quick OCR Parser
                    Surface(
                        onClick = { showOcrBox = !showOcrBox },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "দ্রুত OCR টেক্সট থেকে পূরণ করুন",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showOcrBox) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    AnimatedVisibility(visible = showOcrBox) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = rawOcr,
                                onValueChange = { rawOcr = it },
                                placeholder = { Text(stringResource(R.string.ocr_paste_hint)) },
                                minLines = 3,
                                maxLines = 5,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("modal_ocr_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val parsed = NidOcrParser.parse(rawOcr)
                                        if (parsed.farmerName.isNotEmpty()) farmerName = parsed.farmerName
                                        if (parsed.fatherName.isNotEmpty()) fatherName = parsed.fatherName
                                        if (parsed.motherName.isNotEmpty()) motherName = parsed.motherName
                                        if (parsed.dob.isNotEmpty()) dob = parsed.dob
                                        if (parsed.nid.isNotEmpty()) nid = parsed.nid
                                        showOcrBox = false
                                    },
                                    enabled = rawOcr.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("modal_ocr_parse_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.ocr_apply_btn))
                                }
                                TextButton(onClick = { rawOcr = NidOcrParser.SAMPLE_NID_TEXT }) {
                                    Text(stringResource(R.string.ocr_load_sample))
                                }
                            }
                        }
                    }

                    SectionLabel("পরিচয় তথ্য")

                    FormField(
                        value = farmerName,
                        onValueChange = { farmerName = it },
                        label = stringResource(R.string.col_farmer_name),
                        tag = "edit_farmer_name"
                    )
                    FormField(
                        value = fatherName,
                        onValueChange = { fatherName = it },
                        label = stringResource(R.string.col_father_name),
                        tag = "edit_father_name"
                    )
                    FormField(
                        value = motherName,
                        onValueChange = { motherName = it },
                        label = stringResource(R.string.col_mother_name),
                        tag = "edit_mother_name"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            value = dob,
                            onValueChange = { dob = it },
                            label = stringResource(R.string.col_dob),
                            placeholder = "15 May 1985",
                            tag = "edit_dob",
                            modifier = Modifier.weight(1f)
                        )
                        FormField(
                            value = nid,
                            onValueChange = { nid = it },
                            label = stringResource(R.string.col_nid),
                            keyboardType = KeyboardType.Number,
                            isError = isDuplicate,
                            tag = "edit_nid",
                            modifier = Modifier.weight(1.25f)
                        )
                    }

                    AnimatedVisibility(visible = isDuplicate) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = stringResource(R.string.content_desc_duplicate_icon),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.duplicate_nid_inline_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    SectionLabel("ঠিকানা ও যোগাযোগ")

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            value = village,
                            onValueChange = { village = it },
                            label = stringResource(R.string.col_village),
                            tag = "edit_village",
                            modifier = Modifier.weight(1f)
                        )
                        FormField(
                            value = union,
                            onValueChange = { union = it },
                            label = stringResource(R.string.col_union),
                            tag = "edit_union",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FormField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = stringResource(R.string.col_mobile),
                        keyboardType = KeyboardType.Phone,
                        tag = "edit_mobile"
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    SectionLabel("কৃষি ও সার বিতরণ তথ্য")

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(
                            value = landSize,
                            onValueChange = { landSize = it },
                            label = stringResource(R.string.col_land_size),
                            tag = "edit_land_size",
                            modifier = Modifier.weight(1f)
                        )
                        FormField(
                            value = fertilizerQty,
                            onValueChange = { fertilizerQty = it },
                            label = stringResource(R.string.col_fertilizer_qty),
                            tag = "edit_fertilizer_qty",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FormField(
                        value = dealerDate,
                        onValueChange = { dealerDate = it },
                        label = stringResource(R.string.col_dealer_date),
                        tag = "edit_dealer_date"
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Footer Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEditing) {
                        TextButton(
                            onClick = { onDeleteRequest(initialRecord) },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("delete_record_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_delete))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("cancel_nid_verify_btn")
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        Button(
                            onClick = {
                                onSave(
                                    initialRecord.copy(
                                        selected = true,
                                        farmerName = farmerName.trim(),
                                        fatherName = fatherName.trim(),
                                        motherName = motherName.trim(),
                                        dob = dob.trim(),
                                        nid = nid.replace(Regex("\\s+"), "").trim(),
                                        village = village.trim(),
                                        union = union.trim(),
                                        mobile = mobile.replace(Regex("\\s+"), "").trim(),
                                        landSize = landSize.trim(),
                                        fertilizerQty = fertilizerQty.trim(),
                                        dealerDate = dealerDate.trim()
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("save_nid_verify_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
fun DeleteConfirmDialog(
    record: FarmerRecord,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_confirm_title)) },
        text = {
            Text("${record.displayName()} — ${stringResource(R.string.delete_confirm_body)}")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_btn")
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
