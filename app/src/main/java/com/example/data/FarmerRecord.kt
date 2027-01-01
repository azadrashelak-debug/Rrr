package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.R

/**
 * Canonical column definitions mirroring smart_uaeo_records_v1.
 */
enum class FarmerColumn(
    val key: String,
    val label: String,
    val labelRes: Int,
    val isTextFormatted: Boolean = false
) {
    FARMER_NAME("farmerName", "কৃষকের নাম", R.string.col_farmer_name),
    FATHER_NAME("fatherName", "পিতার নাম", R.string.col_father_name),
    MOTHER_NAME("motherName", "মাতার নাম", R.string.col_mother_name),
    DOB("dob", "জন্ম তারিখ", R.string.col_dob, isTextFormatted = true),
    VILLAGE("village", "গ্রাম", R.string.col_village),
    UNION("union", "ইউনিয়ন", R.string.col_union),
    NID("nid", "NID নম্বর", R.string.col_nid, isTextFormatted = true),
    MOBILE("mobile", "মোবাইল", R.string.col_mobile, isTextFormatted = true),
    LAND_SIZE("landSize", "জমির পরিমাণ", R.string.col_land_size),
    FERTILIZER_QTY("fertilizerQty", "সারের পরিমাণ", R.string.col_fertilizer_qty),
    DEALER_DATE("dealerDate", "ডিলার/তারিখ", R.string.col_dealer_date);

    companion object {
        val KEY_FALLBACKS: Map<String, List<String>> = mapOf(
            "farmerName" to listOf("farmerName", "name", "farmer_name"),
            "fatherName" to listOf("fatherName", "father_name"),
            "motherName" to listOf("motherName", "mother_name", "mothersName"),
            "dob" to listOf("dob", "birthDate", "birth_date", "dateOfBirth", "date_of_birth"),
            "village" to listOf("village", "gram"),
            "union" to listOf("union", "union_name"),
            "nid" to listOf("nid", "nidNumber", "nid_no", "code"),
            "mobile" to listOf("mobile", "phone", "mobile_no"),
            "landSize" to listOf("landSize", "land_size", "land"),
            "fertilizerQty" to listOf("fertilizerQty", "fertilizer_qty", "fertilizer"),
            "dealerDate" to listOf("dealerDate", "dealer_date", "date")
        )
    }
}

@Entity(tableName = "farmer_records")
data class FarmerRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val selected: Boolean = true,
    val farmerName: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val dob: String = "",
    val village: String = "",
    val union: String = "",
    val nid: String = "",
    val mobile: String = "",
    val landSize: String = "",
    val fertilizerQty: String = "",
    val dealerDate: String = "",
    /** Preserves unknown keys from imported JSON backups during merge/export. */
    val extraJson: String = "{}",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun normalizedNid(): String = nid.replace(Regex("\\s+"), "").trim()

    fun displayName(): String = farmerName.trim().ifEmpty { "নামহীন" }

    fun fieldValue(column: FarmerColumn): String = when (column) {
        FarmerColumn.FARMER_NAME -> farmerName
        FarmerColumn.FATHER_NAME -> fatherName
        FarmerColumn.MOTHER_NAME -> motherName
        FarmerColumn.DOB -> dob
        FarmerColumn.VILLAGE -> village
        FarmerColumn.UNION -> union
        FarmerColumn.NID -> nid
        FarmerColumn.MOBILE -> mobile
        FarmerColumn.LAND_SIZE -> landSize
        FarmerColumn.FERTILIZER_QTY -> fertilizerQty
        FarmerColumn.DEALER_DATE -> dealerDate
    }

    fun matchesQuery(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return farmerName.lowercase().contains(q) ||
            fatherName.lowercase().contains(q) ||
            motherName.lowercase().contains(q) ||
            nid.replace(" ", "").lowercase().contains(q.replace(" ", "")) ||
            mobile.replace(" ", "").lowercase().contains(q.replace(" ", "")) ||
            village.lowercase().contains(q) ||
            union.lowercase().contains(q) ||
            dealerDate.lowercase().contains(q)
    }
}
