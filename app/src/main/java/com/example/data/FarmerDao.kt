package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmerDao {
    @Query("SELECT * FROM farmer_records ORDER BY id ASC")
    fun observeAll(): Flow<List<FarmerRecord>>

    @Query("SELECT * FROM farmer_records ORDER BY id ASC")
    suspend fun getAll(): List<FarmerRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: FarmerRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<FarmerRecord>)

    @Update
    suspend fun update(record: FarmerRecord)

    @Query("DELETE FROM farmer_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM farmer_records")
    suspend fun deleteAll()

    @Query("UPDATE farmer_records SET selected = :selected, updatedAt = :timestamp WHERE id = :id")
    suspend fun setSelected(id: Long, selected: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE farmer_records SET selected = :selected, updatedAt = :timestamp")
    suspend fun setAllSelected(selected: Boolean, timestamp: Long = System.currentTimeMillis())

    @Transaction
    suspend fun replaceAll(records: List<FarmerRecord>) {
        deleteAll()
        if (records.isNotEmpty()) {
            insertAll(records.map { it.copy(id = 0L) })
        }
    }

    @Transaction
    suspend fun upsertMerged(records: List<FarmerRecord>) {
        val existing = getAll()
        val byNid = mutableMapOf<String, FarmerRecord>()
        existing.forEach { rec ->
            val key = rec.normalizedNid()
            if (key.isNotEmpty()) byNid[key] = rec
        }
        val toInsert = mutableListOf<FarmerRecord>()
        val toUpdate = mutableListOf<FarmerRecord>()
        val now = System.currentTimeMillis()

        for (incoming in records) {
            val nidKey = incoming.normalizedNid()
            val match = if (nidKey.isNotEmpty()) byNid[nidKey] else null
            if (match != null) {
                val merged = match.copy(
                    selected = incoming.selected,
                    farmerName = incoming.farmerName.ifEmpty { match.farmerName },
                    fatherName = incoming.fatherName.ifEmpty { match.fatherName },
                    motherName = incoming.motherName.ifEmpty { match.motherName },
                    dob = incoming.dob.ifEmpty { match.dob },
                    village = incoming.village.ifEmpty { match.village },
                    union = incoming.union.ifEmpty { match.union },
                    nid = incoming.normalizedNid().ifEmpty { match.nid },
                    mobile = incoming.mobile.ifEmpty { match.mobile },
                    landSize = incoming.landSize.ifEmpty { match.landSize },
                    fertilizerQty = incoming.fertilizerQty.ifEmpty { match.fertilizerQty },
                    dealerDate = incoming.dealerDate.ifEmpty { match.dealerDate },
                    extraJson = if (incoming.extraJson != "{}") incoming.extraJson else match.extraJson,
                    updatedAt = now
                )
                toUpdate.add(merged)
                byNid[nidKey] = merged
            } else {
                val fresh = incoming.copy(id = 0L, updatedAt = now)
                toInsert.add(fresh)
                if (nidKey.isNotEmpty()) {
                    byNid[nidKey] = fresh
                }
            }
        }

        toUpdate.forEach { update(it) }
        if (toInsert.isNotEmpty()) {
            insertAll(toInsert)
        }
    }
}
