package com.example.data.export

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Xml
import com.example.core.location.LocationHelper
import com.example.core.security.CryptoManager
import com.example.data.local.FarmerEntity
import com.example.data.local.FarmerPlotEntity
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class ExportColumn(val header: String, val isSensitive: Boolean = false) {
    FARMER_CODE("Farmer ID"),
    FULL_NAME("Farmer Full Name"),
    FATHER_NAME("Father's Name"),
    SURNAME("Surname"),
    MOBILE("Mobile Number"),
    ALTERNATE_MOBILE("Alternate Mobile"),
    WHATSAPP("WhatsApp Number"),
    GENDER("Gender"),
    DOB("Date of Birth"),
    ADDRESS("Address"),
    VILLAGE("Village"),
    TALUKA("Taluka"),
    DISTRICT("District"),
    PIN_CODE("PIN Code"),
    REGISTRATION_DATE("Registration Date"),
    ACCOUNT_HOLDER("Account Holder Name"),
    BANK_ACCOUNT("Bank Account No.", isSensitive = true),
    IFSC_CODE("IFSC Code"),
    BANK_NAME("Bank Name"),
    BRANCH_NAME("Branch Name"),
    ACCOUNT_TYPE("Account Type"),
    AADHAAR_NUMBER("Aadhaar Number", isSensitive = true),
    PAN_NUMBER("PAN Number", isSensitive = true),
    LAND_PLOTS_CROPS("Land Plots, Crops & GPS"),
    CUSTOM_FIELDS("Custom Fields"),
    STATUS("Status"),
    LAST_UPDATED("Last Updated"),
    NOTES("Notes")
}

data class TabularDataset(
    val headers: List<String>,
    val rows: List<List<String>>
)

object XlsxEngine {

    const val XLSX_MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun exportFarmersToXlsx(
        context: Context,
        farmers: List<FarmerEntity>,
        columns: List<ExportColumn>,
        includeUnmaskedSensitive: Boolean,
        fileNamePrefix: String = "Krushidhan_Farmers",
        plotsByFarmerId: Map<String, List<FarmerPlotEntity>> = emptyMap()
    ): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "${fileNamePrefix}_$stamp.xlsx")

        val dateFormat = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US)
        val headers = listOf("Sr. No.") + columns.map { it.header }

        val dataRows = farmers.mapIndexed { index, farmer ->
            val farmerPlots = plotsByFarmerId[farmer.id].orEmpty()
            val values = columns.map { col ->
                when (col) {
                    ExportColumn.FARMER_CODE -> farmer.farmerCode
                    ExportColumn.FULL_NAME -> farmer.fullName
                    ExportColumn.FATHER_NAME -> farmer.fatherName
                    ExportColumn.SURNAME -> farmer.surname
                    ExportColumn.MOBILE -> farmer.mobile
                    ExportColumn.ALTERNATE_MOBILE -> farmer.alternateMobile
                    ExportColumn.WHATSAPP -> farmer.whatsappNumber
                    ExportColumn.GENDER -> farmer.gender
                    ExportColumn.DOB -> farmer.dob
                    ExportColumn.ADDRESS -> farmer.address
                    ExportColumn.VILLAGE -> farmer.village
                    ExportColumn.TALUKA -> farmer.taluka
                    ExportColumn.DISTRICT -> farmer.district
                    ExportColumn.PIN_CODE -> farmer.pinCode
                    ExportColumn.REGISTRATION_DATE -> farmer.registrationDate
                    ExportColumn.ACCOUNT_HOLDER -> farmer.accountHolderName
                    ExportColumn.BANK_ACCOUNT -> if (includeUnmaskedSensitive) {
                        CryptoManager.decryptText(farmer.bankAccountEncrypted).ifBlank { farmer.bankAccountMasked }
                    } else {
                        farmer.bankAccountMasked
                    }
                    ExportColumn.IFSC_CODE -> farmer.ifscCode
                    ExportColumn.BANK_NAME -> farmer.bankName
                    ExportColumn.BRANCH_NAME -> farmer.branchName
                    ExportColumn.ACCOUNT_TYPE -> farmer.accountType
                    ExportColumn.AADHAAR_NUMBER -> if (includeUnmaskedSensitive) {
                        CryptoManager.decryptText(farmer.aadhaarEncrypted).ifBlank { farmer.aadhaarMasked }
                    } else {
                        farmer.aadhaarMasked
                    }
                    ExportColumn.PAN_NUMBER -> if (includeUnmaskedSensitive) {
                        CryptoManager.decryptText(farmer.panEncrypted).ifBlank { farmer.panMasked }
                    } else {
                        farmer.panMasked
                    }
                    ExportColumn.LAND_PLOTS_CROPS -> formatPlotsSummary(farmerPlots)
                    ExportColumn.CUSTOM_FIELDS -> formatCustomFields(farmer.customFieldsJson)
                    ExportColumn.STATUS -> if (farmer.archived) "Archived" else if (farmer.active) "Active" else "Inactive"
                    ExportColumn.LAST_UPDATED -> dateFormat.format(Date(farmer.updatedAtMillis))
                    ExportColumn.NOTES -> farmer.notes
                }
            }
            listOf((index + 1).toString()) + values
        }

        val footerRow = MutableList(headers.size) { "" }.apply {
            this[0] = "TOTAL"
            if (size > 1) this[1] = "Total Farmers: ${farmers.size}"
        }

        writeWorkbook(
            outFile = outFile,
            sheetName = "Farmers",
            headers = headers,
            rows = dataRows,
            footerRow = footerRow
        )
        return outFile
    }

    fun formatPlotsSummary(plots: List<FarmerPlotEntity>): String {
        if (plots.isEmpty()) return ""
        return plots.joinToString("; ") { p ->
            val survey = if (p.surveyNumber.isNotBlank()) " [Survey ${p.surveyNumber}]" else ""
            val area = if (p.areaValue > 0.0) ", ${p.areaValue} ${p.areaUnit}" else ""
            val coords = LocationHelper.formatCoordinates(p.latitude, p.longitude)
            "${p.plotName}$survey: ${p.cropName} (${p.season}$area, ${p.irrigationType}, GPS $coords)"
        }
    }

    fun summarizePlotsByCrop(
        farmers: List<FarmerEntity>,
        plots: List<FarmerPlotEntity>
    ): List<List<String>> {
        if (plots.isEmpty()) return emptyList()
        val farmerMap = farmers.associateBy { it.id }
        return plots.groupBy { it.cropName.trim().ifBlank { "Unspecified Crop" } }
            .entries
            .sortedByDescending { it.value.size }
            .map { (crop, cropPlots) ->
                val areaByUnit = cropPlots
                    .filter { it.areaValue > 0.0 }
                    .groupBy { it.areaUnit.ifBlank { "Vigha" } }
                    .entries
                    .joinToString(" + ") { (unit, unitPlots) ->
                        val total = unitPlots.sumOf { it.areaValue }
                        String.format(Locale.US, "%.1f %s", total, unit)
                    }
                    .ifBlank { "-" }
                val villages = cropPlots.mapNotNull { plot ->
                    farmerMap[plot.farmerId]?.village?.trim()?.takeIf { it.isNotEmpty() }
                }.distinct().take(3).joinToString(", ").ifBlank { "-" }
                listOf(crop, cropPlots.size.toString(), areaByUnit, villages)
            }
    }

    fun formatCustomFields(rawJson: String): String {
        if (rawJson.isBlank() || rawJson == "{}") return ""
        return try {
            val obj = JSONObject(rawJson)
            val keys = obj.keys().asSequence().toList()
            keys.mapNotNull { key ->
                val v = obj.optString(key).trim()
                if (v.isNotEmpty()) "$key: $v" else null
            }.joinToString("; ")
        } catch (_: Exception) {
            ""
        }
    }

    fun saveFileToDownloads(
        context: Context,
        sourceFile: File,
        mimeType: String = XLSX_MIME_TYPE
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Krushidhan")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: return null
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (_: Exception) {
            null
        }
    }

    fun copyFileToUri(context: Context, sourceFile: File, targetUri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } != null
        } catch (_: Exception) {
            false
        }
    }

    fun exportTableToXlsx(
        context: Context,
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>,
        fileNamePrefix: String,
        footerSummary: String = ""
    ): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "${fileNamePrefix}_$stamp.xlsx")
        val footer = if (footerSummary.isNotBlank()) {
            MutableList(headers.size) { "" }.apply { this[0] = footerSummary }
        } else null
        writeWorkbook(outFile, sheetName, headers, rows, footer)
        return outFile
    }

    private fun writeWorkbook(
        outFile: File,
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>,
        footerRow: List<String>?
    ) {
        val allRows = buildList {
            add(headers)
            addAll(rows)
            if (footerRow != null) add(footerRow)
        }
        val colWidths = IntArray(headers.size) { colIdx ->
            val maxChars = allRows.maxOfOrNull { r ->
                val cell = r.getOrElse(colIdx) { "" }
                cell.length + (cell.count { it.code > 127 } / 3)
            } ?: 10
            (maxChars + 4).coerceIn(10, 48)
        }

        ZipOutputStream(outFile.outputStream().buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(CONTENT_TYPES_XML.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(ROOT_RELS_XML.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/workbook.xml"))
            val safeSheet = escapeXml(sheetName.take(31).ifBlank { "Sheet1" })
            zip.write(workbookXml(safeSheet).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
            zip.write(WORKBOOK_RELS_XML.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/styles.xml"))
            zip.write(STYLES_XML.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            val sheetXml = buildSheetXml(headers, rows, footerRow, colWidths)
            zip.write(sheetXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }

    private fun buildSheetXml(
        headers: List<String>,
        rows: List<List<String>>,
        footerRow: List<String>?,
        colWidths: IntArray
    ): String {
        val sb = StringBuilder(32768)
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.append("<cols>")
        colWidths.forEachIndexed { idx, w ->
            val colNum = idx + 1
            sb.append("""<col min="$colNum" max="$colNum" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        // Header row (style 1: dark green fill, bold white text)
        sb.append("""<row r="1" ht="24" customHeight="1">""")
        headers.forEachIndexed { cIdx, h ->
            val ref = "${colLetter(cIdx)}1"
            sb.append("""<c r="$ref" s="1" t="inlineStr"><is><t>${escapeXml(h)}</t></is></c>""")
        }
        sb.append("</row>")

        // Data rows (style 2: bordered cell)
        rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 2
            sb.append("""<row r="$rowNum">""")
            for (cIdx in headers.indices) {
                val value = row.getOrElse(cIdx) { "" }
                val ref = "${colLetter(cIdx)}$rowNum"
                if (cIdx == 0 && value.all { it.isDigit() } && value.isNotEmpty()) {
                    sb.append("""<c r="$ref" s="2"><v>$value</v></c>""")
                } else {
                    sb.append("""<c r="$ref" s="2" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }

        // Optional summary footer row (style 3: light green bold summary)
        if (footerRow != null) {
            val rowNum = rows.size + 2
            sb.append("""<row r="$rowNum" ht="22" customHeight="1">""")
            for (cIdx in headers.indices) {
                val value = footerRow.getOrElse(cIdx) { "" }
                val ref = "${colLetter(cIdx)}$rowNum"
                sb.append("""<c r="$ref" s="3" t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>""")
            }
            sb.append("</row>")
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    fun parseSpreadsheetUri(context: Context, uri: Uri): Result<TabularDataset> {
        return try {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val name = uri.lastPathSegment.orEmpty().lowercase()
            val isXlsx = mime.contains("spreadsheetml") || name.endsWith(".xlsx")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                if (isXlsx) {
                    Result.success(parseXlsxStream(stream))
                } else {
                    Result.success(parseCsvStream(stream))
                }
            } ?: Result.failure(IllegalArgumentException("Unable to open selected file."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseCsvStream(stream: InputStream): TabularDataset {
        val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
        val lines = mutableListOf<List<String>>()
        var firstLine = true
        val content = reader.readText().let {
            if (it.startsWith("\uFEFF")) it.substring(1) else it
        }
        var cur = StringBuilder()
        var row = mutableListOf<String>()
        var inQuotes = false
        var i = 0
        while (i < content.length) {
            val ch = content[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < content.length && content[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    row.add(cur.toString().trim())
                    cur = StringBuilder()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < content.length && content[i + 1] == '\n') i++
                    row.add(cur.toString().trim())
                    if (row.any { it.isNotEmpty() }) lines.add(row)
                    row = mutableListOf()
                    cur = StringBuilder()
                }
                else -> cur.append(ch)
            }
            i++
        }
        if (cur.isNotEmpty() || row.isNotEmpty()) {
            row.add(cur.toString().trim())
            if (row.any { it.isNotEmpty() }) lines.add(row)
        }
        if (lines.isEmpty()) return TabularDataset(emptyList(), emptyList())
        val headers = lines.first()
        val body = lines.drop(1)
        return TabularDataset(headers, body)
    }

    private fun parseXlsxStream(stream: InputStream): TabularDataset {
        val sharedStrings = mutableListOf<String>()
        var sheetBytes: ByteArray? = null

        ZipInputStream(stream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when {
                    entry.name == "xl/sharedStrings.xml" -> {
                        sharedStrings.addAll(parseSharedStrings(zip.readBytes()))
                    }
                    entry.name == "xl/worksheets/sheet1.xml" || (sheetBytes == null && entry.name.startsWith("xl/worksheets/sheet") && entry.name.endsWith(".xml")) -> {
                        sheetBytes = zip.readBytes()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val bytes = sheetBytes ?: return TabularDataset(emptyList(), emptyList())
        val rows = parseSheetRows(bytes, sharedStrings)
        if (rows.isEmpty()) return TabularDataset(emptyList(), emptyList())
        val headers = rows.first()
        val body = rows.drop(1).filter { r -> r.any { it.isNotBlank() } }
        return TabularDataset(headers, body)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var inSi = false
        var inT = false
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        inSi = true
                        sb.setLength(0)
                    } else if (inSi && parser.name == "t") {
                        inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT) sb.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "t") inT = false
                    else if (parser.name == "si") {
                        list.add(sb.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseSheetRows(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val allRows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")

        var currentRow = mutableMapOf<Int, String>()
        var currentColIdx = 0
        var cellType = ""
        var inV = false
        var inT = false
        val textBuf = StringBuilder()
        var maxCols = 0

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableMapOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        currentColIdx = if (ref.isNotEmpty()) colRefToIndex(ref) else currentRow.size
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        textBuf.setLength(0)
                    }
                    "v" -> {
                        inV = true
                        textBuf.setLength(0)
                    }
                    "t" -> {
                        inT = true
                        textBuf.setLength(0)
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inV || inT) textBuf.append(parser.text)
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> {
                        inV = false
                        val raw = textBuf.toString()
                        val resolved = if (cellType == "s") {
                            raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: ""
                        } else raw.trim()
                        currentRow[currentColIdx] = resolved
                    }
                    "t" -> {
                        inT = false
                        if (cellType == "inlineStr") {
                            currentRow[currentColIdx] = textBuf.toString().trim()
                        }
                    }
                    "row" -> {
                        if (currentRow.isNotEmpty()) {
                            val rowMax = (currentRow.keys.maxOrNull() ?: 0) + 1
                            if (rowMax > maxCols) maxCols = rowMax
                            val list = MutableList(rowMax) { idx -> currentRow[idx].orEmpty() }
                            allRows.add(list)
                        }
                    }
                }
            }
            event = parser.next()
        }
        return allRows.map { r ->
            if (r.size < maxCols) r + List(maxCols - r.size) { "" } else r
        }
    }

    private fun colRefToIndex(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch.isLetter()) {
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else break
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = n / 26 - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun workbookXml(sheetName: String) = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="$sheetName" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF14452F"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF14452F"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD7F0E1"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD0D7D2"/></left>
      <right style="thin"><color rgb="FFD0D7D2"/></right>
      <top style="thin"><color rgb="FFD0D7D2"/></top>
      <bottom style="thin"><color rgb="FFD0D7D2"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""
}
