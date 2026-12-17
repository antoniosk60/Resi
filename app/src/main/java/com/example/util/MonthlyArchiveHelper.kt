package com.example.util

import com.example.data.model.AuditLog
import com.example.data.model.Resident
import com.example.data.model.ResidentWithFinancials
import com.example.data.model.Tardiness
import com.example.data.model.Visit
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MonthlyCloseScope {
    CURRENT_MONTH,
    PREVIOUS_MONTH,
    ALL_RECORDS
}

data class MonthlyArchiveFilterResult(
    val periodLabel: String,
    val residents: List<ResidentWithFinancials>,
    val visits: List<Visit>,
    val tardiness: List<Tardiness>,
    val auditLogs: List<AuditLog>
) {
    val totalDeletableCount: Int
        get() = residents.size + visits.size + tardiness.size
}

data class PreviousMonthCleanupPlan(
    val currentMonthLabel: String,
    val previousMonthLabel: String,
    val currentMonthStartMillis: Long,
    val previousResidentsToDelete: List<ResidentWithFinancials>,
    val duplicateResidentsToDelete: List<ResidentWithFinancials>,
    val residentsToKeep: List<ResidentWithFinancials>,
    val mergedResidentUpdates: List<Resident>,
    val previousVisitsToDelete: List<Visit>,
    val previousTardinessToDelete: List<Tardiness>,
    val auditLogsInPreviousScope: List<AuditLog>
) {
    val allResidentsToDelete: List<ResidentWithFinancials>
        get() = previousResidentsToDelete + duplicateResidentsToDelete

    val totalResidentsToDeleteCount: Int
        get() = previousResidentsToDelete.size + duplicateResidentsToDelete.size

    val totalDeletableCount: Int
        get() = totalResidentsToDeleteCount + previousVisitsToDelete.size + previousTardinessToDelete.size
}

object MonthlyArchiveHelper {

    private val spanishLocale = Locale("es", "MX")
    private val nonAlnumRegex = Regex("[^A-Z0-9]")
    private val combiningMarksRegex = Regex("\\p{InCombiningDiacritics}+")
    private val multiSpaceRegex = Regex("\\s+")

    fun normalizeAccessCode(rawCode: String): String {
        return rawCode.trim().uppercase(Locale.ROOT).replace(nonAlnumRegex, "")
    }

    fun normalizePlainText(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "").replace(multiSpaceRegex, " ").trim()
    }

    fun normalizeUnitKey(building: String, apartment: String, houseNumber: String = ""): String {
        val cleanApt = normalizePlainText(apartment)
            .removePrefix("departamento ")
            .removePrefix("depto ")
            .removePrefix("depto.")
            .removePrefix("apto ")
            .removePrefix("casa ")
            .trim()
            .replace(" ", "")

        val rawBldg = normalizePlainText(building)
        val cleanBldg = when {
            rawBldg.isBlank() || rawBldg == "edificio general" || rawBldg == "gavilan 181" -> ""
            else -> rawBldg.replace(" ", "")
        }

        if (cleanApt.isNotBlank()) {
            return if (cleanBldg.isNotBlank()) "$cleanBldg|$cleanApt" else "APT|$cleanApt"
        }

        val cleanHouse = normalizePlainText(houseNumber).replace(" ", "")
        return if (cleanHouse.isNotBlank()) "HOUSE|$cleanHouse" else ""
    }

    fun getMonthBounds(monthsAgo: Int, nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.MONTH, -monthsAgo)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startCal.timeInMillis
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }

    fun getMonthLabel(monthsAgo: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.MONTH, -monthsAgo)
        }
        val formatter = SimpleDateFormat("MMMM yyyy", spanishLocale)
        val raw = formatter.format(Date(cal.timeInMillis))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
    }

    /**
     * Plans automatic deletion of previous-period history (< currentMonthStartMillis),
     * preservation of residents registered or renewed during the current month,
     * and consolidation of duplicate residents/access codes across periods.
     */
    fun planPreviousMonthCleanup(
        allResidents: List<ResidentWithFinancials>,
        allVisits: List<Visit>,
        allTardiness: List<Tardiness>,
        allAuditLogs: List<AuditLog>,
        nowMillis: Long = System.currentTimeMillis()
    ): PreviousMonthCleanupPlan {
        val (currentMonthStartMillis, _) = getMonthBounds(0, nowMillis)
        val currentMonthLabel = getMonthLabel(0, nowMillis)
        val previousMonthLabel = getMonthLabel(1, nowMillis)

        val currentMonthCandidates = ArrayList<ResidentWithFinancials>()
        val previousResidentsToDelete = ArrayList<ResidentWithFinancials>()

        for (rf in allResidents) {
            val r = rf.resident
            val isCurrentMonth = r.registeredDateMillis >= currentMonthStartMillis ||
                r.lastModifiedDateMillis >= currentMonthStartMillis
            if (isCurrentMonth) {
                currentMonthCandidates.add(rf)
            } else {
                previousResidentsToDelete.add(rf)
            }
        }

        // Sort current-month residents so the newest, most complete record wins deduplication
        val sortedCandidates = currentMonthCandidates.sortedWith(
            compareByDescending<ResidentWithFinancials> {
                maxOf(it.resident.lastModifiedDateMillis, it.resident.registeredDateMillis)
            }
                .thenByDescending { it.resident.accessCode.isNotBlank() }
                .thenByDescending { it.resident.phone.isNotBlank() || it.resident.email.isNotBlank() }
                .thenByDescending { it.resident.id }
        )

        val seenUnitWinners = HashMap<String, Int>()
        val seenCodeWinners = HashMap<String, Int>()
        val keptWinners = ArrayList<ResidentWithFinancials>()
        val updatedWinnerIds = HashSet<Long>()
        val duplicateResidentsToDelete = ArrayList<ResidentWithFinancials>()

        for (candidate in sortedCandidates) {
            val r = candidate.resident
            val unitKey = normalizeUnitKey(r.building, r.apartment, r.houseNumber)
            val codeKey = normalizeAccessCode(r.accessCode)

            val existingIdx = (if (unitKey.isNotBlank()) seenUnitWinners[unitKey] else null)
                ?: (if (codeKey.isNotBlank()) seenCodeWinners[codeKey] else null)

            if (existingIdx != null) {
                // Duplicate found across periods/imports: consolidate missing info onto winner and mark duplicate for deletion
                val winnerRf = keptWinners[existingIdx]
                val winner = winnerRf.resident
                val mergedWinner = winner.copy(
                    building = winner.building.ifBlank { r.building },
                    apartment = winner.apartment.ifBlank { r.apartment },
                    houseNumber = winner.houseNumber.ifBlank { r.houseNumber },
                    accessCode = winner.accessCode.ifBlank { r.accessCode },
                    phone = winner.phone.ifBlank { r.phone },
                    email = winner.email.ifBlank { r.email },
                    vehiclePlates = winner.vehiclePlates.ifBlank { r.vehiclePlates },
                    notes = winner.notes.ifBlank { r.notes }
                )
                if (mergedWinner != winner) {
                    keptWinners[existingIdx] = winnerRf.copy(resident = mergedWinner)
                    updatedWinnerIds.add(mergedWinner.id)
                }
                duplicateResidentsToDelete.add(candidate)
            } else {
                val idx = keptWinners.size
                keptWinners.add(candidate)
                if (unitKey.isNotBlank()) seenUnitWinners[unitKey] = idx
                if (codeKey.isNotBlank()) seenCodeWinners[codeKey] = idx
            }
        }

        val mergedUpdates = keptWinners
            .map { it.resident }
            .filter { it.id in updatedWinnerIds }

        val previousVisitsToDelete = allVisits.filter { it.entryTimestampMillis < currentMonthStartMillis }
        val previousTardinessToDelete = allTardiness.filter { it.timestampMillis < currentMonthStartMillis }
        val auditLogsInPreviousScope = allAuditLogs.filter { it.timestampMillis < currentMonthStartMillis }

        return PreviousMonthCleanupPlan(
            currentMonthLabel = currentMonthLabel,
            previousMonthLabel = previousMonthLabel,
            currentMonthStartMillis = currentMonthStartMillis,
            previousResidentsToDelete = previousResidentsToDelete,
            duplicateResidentsToDelete = duplicateResidentsToDelete,
            residentsToKeep = keptWinners,
            mergedResidentUpdates = mergedUpdates,
            previousVisitsToDelete = previousVisitsToDelete,
            previousTardinessToDelete = previousTardinessToDelete,
            auditLogsInPreviousScope = auditLogsInPreviousScope
        )
    }

    fun filterRecordsForClose(
        scope: MonthlyCloseScope,
        includeResidents: Boolean,
        includeAllResidentsForReload: Boolean,
        allResidents: List<ResidentWithFinancials>,
        allVisits: List<Visit>,
        allTardiness: List<Tardiness>,
        allAuditLogs: List<AuditLog>,
        nowMillis: Long = System.currentTimeMillis()
    ): MonthlyArchiveFilterResult {
        val (startMillis, endMillis, label) = when (scope) {
            MonthlyCloseScope.CURRENT_MONTH -> {
                val (s, e) = getMonthBounds(0, nowMillis)
                Triple(s, e, getMonthLabel(0, nowMillis))
            }
            MonthlyCloseScope.PREVIOUS_MONTH -> {
                val (s, e) = getMonthBounds(1, nowMillis)
                Triple(s, e, getMonthLabel(1, nowMillis))
            }
            MonthlyCloseScope.ALL_RECORDS -> {
                Triple(0L, Long.MAX_VALUE, "Todo el historial activo")
            }
        }

        val visits = if (scope == MonthlyCloseScope.ALL_RECORDS) {
            allVisits
        } else {
            allVisits.filter { it.entryTimestampMillis in startMillis..endMillis }
        }

        val tardiness = if (scope == MonthlyCloseScope.ALL_RECORDS) {
            allTardiness
        } else {
            allTardiness.filter { it.timestampMillis in startMillis..endMillis }
        }

        val auditLogs = if (scope == MonthlyCloseScope.ALL_RECORDS) {
            allAuditLogs
        } else {
            allAuditLogs.filter { it.timestampMillis in startMillis..endMillis }
        }

        val residents = when {
            !includeResidents -> emptyList()
            scope == MonthlyCloseScope.ALL_RECORDS || includeAllResidentsForReload -> allResidents
            else -> allResidents.filter { rf ->
                val r = rf.resident
                r.registeredDateMillis in startMillis..endMillis ||
                    r.lastModifiedDateMillis in startMillis..endMillis
            }
        }

        return MonthlyArchiveFilterResult(
            periodLabel = label,
            residents = residents,
            visits = visits,
            tardiness = tardiness,
            auditLogs = auditLogs
        )
    }
}
