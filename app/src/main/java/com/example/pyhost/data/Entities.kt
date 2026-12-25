package com.example.pyhost.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ProjectStatus {
    STOPPED,
    RUNNING,
    ERROR
}

enum class VpsAuthType {
    PASSWORD,
    PRIVATE_KEY
}

enum class LogLevel {
    INFO,
    SUCCESS,
    WARN,
    ERROR
}

enum class ProjectSection(val labelAr: String) {
    WEB("خوادم ويب"),
    BOTS("بوتات"),
    AUTOMATION("أتمتة ومهام"),
    DATA("بيانات و SQL"),
    GENERAL("عام / مخصص")
}

object PythonVersions {
    const val LOCAL_EMBEDDED = "3.11"
    val VPS_SUPPORTED = listOf("3.10", "3.11", "3.12", "3.13")
}

object HostingLimits {
    const val MAX_ISOLATED_SLOTS = 15

    fun formatSectionId(slot: Int): String =
        if (slot > 0) "SEC-${slot.toString().padStart(2, '0')}" else "SEC-AUTO"

    fun formatSectionLabel(slot: Int): String =
        if (slot > 0) "القسم ${slot.toString().padStart(2, '0')}" else "قسم تلقائي"

    fun findNextFreeSlot(existingSlots: Collection<Int>): Int? {
        val used = existingSlots.filter { it in 1..MAX_ISOLATED_SLOTS }.toSet()
        for (slot in 1..MAX_ISOLATED_SLOTS) {
            if (slot !in used) return slot
        }
        return null
    }
}

@Entity(tableName = "py_projects")
data class PyProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val sectionName: String = ProjectSection.GENERAL.name,
    val slotNumber: Int = 0,
    val isolatedSectionId: String = "",
    val pythonVersion: String = PythonVersions.LOCAL_EMBEDDED,
    val entryFile: String = "main.py",
    val arguments: String = "",
    val autoRestart: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val envVarsJson: String = "{}",
    val localPort: Int = 0,
    val assignedPort: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastRunAt: Long = 0L,
    val restartCount: Int = 0,
    val status: String = ProjectStatus.STOPPED.name,
    val lastExitCode: Int = 0
) {
    val displaySectionId: String
        get() = isolatedSectionId.ifBlank { HostingLimits.formatSectionId(slotNumber) }

    val displaySectionLabel: String
        get() = HostingLimits.formatSectionLabel(slotNumber)
}

@Entity(tableName = "vps_servers")
data class VpsServerEntity(
    @PrimaryKey val id: String,
    val label: String,
    val host: String,
    val port: Int = 22,
    val username: String,
    val authType: String = VpsAuthType.PASSWORD.name,
    val encryptedSecret: String = "",
    val remoteWorkDir: String = "~",
    val notes: String = "",
    val lastConnectedAt: Long = 0L
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val source: String = "SYSTEM",
    val level: String = LogLevel.INFO.name,
    val message: String
)
