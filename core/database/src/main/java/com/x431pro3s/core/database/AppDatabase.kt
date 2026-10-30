package com.x431pro3s.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "diagnostic_reports")
data class DiagnosticReportEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val vehicleVin: String,
    val vehicleBrand: String,
    val vehicleModel: String,
    val odometerKm: Int?,
    val dtcJson: String, // JSON serialized list of DTCs
    val notes: String,
    val pdfExportPath: String?
)

@Dao
interface DiagnosticReportDao {
    @Query("SELECT * FROM diagnostic_reports ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<DiagnosticReportEntity>>

    @Query("SELECT * FROM diagnostic_reports WHERE id = :id")
    suspend fun getReportById(id: String): DiagnosticReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: DiagnosticReportEntity)

    @Delete
    suspend fun deleteReport(report: DiagnosticReportEntity)
}

@Database(entities = [DiagnosticReportEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun diagnosticReportDao(): DiagnosticReportDao
}
