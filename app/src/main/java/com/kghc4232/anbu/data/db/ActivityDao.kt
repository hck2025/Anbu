package com.kghc4232.anbu.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert

@Dao
interface ActivityDao {
    @Query("SELECT * FROM alert_log WHERE id = :id") fun observeAlert(id: Long): kotlinx.coroutines.flow.Flow<AlertLog?>
    @Query("SELECT * FROM alert_log WHERE resolvedAt IS NULL ORDER BY triggeredAt DESC LIMIT 1") fun observeOpenAlert(): kotlinx.coroutines.flow.Flow<AlertLog?>
    @Query("SELECT * FROM slot_summary") fun observeSlots(): kotlinx.coroutines.flow.Flow<List<SlotSummary>>
    @Query("UPDATE alert_recipient SET retryAt = NULL WHERE alertId = :id") suspend fun cancelRecipientRetriesForAlert(id: Long): Int
    // Issue #13 사람 승인: Room/KSP의 void 서명 오류를 피하려고 Unit 쓰기 반환형을 Long/Int로 변경한다.
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertRecipient(row: AlertRecipient): Long
    @Update suspend fun updateRecipient(row: AlertRecipient): Int
    @Query("SELECT * FROM alert_recipient WHERE alertId = :id ORDER BY ordinal") suspend fun recipients(id: Long): List<AlertRecipient>
    @Query("SELECT * FROM alert_recipient WHERE retryAt <= :now AND result = 1 AND attempts < 2 ORDER BY retryAt") suspend fun dueRecipients(now: Long): List<AlertRecipient>
    @Query("SELECT MIN(retryAt) FROM alert_recipient WHERE result = 1 AND attempts < 2") suspend fun nextRecipientRetry(): Long?
    @Query("UPDATE alert_recipient SET retryAt = NULL WHERE retryAt IS NOT NULL") suspend fun cancelRecipientRetries(): Int
    @Insert suspend fun insertEvent(e: ActivityEvent): Long
    @Query("SELECT * FROM activity_event WHERE type IN (1, 2, 4, 5, 6, 7) ORDER BY ts DESC, id DESC LIMIT 5000")
    fun observeActivityEvents(): kotlinx.coroutines.flow.Flow<List<ActivityEvent>>
    @Query("DELETE FROM activity_event") suspend fun clearActivityEvents(): Int
    @Query("DELETE FROM activity_event WHERE id IN (SELECT id FROM activity_event ORDER BY ts DESC, id DESC LIMIT -1 OFFSET :keep)")
    suspend fun trimActivityEvents(keep: Int): Int
    @Query("SELECT id, triggeredAt, resolvedAt FROM alert_log WHERE triggeredAt < :ts")
    suspend fun alertRetentionEntries(ts: Long): List<com.kghc4232.anbu.logic.AlertRetentionEntry>
    @Query("DELETE FROM alert_log WHERE id IN (:ids)") suspend fun deleteAlerts(ids: List<Long>): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSlotIfAbsent(s: SlotSummary): Long
    @Query("UPDATE slot_summary SET eventCount = eventCount + :n, stepSum = stepSum + :steps " +
           "WHERE dayKey = :dayKey AND slot = :slot")
    suspend fun bumpSlot(dayKey: Int, slot: Int, n: Int, steps: Int): Int

    @Insert suspend fun insertGap(g: GapLog): Long
    @Query("SELECT gapMin FROM gap_log WHERE dayType = :dayType AND endTs >= :sinceTs " +
           "AND triggeredAlert = 0 AND reliable = 1 ORDER BY gapMin")
    suspend fun gapMinutesSince(dayType: Int, sinceTs: Long): List<Int>

    @Insert suspend fun insertMonitoringGap(g: MonitoringGap): Long
    @Query("SELECT COUNT(*) FROM monitoring_gap WHERE startTs < :endTs AND endTs > :startTs")
    suspend fun overlapsMonitoringGap(startTs: Long, endTs: Long): Int
    @Query("SELECT COALESCE(SUM(endTs - startTs), 0) FROM monitoring_gap WHERE endTs >= :sinceTs")
    suspend fun unmonitoredMillisSince(sinceTs: Long): Long          // 서비스 생존율 계산용

    @Insert suspend fun insertAlert(a: AlertLog): Long
    @Update suspend fun updateAlert(a: AlertLog): Int
    @Query("SELECT * FROM alert_log WHERE resolvedAt IS NULL ORDER BY triggeredAt DESC LIMIT 1")
    suspend fun openAlert(): AlertLog?
    @Query("SELECT * FROM alert_log WHERE id = :id")                                   // [신규]
    suspend fun getAlert(id: Long): AlertLog?
    @Query("SELECT COUNT(*) FROM alert_log WHERE triggeredAt >= :ts")                  // [신규] 하루 예산
    suspend fun countAlertsSince(ts: Long): Int
    @Query("SELECT MAX(resolvedAt) FROM alert_log WHERE resolvedAt IS NOT NULL")       // [신규] 쿨다운
    suspend fun lastResolvedAlertTs(): Long?

    @Query("SELECT * FROM personal_threshold WHERE dayType = :dayType")
    suspend fun threshold(dayType: Int): PersonalThreshold?
    @Upsert suspend fun saveThreshold(t: PersonalThreshold): Long         // Room 2.5+ 에서 지원. 안 되면 REPLACE 삽입으로 대체

    @Query("DELETE FROM activity_event WHERE ts < :ts") suspend fun purgeEvents(ts: Long): Int
    @Query("DELETE FROM slot_summary WHERE dayKey < :dayKey") suspend fun purgeSlots(dayKey: Int): Int
    @Query("DELETE FROM gap_log WHERE endTs < :ts") suspend fun purgeGaps(ts: Long): Int
    @Query("DELETE FROM monitoring_gap WHERE endTs < :ts") suspend fun purgeMonitoringGaps(ts: Long): Int
}
