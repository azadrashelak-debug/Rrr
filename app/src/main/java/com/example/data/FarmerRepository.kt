package com.example.data

import kotlinx.coroutines.flow.Flow

class FarmerRepository(private val dao: FarmerDao) {
    val allRecords: Flow<List<FarmerRecord>> = dao.observeAll()

    suspend fun getAllSnapshot(): List<FarmerRecord> = dao.getAll()

    suspend fun save(record: FarmerRecord) {
        val cleaned = record.copy(
            farmerName = record.farmerName.trim(),
            fatherName = record.fatherName.trim(),
            motherName = record.motherName.trim(),
            dob = record.dob.trim(),
            nid = record.nid.replace(Regex("\\s+"), "").trim(),
            village = record.village.trim(),
            union = record.union.trim(),
            mobile = record.mobile.replace(Regex("\\s+"), "").trim(),
            landSize = record.landSize.trim(),
            fertilizerQty = record.fertilizerQty.trim(),
            dealerDate = record.dealerDate.trim(),
            updatedAt = System.currentTimeMillis()
        )
        if (cleaned.id == 0L) {
            dao.insert(cleaned.copy(createdAt = System.currentTimeMillis()))
        } else {
            dao.update(cleaned)
        }
    }

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun setSelected(id: Long, selected: Boolean) = dao.setSelected(id, selected)

    suspend fun setAllSelected(selected: Boolean) = dao.setAllSelected(selected)

    suspend fun restoreRecords(records: List<FarmerRecord>, merge: Boolean) {
        if (merge) {
            dao.upsertMerged(records)
        } else {
            dao.replaceAll(records)
        }
    }
}
