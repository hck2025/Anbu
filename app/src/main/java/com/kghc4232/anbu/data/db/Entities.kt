package com.kghc4232.anbu.data.db

import androidx.room.ForeignKey
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// 원시 이벤트: 베타 로그 추출용. 배포 빌드(LOG_RAW_EVENTS=false)에서는 저장하지 않음. 14일 보관
@Entity(tableName = "activity_event", indices = [Index("ts")])
data class ActivityEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long, val type: Int, val value: Int = 0
)
object EventType {
    const val STEP_DELTA = 1; const val UNLOCK = 2; const val SCREEN_ON = 3
    const val CHARGE_ON = 4;  const val CHARGE_OFF = 5; const val MOTION = 6
    const val SCREEN_USE = 7
}

// 30분 슬롯 집계: 그래프 및 확장용. 90일 보관
@Entity(tableName = "slot_summary", primaryKeys = ["dayKey", "slot"])
data class SlotSummary(
    val dayKey: Int, val slot: Int, val dayType: Int,   // dayType 0=평일, 1=주말
    val eventCount: Int, val stepSum: Int // D-22: strong movement units, column name retained
)

// 활동 사이의 쉬는 구간 (수면 겹침을 뺀 길이). 학습의 핵심 데이터. 56일 보관
@Entity(tableName = "gap_log", indices = [Index("endTs"), Index("dayType")])
data class GapLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTs: Long, val endTs: Long, val gapMin: Int, val dayType: Int,
    val triggeredAlert: Boolean,   // 이 구간 중 알림이 발생했는지 (학습 제외)
    val reliable: Boolean          // 모니터링 공백과 겹치면 false (학습 제외)
)

// 감지가 멈춰 있던(관측하지 못한) 구간. 56일 보관
@Entity(tableName = "monitoring_gap", indices = [Index("endTs")])
data class MonitoringGap(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTs: Long,          // 마지막 하트비트
    val endTs: Long,            // 복구 시각
    val reason: Int,            // 0=프로세스 종료 추정, 1=재부팅, 2=권한 철회, 3=시계 변경, 4=알 수 없음
    val stepEvidence: Int, // D-22: movement units; only permitted counter can backfill a dead interval.      // 공백 중 걸음 증가량 (센서 없으면 -1)
    val recoveredAs: Int        // 0=활동 없음 증거로 시계 유지, 1=활동 증거로 시계 리셋, 2=증거 없음으로 시계 리셋
)

// 알림 한 건의 전 과정 기록
@Entity(tableName = "alert_log", indices = [Index("triggeredAt")])
data class AlertLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggeredAt: Long,
    val gapMin: Int, val thresholdMin: Int, val thresholdSource: Int, // 0=고정, 1=개인/혼합
    val signalLevel: Int,
    val plannedSoundAt: Long,           // 계획된 소리 단계 시각 (절대 시각)
    val plannedSmsAt: Long,             // 계획된 SMS 단계 시각 (절대 시각)
    val stage: Int,                     // 0=무음, 1=소리, 2=SMS 단계
    val soundAt: Long? = null,          // 실제 소리 단계 실행 시각 (지연 측정용)
    val smsSentAt: Long? = null,        // 문자 단계 처리 시각 (전환 안내는 발송 아님, 지연 측정용)
    val smsResult: Int? = null,         // 0=성공 1=실패 2=권한/문자앱사용불가 3=요청됨 4=DryRun 5=문자 앱 전환 안내됨, 전송 여부 확인 불가
    val smsAttempts: Int = 0,           // [신규] SMS 발송 시도 횟수
    val resolvedAt: Long? = null,
    val resolution: Int? = null,        // 0=버튼, 1=자동확인, 2=시간초과(SMS), 3=일시정지/해제, 4=알림 차단으로 건너뜀(SKIP_AND_WARN)
    val lateAckAt: Long? = null,        // [신규] SMS 단계 이후 사용자가 응답한 시각 (학습에는 쓰지 않음)
    val feedbackReason: Int? = null     // 선택 응답: 0=외출 1=수면 2=폰 방치
)

@Entity(tableName = "personal_threshold")
data class PersonalThreshold(
    @PrimaryKey val dayType: Int,
    val learnedMin: Int, val sampleCount: Int,
    val feedbackAdjustMin: Int, val updatedAt: Long
)

// D-23 approved first recipient write in WP-10. Local snapshot only; never log the phone.
@Entity(tableName = "alert_recipient", primaryKeys = ["alertId", "ordinal"],
    foreignKeys = [ForeignKey(entity = AlertLog::class, parentColumns = ["id"], childColumns = ["alertId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("alertId")])
data class AlertRecipient(val alertId: Long, val ordinal: Int, val name: String, val phone: String,
    val result: Int? = null, val attempts: Int = 0, val sentAt: Long? = null, val retryAt: Long? = null)
