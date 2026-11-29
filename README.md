# KRUSHIDHAN FARMER MANAGEMENT AI

**Organization:** KRUSHIDHAN PRODUCER COMPANY LIMITED  
**Platform:** Android (Kotlin, Jetpack Compose, Material Design 3)  
**Languages:** English, ગુજરાતી (Gujarati), हिन्दी (Hindi)

## Key Capabilities

1. **Executive Dashboard & Analytics**
   - Live counters for Total Farmers, Active Farmers, New This Month, Villages, Talukas, Districts, Bank Completed, Aadhaar Completed, PAN Completed, and Incomplete Profiles.
   - KYC Progress ring chart, Top Districts bar breakdown, Incomplete Profile alert banner, Field Follow-up Reminders, and 8 Quick Actions.
2. **Farmer Registration & Edit Form**
   - Auto-generated Farmer ID (`KR-YYYY-XXXX`) and automatic Registration Date.
   - Cascading **33 Gujarat Districts → Talukas → Villages → PIN Code** selector with inline location addition and CSV/XLSX dataset import.
   - **Bank & IFSC Auto-Lookup** using the local verified Gujarat directory + live official RBI/Razorpay IFSC lookup, bank/IFSC search, manual bank entry, and duplicate IFSC prevention.
   - **Dynamic Admin Field Settings:** Configure fields as Mandatory, Optional, or Hidden, plus add custom fields.
3. **AI Document OCR Scanner (`Firebase.ai` / `gemini-3.8-flash`)**
   - Scans Aadhaar Card, PAN Card, and Bank Passbook / Cancelled Cheque (JPG, PNG, or PDF).
   - Displays an interactive **Review & Confirm OCR Dialog** highlighting any unreadable/blurry fields so staff confirm or edit values before applying.
4. **Encrypted Document Vault & Security**
   - Sensitive fields (Bank Account, Aadhaar, PAN) and uploaded document files (Photo, Aadhaar Front/Back, PAN, Passbook/Cheque, Additional Doc) are encrypted using **AES-256-GCM** backed by `AndroidKeyStore`.
   - Masked by default; unmasked reveal and exports are gated by **5-level RBAC** (`SUPER_ADMIN`, `ADMIN`, `MANAGER`, `DATA_ENTRY`, `VIEWER`).
   - Protected by Google Sign-In (`CredentialManager`), Firebase App Check, zero-trust Firestore Security Rules, soft-archive recovery vault, and audit logs.
5. **Search, Voice Search & Farmer Profile**
   - Instant suggestions, Gujarati/English search, Gujarati/Hindi/English voice search, recent searches, favorites, multi-filter & sort, and multi-select bulk actions.
   - Full farmer profile with ZXing QR code, encrypted document/PDF previewer, PDF/ID Card generator & Android Print Manager support.
6. **Excel (`.xlsx`) Export, Bulk Import, 9 Reports & WhatsApp**
   - Pure-Kotlin UTF-8 `.xlsx` exporter (styled dark-green frozen header, auto column widths, Gujarati script support, selectable columns, masked/unmasked governance).
   - Spreadsheet bulk import (`.xlsx`/`.csv`) with column mapper and duplicate/error validation preview.
   - 10 analytical reports (including Crop & Land Summary) with Excel export, PDF export, and direct printing.
   - WhatsApp messaging supporting `{FarmerName}`, `{VillageName}`, `{Taluka}`, `{District}`, `{FarmerCode}` templates via Direct WhatsApp (`wa.me`) queue or Official Meta WhatsApp Business Cloud API.
7. **Farmer Land Satellite Map & 2-in-1 Gujarati AI Bot**
   - Capture GPS / drop pins on Google Satellite Maps for every farmer's plots & planted crops, plus view all farmers' plots together in **All Farm Plots & Crop Map**.
   - **Gujarati Farming Crop Doctor & App Help Bot** (`Firebase.ai` + App Check) with crop photo analysis from camera or gallery.

## Download APK & GitHub Auto-Build

- **Download directly in AI Studio:** Open the top-right **Settings / Export menu → Generate APK** to build and download the installable `.apk` (`app/build/outputs/apk/debug/app-debug.apk` / `.build-outputs/app-debug.apk`).
- **Download on GitHub:** Pushing this repository to GitHub automatically triggers `.github/workflows/build-apk.yml`, which runs tests, builds **`KRUSHIDHAN-app-debug.apk`**, and publishes it on **GitHub → Releases → KRUSHIDHAN Latest APK** (and under **Actions → Artifacts**) for 1-click download.
  - Optional: Add `MAPS_API_KEY` in GitHub Repository **Settings → Secrets and variables → Actions** if you want Google Maps Satellite tiles embedded in GitHub-built APKs.

## Build & Verification

- **Compile Kotlin:** `gradle :app:compileDebugKotlin`
- **Run Unit & Robolectric Tests:** `gradle :app:testDebugUnitTest`
- **Build Debug APK:** `gradle :app:assembleDebug`
- **Test Firestore Security Rules:** `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`

## Dataset Import Formats

- **Gujarat Locations CSV/XLSX Columns:** `District`, `Taluka`, `Village`, `PIN`
- **Bank IFSC CSV/XLSX Columns:** `IFSC`, `BANK`, `BRANCH`, `ADDRESS`, `CITY`, `DISTRICT`
- **Optional WhatsApp Business Cloud API:** Enter Meta Phone Number ID, Graph API Access Token, and optional Template Name in **Settings → Official WhatsApp Business Cloud API** (stored AES-encrypted locally).
