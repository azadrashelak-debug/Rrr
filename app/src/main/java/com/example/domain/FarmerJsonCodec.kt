package com.example.domain

import com.example.data.FarmerColumn
import com.example.data.FarmerRecord
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class SkippedDuplicate(
    val index: Int,
    val name: String,
    val nid: String,
    val record: FarmerRecord
)

data class DuplicateNidCount(
    val nid: String,
    val count: Int
)

data class RestorePreview(
    val allRecords: List<FarmerRecord>,
    val uniqueRecords: List<FarmerRecord>,
    val skippedDuplicates: List<SkippedDuplicate>,
    val duplicateNidCounts: List<DuplicateNidCount>,
    val matchedExistingCount: Int,
    val emptyNidCount: Int,
    val merge: Boolean
) {
    val totalCount: Int get() = allRecords.size
    val uniqueCount: Int get() = uniqueRecords.size
    val duplicateSkippedCount: Int get() = skippedDuplicates.size
}

sealed interface JsonParseResult {
    data class Success(val preview: RestorePreview) : JsonParseResult
    data object InvalidJson : JsonParseResult
    data object MissingRecordsArray : JsonParseResult
}

object FarmerJsonCodec {
    private val knownKeys: Set<String> = buildSet {
        add("selected")
        add("checked")
        FarmerColumn.KEY_FALLBACKS.values.forEach { addAll(it) }
    }

    fun exportBackupJson(records: List<FarmerRecord>): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val array = JSONArray()
        for (rec in records) {
            val obj = runCatching {
                if (rec.extraJson.isNotBlank() && rec.extraJson != "{}") JSONObject(rec.extraJson) else JSONObject()
            }.getOrDefault(JSONObject())

            obj.put("selected", rec.selected)
            obj.put("farmerName", rec.farmerName)
            obj.put("fatherName", rec.fatherName)
            obj.put("motherName", rec.motherName)
            obj.put("dob", rec.dob)
            obj.put("village", rec.village)
            obj.put("union", rec.union)
            obj.put("nid", rec.nid)
            obj.put("mobile", rec.mobile)
            obj.put("landSize", rec.landSize)
            obj.put("fertilizerQty", rec.fertilizerQty)
            obj.put("dealerDate", rec.dealerDate)
            array.put(obj)
        }

        val root = JSONObject().apply {
            put("app", "smart_uaeo_records")
            put("version", 1)
            put("exportedAt", isoFormat.format(Date()))
            put("records", array)
        }
        return root.toString(2)
    }

    fun buildRestorePreview(
        jsonText: String,
        existingRecords: List<FarmerRecord>,
        merge: Boolean
    ): JsonParseResult {
        val trimmed = jsonText.trim()
        val recordsArray: JSONArray = try {
            when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("records") ?: return JsonParseResult.MissingRecordsArray
                }
                else -> return JsonParseResult.InvalidJson
            }
        } catch (_: JSONException) {
            return JsonParseResult.InvalidJson
        }

        val cleaned = mutableListOf<FarmerRecord>()
        for (i in 0 until recordsArray.length()) {
            val obj = recordsArray.optJSONObject(i) ?: continue
            cleaned.add(parseRecordObject(obj))
        }

        val existingNids = existingRecords
            .map { it.normalizedNid() }
            .filter { it.isNotEmpty() }
            .toSet()

        val counts = linkedMapOf<String, Int>()
        var matched = 0
        var emptyNid = 0

        for (rec in cleaned) {
            val nid = rec.normalizedNid()
            if (nid.isEmpty()) {
                emptyNid++
                continue
            }
            counts[nid] = (counts[nid] ?: 0) + 1
            if (nid in existingNids) matched++
        }

        val duplicateNidCounts = counts.entries
            .filter { it.value > 1 }
            .map { DuplicateNidCount(it.key, it.value) }

        val (uniqueRecords, skippedDuplicates) = splitUniqueByNid(cleaned)

        return JsonParseResult.Success(
            RestorePreview(
                allRecords = cleaned,
                uniqueRecords = uniqueRecords,
                skippedDuplicates = skippedDuplicates,
                duplicateNidCounts = duplicateNidCounts,
                matchedExistingCount = matched,
                emptyNidCount = emptyNid,
                merge = merge
            )
        )
    }

    fun splitUniqueByNid(records: List<FarmerRecord>): Pair<List<FarmerRecord>, List<SkippedDuplicate>> {
        val seen = mutableSetOf<String>()
        val uniqueRecords = mutableListOf<FarmerRecord>()
        val skippedDuplicates = mutableListOf<SkippedDuplicate>()

        for (rec in records) {
            val nid = rec.normalizedNid()
            if (nid.isEmpty()) {
                uniqueRecords.add(rec)
                continue
            }
            if (nid in seen) {
                skippedDuplicates.add(
                    SkippedDuplicate(
                        index = skippedDuplicates.size + 1,
                        name = rec.displayName(),
                        nid = nid,
                        record = rec
                    )
                )
                continue
            }
            seen.add(nid)
            uniqueRecords.add(rec)
        }
        return uniqueRecords to skippedDuplicates
    }

    private fun parseRecordObject(obj: JSONObject): FarmerRecord {
        fun readField(key: String): String {
            val candidates = FarmerColumn.KEY_FALLBACKS[key] ?: listOf(key)
            for (k in candidates) {
                if (obj.has(k) && !obj.isNull(k)) {
                    val value = obj.opt(k)?.toString()?.trim().orEmpty()
                    if (value.isNotEmpty()) return value
                }
            }
            return ""
        }

        val extra = JSONObject()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (k !in knownKeys && !obj.isNull(k)) {
                extra.put(k, obj.opt(k))
            }
        }

        val isSelected = when {
            obj.has("selected") -> obj.optBoolean("selected", true)
            obj.has("checked") -> obj.optBoolean("checked", true)
            else -> true
        }

        return FarmerRecord(
            selected = isSelected,
            farmerName = readField("farmerName"),
            fatherName = readField("fatherName"),
            motherName = readField("motherName"),
            dob = readField("dob"),
            village = readField("village"),
            union = readField("union"),
            nid = readField("nid").replace(Regex("\\s+"), "").trim(),
            mobile = readField("mobile").replace(Regex("\\s+"), "").trim(),
            landSize = readField("landSize"),
            fertilizerQty = readField("fertilizerQty"),
            dealerDate = readField("dealerDate"),
            extraJson = extra.toString()
        )
    }

    fun defaultBackupFilename(): String {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "records_backup_$date.json"
    }
}
