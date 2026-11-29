package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.security.CryptoManager
import com.example.core.security.RbacManager
import com.example.core.security.StaffRole
import com.example.core.location.LocationHelper
import com.example.data.ai.BotRole
import com.example.data.export.ExportColumn
import com.example.data.export.XlsxEngine
import com.example.data.local.FarmerEntity
import com.example.data.local.FarmerPlotEntity
import com.example.data.seed.GujaratSeedData
import com.example.data.whatsapp.WhatsappService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `multilingual strings support English, Gujarati, and Hindi`() {
        assertEquals("KRUSHIDHAN", AppStrings.forLanguage(AppLanguage.GUJARATI).appTitle)
        assertEquals("KRUSHIDHAN", AppStrings.forLanguage(AppLanguage.HINDI).appTitle)
        assertEquals("KRUSHIDHAN", AppStrings.forLanguage(AppLanguage.ENGLISH).appTitle)
        assertTrue(AppStrings.forLanguage(AppLanguage.ENGLISH).companyName.contains("KRUSHIDHAN PRODUCER"))
        assertTrue(AppStrings.forLanguage(AppLanguage.GUJARATI).cropPlanted.isNotBlank())
        assertTrue(AppStrings.forLanguage(AppLanguage.HINDI).pickOnSatelliteMap.isNotBlank())
        assertTrue(AppStrings.forLanguage(AppLanguage.GUJARATI).aiFarmingBot.isNotBlank())
        assertTrue(AppStrings.forLanguage(AppLanguage.ENGLISH).appHelpBot.isNotBlank())
    }

    @Test
    fun `bot roles configure Gujarati farming crop doctor and app help instructions`() {
        assertEquals(BotRole.FARMING_CROP_DOCTOR, BotRole.fromRouteKey("farming"))
        assertEquals(BotRole.APP_HELP_ASSISTANT, BotRole.fromRouteKey("help"))
        assertTrue(BotRole.FARMING_CROP_DOCTOR.systemInstructionText.contains("GUJARATI"))
        assertTrue(BotRole.APP_HELP_ASSISTANT.systemInstructionText.contains("KRUSHIDHAN"))
    }

    @Test
    fun `farmer plot entity, coordinate formatting, and excel plot summary preserve values`() {
        val plot = FarmerPlotEntity(
            id = "plot_01",
            farmerId = "f1",
            plotName = "North Borewell Khet",
            surveyNumber = "142/2",
            cropName = "Cotton (કપાસ)",
            season = "Kharif",
            areaValue = 4.5,
            areaUnit = "Vigha",
            latitude = 22.564512,
            longitude = 72.928911,
            irrigationType = "Drip"
        )
        assertEquals("Cotton (કપાસ)", plot.cropName)
        assertEquals("22.564512, 72.928911", LocationHelper.formatCoordinates(plot.latitude, plot.longitude))
        val summary = XlsxEngine.formatPlotsSummary(listOf(plot))
        assertTrue(summary.contains("North Borewell Khet"))
        assertTrue(summary.contains("Cotton (કપાસ)"))
        assertTrue(summary.contains("22.564512, 72.928911"))
        assertTrue(ExportColumn.entries.contains(ExportColumn.LAND_PLOTS_CROPS))
        assertTrue(ExportColumn.entries.contains(ExportColumn.CUSTOM_FIELDS))

        val farmer = FarmerEntity(id = "f1", farmerCode = "KR-1", fullName = "Patel", village = "Karamsad", district = "Anand")
        val plot2 = plot.copy(id = "plot_02", plotName = "South Khet", areaValue = 2.5)
        val cropSummaryRows = XlsxEngine.summarizePlotsByCrop(listOf(farmer), listOf(plot, plot2))
        assertEquals(1, cropSummaryRows.size)
        assertEquals("Cotton (કપાસ)", cropSummaryRows[0][0])
        assertEquals("2", cropSummaryRows[0][1])
        assertEquals("7.0 Vigha", cropSummaryRows[0][2])
        assertEquals("Karamsad", cropSummaryRows[0][3])
    }

    @Test
    fun `gujarat seed covers all 33 districts and verified IFSC format`() {
        val distinctDistricts = GujaratSeedData.initialLocations.map { it.district }.distinct()
        assertEquals(33, distinctDistricts.size)
        assertTrue(GujaratSeedData.initialBanks.all { GujaratSeedData.isValidIfsc(it.ifsc) })
        assertFalse(GujaratSeedData.isValidIfsc("INVALID123"))
    }

    @Test
    fun `masking, sha256, rbac, and whatsapp personalization work`() {
        assertEquals("XXXX-XXXX-9012", CryptoManager.maskAadhaar("123456789012"))
        assertEquals("XXXXXX234F", CryptoManager.maskPan("ABCDE1234F"))
        assertEquals("XXXXXXXX7890", CryptoManager.maskAccount("123456787890"))
        assertEquals(64, CryptoManager.sha256("1234").length)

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
    }
}
