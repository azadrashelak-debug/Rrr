package com.example

import com.example.data.FarmerColumn
import com.example.data.FarmerRecord
import com.example.domain.FarmerJsonCodec
import com.example.domain.JsonParseResult
import com.example.domain.NidOcrParser
import com.example.domain.XlsxExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
class SmartUaeoDomainTest {

    @Test
    fun parseBengaliNidSampleExtractsAllFiveFields() {
        val parsed = NidOcrParser.parse(NidOcrParser.SAMPLE_NID_TEXT)
        assertEquals("মোঃ রফিকুল ইসলাম", parsed.farmerName)
        assertEquals("মৃত আব্দুল করিম", parsed.fatherName)
        assertEquals("মোছাঃ আমেনা বেগম", parsed.motherName)
        assertEquals("15 মে 1985", parsed.dob)
        assertEquals("51234567890123456", parsed.nid)
    }

    @Test
    fun parseEnglishNidWithNextLineFallback() {
        val raw = """
            Name: Karim Mia
            Father's Name:
            Abdul Jabbar
            Mother's Name: Fatema Begum
            Date of Birth: 04 Jan 1990
            NID No: 123 456 7890
        """.trimIndent()
        val parsed = NidOcrParser.parse(raw)
        assertEquals("Karim Mia", parsed.farmerName)
        assertEquals("Abdul Jabbar", parsed.fatherName)
        assertEquals("Fatema Begum", parsed.motherName)
        assertEquals("04 Jan 1990", parsed.dob)
        assertEquals("1234567890", parsed.nid)
    }

    @Test
    fun jsonCodecExportsAndDetectsDuplicatesWithKeyFallbacks() {
        val existing = listOf(
            FarmerRecord(id = 1, farmerName = "রহিম", nid = "19851234567890123")
        )
        val rawJson = """
            {
              "records": [
                { "name": "রহিম উদ্দিন", "nid_no": "1985 1234567890123", "phone": "01711000001", "customTag": "A1" },
                { "farmerName": "করিম", "nid": "19851234567890123", "mobile": "01711000002" },
                { "farmerName": "সালমা", "nid": "", "village": "উত্তরপাড়া" }
              ]
            }
        """.trimIndent()

        val res = FarmerJsonCodec.buildRestorePreview(rawJson, existing, merge = true)
        assertTrue(res is JsonParseResult.Success)
        val preview = (res as JsonParseResult.Success).preview

        assertEquals(3, preview.totalCount)
        assertEquals(2, preview.uniqueCount)
        assertEquals(1, preview.duplicateSkippedCount)
        assertEquals(2, preview.matchedExistingCount)
        assertEquals(1, preview.emptyNidCount)
        assertEquals("করিম", preview.skippedDuplicates.first().name)
        assertEquals("19851234567890123", preview.duplicateNidCounts.first().nid)
        assertEquals(2, preview.duplicateNidCounts.first().count)

        val reExported = FarmerJsonCodec.exportBackupJson(preview.uniqueRecords)
        assertTrue(reExported.contains("\"app\": \"smart_uaeo_records\""))
        assertTrue(reExported.contains("\"customTag\": \"A1\""))
    }

    @Test
    fun jsonCodecHandlesInvalidAndMissingRecords() {
        assertEquals(
            JsonParseResult.InvalidJson,
            FarmerJsonCodec.buildRestorePreview("not-json", emptyList(), true)
        )
        assertEquals(
            JsonParseResult.MissingRecordsArray,
            FarmerJsonCodec.buildRestorePreview("""{"foo": "bar"}""", emptyList(), true)
        )
    }

    @Test
    fun xlsxExporterProducesValidWorkbookWithTextFormattedNidAndMobile() {
        val records = listOf(
            FarmerRecord(
                id = 1,
                farmerName = "আলী হোসেন & ব্রাদার্স",
                fatherName = "আবুল",
                motherName = "জহুরা",
                dob = "15/05/1985",
                village = "শ্যামপুর",
                union = "সদর",
                nid = "01985123456789012",
                mobile = "01712345678",
                landSize = "2 বিঘা",
                fertilizerQty = "50 কেজি",
                dealerDate = "২০২৬-১২-০১"
            )
        )
        val out = ByteArrayOutputStream()
        XlsxExporter.writeXlsx(out, records, FarmerColumn.entries)

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }

        assertTrue("[Content_Types].xml" in entries)
        assertTrue("xl/workbook.xml" in entries)
        assertTrue("xl/styles.xml" in entries)
        assertTrue("xl/worksheets/sheet1.xml" in entries)

        val workbook = entries["xl/workbook.xml"]!!
        assertTrue(workbook.contains("""sheet name="Farmers""""))

        val styles = entries["xl/styles.xml"]!!
        assertTrue(styles.contains("""numFmtId="49""""))

        val sheet = entries["xl/worksheets/sheet1.xml"]!!
        assertTrue(sheet.contains("কৃষকের নাম"))
        assertTrue(sheet.contains("আলী হোসেন &amp; ব্রাদার্স"))
        // Column G (NID) and H (Mobile) must use text style s="2"
        assertTrue(sheet.contains("""<c r="G2" t="inlineStr" s="2">"""))
        assertTrue(sheet.contains("""<c r="H2" t="inlineStr" s="2">"""))
        assertTrue(sheet.contains("01985123456789012"))
        assertTrue(sheet.contains("01712345678"))
    }
}
