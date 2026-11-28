# 안부지킴이 알고리즘 + Room 설계 v2.1 (Codex Cloud 개발 기준본)

> 이 문서는 `AGENTS.md`가 지정한 **알고리즘·Room·데이터 복구의 기준 문서**입니다.
> - 파일명은 `AGENTS.md`와 맞추기 위해 `_v2`를 유지하고, 문서 버전은 **v2.1**입니다.
> - 이전 판(v2)과 `anbu_v2_addendum.md`는 이 문서에 통합되었습니다. 두 파일은 `docs/archive/`로 옮기고 "superseded"라고 표시하세요.
> - 구현이 이 문서와 달라져야 하면 **코드를 먼저 바꾸지 말고** Issue에서 승인받은 뒤 이 문서를 수정합니다(`AGENTS.md` 9조, 12조).
> - 수치와 정책의 확정 상태는 **9장 결정 기록**을 따릅니다. 상태가 `미결`인 항목은 구현 전에 질문해야 합니다.
> - Android API 동작 중 일부는 작성자가 공식 문서로 확인하지 못했습니다(6장, 9장). Codex Cloud는 외부 문서에 접근하지 못할 수 있으므로, 확인은 사람이 하고 결과를 9장에 기록합니다.
> - 설계 초안이며 컴파일은 검증하지 않았습니다. 코드 조각은 구현 지침이지 그대로 복사할 소스가 아닙니다.

---

## 0. 변경 이력

| 버전 | 변경 |
|---|---|
| F6 감지 기록 (2026-11-29) | 사용자 승인: lastMovementTs, 모든 빌드의 사용자 기록·이동 flush 병합, 28일/5000행 상한·알림90일 정리. Room v2·스키마와 학습·자동 응답 수치 유지. |
| F6 (2026-11-29) | 사용자 승인 D-07: 잠금과 관계없이 SCREEN_OFF 시 15초 이상 화면 사용 인정, USER_PRESENT는 잠금 해제. 화면 켜짐만 제외·알림 직후 10초 제외 유지. 양수 걸음은 가속도계 유무와 관계없이 활동 인정하며 학습·자동 응답의 중복 방지는 유지. |
| WP-11·현장 판정 (2026-11-19) | 사용자 G-1/G-1b/G-2 통과·D-18 A 잠정 유지 승인. 이동 단위 자동 확인·직접 알림 응답·lateAck·실제 화면 저장 연결. 수치 변경 없음. |
| WP-10 (2026-11-18) | 사용자 승인 D-03/D-04/D-18 개발 정책 및 D-23/D-15 DB v2 첫 기록 반영. 대기·판정·자동 확인 값 유지. |
| CR-01/02 (2026-11-16) | 사용자 승인 D-22 이동 증거·선택 걸음, D-23 보호자 3명. G-1 조건부 통과, G-1b 후 G-2. |
| v1 | 최초 설계: 고정 임계값 + 개인 적응형 임계값, 단계적 알림 |
| v2 | 저사양·구형 폰 대응: 모니터링 공백(`monitoring_gap`), 신호 등급(FULL/BASIC/MINIMAL), 마감 시각 알람, 알림 단계의 절대 시각 + 따라잡기, 대기 시간 3/5/10분 |
| **v2.1** | Codex Cloud 개발용 최신화 (아래 7가지) |
| v2.1 결정 동기화 (2026-10-16) | PR #15에 맞춰 §3-2 DAO 쓰기 반환형 정정. §9 D-11·D-14 상태 동기화, D-19·D-20·D-21 추가. Entity·SQL·스키마·알고리즘 값 변경 없음 |

| v2.1 D-14 사람 결정 (2026-10-16) | targetSdk 37 유지 승인, API 37 G-1/G-2 검증·출시 전 원스토어 요건 확인 및 문제 발생 시 36 재검토 조건 반영 |

**v2.1 변경 상세**

1. **서비스 생존 추적**(`ServiceAliveTracker`)을 5-3에 통합: CPU 절전으로 하트비트가 늦어진 것을 공백으로 오인하지 않음
2. **하트비트 주기** 10/25분 → **15/40분** (WorkManager 최소 주기 15분에 맞춤)
3. **복구 트리거**에 `ALARM` 추가 (SERVICE_START / BOOT / WORKER / ALARM)
4. **움직임 신호**는 가속도계 상시 폴링을 쓰지 않고 `TYPE_SIGNIFICANT_MOTION`(있을 때만)으로 한정
5. **알림 권한 없음 정책**(`NOTIFICATION_BLOCKED_POLICY`), **SMS 재시도**, **SMS 이후 사용자 응답(`lateAckAt`)**, **디버그 dry-run** 추가 (5-5, 5-6, 5-11)
6. 스키마·DataStore 키·DAO 보완 (AlertLog에 `smsAttempts`, `lateAckAt`, resolution 코드 4 추가; DAO 3개 추가; 키 5개 추가). 아직 구현 전이므로 마이그레이션은 필요 없습니다.
7. **테스트를 3종으로 분류**(자동 JVM / 로컬 계측 / 실기기 수동)하고 ID를 부여했으며, **결정 기록(9장)** 을 신설했습니다.

---

## 1. 전체 구조

```
[이벤트 수집]            [판정 로직: 순수 Kotlin]           [알림 실행]
 화면/잠금/충전/움직임 ──▶ logic/ 순수 함수들        ──▶ 마감 시각 알람 ──▶ 알림 단계(무음→소리→SMS)
 걸음 센서(있을 때)       (Clock 주입, android.* 의존 X)    AlarmManager
        │                        ▲
        ▼                        │
   Room: slot_summary / gap_log / monitoring_gap / alert_log / personal_threshold
   DataStore: 설정, 하트비트, 신호 등급

[안전망] WorkManager 15분 주기(지연될 수 있음) + BOOT_COMPLETED 수신기
```

- 판정 로직(`logic/`)은 **android.\* 를 import하지 않는 순수 Kotlin**입니다. 단위 테스트가 쉽고, 기록된 로그를 다시 돌려 "고정 vs 적응형" 오프라인 비교 실험에도 재사용합니다.
- 시간은 `Clock` 인터페이스로 주입합니다. 센서, 알람, 알림, SMS 같은 시스템 의존 부분은 인터페이스(`StepReader`, `AlarmGateway`, `NotificationGateway`, `SmsGateway`)로 분리해 가짜 구현으로 테스트합니다.
- 시간 단위 계산은 `java.time`을 쓰고 `ZoneId`는 파라미터로 받습니다(minSdk 26 이상 기준, 낮추면 desugaring 필요).

---

## 2. 상수와 설정

### 2-1. Params (logic 패키지)

```kotlin
object Params {
    // --- 판정 ---
    val MIN_THRESHOLD_BY_LEVEL = mapOf(FULL to 180, BASIC to 240, MINIMAL to 360) // 신호가 약할수록 하한 상향
    const val HARD_CAP_MIN = 720             // 절대 상한 12시간 (학습으로도 넘지 않음)
    const val MIN_GAP_LOG_MIN = 60           // 이 이상 쉰 구간만 gap으로 기록
    const val LEARN_WINDOW_DAYS = 28
    const val FULL_TRUST_SAMPLES = 20        // 이 이상이면 개인 기준 100% 반영
    const val MIN_SAMPLES_TO_START = 8       // 미만이면 고정 기준만 사용
    const val PERCENTILE = 0.95
    const val MARGIN = 1.3
    const val FEEDBACK_STEP_MIN = 15
    const val FEEDBACK_MAX_MIN = 90
    const val FEEDBACK_DECAY_PER_WEEK_MIN = 15
    const val PASSIVE_STEP_THRESHOLD = 20    // 이름 유지: 강한 이동 단위 20, D-22
    const val IGNORE_AFTER_ALERT_SEC = 10    // 알림 직후 화면 켜짐 무시

    // --- 모니터링 공백 ---
    const val HEARTBEAT_INTERVAL_MIN = 15    // [v2.1] 10 → 15
    const val HEARTBEAT_TOLERANCE_MIN = 40   // [v2.1] 25 → 40
    const val RECOVERY_STEP_MIN = 30         // 공백 중 걸음이 이만큼이면 활동이 있었다고 봄
    const val GAP_NOTICE_AFTER_MIN = 180     // 공백이 이보다 길면 "감지가 멈췄었어요" 안내 (하루 최대 1회)

    // --- 알림 단계 ---
    val WAIT_OPTIONS_MIN = listOf(3, 5, 10)  // 1분 옵션 없음
    const val SOUND_AT_RATIO = 0.5           // 대기 시간의 절반 지점에서 소리 단계
    const val MAX_ALERTS_PER_DAY = 3
    const val COOLDOWN_MIN = 60
    const val DEADLINE_RESCHEDULE_MIN = 10   // 마감 시각이 이만큼 이상 바뀔 때만 알람 재설정

    // --- SMS [v2.1 신규] ---
    const val SMS_MAX_ATTEMPTS = 2           // 최초 1회 + 재시도 1회
    const val SMS_RETRY_DELAY_MIN = 5
    const val TEST_SMS_DAILY_LIMIT = 3

    // --- 저장 부담과 센서 ---
    const val GUARDIAN_MAX = 3
    // D-22: 아래는 미검증 가정(D-07 유형), MovementPolicy 한 곳에서 교체
    // 25Hz, 8초 창 / 시작 간격 60초, 분산 0.15~12 (m/s²)²,
    // 0.8~2.5Hz 자기상관 >=0.65, 최다 단일 표본 에너지 비율 <=0.15
    // 걷기 유사 창 1개=이동 10단위, 걸음 1개=1단위. 20/30 기준은 유지.
    const val STEP_FLUSH_INTERVAL_MIN = 5
    const val SCREEN_USE_MIN_SEC = 15 // 잠금 방식과 관계없이 화면을 끌 때 화면 사용 인정
    const val STEP_REBOOT_TOLERANCE_MS = 120_000   // [v2.1 신규] 부팅 시각 추정값 허용 오차
}

enum class NotificationBlockedPolicy { SEND_SMS_AFTER_WAIT, SKIP_AND_WARN }
val NOTIFICATION_BLOCKED_POLICY = NotificationBlockedPolicy.SEND_SMS_AFTER_WAIT   // D-05 (잠정)
```

> 위 값의 확정 상태는 9장(D-05, D-07, D-08, D-09, D-13)을 보세요. 값을 바꿀 때는 Issue로 승인받고 이 표와 테스트를 함께 수정합니다.

### 2-2. DataStore 키 (사용자 설정은 Room이 아니라 DataStore)

| 키 | 설명 | 기본값 |
|---|---|---|
| baseThresholdMin | 사용자가 고른 기본 기준(3/6/9/12시간 → 분). 학습 전 고정 기준 | 360 |
| sleepStartMin / sleepEndMin | 수면 시작·종료 (자정 기준 분) | 1380 / 420 |
| waitMinutes | 본인 확인 대기 시간 (3/5/10) | 3 |
| guardianName / guardianPhone | 1번 보호자, 기존 값 보존 | 빈 값 |
| guardianName2 / guardianPhone2 / guardianName3 / guardianPhone3 | 선택 2·3번, 최대 3명, 정규화 중복 금지·삭제 후 당김 | 빈 값 |
| pausedUntilTs | 일시정지 종료 시각 (0이면 해제) | 0 |
| monitoringEnabled | 감지 ON/OFF | false |
| lastActivityTs | 마지막 활동 시각 | 0 |
| lastMovementTs | 마지막 이동 감지 시각(양수 걸음·큰 움직임·인정된 이동 창) | 0 |
| lastStepRaw / lastBootStamp | 걸음 센서 누적값 / 부팅 시각 추정값 | -1 / 0 |
| onboardingCompleted | 온보딩 완료 여부 | false |
| lastHeartbeatTs | 마지막 "살아 있음" 시각 | 0 |
| signalLevel | FULL / BASIC / MINIMAL | FULL |
| lockSecure | 화면 잠금 설정 여부 | true |
| alarmMode | ALARM_CLOCK / EXACT_IDLE (SMS 단계 알람 방식) | ALARM_CLOCK |
| lastGapNoticeTs | 공백 안내를 마지막으로 띄운 시각 | 0 |
| **lastScheduledDeadlineTs** [신규] | 마지막으로 예약한 마감 시각 (재예약 판단용) | 0 |
| **lastSafetyNetRunTs** [신규] | 안전망 작업 마지막 실행 시각 (디버그 표시용) | 0 |
| **testSmsCountDate / testSmsCountToday** [신규] | 테스트 문자 하루 횟수 제한용 날짜·카운터 | 빈 값 / 0 |

- 읽기는 Flow, 쓰기는 suspend 함수로 제공합니다. enum은 문자열로 저장합니다.
- 입력 검증: waitMinutes는 3/5/10만, baseThresholdMin은 180~720 범위, 전화번호는 숫자와 하이픈만 허용 후 숫자만 저장.

---

## 3. Room 테이블

### 3-1. Entity

```kotlin
// 사용자 감지 기록: 모든 빌드에서 저장. 28일/최대5000행. debug 상세 이동은 음수 type으로 구분.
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
    val eventCount: Int, val stepSum: Int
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
    val stepEvidence: Int,      // 공백 중 걸음 증가량 (센서 없으면 -1)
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
    val smsSentAt: Long? = null,        // 실제 SMS 발송 요청 시각 (지연 측정용)
    val smsResult: Int? = null,         // 0=성공 1=실패 2=권한없음 3=요청됨(결과 대기) 4=DryRun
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
```

### 3-1a. D-23 수신자별 결과 제안 (첫 기록 WP에서 도입)

`alert_recipient`: (alertId Long, ordinal Int) 복합 PK, name/phone 스냅샷,
result Int?(미시도 null, 0 성공,1 실패,2 권한없음,3 요청,4 DryRun), attempts Int, sentAt/ retryAt Long?.
alert_log FK CASCADE, alertId 인덱스. 번호는 로컬 DB만, 로그·다른 수신자 문구에 포함 금지.
문자 단계 진입 시 보호자 목록 스냅샷을 한 번 저장하고 수신자별 결과·시도 횟수 기록.
WP-10에서 첫 기록 시 D-15 범위 DB v2 도입 승인(스키마 JSON·IT 갱신). CR-02는 DataStore만.
alert_log.smsResult/smsAttempts는 호환 집계, 진실값은 recipient 행. lateAck는 알림 단위.
WP-10은 v2 JSON·FK/중복 스냅샷/재시도 IT를 포함한다. D-15 destructive migration으로 기존 알림 등 DB 이력이 초기화될 수 있고 DataStore 설정은 유지된다.
전송 직전 요청됨·시도 횟수를 먼저 저장한다. 중단 후 요청됨 결과는 불명 상태로 보존하며 완료/요청 수신자를 자동 재전송하지 않는다.

### 3-2. DAO 핵심 쿼리

```kotlin
@Dao
interface ActivityDao {
    @Insert suspend fun insertEvent(e: ActivityEvent): Long          // 사용자 기록은 모든 빌드에서 저장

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
```

### 3-3. 스키마 변경 규칙 (AGENTS.md 5조와 연결)

- `AppDatabase`는 `exportSchema = true`이고 스키마 JSON(`app/schemas/`)을 **커밋합니다**.
- Entity 필드·테이블·인덱스를 바꾸면 스키마 버전을 올리고 JSON을 갱신합니다. **스키마 변경은 사전 승인이 필요합니다.**
- 마이그레이션 정책은 D-15를 따릅니다: 첫 베타 배포 전까지는 `fallbackToDestructiveMigration`을 허용하되 코드에 "배포 전 제거" TODO를 남기고, 베타 배포 이후에는 정식 `Migration`이 필수입니다.
- 사용자 데이터를 삭제하는 변경은 승인 없이 하지 않습니다.
- 감지 기록은 앱 시작·서비스 시작·`weeklyMaintenance`에서 28일/최대5000행으로 정리하고, 삽입 때도 상한을 유지합니다. 활동 집계90일·쉬는 구간/관측 공백56일·알림90일이며 미해결 또는 최근 응답한 알림은 보존합니다.

---

## 4. 기기 신호 등급과 센서 폴백

앱 최초 실행과 앱 업데이트 후, 이 기기가 쓸 수 있는 신호를 판별해 저장합니다.

```
detectSignalLevel(hasStep, hasMotion, lockSecure, hasAccelerometer=false):      // 순수 함수, 단위 테스트
    if hasAccelerometer or hasStep:   return FULL // hasStep은 허용된 보조 센서
    else if hasMotion or lockSecure:  return BASIC
    else:                             return MINIMAL
```

- 센서 조회(안드로이드): `hasStep = TYPE_STEP_COUNTER 존재`, `hasMotion = TYPE_SIGNIFICANT_MOTION 존재`, `lockSecure = KeyguardManager.isDeviceSecure`.
- **D-22: 상시 폴링 금지, 서비스 생존 중 가속도계 저듀티 샘플링 허용.** SIGNIFICANT_MOTION은 단발 후 재등록. 가속도계 분산+주기성 분류는 순수 함수, 고주파 권한·위치·GMS 추가 금지. [수단 비교표](CR_SENSOR_COMPARISON.md) 참조.

| 등급 | 쓰는 신호 | 임계값 하한 | 사용자에게 보이는 것 |
|---|---|---|---|
| FULL | 저듀티 이동 창 또는 허용된 걸음 보조, 잠금/충전/단발 움직임 | 3시간 | 설정 화면 "감지 정확도: 높음" |
| BASIC | 잠금 해제, 충전, 움직임(가능 시) | 4시간 | "보통" |
| MINIMAL | 잠금 해제, 충전 | 6시간 | "낮음. 휴대폰을 자주 사용할 때 더 정확해요" |

### 공통 화면 사용 인정 (D-07)

USER_PRESENT는 잠금 해제로 인정합니다. 잠금 유무와 관계없이 화면을 끌 때 15초 이상 켜져 있었다면 별도의 화면 사용으로 인정합니다. 화면 켜짐만으로는 인정하지 않습니다.

```
shouldCountScreenUse(screenOnDurationMs):     // 순수 함수
    return screenOnDurationMs >= SCREEN_USE_MIN_SEC * 1000
```

- 15초 공통 규칙은 사용자 요청으로 승인됨(D-07). 알림 후 10초 안에 켜진 화면의 사용 인정 제외는 유지합니다. 화면 사용은 자동 응답의 잠금 해제 증거로 취급하지 않습니다.
- 걸음 센서 없이도 정상 사용하되 서비스 사망 중 소급 증거가 없다는 한계을 앱 설명과 보고서의 한계 항목에 적습니다.

---

## 5. 의사코드

### 5-0. D-22 이동 증거 처리 (기존 의사코드에 우선 적용)

강한 증거는 걷기 유사 창의 이동 단위 또는 선택 허용 걸음이다. 단발 MOTION·충전은 활동만이며 자동 확인에는 불인정.
자동 확인 임계값 20은 유지하고 이동 단위로 일반화한다. stepSum 컬럼 이름은 유지하되 의미는 강한 이동 단위 합계.
동일 서비스에서 가속도계 창을 사용할 때 걸음은 live 합계에 중복 가산하지 않고 누적 baseline/진단에만 사용한다.
stepEvidence는 공백 중 강한 이동 단위(-1=증거 없음). 사망 중 소급은 허용된 STEP_COUNTER만 가능.
FULL이어도 걸음 미허용/센서 없음이면 readOnce 하지 않고 시간 기준 증거 없음 리셋(기존 recoveredAs=2).
실시간 가속도계 창을 과거 공백의 증거로 사용하지 않는다. 30 복구 기준·하한 공식은 유지.

### 5-1. 이벤트 수신 [v2.1 정리]

수집 서비스의 수신기들이 `onSignal`을 호출하고, 활동으로 인정된 이벤트만 `onActivity`로 넘어갑니다.

```
// 메모리 버퍼 (프로세스 안에만 존재)
stepBuffer = 0; eventBufferCount = 0; lastFlushTs = now; screenOnStart = 0

onSignal(type, value, now):
    if type == SCREEN_ON:
        screenOnStart = now                  // 활동으로 인정하지 않음 (알림·전화로도 켜짐)
        return
    if type == SCREEN_OFF:
        if shouldCountScreenUse(now - screenOnStart)
           and (screenOnStart - lastAlertPostedAt) >= IGNORE_AFTER_ALERT_SEC * 1000:
            onActivity(SCREEN_USE, 0, now)   // 잠금 방식 공통, 자동 응답 증거 아님
        flush(now)                           // 화면이 꺼질 때 저장
        return
    if type == USER_PRESENT: type = UNLOCK   // 잠금 화면이 있는 폰의 잠금 해제
    onActivity(type, value, now)

onActivity(type, value, now):
    isActivity = type in (UNLOCK, SCREEN_USE, MOTION, CHARGE_ON, CHARGE_OFF) or (type in (STEP_DELTA, MOTION_WINDOW) and value > 0)
    if not isActivity: return

    if movement: update(lastMovementTs=now); bufferUserMovement(now)
    else: insertUserEvent(ts=now, type)                      // 모든 빌드에서 즉시
    if debug and LOG_RAW_EVENTS and movement: insertRawDetail(ts=now, negativeType, value)

    eventBufferCount += 1
    if type in (STEP_DELTA, MOTION_WINDOW): stepBuffer += value // 이동 단위, 컬럼 이름 유지. 가속도계 사용 중 걸음과 이중 계산하지 않음

    closeGap(now)                                              // 5-10
    lastActivityTs = now                                       // 메모리 즉시 갱신
    if type in (UNLOCK, SCREEN_USE, CHARGE_ON, CHARGE_OFF): flush(now)
    ActivityObserver.onActivity(type, value, now)              // 수동 확인과 마감 재계산 훅 (아래)
    if now - lastFlushTs >= STEP_FLUSH_INTERVAL_MIN minutes: flush(now)   // 타이머가 아니라 이벤트 수신 시점에 검사

flush(now):
    bumpSlot(dayKey(now), slotOf(now), eventBufferCount, stepBuffer)      // 없으면 insertSlotIfAbsent 먼저
    save(lastActivityTs, lastStepRaw, lastHeartbeatTs = now)
    stepBuffer = 0; eventBufferCount = 0; lastFlushTs = now

// 서비스 onDestroy에서도 flush 호출

// ActivityObserver 구현 (AlertCoordinator)
onActivity(type, value, now):
    maybeRescheduleDeadline(now)                               // 5-4
    open = openAlert()
    if open == null: return
    if type == UNLOCK:
        resolveAlert(open, AUTO_PASSIVE, now)                  // 5-6
    else if type in (STEP_DELTA, MOTION_WINDOW) and evidenceStart >= open.triggeredAt:
        movementUnitsSinceAlert += value
        if movementUnitsSinceAlert >= PASSIVE_STEP_THRESHOLD: resolveAlert(open, AUTO_PASSIVE, now)
    // CHARGE_*, MOTION은 수동 확인으로 인정하지 않는다 (알림 응답이 아닌 우연일 수 있음).
    // 이 규칙은 PASSIVE_CONFIRM_TYPES 상수 한 곳에 둔다.
```

- 프로세스가 죽으면 버퍼(최대 5분치)가 사라질 수 있습니다. 슬롯 집계는 그래프용이라 허용합니다. 마지막 활동 시각은 메모리에서 즉시 갱신하되 DataStore 저장은 flush와 서비스 종료 시점에 합니다.
- 수동 확인은 flush를 기다리지 않고 바로 실행됩니다.
- D-22의 20 이동 단위는 그대로 유지한다. 창 전체/걸음 구간이 알림 이후인 증거만 누적하고, 단발 SIGNIFICANT_MOTION·충전·화면 사용은 응답이 아니다. D-07 화면 사용은 잠금과 관계없이 15초로 대체하고 알림 후10초 제외 규칙은 유지한다.
- 자동 해결 전 열린 알림 여부를 보존해 해당 gap은 학습 대상에서 제외한다. 응답 저장·알람 단계와 DryRun 진입은 같은 mutex로 직렬화한다.

### 5-2. 걸음 센서 처리 (재부팅 대응) [v2.1 변경]

```
isRebooted(bootStampNow, lastBootStamp, toleranceMs):     // 순수 함수
    return lastBootStamp != 0 and abs(bootStampNow - lastBootStamp) > toleranceMs

stepDelta(raw, lastRaw, rebooted):                         // 순수 함수
    if lastRaw < 0: return 0                               // 첫 기준값
    if rebooted or raw < lastRaw: return raw               // 재부팅으로 센서 값이 초기화됨
    return raw - lastRaw

onStepCounter(rawSinceBoot, now):
    bootStamp = System.currentTimeMillis() - SystemClock.elapsedRealtime()   // 부팅 시각 추정값
    rebooted = isRebooted(bootStamp, lastBootStamp, STEP_REBOOT_TOLERANCE_MS)
    delta = stepDelta(rawSinceBoot, lastStepRaw, rebooted)
    lastStepRaw = rawSinceBoot; lastBootStamp = bootStamp
    if delta > 0: onActivity(STEP_DELTA, delta, now)
```

- 센서에 배치(batch) 지연(`maxReportLatencyUs`)을 주면 깨어나는 횟수가 줄어듭니다. 기기마다 가능한 범위가 다르므로 상수로 두고 실측합니다.

### 5-3. 하트비트와 공백 복구 [v2.1 변경: 서비스 생존 추적, ALARM 트리거]

서비스가 살아 있을 때 하트비트를 기록합니다. 하트비트는 (a) `flush` 때, (b) 서비스 시작 때, (c) WorkManager 15분 작업 때 기록됩니다.

`ServiceAliveTracker`는 **프로세스 메모리에만 있는** 값입니다: `aliveSince`(서비스 `onCreate`가 끝난 시각, 서비스가 종료되면 0).

```
recoverIfNeeded(now, trigger):          // trigger: SERVICE_START / BOOT / WORKER / ALARM
    last = lastHeartbeatTs
    if last == 0: heartbeat(now); return                            // 최초 실행

    if now < last:                                                   // 사용자가 시간을 뒤로 돌림
        insertMonitoringGap(last, now, reason=시계변경, stepEvidence=-1, recoveredAs=증거없음으로리셋)
        lastActivityTs = now; heartbeat(now); rescheduleDeadline(now); return

    if now - last <= HEARTBEAT_TOLERANCE_MIN: heartbeat(now); return   // 정상

    // [v2.1] 서비스가 중단 없이 살아 있었다면 공백이 아니다
    // (CPU 절전으로 하트비트 기록이 늦어졌을 뿐)
    if trigger in (WORKER, ALARM) and ServiceAliveTracker.aliveSince != 0:
        heartbeat(now); return
    // SERVICE_START와 BOOT는 항상 시간 기준으로 판정한다 (새 프로세스이므로 aliveSince == 0)

    // ---- 여기부터 공백 구간 [last, now] ----
    reason = if trigger == BOOT: 재부팅 else 프로세스종료추정
    steps = -1
    if signalLevel == FULL:
        raw = StepReader.readOnce(timeoutMs)          // 센서 누적값은 앱이 죽어도 계속 증가
        if raw != null:
            steps = stepDelta(raw, lastStepRaw, isRebooted(...)); lastStepRaw = raw

    recovery = decideRecovery(steps, signalLevel)     // 순수 함수
    switch recovery:
        활동증거로리셋:       lastActivityTs = now     // steps >= RECOVERY_STEP_MIN
        활동없음증거로유지:   // lastActivityTs 그대로. 공백도 무활동으로 계산 (안전 우선)
        증거없음으로리셋:     lastActivityTs = now     // 센서 없음 → 알 수 없으니 오탐 방지를 위해 리셋

    insertMonitoringGap(last, now, reason, steps, recovery)
    heartbeat(now)
    rescheduleDeadline(now)                           // 알람은 재부팅 시 사라지므로 반드시 재설정
    reconcileOpenAlerts(now)                          // 5-5

    if (now - last) >= GAP_NOTICE_AFTER_MIN and now - lastGapNoticeTs > 24h:
        postQuietNotice("안부 감지가 잠시 멈췄었어요")  // 하루 1회, 소리 없음
        lastGapNoticeTs = now
```

**서비스 `onCreate` 순서**: (1) 채널 확인과 `startForeground` → (2) `recoverIfNeeded(SERVICE_START)` → (3) `ServiceAliveTracker.aliveSince = now` → (4) 하트비트 기록 → (5) 수집 리스너 등록. `onDestroy`에서 `aliveSince = 0`.

**정책의 의도와 한계**
- 걸음 센서가 있고 걸음이 하나도 없었으면 공백도 무활동으로 계산합니다. 서비스가 죽은 순간 쓰러진 경우를 놓치지 않으려는 안전 방향입니다.
- 센서가 없으면 증거가 없으므로 시계를 리셋합니다. **이 경우 서비스가 죽은 채 이상 상황이 생기면 늦게 발견될 수 있습니다.** 이 한계는 앱 설명과 보고서에 적습니다.
- 공백과 겹친 gap은 `reliable = false`로 저장되어 학습에서 빠집니다.
- 백그라운드에서 서비스를 시작할 수 없는 경우(Android 12 이상 제한)에는 서비스를 되살리지 못합니다. 조용한 알림 "안부 감지가 멈췄어요. 눌러서 다시 켜 주세요"를 하루 한 번만 띄우고, 사용자가 앱을 열면 복구됩니다.

### 5-4. 판정: 주기 폴링 대신 마감 시각 알람

Doze 중에는 WorkManager가 몇 시간씩 늦어질 수 있어서(폰이 가만히 놓인 상황, 즉 이 앱이 감지하려는 바로 그 상황), 판정을 폴링에 맡기지 않습니다. **무활동이 임계값에 도달하는 시각에 알람을 걸어 둡니다.**

```
computeDeadline(lastActivity, thresholdMin, sleepStartMin, sleepEndMin, zone):   // 순수 함수
    t = lastActivity + thresholdMin
    repeat up to 4 times:                                   // 수면 시간을 건너뛰며 수렴
        overlap = sleepOverlapMinutes(lastActivity, t, ...)
        newT = lastActivity + thresholdMin + overlap
        if newT == t: break
        t = newT
    return t

rescheduleDeadline(now):
    if not monitoringEnabled or now < pausedUntilTs: cancelDeadlineAlarm(); return
    th = computeThreshold(dayTypeOf(now))
    deadline = computeDeadline(lastActivityTs, th.minutes, ...)
    scheduleDeadline(deadline)
    lastScheduledDeadlineTs = deadline

scheduleDeadline(at):
    if canScheduleExactAlarms and alarmMode == ALARM_CLOCK: setAlarmClock(at, showIntent)
    else if canScheduleExactAlarms: setExactAndAllowWhileIdle(at, DEADLINE_INTENT)
    else:                      setAndAllowWhileIdle(at, DEADLINE_INTENT)    // 지연 가능. 사용한 방식을 로그와 설정 화면에 표시

maybeRescheduleDeadline(now):                               // 활동 이벤트마다 호출
    newDeadline = computeDeadline(now, threshold ...)
    if abs(newDeadline - lastScheduledDeadlineTs) >= DEADLINE_RESCHEDULE_MIN minutes:
        rescheduleDeadline(now)

onDeadline(now):                                            // 마감 알람 수신 (BroadcastReceiver, goAsync 사용)
    recoverIfNeeded(now, ALARM)
    if not monitoringEnabled or now < pausedUntilTs or isInSleepWindow(now): rescheduleDeadline(now); return
    if openAlert() != null: return

    gap = minutesBetween(lastActivityTs, now) - sleepOverlapMinutes(lastActivityTs, now)
    th = computeThreshold(dayTypeOf(now))
    if gap >= th.minutes: startAlertLadder(gap, th, now)
    else: rescheduleDeadline(now)                           // 아직 덜 됐으면 다시 마감 계산
```

- 임계값이 바뀌는 때(설정 변경, 주간 재계산, 일시정지 해제)와 **재부팅 직후**에도 `rescheduleDeadline()`을 호출합니다. 알람은 재부팅하면 사라집니다.
- WorkManager 15분 주기 작업은 **안전망**으로만 둡니다. 실행되면 `recoverIfNeeded(WORKER)`, `reconcileOpenAlerts`, 마감 알람 존재 여부 확인, 서비스 생존 확인을 합니다.
- 정확한 알람 권한 처리는 D-03을 따릅니다.
- 2026-11-18 사용자 지시로 마감도 D-04 `setAlarmClock` 우선. D-03 미허용은 한 정책 객체에서 안내+부정확 알람 폴백, `USE_EXACT_ALARM`은 추가하지 않는다. 제한된 computeDeadline 반복 때문에 일찍 수신해도 실제 수면 제외 gap을 다시 확인해 남은 시간을 재예약하며 임계값을 바꾸지 않는다.

### 5-5. 알림 단계: 절대 시각 + 따라잡기 [v2.1 변경: 알림 차단 정책, SMS 재시도]

```
startAlertLadder(gap, th, now):
    if not canStartAlert(alertsToday(), lastResolvedAlertTs(), now): return    // 하루 MAX_ALERTS_PER_DAY, COOLDOWN_MIN

    notificationsAllowed = areNotificationsEnabled()
    if not notificationsAllowed and NOTIFICATION_BLOCKED_POLICY == SKIP_AND_WARN:
        insertAlert(..., resolvedAt=now, resolution=알림차단으로건너뜀)   // 사용자에게 물을 수 없으므로 건너뛴다. 홈에 경고 표시(P9)
        return
    // SEND_SMS_AFTER_WAIT(기본)이면 알림은 보이지 않지만 계획대로 진행해 SMS 단계까지 간다 (안전 우선)

    wait = waitMinutes                                       // 3, 5, 10 중 하나
    plan = planLadder(now, wait)                             // plannedSoundAt = now + wait*SOUND_AT_RATIO, plannedSmsAt = now + wait
    id = insertAlert(triggeredAt=now, gapMin=gap, thresholdMin=th.minutes, thresholdSource=th.source,
                     signalLevel=signalLevel, plannedSoundAt=plan.sound, plannedSmsAt=plan.sms, stage=0)

    postNotification(silent, action="괜찮아요")              // 단계 0
    scheduleStageAlarms(id, plan.sound, plan.sms)

scheduleStageAlarms(id, soundAt, smsAt):
    if alarmMode == ALARM_CLOCK:
        setAlarmClock(smsAt, showIntent)                     // SMS 단계는 절전 제한을 받지 않는 방식 (공식 문서 확인, D-04)
        scheduleSound(id, soundAt)                           // 정확한 알람 가능하면 setExactAndAllowWhileIdle, 아니면 setAndAllowWhileIdle
    else:
        scheduleSound(id, soundAt); setExactAndAllowWhileIdle(smsAt, SMS_INTENT)
    // API 31+에서 정확한 알람 권한이 없으면 부정확 알람으로 대체하고 지연 가능성을 기록한다

reconcileOpenAlerts(now):                                    // 단계 알람 수신, 부팅, WorkManager, 앱 시작, 이벤트 수신 때마다 호출
    a = openAlert(); if a == null: return
    actions = reconcile(a.stage, a.plannedSoundAt, a.plannedSmsAt, now)      // 순수 함수: 지난 단계를 순서대로 반환
    for action in actions: execute(action)                   // EscalateToSound, SendSms

escalateToSound(a, now):
    postNotification(sound, action="괜찮아요")
    update a: stage=1, soundAt=now

sendGuardianSms(a, now):
    if a.resolvedAt != null: return
    results = registeredGuardians.map { trySendIndividually(it, sameMessage) } // D-23: 수신자별 저장, 한 실패가 다음 발송을 막지 않음
    result = aggregate(results)         // 디버그 기본은 DryRun, 5-11
    update a: stage=2, smsSentAt=now, smsResult=요청됨, smsAttempts=1, resolution=시간초과(SMS), resolvedAt=now
    // 전송 결과는 sentIntent 수신 시 onSmsResult로 갱신한다
    if result가 즉시 실패(권한 없음 등): onSmsResult(a.id, 실패/권한없음, now)

onSmsResult(alertId, result, now):
    update alert.smsResult = result                          // 0 성공 / 1 실패 / 2 권한없음
    if result == 성공: return
    showLocalFailureNotice()                                 // "보호자에게 문자를 보내지 못했어요" (조용히 실패하지 않기)
    a = getAlert(alertId)
    if result != 권한없음 and a.smsAttempts < SMS_MAX_ATTEMPTS and a.lateAckAt == null:
        scheduleSmsRetry(alertId, now + SMS_RETRY_DELAY_MIN minutes)

retrySms(alertId, now):
    a = getAlert(alertId); if a.lateAckAt != null: return    // 이미 사용자가 응답했으면 재시도하지 않음
    SmsGateway.send(...); update a: smsAttempts += 1, smsSentAt=now, smsResult=요청됨
```

- 알람을 **상대 타이머가 아니라 저장된 절대 시각**으로 관리하므로, 알람이 늦거나 재부팅이 끼어도 단계가 순서대로 복구됩니다.
- SMS가 예정보다 크게 늦어도 **안전을 위해 그대로 보냅니다.** 지연은 `smsSentAt - plannedSmsAt`으로 기록해 베타 지표에 씁니다.
- 알림 소리/중요도 채널 설정은 생성 후 앱이 바꿀 수 없으므로 출시 전에 확정합니다(D-18).
- WP-10 개발 잠정(D-18): LOW 무음/DEFAULT 시스템 기본 알림음, 둘 다 진동 없음. 채널 정책 한 곳, 앱 직접 재생·음량 변경 없음. allowWhileIdle 9분 제약으로 지연돼도 절대 계획·reconcile·실제 시각을 보존한다. 응답 액션·자동 확인·CheckIn 연결은 WP-11에서 한다.

### 5-6. 응답과 학습

```
resolveAlert(alert, resolution, now):                        // resolution: 버튼 / 자동확인
    if alert.resolvedAt != null: return                      // 중복 호출 무시
    cancelStageAlarms(alert); dismissNotification()
    update alert: resolvedAt = now, resolution = resolution
    rescheduleDeadline(now)

    // 소리 단계 이전에 사용자가 스스로 응답 = 오탐 가능성 → 임계값을 조금 올린다
    if alert.stage <= 1:
        t = personal_threshold(dayType(alert.triggeredAt))
        t.feedbackAdjustMin = applyFeedback(t.feedbackAdjustMin)         // +FEEDBACK_STEP_MIN, 최대 FEEDBACK_MAX_MIN
        save(t)
    // SMS 단계(stage 2)까지 간 사례는 임계값을 올리지도 낮추지도 않는다 (안전 우선)

onLateAck(alertId, now):                                     // SMS 단계 이후 사용자가 CheckIn 화면에서 응답
    update alert: lateAckAt = now
    cancelSmsRetry(alertId); dismissNotification()
    rescheduleDeadline(now)
    // 학습에 쓰지 않는다. 보호자에게 정정 문자를 보낼지는 D-16(미결)이며 구현하지 않는다.
```

- 학습이 점점 둔감해지는 문제는 주간 감쇠(5-8)로 막습니다.
- WP-11 알림 액션은 FLAG_IMMUTABLE PendingIntent로 비공개 CheckInActivity를 직접 연다. 외부에 노출된 MainActivity 딥링크는 화면 열기만 가능하며 응답 명령을 처리하지 않는다. trampoline·full-screen intent 없음.
- 버튼 확인은 마지막 활동으로 저장하고 살아 있는 Collector 버퍼와 동기화한다. 중복 응답은 학습/취소를 반복하지 않는다. 이전 알림 lateAck가 새 열린 사다리를 취소하지 않게 한다. stage2는 lateAckAt만 추가하며 정정 문자(D-16)는 만들지 않는다.
- remainingSeconds는 plannedSmsAt-Clock의 올림 초 단위다. 화면에 보이는 대기 중만 프레임 콜백으로 표시하고 판정·DB를 폴링하지 않는다. 시각이 지났어도 DB가 stage2가 되기 전에는 문자 처리 완료라고 표시하지 않는다.
- WP-11은 아직 DryRun이므로 홈·CheckIn에 실제 문자 미발송을 안내한다. stepSum은 이동 단위여서 홈은 저장된 당일 슬롯의 이동 감지 유무로 표시하고 걸음 수로 오인시키지 않는다.

### 5-7. 임계값 계산

```
computeThreshold(baseThresholdMin, samples, feedbackAdjustMin, signalLevel):    // 순수 함수
    floor = MIN_THRESHOLD_BY_LEVEL[signalLevel]
    n = samples.size                                        // gapMinutesSince(): reliable=1, triggeredAlert=0 만

    if n < MIN_SAMPLES_TO_START:
        return Threshold(clamp(baseThresholdMin, floor, HARD_CAP_MIN), source = 고정)

    p = percentile(samples, PERCENTILE)
    personal = p * MARGIN + feedbackAdjustMin
    w = min(1.0, n / FULL_TRUST_SAMPLES)                    // 데이터가 쌓일수록 개인 기준 비중↑
    blended = w * personal + (1 - w) * baseThresholdMin
    return Threshold(clamp(blended, floor, HARD_CAP_MIN), source = 개인/혼합)

percentile(sortedList, p):
    idx = ceil(p * n) - 1
    return sortedList[clamp(idx, 0, n - 1)]
```

- 학습은 임계값을 높일 수도 낮출 수도 있지만, 항상 등급별 하한과 12시간 상한 안에서만 움직입니다.

### 5-8. 주간 정리

```
weeklyMaintenance(now):
    for dayType in (0, 1):
        t = personal_threshold(dayType)
        t.feedbackAdjustMin = decayFeedback(t.feedbackAdjustMin)      // 0 아래로 내려가지 않음
        t.learnedMin = recomputeLearned(dayType); t.sampleCount = ...
        save(t)
    purgeEvents(now - 28 days); trimEventsNewest(5000); purgeSlots(now - 90 days)
    purgeGaps(now - 56 days);   purgeMonitoringGaps(now - 56 days)
    purgeAlerts(triggeredAt < now - 90 days and resolvedAt < now - 90 days)
    rescheduleDeadline(now)
```

### 5-9. 수면 겹침 계산 (자정 걸침 주의, 단위 테스트 필수)

```
sleepOverlapMinutes(startTs, endTs, sleepStartMin, sleepEndMin, zone):
    total = 0
    for each calendar day D touched by [startTs, endTs]:
        sleepStart = D at sleepStartMin
        sleepEnd   = D at sleepEndMin
        if sleepEndMin <= sleepStartMin: sleepEnd += 1 day      // 예: 23:00~07:00은 자정을 넘음
        total += overlap([startTs, endTs], [sleepStart, sleepEnd])
    return total
```

### 5-10. D-23 문자 단계 및 gap 기록

보호자는 최대 3명, 1번 필수/2·3번 선택. 이름+정규화 10~11자리 번호, 중복 거부, 삭제 시 당김.
기존 guardianName/Phone은 1번으로 유지한다. 동일 문구를 개별 전송, 다른 번호를 문구에 넣지 않는다.
수신자별 예외 격리·결과/시도 저장, 실패 수신자만 최대 SMS_MAX_ATTEMPTS(수신자별) 재시도.
lateAck 후 재시도 중단, 로컬 실패 안내는 일부/전원 실패 구분. 전송 완료된 수신자 재전송 금지.
WP-10은 DryRun만. 실제 구현은 D-06 해소 뒤 WP-12, debug/CI는 항상 DryRun.


```
closeGap(now):
    gap = minutesBetween(lastActivityTs, now) - sleepOverlapMinutes(lastActivityTs, now)
    if gap >= MIN_GAP_LOG_MIN:
        reliable = (overlapsMonitoringGap(lastActivityTs, now) == 0)
        insertGap(GapLog(start=lastActivityTs, end=now, gapMin=gap, dayType=dayTypeOf(now),
                         triggeredAlert=(openAlert() != null), reliable=reliable))
```

- `dayTypeOf`: 토·일은 주말(1), 나머지는 평일(0). 공휴일 처리는 D-12(보류)입니다.

### 5-11. [신규] 디버그 전용 도구와 안전장치

`BuildConfig.DEBUG`일 때만 존재합니다. 릴리스 빌드에는 포함되지 않거나 비활성입니다.

- **SMS dry-run 안전 경계**: debug·테스트·CI는 항상 `DryRunSmsGateway`이며 실제 발송 스위치는 두지 않습니다. WP-12와 D-06 해소 전에는 실제 발송 경로를 만들지 않습니다. 현재는 release도 DryRun입니다.
- **값 덮어쓰기**: 무활동 임계값(분)과 알림 대기 시간(초)을 디버그 빌드에서만 덮어쓸 수 있습니다.
- **디버그 화면 라우트(`debug`)**: 신호 등급, 서비스 실행 여부, `lastActivityTs`, `lastHeartbeatTs`, `aliveSince`, 버퍼 이벤트 수, 최근 `gap_log`·`monitoring_gap`·`alert_log`, 마감 알람 예약 상태(시각과 사용한 방식), 서비스 시작·종료·flush·하트비트·공백 시뮬레이션·"마감 알람 지금 실행" 버튼.
- 로그에 보호자 번호 전체나 걸음 수 원본을 출력하지 않습니다.

---

## 6. OS 버전별 분기

> "확인 상태"가 `미확인`인 항목은 구현 전에 사람이 공식 문서(developer.android.com)로 확인하고 결과를 9장에 기록합니다.

| 항목 | 분기 | 앱에서 할 일 | 확인 상태 |
|---|---|---|---|
| 걸음 수 런타임 권한(ACTIVITY_RECOGNITION) | API 29 이상 | 29 미만이면 **온보딩 걸음 단계 건너뛰기** | 미확인 |
| 알림 런타임 권한(POST_NOTIFICATIONS) | API 33 이상 | 33 미만이면 **온보딩 알림 단계 건너뛰기** | 미확인 |
| 문자 권한(SEND_SMS) | 런타임 권한 (API 23 이상) | 온보딩 문자 단계 유지. 스토어 정책은 D-06 | 미확인 |
| 정확한 알람 권한 | API 31 이상에서 제한, 이후 버전에서 기본 부여 여부 변동 | 권한 없으면 안내 + 부정확 알람 대체 (D-03) | 미확인 |
| Doze, 절전 대응 알람 | API 23 이상 | minSdk 23 미만은 지원하지 않는 것을 권장 | 미확인 |
| 알림 채널 | API 26 이상 | 포그라운드 알림은 최소 중요도 채널 | 미확인 |
| 포그라운드 서비스 종류 지정 | API 34 이상 | 종류와 필요 권한 선언 (D-02) | 미확인 |
| 백그라운드에서 포그라운드 서비스 시작 제한 | API 31 이상 | 재시작은 허용되는 경로로, 실패 시 안내 알림 | 미확인 |
| SmsManager 획득 방식 | API 31부터 `getSystemService` | 버전별 분기 | 미확인 |
| 화면 켜짐·잠금 해제·전원 브로드캐스트 | 매니페스트 등록 불가 | 서비스에서 동적 등록 | 미확인 |
| 알림 트램펄린 제한 | API 31 이상 | `contentIntent`는 Activity를 직접 지정 | 미확인 |
| 전체 화면 알림(Full-screen intent) | API 34 이상 제한 | **이번 구현에서는 사용하지 않음** | 미확인 |

- 온보딩 진행 표시(`1 / 3`)와 환영 화면의 "설정할 3가지" 카드는 **기기별 실제 단계 수**로 바꿉니다. 구형 폰에서는 `1 / 1`이 될 수 있습니다.

### 화면 시안과 연결되는 변경

| 화면 | 변경 |
|---|---|
| 감지 설정 | 대기 시간 칩 **3분 / 5분 / 10분** |
| 설정 메인 | "감지 정확도" 행 (높음/보통/낮음) |
| 홈 | 상태 4가지: 정상 / 꺼짐 / 일시정지 / 감지 중단(공백) |
| 온보딩 | 기기별 단계 수에 맞는 진행 표시 |

---

## 7. 테스트와 QA 계획

### 7-0. 상태 표기 규칙

모든 검증 결과는 다음 네 가지 중 하나로 표기합니다. 실제로 수행하지 않은 것을 `PASSED`로 쓰지 않습니다.

| 상태 | 의미 |
|---|---|
| `PASSED` | 명령 또는 시험을 실제로 수행했고 성공 |
| `FAILED` | 수행했고 실패 (원인 기록) |
| `NOT_RUN` | 수행하지 못함 (이유 기록) |
| `MANUAL_REQUIRED` | 에뮬레이터/실기기에서 사람이 해야 함. Cloud에서는 완료로 표시할 수 없음 |

### 7-1. 자동 단위 테스트 (JVM, Codex Cloud/CI에서 실행)

`./gradlew testDebugUnitTest`로 실행합니다. 시간대는 `Asia/Seoul`로 고정합니다.

| ID | 대상 | 확인 내용 |
|---|---|---|
| UT-01 | sleepOverlapMinutes | 자정 걸침, 24시간 이상 구간, 수면 겹침 없음 |
| UT-02 | computeDeadline | 수면 시간을 건너뛰어 기상 이후로 밀림, 반복 수렴, 수면 없으면 단순 합 |
| UT-03 | computeThreshold | 샘플 8개 미만→고정, 20개 이상→개인, 하한·12시간 상한 clamp, 등급별 하한 |
| UT-04 | percentile | 경계값 |
| UT-05 | stepDelta / isRebooted | 재부팅 경계, 첫 기준값, 센서 값 감소 |
| UT-06 | detectSignalLevel | 세 등급 분기 |
| UT-07 | shouldCountScreenOffAsUnlock | 잠금 있음/없음, 60초 경계 |
| UT-08 | RecoveryPlanner / decideRecovery | 정상 범위, 시계 뒤로, 공백+걸음 많음/없음/센서 없음, WORKER·ALARM+서비스 생존, SERVICE_START·BOOT는 시간 기준 |
| UT-09 | planLadder / reconcile | 소리 이전, 소리와 SMS 사이, 알람이 한참 늦게 와 두 단계를 따라잡기 |
| UT-10 | canStartAlert | 하루 예산, 쿨다운 |
| UT-11 | applyFeedback / decayFeedback | 상한 90분, 0 아래로 내려가지 않음 |
| UT-12 | AlertCoordinator(가짜 Gateway) | 시작/예산/쿨다운/열린 알림, 버튼 해결, 수동 확인(UNLOCK, 걸음 19 vs 20, 충전·움직임 불인정), stage 2는 학습 제외, 중복 해결 무시, 알림 차단 정책 두 가지, SMS 결과별 기록, 재시도 한도, lateAck |
| UT-13 | DeadlineScheduler | 감지 꺼짐·일시정지면 취소, 10분 미만 변화는 재설정 안 함 |
| UT-14 | SettingsRepository 검증 | 대기 시간 3/5/10, 기준 시간 범위, 전화번호 정규화 |
| UT-15 | onboardingSteps(sdkInt) | API 29·33 경계 |
| UT-16 | CheckInViewModel | 남은 시간 계산, 해결된 알림·시간 초과 알림, 열린 알림 없음 |
| UT-17 | 테스트 문자 | 하루 3회 제한, 번호 없음 거부 |

### 7-2. Room 계측 테스트 (로컬 에뮬레이터, 기본 `MANUAL_REQUIRED`)

| ID | 확인 내용 |
|---|---|
| IT-01 | `gapMinutesSince`가 reliable=0, triggeredAlert=1을 제외 / `openAlert` / `overlapsMonitoringGap` 경계 / `countAlertsSince` |
| IT-02 | 스키마 export JSON 생성과 버전 확인 |

- in-memory Room을 쓰는 `androidTest`는 에뮬레이터가 필요하므로 Cloud에서 실행되지 않습니다. JVM에서 돌리려면 Robolectric 같은 의존성이 필요하며 **승인 사항**입니다(D-11).

### 7-3. 실기기 수동 시험 (모두 `MANUAL_REQUIRED`)

| ID | 시나리오 | 방법 | 기대 결과 | 기록할 것 |
|---|---|---|---|---|
| MT-01 | 서비스 강제 종료 | `adb shell am force-stop <패키지>` 후 앱 재실행 | 공백 기록, 활동 시계가 정책대로 처리됨 | 복구 시각, recoveredAs |
| MT-02 | 재부팅 | 서비스 켠 채 재부팅 | 부팅 수신기 동작, 공백 reason=재부팅, 알람 재설정 | 서비스 재시작 성공 여부 |
| MT-03 | 화면 끈 채 방치 | 충전 없이 8시간 이상 | 마감 알람이 제때 울림 | **plannedSmsAt 대비 실제 지연(분)** |
| MT-04 | 강제 Doze | `adb shell dumpsys deviceidle force-idle` 후 알람 대기 | 알람 방식별 지연 비교 | 방식별 지연 |
| MT-05 | 절전 모드 ON | 시스템 절전 켠 채 방치 | 서비스 생존 여부 | 공백 횟수 |
| MT-06 | 배터리 최적화 ON/OFF | 앱의 최적화 제외 전후 비교 | 제외하면 생존율 개선 여부 | 서비스 생존율 |
| MT-07 | 알림 권한 해제 | 설정에서 알림 끄고 알림 단계 진행 | 정책(D-05)대로 동작 | 동작 확인 |
| MT-08 | SMS 권한 해제 | 권한 철회 후 SMS 단계 | 실패 알림 표시 | 실패 처리 확인 |
| MT-09 | 비행기 모드 / SIM 없음 | 해당 상태에서 SMS 단계 | 실패 알림, 1회 재시도 | 결과 코드 |
| MT-10 | 저사양 에뮬레이터 | 가장 낮은 minSdk, RAM 1~2GB | 크래시 없이 동작 | 메모리, 반응 |
| MT-11 | 제조사가 다른 폰 | 삼성 외 다른 제조사 또는 구형 폰 | 기기별 차이 기록 | 기기별 생존율 |
| MT-12 | 큰 글꼴 | 시스템 글꼴 크기 최대 + 앱 화면 전부 | 글자 잘림·버튼 가림 없음 | 스크린샷 |
| MT-13 | 첫 실행 흐름 | 앱 삭제 후 재설치 | 환영→온보딩→홈, 재실행 시 홈 직행 | |
| MT-14 | 실제 SMS 수신 | SIM 폰, 보호자 번호에 본인 번호, 디버그 실제 발송 스위치 ON | 문자 수신, 개인정보 미포함 | 수신 내용 |

> `adb shell dumpsys deviceidle ...`, `dumpsys alarm` 등은 기기·Android 버전에 따라 출력이 다릅니다. 동작하지 않으면 공식 문서의 Doze 테스트 항목을 확인하세요.

### 7-4. 베타 지표 (검증 15% 항목용)

| 지표 | 계산 |
|---|---|
| 서비스 생존율 | `1 - (monitoring_gap 합계 / 전체 사용 시간)` (기기별) |
| 알림 지연 시간 | `smsSentAt - plannedSmsAt` 분포 (알람 방식별, 기기별) |
| 소리 단계 지연 | `soundAt - plannedSoundAt` |
| SMS 성공률 | 성공 / 전체 시도 |
| 주당 오탐 횟수 | 소리 단계 이전에 응답된 알림 수 / 주 |
| 사용자 개입 비율 | 버튼 응답 vs 자동 확인 |
| 설문 | 알림이 귀찮았는지, 계속 쓰고 싶은지, 화면 이해도 |

- 로그 수집은 참가자의 **동의를 받고**, 기기에서 파일로 추출해 사용하며 서버로 자동 전송하지 않습니다.
- 오프라인 replay로 "고정 vs 적응형 임계값"을 같은 로그에 적용해 비교합니다. 실제 응급 상황 데이터는 없으므로 이상 탐지 성능은 연출 시나리오 기준이라고 보고서에 명시합니다.

---

## 8. 구현 순서

구현 단위(WP)와 Issue 본문은 `docs/anbu_android_studio_setup_and_prompts.md`에 있습니다. 이 문서의 절과의 대응은 다음과 같습니다.

| WP | 내용 | 이 문서 |
|---|---|---|
| WP-06 | Room, DataStore, Repository | 2, 3장 |
| WP-07 | 판정 순수 로직과 단위 테스트 | 4, 5-2, 5-3(RecoveryPlanner), 5-4(computeDeadline), 5-5(planLadder, reconcile), 5-6~5-9, 7-1 |
| WP-08 | 수집 서비스, 신호 등급, 이벤트 기록 | 4, 5-1, 5-2 |
| WP-09 | 하트비트, 공백 복구, 부팅, 안전망 | 5-3, 5-8 |
| **게이트 G-1** | 24시간 서비스 생존 시험 | 7-3 (MT-01, 02, 05, 06, 11) |
| WP-10 | 마감 알람과 알림 단계(SMS는 dry-run) | 5-4, 5-5 |
| **게이트 G-2** | 밤샘 방치 알림 지연 측정 | 7-3 (MT-03, 04) |
| WP-11 | 알림 액션, 수동 확인, CheckIn 연결 | 5-1(Observer), 5-6 |
| WP-12 | 실제 SMS 발송, 실패 처리, 테스트 문자 | 5-5, 5-11, **D-06 결정 후** |

- 필수(v1)는 WP-06~WP-12, 적응형 임계값 연결과 오프라인 replay(WP-14 이후)는 v1.5입니다. 시간이 부족하면 후자는 향후 과제로 두되, **G-2의 알림 지연 측정 결과는 꼭 남기세요.**

---

## 9. 결정 기록

상태 의미:
- **승인**: 구현해도 됩니다.
- **잠정**: 구현하되 값을 한 곳(상수·설정)에서 바꿀 수 있게 하고, 변경이 필요하면 Issue로 알립니다. 사람이 확인하면 `승인`으로 바꿉니다.
- **미결**: 구현 전에 `needs-decision`으로 질문해야 합니다.

| ID | 결정 사항 | 상태     | 현재 안 / 비고 |
|---|---|--------|---|
| D-01 | minSdk | 잠정     | 26 (알림 채널 분기 불필요). 낮추면 desugaring과 분기 테스트가 늘어남. 어르신 폰의 실제 OS 확인 후 결정 |
| D-02 | 포그라운드 서비스 종류 | 잠정     | `specialUse` 안, 한 곳에서 교체 가능하게 구현. `health`는 걸음 권한 같은 런타임 선행 조건이 있을 수 있어 공식 문서 확인 필요. **사람이 공식 문서로 확인 후 확정** |
| D-03 | 정확한 알람 권한 | 잠정     | `SCHEDULE_EXACT_ALARM` 선언 + 사용자 안내, 권한 없으면 부정확 알람으로 대체. `USE_EXACT_ALARM`은 이 앱이 해당 범주인지 불확실하므로 선언하지 않음 |
| D-04 | SMS 단계 알람 기본 방식 | 잠정     | `ALARM_CLOCK`(상태바 알람 아이콘 부작용 가능). 베타에서 `EXACT_IDLE`과 지연 비교 |
| D-05 | 알림 권한 없을 때 정책 | 잠정     | `SEND_SMS_AFTER_WAIT`(안전 우선, 보호자에게 불필요한 문자 가능). 대안 `SKIP_AND_WARN`. 정상 흐름에서는 P9에서 알림 권한 없이 감지를 켤 수 없게 막음 |
| D-06 | SEND_SMS 사용 가능 여부(원스토어 정책, OS 정책), 대안(문자 앱 연동) | **미결** | **WP-12 착수 전에 사람이 조사.** WP-10까지는 dry-run으로 진행 가능 |
| D-07 | USER_PRESENT 잠금 해제·잠금 방식 공통 SCREEN_OFF 15초 이상 화면 사용, 켜짐만 제외·알림 후10초 제외 유지 | 승인 | 2026-11-29 사용자 F6 요청. 순수 규칙 JVM 검증, API37·실기기 상태는 FINAL_VERIFICATION 참조 |
| D-08 | 임계값 수치(분위수 95%, 여유계수 1.3, 하한 3/4/6h, 상한 12h, 피드백 +15/최대 90/주간 감쇠 15) | 잠정     | 베타 데이터로 조정 |
| D-09 | 대기 시간 옵션 | 승인     | 3/5/10분 (1분 삭제, 기본 3분) |
| D-10 | 폰트 | 잠정     | 시스템 기본 폰트. Noto Sans KR 번들은 앱 용량과 함께 나중에 결정. 다운로드형 폰트는 사용하지 않음 |
| D-11 | Room 테스트 환경 | 승인 | `androidTest`를 로컬 에뮬레이터/기기에서 실행한다. PR #15의 IT-01/02 포함 계측 8개 PASSED(XML 근거는 PROGRESS.md). 실행 환경이 없으면 MANUAL_REQUIRED. Robolectric 도입은 별도 승인 |
| D-12 | 공휴일 처리 | 잠정     | 토·일만 주말 |
| D-13 | SMS 재시도 | 잠정     | 1회, 5분 뒤 |
| D-14 | targetSdk, 원스토어 요구 targetSdk | 승인 | 사람 결정 A: targetSdk 37 유지(compileSdk 37 유지). WP-08 이후 서비스·알람·소리 동작은 API 37 환경에서 G-1/G-2로 검증한다. 원스토어 targetSdk 요건은 출시 전 사람이 확인한다(현재 미확인). 이후 문제가 생기면 targetSdk 36으로 낮추는 재검토 가능. 버전 변경은 별도 승인 후 수행 |
| D-15 | DB 마이그레이션 정책 | 승인     | 첫 베타 배포 전까지 destructive 허용, 이후 정식 Migration 필수 |
| D-16 | SMS 이후 사용자가 응답했을 때 보호자에게 정정 문자 | **미결** | 구현하지 않음. `lateAckAt`만 기록 |
| D-17 | 홈 화면 통계 카드 구조, 캡션 글자 크기 | 잠정     | ON 시안 구조(아이콘/라벨/값 세로 배치), 캡션 15sp(시안). 접근성 검토 시 16sp 상향 검토 |
| D-18 | 알림 채널(소리/중요도) 설정 | 잠정(A 승인) | 2026-11-19 사용자 A 승인: LOW 무음/DEFAULT 시스템 기본 알림음·진동 없음 2채널 잠정 유지. 생성 후 앱이 바꿀 수 없으므로 출시 전 최종 확정 별도 |
| D-19 | Room DAO 쓰기 메서드 반환형 | 승인 | [PR #15](https://github.com/hck2025/Anbu/pull/15)의 사람 승인 및 구현을 근거로 삽입·Upsert는 Long, 수정·삭제는 Int 반환. Repository는 새 반환값을 무시해 Unit API 유지. SQL·Entity·DB version 1 변경 없음 |
| D-20 | Room KSP Kotlin 생성 옵션 | 잠정 | `room.generateKotlin=true`로 Java DAO의 Continuation 서명 충돌 해소(PR #15, Room 2.6.1). 로컬 JVM·빌드·계측 검증 통과. Room 버전 상향 시 옵션 필요성과 생성 코드 호환성을 재검토 |
| D-22 | 실시간 이동 증거·선택 걸음 | 승인 | 2026-11-16 사용자 선택 A. 저듀티 가속도계+단발 motion, 걸음 선택·이동 단위 환산. 수치 초안은 미검증, G-1b 실기기 검증 |
| D-23 | 보호자 최대 3명 | 승인 | 2026-11-16 사용자 승인. 기존 1번 키 유지·수신자별 결과/재시도, 첫 기록 WP의 테이블 도입 승인 |
| D-21 | 라이브러리 유입 매니페스트 권한 확인 | 승인 | 라이브러리 유입 권한은 병합 매니페스트 기준으로 확인하고 `INTERNET`은 없어야 한다. 새 권한 승인 범위는 AGENTS.md §5 및 해당 WP를 따른다 |

---

## 10. 알려진 한계 (앱 설명·보고서에 명시)

- 이 앱이 보는 것은 **사람이 아니라 폰**입니다. 폰을 두고 외출하거나 폰 없이 쓰러져 있으면 신호가 같습니다. 화면·충전·움직임을 조합해 완화할 뿐입니다.
- 걸음 센서나 잠금 화면이 없는 기기는 감지 정확도가 낮습니다.
- 서비스가 제조사 절전 정책으로 종료되면 감지가 지연됩니다. 완전한 보장은 불가능하며 사용자 안내와 복구 로직으로 완화합니다.
- 응급 구조 서비스와 의료 기기를 대체하지 않는 **보조 수단**입니다.
- 실제 응급 상황 데이터가 없어 탐지 성능은 연출 시나리오와 베타 사용 기준으로만 검증합니다.
- SMS 발송은 통신 상태, SIM, 권한, 요금제의 영향을 받습니다. 실패는 사용자에게 알리고 재시도하지만 성공을 보장하지 않습니다.

### 7-CR. CR 영향 테스트

- UT-05: FULL은 저듀티 가속도계 또는 허용된 걸음, BASIC은 단발 움직임/보안 잠금, 나머지 MINIMAL.
- UT-08: 단위 환산 후 20 경계, 단발·충전·진동 불인정, 이중 가산 방지. FakeClock.
- UT-12: 공백 소급은 선택 걸음만, 권한 없음 시간 기준 리셋, 재부팅 delta.
- UT-CR01: 걷기 주기/정지 노이즈/단발 충격/고주파 진동 분류, 순수 함수·Clock, 리스너 해제.
- UT-CR02: 최대3/필수1/중복/정규화/삭제당김/기존 값 호환. IT: 수신자 결과·재시도·스키마 v2.
- G-1 조건부 통과(사용자 판정): 기본 센서 인식 양호. 24시간·재부팅 상세 기록 미입력.
- CR-01 병합 후 G-1b 실기기 확인 → G-2 시작. WP-10 구현은 G-1b 전에 허용.
