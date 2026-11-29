package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.security.CryptoManager
import com.example.data.ai.OcrDocType
import com.example.data.local.FarmerEntity
import com.example.data.preferences.FarmerFieldKey
import com.example.data.preferences.FieldRequirement
import com.example.data.seed.GujaratSeedData
import com.example.ui.KrushidhanViewModel
import com.example.ui.OcrUiState
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.LeafGreen
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class UploadTarget(val prefix: String, val label: String) {
    PHOTO("photo", "Farmer Photo"),
    AADHAAR_FRONT("aadhaar_f", "Aadhaar Front"),
    AADHAAR_BACK("aadhaar_b", "Aadhaar Back"),
    PAN("pan_doc", "PAN Card"),
    PASSBOOK("passbook", "Passbook / Cheque"),
    ADDITIONAL("extra_doc", "Additional Doc")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FarmerFormScreen(
    viewModel: KrushidhanViewModel,
    farmerId: String?,
    onBack: () -> Unit,
    onSaved: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings by viewModel.uiStrings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val perms by viewModel.permissions.collectAsStateWithLifecycle()
    val allBanks by viewModel.allBanks.collectAsStateWithLifecycle()
    val allLocations by viewModel.allLocations.collectAsStateWithLifecycle()
    val ocrState by viewModel.ocrState.collectAsStateWithLifecycle()

    val existingFarmer by remember(farmerId) {
        if (farmerId != null) viewModel.observeFarmer(farmerId)
        else kotlinx.coroutines.flow.flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = null)

    val isEdit = farmerId != null
    var initialized by remember(farmerId) { mutableStateOf(false) }

    // Section A: Basic Farmer Details
    var farmerCode by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var surname by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var alternateMobile by remember { mutableStateOf("") }
    var whatsappNumber by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var dob by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var taluka by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("") }
    var regDate by remember { mutableStateOf(SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())) }
    var notes by remember { mutableStateOf("") }
    var photoDocId by remember { mutableStateOf("") }

    // Section B: Bank Details
    var accountHolderName by remember { mutableStateOf("") }
    var bankAccount by remember { mutableStateOf("") }
    var confirmAccount by remember { mutableStateOf("") }
    var showAccountPlain by remember { mutableStateOf(false) }
    var ifscCode by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var branchName by remember { mutableStateOf("") }
    var bankAddress by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf("Saving") }
    var isLookingUpIfsc by remember { mutableStateOf(false) }

    // Section C: Document Details
    var aadhaarNumber by remember { mutableStateOf("") }
    var panNumber by remember { mutableStateOf("") }
    var aadhaarFrontDocId by remember { mutableStateOf("") }
    var aadhaarBackDocId by remember { mutableStateOf("") }
    var panDocId by remember { mutableStateOf("") }
    var passbookDocId by remember { mutableStateOf("") }
    var additionalDocId by remember { mutableStateOf("") }

    // Custom Admin fields
    val customFieldValues = remember { mutableStateMapOf<String, String>() }

    // UI dialogs & validation state
    var formError by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var showSearchBankDialog by remember { mutableStateOf(false) }
    var showAddBankDialog by remember { mutableStateOf(false) }
    var showAddLocationDialog by remember { mutableStateOf(false) }
    var pendingUploadTarget by remember { mutableStateOf<UploadTarget?>(null) }
    var pendingOcrType by remember { mutableStateOf<OcrDocType?>(null) }

    LaunchedEffect(farmerId, existingFarmer) {
        if (farmerId == null && !initialized) {
            farmerCode = viewModel.nextFarmerCode()
            initialized = true
        } else if (farmerId != null && existingFarmer != null && !initialized) {
            val f = existingFarmer!!
            farmerCode = f.farmerCode
            fullName = f.fullName
            fatherName = f.fatherName
            surname = f.surname
            mobile = f.mobile
            alternateMobile = f.alternateMobile
            whatsappNumber = f.whatsappNumber
            gender = f.gender.ifBlank { "Male" }
            dob = f.dob
            address = f.address
            district = f.district
            taluka = f.taluka
            village = f.village
            pinCode = f.pinCode
            regDate = f.registrationDate
            notes = f.notes
            photoDocId = f.photoDocId

            accountHolderName = f.accountHolderName
            if (perms.canViewBankDetails) {
                val plainAcc = CryptoManager.decryptText(f.bankAccountEncrypted)
                bankAccount = plainAcc
                confirmAccount = plainAcc
            }
            ifscCode = f.ifscCode
            bankName = f.bankName
            branchName = f.branchName
            bankAddress = f.bankAddress
            accountType = f.accountType.ifBlank { "Saving" }

            if (perms.canViewAadhaarPan) {
                aadhaarNumber = CryptoManager.decryptText(f.aadhaarEncrypted)
                panNumber = CryptoManager.decryptText(f.panEncrypted)
            }
            aadhaarFrontDocId = f.aadhaarFrontDocId
            aadhaarBackDocId = f.aadhaarBackDocId
            panDocId = f.panDocId
            passbookDocId = f.passbookDocId
            additionalDocId = f.additionalDocId

            if (f.customFieldsJson.isNotBlank()) {
                try {
                    val obj = JSONObject(f.customFieldsJson)
                    obj.keys().forEach { k -> customFieldValues[k] = obj.optString(k) }
                } catch (_: Exception) { }
            }
            initialized = true
        }
    }

    fun assignEncryptedDoc(target: UploadTarget, docId: String) {
        when (target) {
            UploadTarget.PHOTO -> photoDocId = docId
            UploadTarget.AADHAAR_FRONT -> aadhaarFrontDocId = docId
            UploadTarget.AADHAAR_BACK -> aadhaarBackDocId = docId
            UploadTarget.PAN -> panDocId = docId
            UploadTarget.PASSBOOK -> passbookDocId = docId
            UploadTarget.ADDITIONAL -> additionalDocId = docId
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val target = pendingUploadTarget ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val res = viewModel.encryptUploadedDoc(uri, target.prefix)
                res.fold(
                    onSuccess = { docId ->
                        assignEncryptedDoc(target, docId)
                        viewModel.showMessage("${target.label} encrypted & attached.")
                    },
                    onFailure = { viewModel.showMessage("Upload error: ${it.localizedMessage}") }
                )
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val target = pendingUploadTarget ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val res = viewModel.encryptUploadedDoc(uri, target.prefix)
                res.fold(
                    onSuccess = { docId ->
                        assignEncryptedDoc(target, docId)
                        viewModel.showMessage("${target.label} encrypted & attached.")
                    },
                    onFailure = { viewModel.showMessage("Upload error: ${it.localizedMessage}") }
                )
            }
        }
    }

    val ocrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val docType = pendingOcrType ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.scanDocumentWithAi(context, uri, docType)
            scope.launch {
                val target = when (docType) {
                    OcrDocType.AADHAAR -> UploadTarget.AADHAAR_FRONT
                    OcrDocType.PAN -> UploadTarget.PAN
                    OcrDocType.PASSBOOK -> UploadTarget.PASSBOOK
                }
                viewModel.encryptUploadedDoc(uri, target.prefix).onSuccess { assignEncryptedDoc(target, it) }
            }
        }
    }

    fun reqOf(key: FarmerFieldKey): FieldRequirement =
        settings.fieldRequirements[key] ?: key.defaultReq

    fun isVisible(key: FarmerFieldKey): Boolean = reqOf(key) != FieldRequirement.HIDDEN
    fun isMandatory(key: FarmerFieldKey): Boolean = reqOf(key) == FieldRequirement.MANDATORY

    fun labelWithReq(base: String, key: FarmerFieldKey? = null, alwaysRequired: Boolean = false): String {
        val mand = alwaysRequired || (key != null && isMandatory(key))
        return if (mand) "$base *" else base
    }

    // Location cascading lists
    val districtOptions = remember(allLocations) { allLocations.map { it.district }.distinct().sorted() }
    val talukaOptions = remember(allLocations, district) {
        allLocations.filter { district.isBlank() || it.district.equals(district, ignoreCase = true) }
            .map { it.taluka }.distinct().sorted()
    }
    val villageOptions = remember(allLocations, district, taluka) {
        allLocations.filter {
            (district.isBlank() || it.district.equals(district, ignoreCase = true)) &&
                (taluka.isBlank() || it.taluka.equals(taluka, ignoreCase = true))
        }.map { it.village }.distinct().sorted()
    }

    fun performIfscLookup(code: String) {
        val clean = code.trim().uppercase()
        if (clean.length < 11) {
            viewModel.showMessage("Enter 11-character IFSC code first.")
            return
        }
        scope.launch {
            isLookingUpIfsc = true
            val res = viewModel.lookupIfsc(clean)
            isLookingUpIfsc = false
            res.fold(
                onSuccess = { b ->
                    ifscCode = b.ifsc
                    bankName = b.bankName
                    branchName = b.branchName
                    bankAddress = b.address
                    viewModel.showMessage("Fetched: ${b.bankName}, ${b.branchName}")
                },
                onFailure = {
                    viewModel.showMessage("IFSC lookup not found. You can enter manually or add bank.")
                }
            )
        }
    }

    fun validateAndSave() {
        formError = ""
        val cleanMob = mobile.filter { it.isDigit() }
        val cleanAadhaar = aadhaarNumber.filter { it.isDigit() }
        val cleanPan = panNumber.trim().uppercase()
        val cleanIfsc = ifscCode.trim().uppercase()

        val err = when {
            fullName.isBlank() -> "Farmer Full Name is required."
            cleanMob.length != 10 -> "Valid 10-digit Mobile Number is required."
            district.isBlank() || taluka.isBlank() || village.isBlank() -> "District, Taluka, and Village are required."
            isMandatory(FarmerFieldKey.FATHER_NAME) && fatherName.isBlank() -> "Father's Name is mandatory per Field Settings."
            isMandatory(FarmerFieldKey.SURNAME) && surname.isBlank() -> "Surname is mandatory per Field Settings."
            isMandatory(FarmerFieldKey.ALTERNATE_MOBILE) && alternateMobile.isBlank() -> "Alternate Mobile is mandatory."
            isMandatory(FarmerFieldKey.WHATSAPP_NUMBER) && whatsappNumber.isBlank() -> "WhatsApp Number is mandatory."
            isMandatory(FarmerFieldKey.ADDRESS) && address.isBlank() -> "Address is mandatory."
            isMandatory(FarmerFieldKey.PIN_CODE) && pinCode.length != 6 -> "6-digit PIN Code is mandatory."
            isMandatory(FarmerFieldKey.FARMER_PHOTO) && photoDocId.isBlank() -> "Farmer Photo is mandatory."
            isMandatory(FarmerFieldKey.BANK_ACCOUNT_HOLDER) && accountHolderName.isBlank() -> "Account Holder Name is mandatory."
            isMandatory(FarmerFieldKey.BANK_ACCOUNT_NUMBER) && bankAccount.isBlank() && existingFarmer?.bankAccountEncrypted.isNullOrBlank() -> "Bank Account Number is mandatory."
            bankAccount.isNotBlank() && confirmAccount != bankAccount -> "Bank Account Number and Confirm Account Number do not match."
            isMandatory(FarmerFieldKey.IFSC_CODE) && cleanIfsc.isBlank() -> "IFSC Code is mandatory."
            cleanIfsc.isNotBlank() && !GujaratSeedData.isValidIfsc(cleanIfsc) -> "Invalid IFSC Code format (e.g. SBIN0000315)."
            isMandatory(FarmerFieldKey.BANK_NAME) && bankName.isBlank() -> "Bank Name is mandatory."
            isMandatory(FarmerFieldKey.BRANCH_NAME) && branchName.isBlank() -> "Branch Name is mandatory."
            isMandatory(FarmerFieldKey.AADHAAR_NUMBER) && cleanAadhaar.length != 12 && existingFarmer?.aadhaarEncrypted.isNullOrBlank() -> "12-digit Aadhaar Number is mandatory."
            cleanAadhaar.isNotBlank() && cleanAadhaar.length != 12 -> "Aadhaar Number must be 12 digits."
            isMandatory(FarmerFieldKey.PAN_NUMBER) && cleanPan.isBlank() && existingFarmer?.panEncrypted.isNullOrBlank() -> "PAN Number is mandatory."
            cleanPan.isNotBlank() && !Regex("^[A-Z]{5}[0-9]{4}[A-Z]$").matches(cleanPan) -> "Invalid PAN format (e.g. ABCDE1234F)."
            isMandatory(FarmerFieldKey.AADHAAR_FRONT) && aadhaarFrontDocId.isBlank() -> "Aadhaar Front photo is mandatory."
            isMandatory(FarmerFieldKey.AADHAAR_BACK) && aadhaarBackDocId.isBlank() -> "Aadhaar Back photo is mandatory."
            isMandatory(FarmerFieldKey.PAN_PHOTO) && panDocId.isBlank() -> "PAN Card photo is mandatory."
            isMandatory(FarmerFieldKey.CHEQUE_PHOTO) && passbookDocId.isBlank() -> "Passbook / Cancelled Cheque photo is mandatory."
            settings.customFields.any { it.required && customFieldValues[it.id].isNullOrBlank() } -> {
                val missing = settings.customFields.first { it.required && customFieldValues[it.id].isNullOrBlank() }
                "Custom field '${missing.name}' is mandatory."
            }
            else -> ""
        }

        if (err.isNotEmpty()) {
            formError = err
            return
        }

        scope.launch {
            isSaving = true
            val dupMsg = viewModel.checkDuplicates(cleanMob, farmerCode.trim(), existingFarmer?.id ?: "")
            if (dupMsg != null) {
                isSaving = false
                formError = dupMsg
                return@launch
            }

            val customJson = if (customFieldValues.isEmpty()) "" else JSONObject().apply {
                customFieldValues.forEach { (k, v) -> if (v.isNotBlank()) put(k, v.trim()) }
            }.toString()

            val targetId = existingFarmer?.id ?: "farmer_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val entity = FarmerEntity(
                id = targetId,
                farmerCode = farmerCode.trim(),
                fullName = fullName.trim(),
                fatherName = fatherName.trim(),
                surname = surname.trim(),
                mobile = cleanMob,
                alternateMobile = alternateMobile.filter { it.isDigit() }.take(10),
                whatsappNumber = whatsappNumber.filter { it.isDigit() }.take(10).ifBlank { cleanMob },
                gender = gender,
                dob = dob.trim(),
                address = address.trim(),
                village = village.trim(),
                taluka = taluka.trim(),
                district = district.trim(),
                pinCode = pinCode.filter { it.isDigit() }.take(6),
                registrationDate = regDate,
                photoDocId = photoDocId,
                accountHolderName = accountHolderName.trim().ifBlank { fullName.trim() },
                bankAccountMasked = existingFarmer?.bankAccountMasked ?: "",
                bankAccountEncrypted = existingFarmer?.bankAccountEncrypted ?: "",
                ifscCode = cleanIfsc,
                bankName = bankName.trim(),
                branchName = branchName.trim(),
                bankAddress = bankAddress.trim(),
                accountType = accountType,
                aadhaarMasked = existingFarmer?.aadhaarMasked ?: "",
                aadhaarEncrypted = existingFarmer?.aadhaarEncrypted ?: "",
                panMasked = existingFarmer?.panMasked ?: "",
                panEncrypted = existingFarmer?.panEncrypted ?: "",
                aadhaarFrontDocId = aadhaarFrontDocId,
                aadhaarBackDocId = aadhaarBackDocId,
                panDocId = panDocId,
                passbookDocId = passbookDocId,
                additionalDocId = additionalDocId,
                notes = notes.trim(),
                customFieldsJson = customJson,
                archived = existingFarmer?.archived ?: false,
                active = existingFarmer?.active ?: true,
                favorite = existingFarmer?.favorite ?: false,
                createdAtMillis = existingFarmer?.createdAtMillis ?: System.currentTimeMillis()
            )

            viewModel.saveFarmer(
                farmer = entity,
                plainBankAccount = bankAccount.trim(),
                plainAadhaar = cleanAadhaar,
                plainPan = cleanPan,
                isEdit = isEdit
            ) { result ->
                isSaving = false
                result.fold(
                    onSuccess = { saved ->
                        viewModel.showMessage("Saved ${saved.fullName} (${saved.farmerCode})")
                        onSaved(saved.id)
                    },
                    onFailure = { formError = it.localizedMessage ?: "Failed to save farmer." }
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_krushidhan_emblem),
                                contentDescription = "KRUSHIDHAN Logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(if (isEdit) "Edit Farmer" else strings.addNewFarmer, fontWeight = FontWeight.Bold)
                            if (farmerCode.isNotBlank()) {
                                Text("KRUSHIDHAN • $farmerCode • $regDate", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("form_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ForestGreenDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section D: AI Document OCR Scanner Banner
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ForestGreenDark)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(strings.aiOcrScanner, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Scan Aadhaar, PAN, or Bank Passbook (Photo or PDF). Extracted fields require your confirmation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (ocrState is OcrUiState.Scanning) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text("Reading document with AI OCR...", style = MaterialTheme.typography.labelSmall)
                        } else if (ocrState is OcrUiState.Error) {
                            Text(
                                (ocrState as OcrUiState.Error).message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    pendingOcrType = OcrDocType.AADHAAR
                                    ocrPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                                },
                                enabled = ocrState !is OcrUiState.Scanning,
                                modifier = Modifier.testTag("ocr_scan_aadhaar")
                            ) { Text("Scan Aadhaar") }
                            FilledTonalButton(
                                onClick = {
                                    pendingOcrType = OcrDocType.PAN
                                    ocrPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                                },
                                enabled = ocrState !is OcrUiState.Scanning,
                                modifier = Modifier.testTag("ocr_scan_pan")
                            ) { Text("Scan PAN") }
                            FilledTonalButton(
                                onClick = {
                                    pendingOcrType = OcrDocType.PASSBOOK
                                    ocrPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                                },
                                enabled = ocrState !is OcrUiState.Scanning,
                                modifier = Modifier.testTag("ocr_scan_passbook")
                            ) { Text("Scan Passbook/Cheque") }
                        }
                    }
                }
            }

            // Section A: Basic Farmer Details
            item {
                FormSectionCard(title = strings.basicDetails, icon = Icons.Default.Person) {
                    OutlinedTextField(
                        value = farmerCode,
                        onValueChange = { farmerCode = it.uppercase() },
                        label = { Text("${strings.farmerCode} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_farmer_code")
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; formError = "" },
                        label = { Text("${strings.fullName} *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_full_name")
                    )
                    if (isVisible(FarmerFieldKey.FATHER_NAME)) {
                        OutlinedTextField(
                            value = fatherName,
                            onValueChange = { fatherName = it },
                            label = { Text(labelWithReq(strings.fatherName, FarmerFieldKey.FATHER_NAME)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (isVisible(FarmerFieldKey.SURNAME)) {
                        OutlinedTextField(
                            value = surname,
                            onValueChange = { surname = it },
                            label = { Text(labelWithReq(strings.surname, FarmerFieldKey.SURNAME)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10); formError = "" },
                        label = { Text("${strings.mobileNumber} *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_mobile")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isVisible(FarmerFieldKey.ALTERNATE_MOBILE)) {
                            OutlinedTextField(
                                value = alternateMobile,
                                onValueChange = { alternateMobile = it.filter { c -> c.isDigit() }.take(10) },
                                label = { Text(labelWithReq(strings.alternateMobile, FarmerFieldKey.ALTERNATE_MOBILE)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (isVisible(FarmerFieldKey.WHATSAPP_NUMBER)) {
                            OutlinedTextField(
                                value = whatsappNumber,
                                onValueChange = { whatsappNumber = it.filter { c -> c.isDigit() }.take(10) },
                                label = { Text(labelWithReq(strings.whatsappNumber, FarmerFieldKey.WHATSAPP_NUMBER)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isVisible(FarmerFieldKey.GENDER)) {
                            Column(modifier = Modifier.weight(1f)) {
                                SimpleFilterDropdown(
                                    label = labelWithReq(strings.gender, FarmerFieldKey.GENDER),
                                    selected = gender,
                                    options = listOf("Male", "Female", "Other"),
                                    onSelect = { gender = it }
                                )
                            }
                        }
                        if (isVisible(FarmerFieldKey.DOB)) {
                            OutlinedTextField(
                                value = dob,
                                onValueChange = { dob = it },
                                label = { Text(labelWithReq(strings.dob, FarmerFieldKey.DOB)) },
                                placeholder = { Text("DD-MM-YYYY") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Cascading Gujarat District -> Taluka -> Village
                    AutocompleteTextDropdown(
                        label = "${strings.district} *",
                        value = district,
                        suggestions = districtOptions,
                        onValueChange = { district = it; formError = "" }
                    )
                    AutocompleteTextDropdown(
                        label = "${strings.taluka} *",
                        value = taluka,
                        suggestions = talukaOptions,
                        onValueChange = { taluka = it; formError = "" }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            AutocompleteTextDropdown(
                                label = "${strings.village} *",
                                value = village,
                                suggestions = villageOptions,
                                onValueChange = { v ->
                                    village = v
                                    formError = ""
                                    val match = allLocations.firstOrNull {
                                        it.village.equals(v, ignoreCase = true) &&
                                            (taluka.isBlank() || it.taluka.equals(taluka, ignoreCase = true))
                                    }
                                    if (match != null) {
                                        if (district.isBlank()) district = match.district
                                        if (taluka.isBlank()) taluka = match.taluka
                                        if (pinCode.isBlank() && match.pinCode.isNotBlank()) pinCode = match.pinCode
                                    }
                                }
                            )
                        }
                        IconButton(onClick = { showAddLocationDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add Gujarat Location", tint = LeafGreen)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isVisible(FarmerFieldKey.PIN_CODE)) {
                            OutlinedTextField(
                                value = pinCode,
                                onValueChange = { pinCode = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text(labelWithReq(strings.pinCode, FarmerFieldKey.PIN_CODE)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = regDate,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Registration Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (isVisible(FarmerFieldKey.ADDRESS)) {
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text(labelWithReq(strings.address, FarmerFieldKey.ADDRESS)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (isVisible(FarmerFieldKey.FARMER_PHOTO)) {
                        DocUploadRow(
                            label = labelWithReq("Farmer Photo", FarmerFieldKey.FARMER_PHOTO),
                            attached = photoDocId.isNotBlank(),
                            onPickImage = {
                                pendingUploadTarget = UploadTarget.PHOTO
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickPdfOrFile = null
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Remarks") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (settings.customFields.isNotEmpty()) {
                        Text("Additional Admin Fields", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        settings.customFields.forEach { cf ->
                            OutlinedTextField(
                                value = customFieldValues[cf.id] ?: "",
                                onValueChange = { customFieldValues[cf.id] = it },
                                label = { Text(if (cf.required) "${cf.name} *" else cf.name) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Section B: Bank Details
            item {
                FormSectionCard(title = strings.bankDetails, icon = Icons.Default.AccountBalance) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSearchBankDialog = true },
                            modifier = Modifier.weight(1f).testTag("search_bank_ifsc_btn")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Search Bank/IFSC")
                        }
                        FilledTonalButton(
                            onClick = { showAddBankDialog = true },
                            modifier = Modifier.weight(1f).testTag("add_new_bank_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add New Bank")
                        }
                    }

                    if (isVisible(FarmerFieldKey.IFSC_CODE)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ifscCode,
                                onValueChange = { ifscCode = it.uppercase().take(11) },
                                label = { Text(labelWithReq(strings.ifscCode, FarmerFieldKey.IFSC_CODE)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("input_ifsc")
                            )
                            Button(
                                onClick = { performIfscLookup(ifscCode) },
                                enabled = !isLookingUpIfsc && ifscCode.length == 11,
                                modifier = Modifier.testTag("lookup_ifsc_button")
                            ) {
                                if (isLookingUpIfsc) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                else Text("Fetch")
                            }
                        }
                    }
                    if (isVisible(FarmerFieldKey.BANK_NAME)) {
                        OutlinedTextField(
                            value = bankName,
                            onValueChange = { bankName = it },
                            label = { Text(labelWithReq(strings.bankName, FarmerFieldKey.BANK_NAME)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (isVisible(FarmerFieldKey.BRANCH_NAME)) {
                        OutlinedTextField(
                            value = branchName,
                            onValueChange = { branchName = it },
                            label = { Text(labelWithReq(strings.branchName, FarmerFieldKey.BRANCH_NAME)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (isVisible(FarmerFieldKey.BANK_ADDRESS)) {
                        OutlinedTextField(
                            value = bankAddress,
                            onValueChange = { bankAddress = it },
                            label = { Text(labelWithReq(strings.bankAddress, FarmerFieldKey.BANK_ADDRESS)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (isVisible(FarmerFieldKey.BANK_ACCOUNT_HOLDER)) {
                        OutlinedTextField(
                            value = accountHolderName,
                            onValueChange = { accountHolderName = it },
                            label = { Text(labelWithReq(strings.accountHolderName, FarmerFieldKey.BANK_ACCOUNT_HOLDER)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (isVisible(FarmerFieldKey.BANK_ACCOUNT_NUMBER)) {
                        OutlinedTextField(
                            value = bankAccount,
                            onValueChange = { bankAccount = it.filter { c -> c.isDigit() } },
                            label = { Text(labelWithReq(strings.bankAccountNumber, FarmerFieldKey.BANK_ACCOUNT_NUMBER)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = if (showAccountPlain) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showAccountPlain = !showAccountPlain }) {
                                    Icon(
                                        imageVector = if (showAccountPlain) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle Account Visibility"
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_bank_account")
                        )
                        OutlinedTextField(
                            value = confirmAccount,
                            onValueChange = { confirmAccount = it.filter { c -> c.isDigit() } },
                            label = { Text(strings.confirmAccountNumber) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = confirmAccount.isNotEmpty() && confirmAccount != bankAccount,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_confirm_bank_account")
                        )
                    }
                    if (isVisible(FarmerFieldKey.ACCOUNT_TYPE)) {
                        SimpleFilterDropdown(
                            label = labelWithReq(strings.accountType, FarmerFieldKey.ACCOUNT_TYPE),
                            selected = accountType,
                            options = listOf("Saving", "Current", "Other"),
                            onSelect = { accountType = it }
                        )
                    }
                }
            }

            // Section C: Document Details
            item {
                FormSectionCard(title = strings.documentDetails, icon = Icons.Default.Description) {
                    if (isVisible(FarmerFieldKey.AADHAAR_NUMBER)) {
                        OutlinedTextField(
                            value = aadhaarNumber,
                            onValueChange = { aadhaarNumber = it.filter { c -> c.isDigit() }.take(12) },
                            label = { Text(labelWithReq(strings.aadhaarNumber, FarmerFieldKey.AADHAAR_NUMBER)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_aadhaar")
                        )
                    }
                    if (isVisible(FarmerFieldKey.PAN_NUMBER)) {
                        OutlinedTextField(
                            value = panNumber,
                            onValueChange = { panNumber = it.uppercase().take(10) },
                            label = { Text(labelWithReq(strings.panNumber, FarmerFieldKey.PAN_NUMBER)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_pan")
                        )
                    }
                    if (isVisible(FarmerFieldKey.AADHAAR_FRONT)) {
                        DocUploadRow(
                            label = labelWithReq("Aadhaar Front (JPG/PNG/PDF)", FarmerFieldKey.AADHAAR_FRONT),
                            attached = aadhaarFrontDocId.isNotBlank(),
                            onPickImage = {
                                pendingUploadTarget = UploadTarget.AADHAAR_FRONT
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickPdfOrFile = {
                                pendingUploadTarget = UploadTarget.AADHAAR_FRONT
                                documentPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                            }
                        )
                    }
                    if (isVisible(FarmerFieldKey.AADHAAR_BACK)) {
                        DocUploadRow(
                            label = labelWithReq("Aadhaar Back (JPG/PNG/PDF)", FarmerFieldKey.AADHAAR_BACK),
                            attached = aadhaarBackDocId.isNotBlank(),
                            onPickImage = {
                                pendingUploadTarget = UploadTarget.AADHAAR_BACK
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickPdfOrFile = {
                                pendingUploadTarget = UploadTarget.AADHAAR_BACK
                                documentPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                            }
                        )
                    }
                    if (isVisible(FarmerFieldKey.PAN_PHOTO)) {
                        DocUploadRow(
                            label = labelWithReq("PAN Card (JPG/PNG/PDF)", FarmerFieldKey.PAN_PHOTO),
                            attached = panDocId.isNotBlank(),
                            onPickImage = {
                                pendingUploadTarget = UploadTarget.PAN
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickPdfOrFile = {
                                pendingUploadTarget = UploadTarget.PAN
                                documentPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                            }
                        )
                    }
                    if (isVisible(FarmerFieldKey.CHEQUE_PHOTO)) {
                        DocUploadRow(
                            label = labelWithReq("Bank Passbook / Cheque", FarmerFieldKey.CHEQUE_PHOTO),
                            attached = passbookDocId.isNotBlank(),
                            onPickImage = {
                                pendingUploadTarget = UploadTarget.PASSBOOK
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickPdfOrFile = {
                                pendingUploadTarget = UploadTarget.PASSBOOK
                                documentPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                            }
                        )
                    }
                    if (isVisible(FarmerFieldKey.ADDITIONAL_DOC)) {
                        DocUploadRow(
                            label = labelWithReq("Additional Document", FarmerFieldKey.ADDITIONAL_DOC),
                            attached = additionalDocId.isNotBlank(),
                            onPickImage = {
                                pendingUploadTarget = UploadTarget.ADDITIONAL
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickPdfOrFile = {
                                pendingUploadTarget = UploadTarget.ADDITIONAL
                                documentPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                            }
                        )
                    }
                }
            }

            if (formError.isNotBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { validateAndSave() },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_farmer_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenDark)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.saveFarmer, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(36.dp))
            }
        }
    }

    if (ocrState is OcrUiState.Success) {
        val result = (ocrState as OcrUiState.Success).result
        OcrReviewDialog(
            initial = result,
            onDismiss = { viewModel.resetOcrState() },
            onConfirmApply = { confirmed ->
                if (confirmed.fullName.isNotBlank()) fullName = confirmed.fullName
                if (confirmed.fatherName.isNotBlank()) fatherName = confirmed.fatherName
                if (confirmed.dob.isNotBlank()) dob = confirmed.dob
                if (confirmed.gender.isNotBlank()) gender = confirmed.gender
                if (confirmed.address.isNotBlank()) address = confirmed.address
                if (confirmed.pinCode.isNotBlank()) pinCode = confirmed.pinCode
                if (confirmed.aadhaarNumber.isNotBlank()) aadhaarNumber = confirmed.aadhaarNumber
                if (confirmed.panNumber.isNotBlank()) panNumber = confirmed.panNumber
                if (confirmed.accountHolderName.isNotBlank()) accountHolderName = confirmed.accountHolderName
                if (confirmed.accountNumber.isNotBlank()) {
                    bankAccount = confirmed.accountNumber
                    confirmAccount = confirmed.accountNumber
                }
                if (confirmed.ifscCode.isNotBlank()) {
                    ifscCode = confirmed.ifscCode
                    if (confirmed.bankName.isBlank()) performIfscLookup(confirmed.ifscCode)
                }
                if (confirmed.bankName.isNotBlank()) bankName = confirmed.bankName
                if (confirmed.branchName.isNotBlank()) branchName = confirmed.branchName
                viewModel.resetOcrState()
                viewModel.showMessage("OCR values applied. Review and tap Save Farmer.")
            }
        )
    }

    if (showSearchBankDialog) {
        SearchBankIfscDialog(
            banks = allBanks,
            onDismiss = { showSearchBankDialog = false },
            onSelectBank = { b ->
                ifscCode = b.ifsc
                bankName = b.bankName
                branchName = b.branchName
                bankAddress = b.address
                showSearchBankDialog = false
            }
        )
    }

    if (showAddBankDialog) {
        AddEditBankDialog(
            initialIfsc = ifscCode,
            onDismiss = { showAddBankDialog = false },
            onSave = { bank ->
                viewModel.saveBankBranch(bank) { res ->
                    if (res.isSuccess) {
                        ifscCode = bank.ifsc
                        bankName = bank.bankName
                        branchName = bank.branchName
                        bankAddress = bank.address
                        showAddBankDialog = false
                    } else {
                        viewModel.showMessage(res.exceptionOrNull()?.localizedMessage ?: "Error saving bank")
                    }
                }
            }
        )
    }

    if (showAddLocationDialog) {
        AddLocationDialog(
            initialDistrict = district,
            initialTaluka = taluka,
            onDismiss = { showAddLocationDialog = false },
            onSave = { loc ->
                viewModel.saveLocation(loc) { res ->
                    if (res.isSuccess) {
                        district = loc.district
                        taluka = loc.taluka
                        village = loc.village
                        if (loc.pinCode.isNotBlank()) pinCode = loc.pinCode
                        showAddLocationDialog = false
                    }
                }
            }
        )
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ForestGreenDark)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun DocUploadRow(
    label: String,
    attached: Boolean,
    onPickImage: () -> Unit,
    onPickPdfOrFile: (() -> Unit)?
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (attached) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Uploaded", tint = LeafGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(
                    onClick = onPickImage,
                    label = { Text("Photo") },
                    leadingIcon = { Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
                if (onPickPdfOrFile != null) {
                    AssistChip(
                        onClick = onPickPdfOrFile,
                        label = { Text("PDF") },
                        leadingIcon = { Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutocompleteTextDropdown(
    label: String,
    value: String,
    suggestions: List<String>,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val matches = remember(value, suggestions) {
        if (value.isBlank()) suggestions.take(25)
        else suggestions.filter { it.contains(value.trim(), ignoreCase = true) }.take(25)
    }

    ExposedDropdownMenuBox(
        expanded = expanded && matches.isNotEmpty(),
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && matches.isNotEmpty()) },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded && matches.isNotEmpty(),
            onDismissRequest = { expanded = false }
        ) {
            matches.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item) },
                    onClick = {
                        onValueChange(item)
                        expanded = false
                    }
                )
            }
        }
    }
}
