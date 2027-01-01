package com.example.domain

data class ParsedNidFields(
    val farmerName: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val dob: String = "",
    val nid: String = ""
) {
    fun hasAnyData(): Boolean =
        farmerName.isNotBlank() ||
            fatherName.isNotBlank() ||
            motherName.isNotBlank() ||
            dob.isNotBlank() ||
            nid.isNotBlank()
}

/**
 * Kotlin port of the Bengali/English NID OCR text parser from smart_uaeo_records_v1.
 */
object NidOcrParser {
    private val bnDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    private val leadingNoiseRegex = Regex("^[\\s:;|\\-–—•]+")
    private val multiSpaceRegex = Regex("\\s{2,}")

    private val dobPatterns = listOf(
        Regex(
            "(?:date\\s*of\\s*birth|dob|জন্ম\\s*তারিখ|জন্ম\\s*তথ্য|জন্ম)\\s*[:\\-]?\\s*([0-9]{1,2}[\\s./-](?:[0-9]{1,2}|[A-Za-z]{3,9}|জানুয়ারি|জানুয়ারি|জানু|ফেব্রুয়ারি|ফেব্রুয়ারি|ফেব্রু|মার্চ|এপ্রিল|মে|জুন|জুলাই|আগস্ট|আগষ্ট|সেপ্টেম্বর|অক্টোবর|নভেম্বর|ডিসেম্বর)[\\s./-][0-9]{2,4})",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            "\\b([0-9]{2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+[0-9]{4})\\b",
            RegexOption.IGNORE_CASE
        ),
        Regex("\\b([0-9]{2}[/-][0-9]{2}[/-][0-9]{4})\\b"),
        Regex("\\b([0-9]{4}[/-][0-9]{2}[/-][0-9]{2})\\b")
    )

    private val nidRegex = Regex(
        "(?:nid\\s*(?:no|number)?|জাতীয়\\s*পরিচয়\\s*পত্র|জাতীয়\\s*পরিচয়\\s*পত্র)?\\s*[:\\-]?\\s*\\b(\\d{17}|\\d{13}|\\d{3}\\s\\d{3}\\s\\d{4}|\\d{3}\\s\\d{3}\\s\\d{11}|\\d{10})\\b",
        RegexOption.IGNORE_CASE
    )

    private val motherLabelRegex = Regex(
        "(মাতা|মাতার\\s*নাম|মা|mother(?:'s)?\\s*name)",
        RegexOption.IGNORE_CASE
    )
    private val motherStripRegex = Regex(
        ".*?(মাতা|মাতার\\s*নাম|মা|mother(?:'s)?\\s*name)\\s*[:\\-]?\\s*",
        RegexOption.IGNORE_CASE
    )

    private val fatherLabelRegex = Regex(
        "(পিতা|পিতার\\s*নাম|বাবা|father(?:'s)?\\s*name)",
        RegexOption.IGNORE_CASE
    )
    private val fatherStripRegex = Regex(
        ".*?(পিতা|পিতার\\s*নাম|বাবা|father(?:'s)?\\s*name)\\s*[:\\-]?\\s*",
        RegexOption.IGNORE_CASE
    )

    private val farmerNameLabelRegex = Regex("^(নাম|name)\\s*[:\\-]", RegexOption.IGNORE_CASE)
    private val farmerNameStripRegex = Regex("^(নাম|name)\\s*[:\\-]?\\s*", RegexOption.IGNORE_CASE)

    fun normalizeDigits(input: String): String =
        buildString(input.length) {
            for (ch in input) {
                append(bnDigits[ch] ?: ch)
            }
        }

    fun normalizeNid(input: String): String =
        normalizeDigits(input).replace(Regex("\\s+"), "").trim()

    fun parse(rawText: String): ParsedNidFields {
        if (rawText.isBlank()) return ParsedNidFields()

        val lines = rawText
            .split(Regex("\\r?\\n"))
            .map { it.replace(leadingNoiseRegex, "").replace(multiSpaceRegex, " ").trim() }
            .filter { it.isNotEmpty() }

        val normalizedAll = normalizeDigits(rawText)

        var dob = ""
        for (pattern in dobPatterns) {
            val match = pattern.find(normalizedAll)
            val value = match?.groupValues?.getOrNull(1)?.trim()
            if (!value.isNullOrEmpty()) {
                dob = value
                break
            }
        }

        val nid = nidRegex.find(normalizedAll)
            ?.groupValues
            ?.getOrNull(1)
            ?.replace(Regex("\\s+"), "")
            ?.trim()
            .orEmpty()

        var farmerName = ""
        var fatherName = ""
        var motherName = ""

        for (i in lines.indices) {
            val line = lines[i]
            val nextLine = lines.getOrElse(i + 1) { "" }

            if (motherName.isEmpty() && motherLabelRegex.containsMatchIn(line)) {
                motherName = line.replace(motherStripRegex, "").trim().ifEmpty { nextLine }
            }
            if (fatherName.isEmpty() && fatherLabelRegex.containsMatchIn(line)) {
                fatherName = line.replace(fatherStripRegex, "").trim().ifEmpty { nextLine }
            }
            if (farmerName.isEmpty() && farmerNameLabelRegex.containsMatchIn(line)) {
                farmerName = line.replace(farmerNameStripRegex, "").trim().ifEmpty { nextLine }
            }
        }

        motherName = motherName.replace(farmerNameStripRegex, "").trim()
        fatherName = fatherName.replace(farmerNameStripRegex, "").trim()

        return ParsedNidFields(
            farmerName = farmerName,
            fatherName = fatherName,
            motherName = motherName,
            dob = dob,
            nid = nid
        )
    }

    const val SAMPLE_NID_TEXT = """জাতীয় পরিচয় পত্র
নাম: মোঃ রফিকুল ইসলাম
পিতা: মৃত আব্দুল করিম
মাতা: মোছাঃ আমেনা বেগম
জন্ম তারিখ: ১৫ মে ১৯৮৫
NID No: ৫১২ ৩৪৫ ৬৭৮৯০১২৩৪৫৬"""
}
