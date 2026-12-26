package com.example.netpulse.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NetPulseDao {
    // Flows
    @Query("SELECT * FROM captured_flows WHERE sessionId = :sessionId ORDER BY id DESC LIMIT 1000")
    fun observeFlows(sessionId: Long): Flow<List<CapturedFlowEntity>>

    @Query("SELECT * FROM captured_flows WHERE id = :id")
    fun observeFlowById(id: Long): Flow<CapturedFlowEntity?>

    @Query("SELECT * FROM captured_flows WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun getFlowsForExport(sessionId: Long): List<CapturedFlowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlow(flow: CapturedFlowEntity): Long

    @Query("UPDATE captured_flows SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: Long, bookmarked: Boolean)

    @Query("UPDATE captured_flows SET notes = :notes WHERE id = :id")
    suspend fun setFlowNotes(id: Long, notes: String)

    @Query("DELETE FROM captured_flows WHERE id = :id")
    suspend fun deleteFlow(id: Long)

    @Query("DELETE FROM captured_flows WHERE sessionId = :sessionId")
    suspend fun clearSessionFlows(sessionId: Long)

    @Query("DELETE FROM captured_flows")
    suspend fun clearAllFlows()

    @Query("SELECT COUNT(*) FROM captured_flows WHERE sessionId = :sessionId")
    suspend fun countFlows(sessionId: Long): Int

    // Sessions
    @Query("SELECT * FROM capture_sessions ORDER BY id DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM capture_sessions WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveSession(): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity): Long

    @Query("UPDATE capture_sessions SET isActive = 0")
    suspend fun deactivateAllSessions()

    @Query("UPDATE capture_sessions SET isActive = 1 WHERE id = :id")
    suspend fun activateSession(id: Long)

    @Query("DELETE FROM capture_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    // Rewrite Rules
    @Query("SELECT * FROM rewrite_rules ORDER BY id DESC")
    fun observeRewriteRules(): Flow<List<RewriteRuleEntity>>

    @Query("SELECT * FROM rewrite_rules WHERE isEnabled = 1 ORDER BY id ASC")
    suspend fun getEnabledRewriteRules(): List<RewriteRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewriteRule(rule: RewriteRuleEntity): Long

    @Query("UPDATE rewrite_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setRewriteEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE rewrite_rules SET hitCount = hitCount + 1 WHERE id = :id")
    suspend fun incrementRewriteHit(id: Long)

    @Query("DELETE FROM rewrite_rules WHERE id = :id")
    suspend fun deleteRewriteRule(id: Long)

    // Breakpoint Rules
    @Query("SELECT * FROM breakpoint_rules ORDER BY id DESC")
    fun observeBreakpointRules(): Flow<List<BreakpointRuleEntity>>

    @Query("SELECT * FROM breakpoint_rules WHERE isEnabled = 1 ORDER BY id ASC")
    suspend fun getEnabledBreakpointRules(): List<BreakpointRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBreakpointRule(rule: BreakpointRuleEntity): Long

    @Query("UPDATE breakpoint_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setBreakpointEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE breakpoint_rules SET hitCount = hitCount + 1 WHERE id = :id")
    suspend fun incrementBreakpointHit(id: Long)

    @Query("DELETE FROM breakpoint_rules WHERE id = :id")
    suspend fun deleteBreakpointRule(id: Long)

    // Repeater Tabs
    @Query("SELECT * FROM repeater_tabs ORDER BY updatedAtMs DESC")
    fun observeRepeaterTabs(): Flow<List<RepeaterTabEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepeaterTab(tab: RepeaterTabEntity): Long

    @Update
    suspend fun updateRepeaterTab(tab: RepeaterTabEntity)

    @Query("DELETE FROM repeater_tabs WHERE id = :id")
    suspend fun deleteRepeaterTab(id: Long)
}
