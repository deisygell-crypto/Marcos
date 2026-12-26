package com.example.netpulse.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetPulseRepository(private val dao: NetPulseDao) {
    private val _activeSessionId = MutableStateFlow(1L)
    val activeSessionId: StateFlow<Long> = _activeSessionId.asStateFlow()

    val sessions: Flow<List<SessionEntity>> = dao.observeSessions()
    val rewriteRules: Flow<List<RewriteRuleEntity>> = dao.observeRewriteRules()
    val breakpointRules: Flow<List<BreakpointRuleEntity>> = dao.observeBreakpointRules()
    val repeaterTabs: Flow<List<RepeaterTabEntity>> = dao.observeRepeaterTabs()

    fun observeFlows(sessionId: Long): Flow<List<CapturedFlowEntity>> = dao.observeFlows(sessionId)
    fun observeFlowById(id: Long): Flow<CapturedFlowEntity?> = dao.observeFlowById(id)

    suspend fun ensureDefaultSession(): Long {
        val active = dao.getActiveSession()
        if (active != null) {
            _activeSessionId.value = active.id
            return active.id
        }
        val id = dao.insertSession(SessionEntity(name = "الجلسة الرئيسية", isActive = true))
        _activeSessionId.value = id
        return id
    }

    suspend fun createAndActivateSession(name: String): Long {
        dao.deactivateAllSessions()
        val id = dao.insertSession(SessionEntity(name = name.ifBlank { "جلسة جديدة" }, isActive = true))
        _activeSessionId.value = id
        return id
    }

    suspend fun switchSession(id: Long) {
        dao.deactivateAllSessions()
        dao.activateSession(id)
        _activeSessionId.value = id
    }

    suspend fun deleteSession(id: Long) {
        dao.clearSessionFlows(id)
        dao.deleteSession(id)
        if (_activeSessionId.value == id) {
            ensureDefaultSession()
        }
    }

    suspend fun recordFlow(flow: CapturedFlowEntity): Long {
        val sid = if (flow.sessionId <= 0L) _activeSessionId.value else flow.sessionId
        return dao.insertFlow(flow.copy(sessionId = sid))
    }

    suspend fun getFlowsForExport(sessionId: Long): List<CapturedFlowEntity> = dao.getFlowsForExport(sessionId)
    suspend fun setBookmarked(id: Long, bookmarked: Boolean) = dao.setBookmarked(id, bookmarked)
    suspend fun setFlowNotes(id: Long, notes: String) = dao.setFlowNotes(id, notes)
    suspend fun deleteFlow(id: Long) = dao.deleteFlow(id)
    suspend fun clearSessionFlows(sessionId: Long) = dao.clearSessionFlows(sessionId)
    suspend fun clearAllFlows() = dao.clearAllFlows()

    // Rewrite
    suspend fun getEnabledRewriteRules() = dao.getEnabledRewriteRules()
    suspend fun saveRewriteRule(rule: RewriteRuleEntity) = dao.upsertRewriteRule(rule)
    suspend fun setRewriteEnabled(id: Long, enabled: Boolean) = dao.setRewriteEnabled(id, enabled)
    suspend fun incrementRewriteHit(id: Long) = dao.incrementRewriteHit(id)
    suspend fun deleteRewriteRule(id: Long) = dao.deleteRewriteRule(id)

    // Breakpoint
    suspend fun getEnabledBreakpointRules() = dao.getEnabledBreakpointRules()
    suspend fun saveBreakpointRule(rule: BreakpointRuleEntity) = dao.upsertBreakpointRule(rule)
    suspend fun setBreakpointEnabled(id: Long, enabled: Boolean) = dao.setBreakpointEnabled(id, enabled)
    suspend fun incrementBreakpointHit(id: Long) = dao.incrementBreakpointHit(id)
    suspend fun deleteBreakpointRule(id: Long) = dao.deleteBreakpointRule(id)

    // Repeater
    suspend fun ensureDefaultRepeaterTab() {
        // Seed one clean real sample tab pointing to httpbin.org only when user creates or opens repeater
    }
    suspend fun saveRepeaterTab(tab: RepeaterTabEntity): Long =
        if (tab.id == 0L) dao.insertRepeaterTab(tab) else {
            dao.updateRepeaterTab(tab)
            tab.id
        }

    suspend fun deleteRepeaterTab(id: Long) = dao.deleteRepeaterTab(id)
}
