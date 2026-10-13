# 안부지킴이 알고리즘 의사코드 + Room 설계 (초안)

> 설계 초안입니다. 컴파일 검증은 하지 않았으니 Android Studio에서 라이브러리 버전에 맞게 조정하세요.
> 임계값 수치(95%, 1.3배, 3h, 12h 등)는 출발점일 뿐이며, 베타 데이터로 조정하는 것을 전제로 합니다.

---

## 0. 전체 구조

```
[이벤트 수집]  ──▶  [활동 기록(Room)]  ──▶  [판정 엔진(순수 Kotlin)]  ──▶  [알림 단계 실행]
 화면/잠금해제        activity_event          InactivityEngine               AlarmManager
 충전/걸음/움직임      gap_log                 (안드로이드 의존성 없음)         알림 / SMS
                      alert_log
                      personal_threshold
```

- **판정 엔진은 안드로이드 API를 쓰지 않는 순수 Kotlin 클래스**로 만드세요.
  - 단위 테스트가 쉽습니다.
  - 기록된 로그를 다시 돌려 "고정 임계값 vs 적응형" 오프라인 비교 실험(검증 항목)에 그대로 재사용합니다.
- 시간은 `Clock` 같은 인터페이스로 주입해서 테스트 때 가짜 시간을 넣을 수 있게 하세요.

---

## 1. 상수와 설정

```kotlin
object Params {
    const val MIN_THRESHOLD_MIN = 180        // 하한 3시간
    const val HARD_CAP_MIN = 720             // 절대 상한 12시간 (학습으로도 넘지 않음)
    const val MIN_GAP_LOG_MIN = 60           // 이 이상 쉰 구간만 gap으로 기록
    const val LEARN_WINDOW_DAYS = 28         // 학습에 쓰는 기간
    const val FULL_TRUST_SAMPLES = 20        // 이 개수 이상이면 개인 기준 100% 반영
    const val MIN_SAMPLES_TO_START = 8       // 이 미만이면 고정 기준만 사용
    const val PERCENTILE = 0.95
    const val MARGIN = 1.3                   // 개인 상위 분위수에 곱하는 여유계수
    const val FEEDBACK_STEP_MIN = 15         // 오탐 응답 1회당 올리는 양
    const val FEEDBACK_MAX_MIN = 90          // 피드백 누적 상한
    const val FEEDBACK_DECAY_PER_WEEK_MIN = 15 // 매주 0 방향으로 되돌림
    const val PASSIVE_STEP_THRESHOLD = 20    // 알림 후 이만큼 걸으면 자동 확인
    const val IGNORE_AFTER_ALERT_SEC = 10    // 알림 직후 화면 켜짐 무시 (알림 자체가 화면을 켤 수 있음)
}
```

사용자 설정은 Room이 아니라 **DataStore**에 둡니다.

| 키 | 설명 |
|---|---|
| baseThresholdMin | 사용자가 고른 기본 기준(3/6/9/12시간) = 학습 전 고정 기준 |
| sleepStartMin / sleepEndMin | 수면 시작·종료 (자정 기준 분) |
| waitMinutes | 본인 확인 대기 시간 (1/3/5분) |
| guardianName / guardianPhone | 보호자 |
| pausedUntilTs | 일시정지 종료 시각 (0이면 해제) |
| monitoringEnabled | 감지 ON/OFF |
| lastActivityTs | 마지막 활동 시각 (재시작해도 이어가도록 저장) |
| lastStepRaw / lastStepBootCount | 걸음 센서 누적값 (재부팅 처리용) |
| onboardingCompleted | 온보딩 완료 여부 |

---

## 2. Room 테이블

### 2-1. Entity

```kotlin
// 원시 이벤트: 짧게만 보관 (최근 14일)
@Entity(tableName = "activity_event", indices = [Index("ts")])
data class ActivityEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long,            // epoch millis
    val type: Int,           // 아래 EventType
    val value: Int = 0       // 걸음 증가량 등
)
object EventType {
    const val STEP_DELTA = 1
    const val UNLOCK = 2
    const val SCREEN_ON = 3
    const val CHARGE_ON = 4
    const val CHARGE_OFF = 5
    const val MOTION = 6
}

// 30분 슬롯 집계: 그래프 표시 및 이후 확장용 (최근 90일)
@Entity(tableName = "slot_summary", primaryKeys = ["dayKey", "slot"])
data class SlotSummary(
    val dayKey: Int,         // 예: 20261011
    val slot: Int,           // 0..47
    val dayType: Int,        // 0=평일, 1=주말/공휴일
    val eventCount: Int,
    val stepSum: Int
)

// 활동 사이의 쉬는 구간 (수면 시간 제외 후의 길이) - 학습의 핵심 데이터
@Entity(tableName = "gap_log", indices = [Index("endTs"), Index("dayType")])
data class GapLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTs: Long,
    val endTs: Long,
    val gapMin: Int,         // 수면 겹침을 뺀 길이
    val dayType: Int,
    val triggeredAlert: Boolean // 이 구간 중 알림이 발생했는지 (학습 시 제외 판단용)
)

// 알림 한 건의 전 과정 기록
@Entity(tableName = "alert_log", indices = [Index("triggeredAt")])
data class AlertLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggeredAt: Long,
    val gapMin: Int,
    val thresholdMin: Int,
    val thresholdSource: Int,   // 0=고정, 1=개인/혼합
    val stage: Int,             // 0=무음, 1=소리, 2=SMS 발송 단계
    val resolvedAt: Long? = null,
    val resolution: Int? = null,// 0=버튼, 1=자동확인, 2=시간초과(SMS), 3=일시정지/해제
    val smsSentAt: Long? = null,
    val smsResult: Int? = null, // 0=성공 1=실패 2=권한없음
    val feedbackReason: Int? = null // 선택 응답: 0=외출 1=수면 2=폰 방치
)

// 개인 임계값 캐시 (dayType별 1행)
@Entity(tableName = "personal_threshold")
data class PersonalThreshold(
    @PrimaryKey val dayType: Int,
    val learnedMin: Int,        // 개인 분포 기반 계산값
    val sampleCount: Int,
    val feedbackAdjustMin: Int, // 오탐 피드백 누적(0..FEEDBACK_MAX_MIN)
    val updatedAt: Long
)
```

### 2-2. DAO 핵심 쿼리

```kotlin
@Dao
interface ActivityDao {
    @Insert suspend fun insertEvent(e: ActivityEvent)

    // 슬롯 집계: 없으면 만들고, 있으면 증가
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSlotIfAbsent(s: SlotSummary)
    @Query("UPDATE slot_summary SET eventCount = eventCount + 1, stepSum = stepSum + :steps " +
           "WHERE dayKey = :dayKey AND slot = :slot")
    suspend fun bumpSlot(dayKey: Int, slot: Int, steps: Int)

    @Insert suspend fun insertGap(g: GapLog)
    @Query("SELECT gapMin FROM gap_log WHERE dayType = :dayType AND endTs >= :sinceTs " +
           "AND triggeredAlert = 0 ORDER BY gapMin")
    suspend fun gapMinutesSince(dayType: Int, sinceTs: Long): List<Int>

    @Insert suspend fun insertAlert(a: AlertLog): Long
    @Update suspend fun updateAlert(a: AlertLog)
    @Query("SELECT * FROM alert_log WHERE resolvedAt IS NULL ORDER BY triggeredAt DESC LIMIT 1")
    suspend fun openAlert(): AlertLog?

    @Query("SELECT * FROM personal_threshold WHERE dayType = :dayType")
    suspend fun threshold(dayType: Int): PersonalThreshold?
    @Upsert suspend fun saveThreshold(t: PersonalThreshold)

    // 보관 기간 정리
    @Query("DELETE FROM activity_event WHERE ts < :ts") suspend fun purgeEvents(ts: Long)
    @Query("DELETE FROM slot_summary WHERE dayKey < :dayKey") suspend fun purgeSlots(dayKey: Int)
    @Query("DELETE FROM gap_log WHERE endTs < :ts") suspend fun purgeGaps(ts: Long)
}
```

- `@Upsert`는 Room 2.5 이상에서 쓸 수 있습니다. 버전을 확인하세요.
- 알림이 발생한 구간(`triggeredAlert = 1`)은 **학습에서 제외**합니다. 이상 상황이 정상 기준을 끌어올리는 걸 막기 위해서입니다.
- 이 테이블들의 데이터는 모두 기기 안에만 있습니다. 설정 화면에 "기록 삭제" 기능을 넣는 것을 권합니다.

---

## 3. 의사코드

### 3-1. 이벤트 수신 (수집 서비스)

```
onEvent(type, value, now):
    // (a) 알림 직후 자기 자신이 켠 화면은 무시
    if type == SCREEN_ON and now - lastAlertPostedAt < IGNORE_AFTER_ALERT_SEC: return

    // (b) 활동으로 인정할 이벤트인지 판정
    isActivity =
        type == UNLOCK
        or (type == STEP_DELTA and value > 0)
        or (type == MOTION)
        or (type == CHARGE_ON/CHARGE_OFF)      // 충전선 뽑고 꽂는 건 사람이 한 행동
        // SCREEN_ON 단독은 알림/전화로도 켜지므로 보조 신호로만 사용
    save event to activity_event
    bumpSlot(dayKey(now), slotOf(now), steps = value if STEP_DELTA else 0)

    if isActivity:
        closeGap(now)
        // (c) 열린 알림이 있으면 자동 확인 (수동 확인)
        open = openAlert()
        if open != null:
            if type == UNLOCK or (type == STEP_DELTA and stepSinceAlert >= PASSIVE_STEP_THRESHOLD):
                resolveAlert(open, resolution = AUTO_PASSIVE, now)
        lastActivityTs = now


closeGap(now):
    gap = minutesBetween(lastActivityTs, now) - sleepOverlapMinutes(lastActivityTs, now)
    if gap >= MIN_GAP_LOG_MIN:
        insertGap(GapLog(start=lastActivityTs, end=now, gapMin=gap,
                         dayType=dayTypeOf(now), triggeredAlert=(open alert existed)))
```

### 3-2. 걸음 센서 처리 (재부팅 대응)

```
onStepCounter(rawSinceBoot, now):
    if rawSinceBoot >= lastStepRaw:
        delta = rawSinceBoot - lastStepRaw
    else:
        // 재부팅으로 센서 값이 초기화됨
        delta = rawSinceBoot
    lastStepRaw = rawSinceBoot
    if delta > 0: onEvent(STEP_DELTA, delta, now)
```

### 3-3. 주기 판정

```
evaluate(now):                         // WorkManager/AlarmManager로 주기 호출
    if not monitoringEnabled: return
    if now < pausedUntilTs: return
    if isInSleepWindow(now): return
    if openAlert() != null: return     // 이미 진행 중인 알림 있음

    gap = minutesBetween(lastActivityTs, now) - sleepOverlapMinutes(lastActivityTs, now)
    threshold = computeThreshold(dayTypeOf(now))

    if gap >= threshold.minutes:
        startAlertLadder(gap, threshold, now)
```

- WorkManager의 주기 작업 최소 간격은 15분입니다. 시간 단위 임계값에서는 문제없지만, 알림 단계(분 단위 대기)는 아래처럼 **AlarmManager**로 예약하세요.
- 이 앱의 핵심은 절전(Doze) 환경에서도 알림이 가는 것입니다. 정확한 알람 권한과 제조사별 절전 정책은 실기기로 확인하세요.

### 3-4. 임계값 계산 (개인화의 핵심)

```
computeThreshold(dayType):
    base = baseThresholdMin                      // 사용자가 고른 고정 기준
    samples = gapMinutesSince(dayType, now - LEARN_WINDOW_DAYS days)   // 정렬된 목록
    n = samples.size

    if n < MIN_SAMPLES_TO_START:
        return Threshold(clamp(base), source = 고정)

    p = percentile(samples, PERCENTILE)           // 예: 상위 95% 쉬는 시간
    learned = p * MARGIN
    adj = personal_threshold(dayType).feedbackAdjustMin
    personal = learned + adj

    w = min(1.0, n / FULL_TRUST_SAMPLES)          // 데이터가 쌓일수록 개인 기준 비중↑
    blended = w * personal + (1 - w) * base

    return Threshold(clamp(blended, MIN_THRESHOLD_MIN, HARD_CAP_MIN), source = 개인/혼합)

percentile(sortedList, p):
    idx = ceil(p * n) - 1
    return sortedList[clamp(idx, 0, n-1)]
```

- 학습이 임계값을 **낮출 수도 있고 높일 수도 있습니다.** 어느 쪽이든 3시간 하한과 12시간 상한 안에서만 움직입니다.
- 평균보다 분위수를 쓰는 이유는 극단값(며칠 여행 등)에 덜 흔들리고, "이 사람의 평소 최대 쉬는 시간"이라는 의미가 직관적이기 때문입니다.

### 3-5. 알림 단계 (귀찮음 최소화)

```
startAlertLadder(gap, threshold, now):
    if alertsToday() >= MAX_ALERTS_PER_DAY: return          // 알림 예산 (예: 3회)
    if now - lastResolvedAlertTs < COOLDOWN (예: 60분): return

    id = insertAlert(triggeredAt=now, gapMin=gap, thresholdMin=threshold.minutes,
                     thresholdSource=threshold.source, stage=0)

    // 단계별 알람 예약 (waitMinutes = 사용자 설정, 예: 3분)
    postNotification(silent, action="괜찮아요")              // 단계 0: 무음
    schedule(now + waitMinutes * 0.5, ->  escalateToSound(id))   // 단계 1: 소리
    schedule(now + waitMinutes,       ->  sendGuardianSms(id))   // 단계 2: SMS


escalateToSound(id):
    if alert(id).resolvedAt != null: return
    postNotification(sound, action="괜찮아요")
    updateStage(id, 1)


sendGuardianSms(id):
    if alert(id).resolvedAt != null: return
    result = trySendSms(guardianPhone, message)
    update alert(id): stage=2, smsSentAt=now, smsResult=result, resolution=TIMEOUT_SMS
    if result != 성공: showLocalFailureNotice()              // 조용히 실패하지 않기
```

### 3-6. 응답과 학습

```
onUserTapsOk(alertId, now):
    resolveAlert(alert, resolution = BUTTON, now)

resolveAlert(alert, resolution, now):
    cancelScheduledAlarms(alert)
    update alert: resolvedAt = now, resolution = resolution
    dismissNotification()

    // 피드백 학습: 소리 단계 이전에 사용자가 스스로 응답 = 오탐 가능성
    if resolution in (BUTTON, AUTO_PASSIVE) and alert.stage <= 1:
        t = personal_threshold(dayType(alert.triggeredAt))
        t.feedbackAdjustMin = min(t.feedbackAdjustMin + FEEDBACK_STEP_MIN, FEEDBACK_MAX_MIN)
        save(t)
    // SMS까지 간 사례는 임계값을 낮추지도, 올리지도 않음 (안전 우선)
```

- 피드백 반영은 **임계값을 올리는 방향만** 허용하고 최대 90분으로 제한합니다.
- 학습이 점점 둔감해지는 문제를 막기 위해 매주 한 번 감쇠합니다.

```
weeklyMaintenance(now):
    for dayType in (0, 1):
        t = personal_threshold(dayType)
        t.feedbackAdjustMin = max(0, t.feedbackAdjustMin - FEEDBACK_DECAY_PER_WEEK_MIN)
        t.learnedMin = recomputeLearned(dayType); t.sampleCount = ...
        save(t)
    purgeEvents(now - 14 days); purgeSlots(now - 90 days); purgeGaps(now - 56 days)
```

### 3-7. 수면 겹침 계산 (자정을 넘는 경우 주의)

```
sleepOverlapMinutes(startTs, endTs):
    total = 0
    for each calendar day D touched by [startTs, endTs]:
        sleepStart = D at sleepStartMin
        sleepEnd   = D at sleepEndMin
        if sleepEndMin <= sleepStartMin:     // 예: 23:00~07:00은 자정을 넘음
            sleepEnd = sleepEnd + 1 day
        total += overlap([startTs, endTs], [sleepStart, sleepEnd])
    return total
```

이 함수는 버그가 나기 쉬워서 반드시 단위 테스트를 만드세요.

---

## 4. 테스트 계획 (순수 Kotlin 엔진 기준)

| 테스트 | 확인 내용 |
|---|---|
| sleepOverlap | 자정 걸침, 하루 이상 구간, 수면 없는 경우 |
| percentile / computeThreshold | 샘플 부족 → 고정 기준, 샘플 충분 → 개인 기준, 하한/상한 클램프 |
| stepCounter 재부팅 | raw 값이 줄어든 경우 delta 처리 |
| 수동 확인 | 알림 직후 SCREEN_ON 무시, UNLOCK은 확인 처리 |
| 알림 예산·쿨다운 | 하루 횟수 초과 시 추가 알림 없음 |
| 피드백 | 상한 90분, 주간 감쇠 |

## 5. 오프라인 비교 실험 (검증 항목용)

```
replay(events, params, mode):            // mode = 고정 | 적응형
    engine = InactivityEngine(params, fakeClock)
    for e in events sorted by ts:
        engine.advanceTo(e.ts)           // 그 사이 evaluate() 반복 호출
        engine.onEvent(e)
    return engine.alertLog

비교 지표:  주당 알림 횟수(오탐 포함), 알림당 사용자 개입 필요 여부,
            연출한 이상 시나리오의 탐지 지연 시간
```

- 베타 참가자의 **동의를 받고** 이벤트 로그를 내보내(기기에서 파일로 추출) 같은 데이터에 두 모드를 돌립니다.
- 실제 응급 상황 데이터는 없으니, 이상 탐지 성능은 "연출 시나리오" 기준이라는 점을 보고서에 명시하세요.

## 6. 구현 순서 제안

1. Room 테이블 + DAO + 이벤트 수집(걸음, 잠금 해제, 충전)
2. gap_log 기록 + sleepOverlap 구현 및 테스트
3. 고정 임계값 판정 + 알림 단계(3-5)
4. 수동 확인(자동 확인) + 알림 예산
5. 적응형 임계값(3-4) + 피드백(3-6)
6. 오프라인 replay 도구와 비교 실험

1~4가 v1, 5가 v1.5입니다. 5는 시간이 부족하면 "고정 vs 적응형 비교 실험 결과"를 보고서의 향후 과제로 남겨도 됩니다.
