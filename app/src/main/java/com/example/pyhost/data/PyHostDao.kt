package com.example.pyhost.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PyHostDao {

    // Projects
    @Query("SELECT * FROM py_projects ORDER BY CASE WHEN slotNumber > 0 THEN 0 ELSE 1 END, slotNumber ASC, createdAt DESC")
    fun observeProjects(): Flow<List<PyProjectEntity>>

    @Query("SELECT * FROM py_projects ORDER BY createdAt ASC")
    suspend fun getAllProjectsSnapshot(): List<PyProjectEntity>

    @Query("SELECT * FROM py_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): PyProjectEntity?

    @Query("SELECT * FROM py_projects WHERE autoStartOnBoot = 1")
    suspend fun getAutoStartProjects(): List<PyProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: PyProjectEntity)

    @Update
    suspend fun updateProject(project: PyProjectEntity)

    @Query("UPDATE py_projects SET status = :status, lastExitCode = :exitCode, lastRunAt = :lastRunAt WHERE id = :id")
    suspend fun updateProjectStatus(id: String, status: String, exitCode: Int, lastRunAt: Long)

    @Query("UPDATE py_projects SET restartCount = restartCount + 1 WHERE id = :id")
    suspend fun incrementRestartCount(id: String)

    @Query("DELETE FROM py_projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    // VPS Servers
    @Query("SELECT * FROM vps_servers ORDER BY lastConnectedAt DESC, label ASC")
    fun observeVpsServers(): Flow<List<VpsServerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVpsServer(server: VpsServerEntity)

    @Update
    suspend fun updateVpsServer(server: VpsServerEntity)

    @Query("UPDATE vps_servers SET lastConnectedAt = :timestamp WHERE id = :id")
    suspend fun touchVpsServer(id: String, timestamp: Long)

    @Delete
    suspend fun deleteVpsServer(server: VpsServerEntity)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 120")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()
}
