package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.security.CryptoManager
import com.example.core.security.RbacManager
import com.example.core.security.StaffRole
import com.example.data.export.ExportColumn
import com.example.data.export.QrGenerator
import com.example.data.export.XlsxEngine
import com.example.data.local.AppDatabase
import com.example.data.local.FarmerEntity
import com.example.data.seed.GujaratSeedData
import com.example.data.whatsapp.WhatsappService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Ignore("Requires network access to Maven Central to download Robolectric android-all SDK jar")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app metadata and multilingual strings resolve cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("KRUSHIDHAN", context.getString(R.string.app_name))
        assertEquals("KRUSHIDHAN", AppStrings.forLanguage(AppLanguage.GUJARATI).appTitle)
        assertEquals("KRUSHIDHAN", AppStrings.forLanguage(AppLanguage.HINDI).appTitle)
        assertEquals("KRUSHIDHAN", AppStrings.forLanguage(AppLanguage.ENGLISH).appTitle)
        assertTrue(AppStrings.forLanguage(AppLanguage.ENGLISH).companyName.contains("KRUSHIDHAN PRODUCER"))
    }

    @Test
    fun `gujarat seed covers all 33 districts and verified IFSC format`() {
        val distinctDistricts = GujaratSeedData.initialLocations.map { it.district }.distinct()
        assertEquals(33, distinctDistricts.size)
        assertTrue(GujaratSeedData.initialBanks.all { GujaratSeedData.isValidIfsc(it.ifsc) })
        assertFalse(GujaratSeedData.isValidIfsc("INVALID123"))
    }

    @Test
    fun `masking, rbac, whatsapp personalization, and qr generation work`() {
        assertEquals("XXXX-XXXX-9012", CryptoManager.maskAadhaar("123456789012"))
        assertEquals("XXXXXX234F", CryptoManager.maskPan("ABCDE1234F"))
        assertEquals("XXXXXXXX7890", CryptoManager.maskAccount("123456787890"))

        assertTrue(RbacManager.permissionsFor(StaffRole.SUPER_ADMIN).canViewAadhaarPan)
        assertFalse(RbacManager.permissionsFor(StaffRole.VIEWER).canEditFarmer)
        assertFalse(RbacManager.permissionsFor(StaffRole.DATA_ENTRY).canArchiveDelete)

        val sample = FarmerEntity(
            id = "f1",
            farmerCode = "KR-2026-0001",
            fullName = "રમેશભાઈ પટેલ",
            village = "Karamsad",
            taluka = "Anand",
            district = "Anand",
            mobile = "9876543210"
        )
        val msg = WhatsappService.personalizeMessage("Hello {FarmerName} from {VillageName} ({FarmerCode})", sample)
        assertEquals("Hello રમેશભાઈ પટેલ from Karamsad (KR-2026-0001)", msg)
        assertEquals("919876543210", WhatsappService.formatIndianPhone("9876543210"))

        val qr = QrGenerator.generateQrBitmap("KRUSHIDHAN|KR-2026-0001", 120)
        assertNotNull(qr)
        assertEquals(120, qr?.width)
    }

    @Test
    fun `xlsx export and re-import roundtrip preserves Gujarati UTF-8 text`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val farmer = FarmerEntity(
            id = "f_guj_1",
            farmerCode = "KR-2026-0099",
            fullName = "મહેશભાઈ ઠાકોર",
            mobile = "9898012345",
            village = "કરમસદ",
            taluka = "Anand",
            district = "Anand",
            bankName = "Bank of Baroda",
            ifscCode = "BARB0KARAMS"
        )
        val xlsxFile = XlsxEngine.exportFarmersToXlsx(
            context = context,
            farmers = listOf(farmer),
            columns = listOf(ExportColumn.FARMER_CODE, ExportColumn.FULL_NAME, ExportColumn.MOBILE, ExportColumn.VILLAGE),
            includeUnmaskedSensitive = false,
            fileNamePrefix = "TestRoundtrip"
        )
        assertTrue(xlsxFile.exists())
        val parsed = XlsxEngine.parseSpreadsheetUri(context, Uri.fromFile(xlsxFile)).getOrThrow()
        assertEquals("Farmer ID", parsed.headers[1])
        assertEquals("KR-2026-0099", parsed.rows[0][1])
        assertEquals("મહેશભાઈ ઠાકોર", parsed.rows[0][2])
        assertEquals("કરમસદ", parsed.rows[0][4])
    }

    @Test
    fun `room database stores and archives farmers safely without hard deletion`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.farmerDao()
            val farmer = FarmerEntity(
                id = "farmer_db_1",
                farmerCode = "KR-2026-0005",
                fullName = "Kishorbhai Desai",
                mobile = "9825011223",
                village = "Bardoli",
                taluka = "Bardoli",
                district = "Surat"
            )
            dao.upsertFarmer(farmer)
            assertEquals(1, dao.countAllFarmers())

            // Archive safely
            dao.upsertFarmer(farmer.copy(archived = true, active = false))
            assertNotNull(dao.findDuplicateByCode("KR-2026-0005"))
        } finally {
            db.close()
        }
    }
}
