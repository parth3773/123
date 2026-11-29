package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.OcrExtractionResult
import com.example.data.local.BankBranchEntity
import com.example.data.local.LocationEntity
import com.example.data.seed.GujaratSeedData
import com.example.ui.theme.WarningAmber

@Composable
fun OcrReviewDialog(
    initial: OcrExtractionResult,
    onDismiss: () -> Unit,
    onConfirmApply: (OcrExtractionResult) -> Unit
) {
    var fullName by remember(initial) { mutableStateOf(initial.fullName) }
    var fatherName by remember(initial) { mutableStateOf(initial.fatherName) }
    var dob by remember(initial) { mutableStateOf(initial.dob) }
    var gender by remember(initial) { mutableStateOf(initial.gender) }
    var address by remember(initial) { mutableStateOf(initial.address) }
    var pinCode by remember(initial) { mutableStateOf(initial.pinCode) }
    var aadhaar by remember(initial) { mutableStateOf(initial.aadhaarNumber) }
    var pan by remember(initial) { mutableStateOf(initial.panNumber) }
    var holder by remember(initial) { mutableStateOf(initial.accountHolderName) }
    var accNo by remember(initial) { mutableStateOf(initial.accountNumber) }
    var ifsc by remember(initial) { mutableStateOf(initial.ifscCode) }
    var bankName by remember(initial) { mutableStateOf(initial.bankName) }
    var branchName by remember(initial) { mutableStateOf(initial.branchName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm AI OCR (${initial.docType.label})") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Verify and correct extracted values before applying to form. Blank fields were unreadable or absent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (initial.unreadableFields.isNotEmpty()) {
                    Surface(
                        color = WarningAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Unreadable / Blurry: ${initial.unreadableFields.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                if (initial.confidenceNote.isNotBlank()) {
                    Text(
                        text = initial.confidenceNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Father's Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text("Gender") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pinCode, onValueChange = { pinCode = it.filter { c -> c.isDigit() }.take(6) }, label = { Text("PIN Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = aadhaar, onValueChange = { aadhaar = it.filter { c -> c.isDigit() }.take(12) }, label = { Text("Aadhaar (12 digits)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pan, onValueChange = { pan = it.uppercase().take(10) }, label = { Text("PAN Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = holder, onValueChange = { holder = it }, label = { Text("Account Holder") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = accNo, onValueChange = { accNo = it.filter { c -> c.isDigit() } }, label = { Text("Account Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase().take(11) }, label = { Text("IFSC Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = branchName, onValueChange = { branchName = it }, label = { Text("Branch Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirmApply(
                    initial.copy(
                        fullName = fullName.trim(),
                        fatherName = fatherName.trim(),
                        dob = dob.trim(),
                        gender = gender.trim(),
                        address = address.trim(),
                        pinCode = pinCode.trim(),
                        aadhaarNumber = aadhaar.trim(),
                        panNumber = pan.trim(),
                        accountHolderName = holder.trim(),
                        accountNumber = accNo.trim(),
                        ifscCode = ifsc.trim(),
                        bankName = bankName.trim(),
                        branchName = branchName.trim()
                    )
                )
            }) {
                Text("Apply Confirmed")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Discard") }
        }
    )
}

@Composable
fun SearchBankIfscDialog(
    banks: List<BankBranchEntity>,
    onDismiss: () -> Unit,
    onSelectBank: (BankBranchEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(banks, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) banks.take(50)
        else banks.filter {
            it.ifsc.lowercase().contains(q) ||
                it.bankName.lowercase().contains(q) ||
                it.branchName.lowercase().contains(q) ||
                it.district.lowercase().contains(q)
        }.take(50)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search Bank / IFSC / Branch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search Bank, Branch or IFSC") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.ifsc }) { b ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBank(b) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${b.bankName} — ${b.branchName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text("IFSC: ${b.ifsc}  •  ${b.district}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                if (b.address.isNotBlank()) {
                                    Text(b.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun AddEditBankDialog(
    initialIfsc: String = "",
    initialBank: BankBranchEntity? = null,
    onDismiss: () -> Unit,
    onSave: (BankBranchEntity) -> Unit
) {
    var ifsc by remember(initialBank, initialIfsc) { mutableStateOf(initialBank?.ifsc ?: initialIfsc) }
    var bankName by remember(initialBank) { mutableStateOf(initialBank?.bankName ?: "") }
    var branchName by remember(initialBank) { mutableStateOf(initialBank?.branchName ?: "") }
    var address by remember(initialBank) { mutableStateOf(initialBank?.address ?: "") }
    var city by remember(initialBank) { mutableStateOf(initialBank?.city ?: "") }
    var district by remember(initialBank) { mutableStateOf(initialBank?.district ?: "") }
    var err by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialBank == null) "Add Verified Bank / IFSC" else "Edit Bank Branch") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = ifsc,
                    onValueChange = { ifsc = it.uppercase().take(11); err = "" },
                    label = { Text("IFSC Code* (e.g. SBIN0000315)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = bankName, onValueChange = { bankName = it; err = "" }, label = { Text("Bank Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = branchName, onValueChange = { branchName = it; err = "" }, label = { Text("Branch Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Bank Address") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (err.isNotBlank()) {
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val clean = ifsc.trim().uppercase()
                when {
                    !GujaratSeedData.isValidIfsc(clean) -> err = "IFSC must match 11-char RBI format (e.g. BARB0ANANDX)."
                    bankName.isBlank() || branchName.isBlank() -> err = "Bank Name and Branch Name are required."
                    else -> onSave(
                        BankBranchEntity(
                            ifsc = clean,
                            bankName = bankName.trim(),
                            branchName = branchName.trim(),
                            address = address.trim(),
                            city = city.trim(),
                            district = district.trim(),
                            state = "Gujarat",
                            verified = true,
                            syncStatus = "CUSTOM"
                        )
                    )
                }
            }) { Text("Save Bank") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddLocationDialog(
    initialDistrict: String = "",
    initialTaluka: String = "",
    onDismiss: () -> Unit,
    onSave: (LocationEntity) -> Unit
) {
    var district by remember(initialDistrict) { mutableStateOf(initialDistrict) }
    var taluka by remember(initialTaluka) { mutableStateOf(initialTaluka) }
    var village by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var villageGu by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Gujarat Village / Taluka") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = district, onValueChange = { district = it; err = "" }, label = { Text("District*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = taluka, onValueChange = { taluka = it; err = "" }, label = { Text("Taluka*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = village, onValueChange = { village = it; err = "" }, label = { Text("Village Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = villageGu, onValueChange = { villageGu = it }, label = { Text("Village Name (ગુજરાતી)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pin, onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) }, label = { Text("PIN Code (6 digits)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (err.isNotBlank()) {
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (district.isBlank() || taluka.isBlank() || village.isBlank()) {
                    err = "District, Taluka, and Village are required."
                } else {
                    onSave(
                        LocationEntity(
                            id = "",
                            district = district.trim(),
                            taluka = taluka.trim(),
                            village = village.trim(),
                            pinCode = pin.trim(),
                            villageGu = villageGu.trim(),
                            syncStatus = "CUSTOM"
                        )
                    )
                }
            }) { Text("Save Location") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
