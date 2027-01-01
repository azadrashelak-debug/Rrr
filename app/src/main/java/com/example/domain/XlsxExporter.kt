package com.example.domain

import com.example.data.FarmerColumn
import com.example.data.FarmerRecord
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.min

/**
 * Pure-Kotlin OOXML (.xlsx) generator with zero heavy dependencies.
 * Preserves Bengali headers, styles the header row, calculates column widths,
 * and forces text format (@) on NID, Mobile, and DOB columns so Excel never
 * truncates leading zeros or switches to scientific notation.
 */
object XlsxExporter {
    const val DEFAULT_FILENAME = "কৃষক_তালিকা.xlsx"
    const val MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun writeXlsx(
        outputStream: OutputStream,
        records: List<FarmerRecord>,
        columns: List<FarmerColumn>
    ) {
        val activeCols = columns.ifEmpty { FarmerColumn.entries }
        val zip = ZipOutputStream(outputStream)
        zip.use { zos ->
            putEntry(zos, "[Content_Types].xml", contentTypesXml())
            putEntry(zos, "_rels/.rels", rootRelsXml())
            putEntry(zos, "xl/workbook.xml", workbookXml())
            putEntry(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            putEntry(zos, "xl/styles.xml", stylesXml())
            putEntry(zos, "xl/worksheets/sheet1.xml", worksheetXml(records, activeCols))
        }
    }

    private fun putEntry(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun contentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun rootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun workbookXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                  xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="Farmers" sheetId="1" r:id="rId1"/>
          </sheets>
        </workbook>
    """.trimIndent()

    private fun workbookRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    /**
     * Style indices:
     * 0 = Default cell
     * 1 = Header row (deep emerald #1B5E3C background, bold white text)
     * 2 = Text cell (@ format, numFmtId=49) for NID, Mobile, DOB
     */
    private fun stylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <fonts count="2">
            <font><sz val="11"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
          </fonts>
          <fills count="3">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF1B5E3C"/><bgColor indexed="64"/></patternFill></fill>
          </fills>
          <borders count="2">
            <border><left/><right/><top/><bottom/><diagonal/></border>
            <border>
              <left style="thin"><color rgb="FFDDE4DA"/></left>
              <right style="thin"><color rgb="FFDDE4DA"/></right>
              <top style="thin"><color rgb="FFDDE4DA"/></top>
              <bottom style="thin"><color rgb="FFDDE4DA"/></bottom>
              <diagonal/>
            </border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="3">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
            <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
              <alignment vertical="center" wrapText="1"/>
            </xf>
            <xf numFmtId="49" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
          </cellXfs>
        </styleSheet>
    """.trimIndent()

    private fun worksheetXml(
        records: List<FarmerRecord>,
        columns: List<FarmerColumn>
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        // Auto-calculated column widths matching wch = min(maxLen + 4, 36)
        sb.append("<cols>")
        columns.forEachIndexed { colIdx, col ->
            var maxLen = col.label.length.coerceAtLeast(8)
            for (rec in records) {
                val len = rec.fieldValue(col).length
                if (len > maxLen) maxLen = len
            }
            val width = min(maxLen + 4, 36)
            val oneBased = colIdx + 1
            sb.append("""<col min="$oneBased" max="$oneBased" width="$width" customWidth="1"/>""")
        }
        sb.append("</cols>")

        sb.append("<sheetData>")

        // Header row (row 1)
        sb.append("""<row r="1" ht="24" customHeight="1">""")
        columns.forEachIndexed { colIdx, col ->
            val ref = "${columnLetter(colIdx)}1"
            sb.append("""<c r="$ref" t="inlineStr" s="1"><is><t xml:space="preserve">${escapeXml(col.label)}</t></is></c>""")
        }
        sb.append("</row>")

        // Data rows
        records.forEachIndexed { rowIdx, rec ->
            val excelRow = rowIdx + 2
            sb.append("""<row r="$excelRow">""")
            columns.forEachIndexed { colIdx, col ->
                val ref = "${columnLetter(colIdx)}$excelRow"
                val value = rec.fieldValue(col)
                val styleId = if (col.isTextFormatted) 2 else 0
                sb.append("""<c r="$ref" t="inlineStr" s="$styleId"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>""")
            }
            sb.append("</row>")
        }

        sb.append("</sheetData>")
        sb.append("</worksheet>")
        return sb.toString()
    }

    internal fun columnLetter(zeroBasedIndex: Int): String {
        var index = zeroBasedIndex
        val result = StringBuilder()
        while (index >= 0) {
            result.insert(0, ('A'.code + (index % 26)).toChar())
            index = (index / 26) - 1
        }
        return result.toString()
    }

    private fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    // Strip illegal XML 1.0 control characters
                    if (ch == '\t' || ch == '\n' || ch == '\r' || ch.code >= 0x20) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }
}
