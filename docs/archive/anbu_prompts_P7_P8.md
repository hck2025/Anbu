# 안부지킴이 Gemini 프롬프트 P7·P8 (수집 서비스 / 마감 알람·알림 단계)

> P1~P6(`anbu_android_studio_setup_and_prompts.md`)이 빌드되고 커밋된 뒤에 쓰는 문서입니다.
> **이 영역은 AI가 가장 많이 틀리는 곳**입니다. 서비스, 알람, 절전(Doze), 권한은 OS 버전과 제조사에 따라 동작이 다릅니다.
> 아래 "공식 문서 대조 항목"은 제가 확인하지 못한 내용이므로 구현 전에 developer.android.com에서 직접 확인하세요. 에뮬레이터에서 돌아도 실기기에서 죽는 일이 흔하니, 각 단계 끝의 **실기기 시험**을 건너뛰지 마세요.

---

## 0. 시작 전에

### 0-1. 사전 조건
- P1~P6가 빌드되고 커밋되어 있다 (Room, DataStore, 순수 판정 함수, 화면 뼈대).
- `docs/` 폴더에 `anbu_algorithm_and_room_design_v2.md`가 있다.
- **실기기 1대 이상** 연결되어 있다 (가능하면 제조사가 다른 폰 2대).
- Git이 깨끗한 상태다. 각 하위 단계(P7-A, P7-B, P8-A, P8-B, P8-C)가 끝날 때마다 커밋하세요.

### 0-2. v2 설계 문서 보완 (docs/anbu_v2_addendum.md로 저장해서 함께 첨부)

v2 설계를 구현하려고 보니 보완할 점이 생겨서 정리했습니다. **제가 바꾼 부분이니 동의하는지 확인한 뒤 쓰세요.**

```markdown
# v2 보완 사항 (P7·P8 구현용)

1. 모니터링 공백 판정에 "서비스 생존 추적"을 추가한다.
   - 프로세스 안에만 존재하는 ServiceAliveTracker.aliveSince(서비스가 onCreate된 시각, 종료되면 0)를 둔다.
   - recoverIfNeeded는 트리거가 WORKER/ALARM일 때, 서비스가 중단 없이 살아 있었다면(aliveSince != 0)
     공백으로 보지 않고 하트비트만 갱신한다. (CPU가 절전으로 멈춰 하트비트가 늦어진 것을 공백으로 오인하지 않기 위해서)
   - SERVICE_START와 BOOT 트리거는 항상 시간 기준(HEARTBEAT_TOLERANCE_MIN)으로 공백 여부를 판정한다.
2. 하트비트 주기를 WorkManager 최소 주기에 맞춘다.
   - HEARTBEAT_INTERVAL_MIN = 15, HEARTBEAT_TOLERANCE_MIN = 40 (v2 문서의 10/25에서 변경).
   - 하트비트는 (a) 이벤트 flush 때, (b) 서비스 시작 때, (c) WorkManager 15분 작업 때 기록한다.
3. 알림 권한이 없는 상태에서 알림 단계가 시작되는 경우의 정책 (경계 사례)
   - 사용자는 알림에 응답할 수 없으므로, 기본 정책은 "안전 우선: 대기 시간 후 SMS 단계를 그대로 진행"으로 한다.
   - 정책은 상수 한 곳(NOTIFICATION_BLOCKED_POLICY)에서 바꿀 수 있게 한다. 최종 정책은 개발자가 결정한다.
   - 정상 흐름에서는 알림 권한 없이 감지를 켤 수 없도록 P9에서 막는다.
4. 디버그 빌드 안전장치
   - 디버그 빌드의 SMS 발송은 기본이 "dry-run(실제 문자 발송 안 함, 로그와 알림만)"이다. 실제 발송은 사용자가 명시적으로 켠다.
   - 디버그 빌드에서는 무활동 임계값과 알림 대기 시간을 짧게 덮어쓰는 도구를 제공한다.
5. 움직임 신호는 상시 가속도계 폴링을 쓰지 않는다.
   - TYPE_SIGNIFICANT_MOTION(한 번 발생 후 재등록하는 트리거 센서)이 있으면 사용하고, 없으면 움직임 신호 없이 진행한다.
```

### 0-3. P7·P8 추가 규칙 블록 (P1~P6의 공통 규칙 블록 뒤에 이어서 붙이기)

```text
[P7·P8 추가 규칙]
- 먼저 기존 코드(data/, logic/, ui/)를 읽고, 이미 있는 클래스·함수 이름과 시그니처를 그대로 쓴다. 이름이 다르면 기존 이름을 따르고 알려 준다.
- 안드로이드 의존 코드(Service, Receiver, AlarmManager, SmsManager, 센서)와 판정 로직을 분리한다. 판정은 logic의 순수 함수를 호출하고, 안드로이드 쪽은 얇은 어댑터로 둔다.
- 테스트 가능성을 위해 시스템 의존 부분은 인터페이스로 분리한다 (예: AlarmGateway, NotificationGateway, SmsGateway, StepReader).
- Handler.postDelayed나 Timer로 "몇 분 뒤에 실행"을 구현하지 않는다. 절전 중에는 멈춘다. 시각 기반 실행은 AlarmManager 또는 WorkManager로 한다.
- 가속도계를 상시 폴링하지 않는다. 센서 리스너는 필요할 때만 등록하고 반드시 해제한다.
- BroadcastReceiver에서 긴 작업을 하지 않는다. DB 작업이 필요하면 goAsync()와 코루틴을 쓰되 10초 안에 끝내고, 더 오래 걸리면 WorkManager로 넘긴다.
- PendingIntent는 FLAG_IMMUTABLE을 기본으로 쓴다(변경이 필요한 경우만 FLAG_MUTABLE, 이유를 주석으로).
- 알림을 눌렀을 때 서비스나 리시버를 거쳐 Activity를 시작하는 구조(notification trampoline)를 쓰지 않는다. contentIntent는 Activity를 직접 가리킨다.
- API 레벨별 분기(26, 29, 31, 33, 34)는 코드 주석에 근거를 남기고, 확신이 없는 동작은 "공식 문서 확인 필요" TODO로 표시한다. 추측으로 단정하지 않는다.
- 예외를 삼키지 않는다. 서비스 시작 실패, 권한 없음, 알람 예약 실패는 로그와 사용자 알림(조용한 알림)으로 남긴다.
- 로그는 android.util.Log를 쓰되 개인정보(보호자 번호 전체, 걸음 수 원본)를 출력하지 않는다.
```

---

## 1. P7: 수집 서비스와 하트비트

### 공식 문서 대조 항목 (P7 구현 전·후에 확인)

| # | 확인할 것 | 왜 |
|---|---|---|
| 1 | 포그라운드 서비스 **종류(foregroundServiceType)** 와 종류별 필요 권한 (API 34 이상) | 이 앱에 맞는 종류(health, specialUse 등)와 **런타임 선행 조건**이 다릅니다. 걸음 권한이 없는 상태에서 서비스를 시작하면 예외가 날 수 있는지 확인하세요 |
| 2 | **백그라운드에서 포그라운드 서비스 시작 제한** (API 31 이상)과 예외 사유 | WorkManager나 알람에서 서비스를 되살릴 수 있는지, 부팅 수신기에서 시작 가능한 종류가 제한되는지 |
| 3 | ACTIVITY_RECOGNITION 런타임 권한 시점 (API 29 이상) | 걸음 센서 접근 조건 |
| 4 | TYPE_STEP_COUNTER의 동작: 재부팅 시 초기화, 배치(`maxReportLatencyUs`) 지원 | 걸음 증가량 계산과 배터리 |
| 5 | TYPE_SIGNIFICANT_MOTION(트리거 센서) 사용법: 한 번 발생하면 자동 해제되어 재등록 필요 | 움직임 신호 구현 |
| 6 | 화면 켜짐/꺼짐, USER_PRESENT, 전원 연결 브로드캐스트의 **동적 등록** 요건과 버전별 플래그 | 매니페스트 등록이 안 되는 브로드캐스트 |
| 7 | WorkManager PeriodicWork 최소 간격(15분)과 Doze 중 지연 | 안전망 용도 |
| 8 | (선택) `ApplicationExitInfo`로 프로세스 종료 사유 확인 가능 여부 (API 30 이상) | 공백 원인 분류를 더 정확히 하고 싶을 때 |
| 9 | 제조사별 백그라운드 제한 (dontkillmyapp 같은 커뮤니티 자료) | 삼성, 샤오미, 화웨이 등에서 서비스가 죽는 패턴 |

---

### [P7-A] 신호 등급 판별 + 수집 서비스 + 이벤트 기록

> 첨부: `anbu_algorithm_and_room_design_v2.md`, `anbu_v2_addendum.md`

```text
(P1~P6의 공통 규칙 블록과 P7·P8 추가 규칙 블록을 여기에 붙여 넣기)

첨부한 설계 문서 anbu_algorithm_and_room_design_v2.md 의 4장(신호 등급), 5-1, 5-2, 5-10과 anbu_v2_addendum.md 를 바탕으로 구현해 주세요.
이번 단계(P7-A)에서는 "신호 등급 판별, 포그라운드 서비스, 이벤트 수집과 기록"까지만 만듭니다. 하트비트, 공백 복구, 알람, 알림 단계, SMS는 만들지 마세요(필요한 자리는 TODO와 빈 인터페이스로).

0. 먼저 기존 data/, logic/ 코드를 읽고 그 이름과 시그니처를 그대로 사용하세요. P6에 없는 순수 함수가 필요하면 logic에 추가하세요.

1. 순수 함수 (logic, 안드로이드 의존 없음, 단위 테스트 포함)
- stepDelta(raw, lastRaw, rebooted): 재부팅이면 raw를 그대로, 아니면 raw - lastRaw (음수는 재부팅으로 간주).
- isRebooted(bootStampNow, lastBootStamp, toleranceMs): 부팅 시각 추정값(System.currentTimeMillis() - SystemClock.elapsedRealtime())이 허용 오차 이상 다르면 재부팅. 입력은 숫자만 받고 안드로이드 클래스는 호출하지 않으세요.
- shouldCountScreenOffAsUnlock(lockSecure, screenOnDurationMs): 잠금 화면이 없는 폰에서 화면이 INSECURE_LOCK_MIN_SCREEN_ON_SEC 이상 켜져 있었으면 true.
- dayKey(ts, zone), slotOf(ts, zone), dayTypeOf(ts, zone): 평일/주말은 토·일만 주말로 하고 "공휴일은 TODO"로 표시.
- 위 함수들의 단위 테스트(Asia/Seoul): 재부팅 경계, 자정 경계 슬롯, 평일/주말.

2. 매니페스트
- 권한: ACTIVITY_RECOGNITION, POST_NOTIFICATIONS, FOREGROUND_SERVICE, 선택한 서비스 종류에 필요한 권한, RECEIVE_BOOT_COMPLETED. (SEND_SMS와 알람 권한은 P8에서 추가합니다.) INTERNET, 위치, 마이크, UsageStats 권한은 추가하지 마세요.
- MonitoringService를 등록하고 android:exported="false", foregroundServiceType을 지정하세요.
- 서비스 종류 후보(health, specialUse 등)의 장단점과 "선행 조건"을 답변 글로 먼저 설명하고, 가장 적합한 하나를 적용하세요. 선택 근거와 "공식 문서·스토어 정책 확인 필요" TODO를 코드 주석에 남기세요. API 34 이상에서 걸음 권한이 없을 때 서비스 시작이 실패할 가능성이 있으면, 그 처리(예외 처리 + 대체 경로)도 설명하세요.

3. 알림 채널 (notify/NotificationChannels.kt, Application.onCreate에서 생성)
- 상시 서비스용: 중요도 최소, 소리·진동·배지 없음, 이름 "안부 감지 상태".
- (P8에서 쓸 채널 두 개는 이번에 만들지 말고 상수 ID만 정의해 두세요.)

4. 기기 신호 등급 (sensor/DeviceCapabilities.kt)
- hasStepCounter, hasSignificantMotion, lockSecure(KeyguardManager.isDeviceSecure)를 조회하고, 문서 4장의 규칙으로 SignalLevel(FULL/BASIC/MINIMAL)을 결정해 SettingsRepository에 저장하세요. 앱 시작 시와 앱 업데이트 후 다시 판별합니다.
- 등급 판별 로직은 순수 함수 detectSignalLevel(hasStep, hasMotion, lockSecure)로 분리하고 단위 테스트를 만드세요.

5. 수집 서비스 (sensor/MonitoringService.kt, 포그라운드 서비스)
- onCreate에서 상시 알림 채널을 확인하고 startForeground를 호출하세요(API 34의 서비스 종류 지정 호출 방식 포함). 알림 제목 "안부를 지켜보고 있어요", 내용 "안부 감지 중이에요". 알림을 누르면 앱 홈으로 이동(Activity 직접 지정).
- 다음 신호를 서비스 안에서 동적 등록하고 onDestroy에서 모두 해제하세요.
  a) ACTION_SCREEN_ON / SCREEN_OFF / USER_PRESENT
  b) ACTION_POWER_CONNECTED / POWER_DISCONNECTED
  c) 걸음 센서(TYPE_STEP_COUNTER): 센서가 있을 때만. 배치 지연(maxReportLatencyUs)을 지정해 깨어나는 횟수를 줄이되, 값은 상수로 두고 "기기별 실측 필요" 주석을 남기세요. 센서가 없으면 건너뛰고 로그만 남기세요.
  d) 움직임: TYPE_SIGNIFICANT_MOTION이 있으면 TriggerEventListener로 등록하고, 발생할 때마다 활동으로 기록한 뒤 재등록하세요. 없으면 건너뜁니다. 가속도계를 상시 폴링하지 마세요.
- 잠금 화면이 없는 폰(lockSecure=false)에서는 SCREEN_ON 시각을 기억해 두었다가 SCREEN_OFF 때 shouldCountScreenOffAsUnlock이 true이면 UNLOCK 이벤트로 기록하세요. 잠금 화면이 있는 폰은 USER_PRESENT를 UNLOCK으로 기록하세요. SCREEN_ON 단독은 활동으로 인정하지 않습니다.
- 걸음 처리: 센서 값(rawSinceBoot)이 들어오면 isRebooted와 stepDelta로 증가량을 계산해 STEP_DELTA 이벤트로 기록하고, lastStepRaw와 lastBootStamp를 갱신하세요.
- 서비스는 START_STICKY로 하되, 서비스가 종료되어도 앱이 죽지 않게 예외 처리하세요.

6. 이벤트 기록 (sensor/ActivityRecorder.kt, 안드로이드 클래스 의존 최소)
- onActivity(type, value, now): 문서 5-1 규칙대로 활동 인정 여부를 판정하고, 걸음 증가량과 이벤트 수를 메모리 버퍼에 모으세요.
- DB에 즉시 쓰지 말고 STEP_FLUSH_INTERVAL_MIN(5분)마다, 그리고 SCREEN_OFF 때와 서비스 onDestroy 때 flush하세요(경과 시간 검사는 이벤트 수신 시점에 합니다. 타이머를 쓰지 마세요). flush에서 slot_summary(insertSlotIfAbsent + bumpSlot)와 lastActivityTs, lastStepRaw를 저장합니다.
- lastActivityTs 값은 메모리에서 즉시 갱신하고 DataStore 저장은 flush 때 하세요.
- 활동이 들어오면 closeGap(now)을 문서 5-10대로 실행해 gap_log에 저장하세요(reliable은 overlapsMonitoringGap 결과로 계산, triggeredAlert는 openAlert() 존재 여부로).
- 알림 직후 IGNORE_AFTER_ALERT_SEC 동안의 SCREEN_ON 무시 규칙은 인터페이스 훅(AlertStateProvider.lastAlertPostedAt)으로만 만들고 기본 구현은 0을 돌려주세요(P8에서 구현).
- 활동 발생을 알리는 인터페이스 ActivityObserver를 만드세요(P8의 수동 확인이 사용합니다). 기본 구현은 아무것도 하지 않습니다.
- LOG_RAW_EVENTS(BuildConfig 기반, 디버그 기본 true, 릴리스 false)가 true일 때만 activity_event에 원시 이벤트를 저장하세요. 14일 지난 데이터 정리 함수는 만들되 호출은 P7-B에서 합니다.

7. 제어 (sensor/MonitoringController.kt)
- start(context), stop(context), isRunning() 세 함수만 만드세요. 화면의 "안부 감지" 토글에는 연결하지 마세요(P9에서 연결).

8. 디버그 화면 (BuildConfig.DEBUG일 때만, 라우트 "debug")
- 표시: 신호 등급, 서비스 실행 여부, lastActivityTs(사람이 읽는 형식), 버퍼에 쌓인 이벤트 수, 오늘 슬롯 집계 합계, 최근 gap_log 5건(gapMin, reliable).
- 버튼: 서비스 시작, 서비스 종료, 지금 flush, 권한 요청(걸음, 알림).
- 설정 메인 화면에 디버그 빌드에서만 "디버그" 진입 행을 추가하세요.

9. 하지 말 것
- 하트비트, 공백 복구, 마감 알람, 알림 단계, SMS, 부팅 수신기, WorkManager 작업은 만들지 마세요.
- 서비스 알림 문구 외의 UI 문자열을 하드코딩하지 마세요(디버그 화면은 예외로 하되 한국어로).

응답 끝에 (1) 바꾼 파일 목록 (2) 서비스 종류 선택 근거와 공식 문서 확인이 필요한 항목 (3) 실기기에서 확인하는 방법을 정리해 주세요.
```

**확인할 것**
- 빌드 성공, 단위 테스트 통과.
- 디버그 화면에서 서비스를 켜면 **상시 알림이 뜨고 앱이 죽지 않는지** (특히 API 34 이상 폰).
- 폰을 만지고 화면을 켜 보면 이벤트가 쌓이고, 5분 뒤 또는 화면을 끄면 flush되어 슬롯 합계가 늘어나는지.
- 걸음 센서가 있는 폰에서 걸으면 걸음 이벤트가 늘어나는지, 센서가 없는 에뮬레이터에서 등급이 BASIC/MINIMAL로 떨어지는지.

---

### [P7-B] 하트비트 · 공백 복구 · 부팅 · 안전망

> 첨부: `anbu_algorithm_and_room_design_v2.md`, `anbu_v2_addendum.md`

```text
(P1~P6의 공통 규칙 블록과 P7·P8 추가 규칙 블록을 여기에 붙여 넣기)

첨부한 설계 문서 anbu_algorithm_and_room_design_v2.md 의 5-3(하트비트와 공백 복구), 5-8(주간 정리)과 anbu_v2_addendum.md 를 바탕으로 구현해 주세요.
이번 단계(P7-B)에서는 "하트비트, 모니터링 공백 복구, 부팅 후 복구, WorkManager 안전망"까지 만듭니다. 마감 알람, 알림 단계, SMS는 만들지 마세요.
P7-A에서 만든 MonitoringService, ActivityRecorder, DeviceCapabilities를 먼저 읽고 이어서 작업하세요.

1. 상수 변경
- logic의 Params에서 HEARTBEAT_INTERVAL_MIN을 15, HEARTBEAT_TOLERANCE_MIN을 40으로 바꾸고(보완 사항 2), 영향을 받는 테스트를 수정하세요.

2. 서비스 생존 추적 (sensor/ServiceAliveTracker.kt)
- 프로세스 메모리에만 있는 object: aliveSince(Long, 기본 0). MonitoringService.onCreate 끝에서 현재 시각으로 설정하고 onDestroy에서 0으로 되돌리세요.
- 주의: 설정 시점은 "공백 복구 판정이 끝난 뒤"여야 합니다(아래 3번 순서 참고).

3. 공백 복구 (logic은 순수 함수, 안드로이드 연동은 어댑터)
- 순수 함수/클래스(logic/RecoveryPlanner.kt): 입력(now, lastHeartbeatTs, trigger(SERVICE_START/BOOT/WORKER), serviceAlive, signalLevel, stepsDuringGap) → 출력(RecoveryResult: NoGap / Gap(reason, recoveredAs, newLastActivityTs)).
  - now < last: 시계가 뒤로 돌아감 → 공백으로 기록(reason=시계변경), 활동 시계 리셋.
  - now - last <= HEARTBEAT_TOLERANCE_MIN: NoGap.
  - trigger가 WORKER이고 serviceAlive=true: NoGap(하트비트만 갱신).
  - 그 외 공백: 문서 5-3의 세 갈래(P6의 decideRecovery 재사용): 걸음 >= RECOVERY_STEP_MIN → 활동 증거로 리셋 / 걸음 센서가 있고 걸음이 적음 → 시계 유지(공백도 무활동 계산) / 센서 없음 → 증거 없음으로 리셋.
  - reason은 trigger가 BOOT면 재부팅, 그 외는 프로세스 종료 추정.
- 단위 테스트(Asia/Seoul, 가짜 시각): 정상 범위 내, 시계 뒤로, 공백+걸음 많음/없음/센서 없음 세 갈래, WORKER+서비스 생존, SERVICE_START는 serviceAlive와 상관없이 시간 기준.
- 어댑터(sensor/RecoveryCoordinator.kt): recoverIfNeeded(now, trigger)를 실행해 MonitoringGap 저장, lastActivityTs와 lastStepRaw 갱신, lastHeartbeatTs 갱신을 처리하세요. 걸음 증거는 StepReader.readOnce(timeoutMs)로 센서 누적값을 한 번 읽어 계산합니다.
  - StepReader는 인터페이스로 만들고 구현은 센서 리스너를 등록해 첫 이벤트를 받으면 해제하는 suspend 함수(타임아웃 시 null → 증거 없음(-1))로 하세요. 구현에 isRebooted/stepDelta를 재사용하세요.
- 공백이 GAP_NOTICE_AFTER_MIN(180분) 이상이고 마지막 안내(lastGapNoticeTs)로부터 24시간이 지났으면 소리 없는 알림 "안부 감지가 잠시 멈췄었어요"를 한 번 띄우세요(채널은 상시 서비스용과 별도의 "안내" 채널, 중요도 낮음).

4. 서비스 연결
- MonitoringService.onCreate 순서: (1) 채널과 startForeground (2) recoverIfNeeded(SERVICE_START) (3) ServiceAliveTracker.aliveSince 설정 (4) 하트비트 기록 (5) 수집 리스너 등록.
- ActivityRecorder의 flush 시점에도 하트비트(lastHeartbeatTs)를 갱신하세요.
- 마감 알람 재설정과 알림 단계 정리는 인터페이스 두 개(DeadlineScheduler.reschedule(now), AlertReconciler.reconcile(now))로 만들고 기본 구현은 TODO 로그만 남기세요(P8에서 구현).

5. 안전망 (WorkManager)
- sensor/SafetyNetWorker.kt: 15분 주기 PeriodicWork(고유 이름으로 중복 등록 방지, 앱 시작 시와 부팅 후 등록). 하는 일: (1) recoverIfNeeded(WORKER) (2) monitoringEnabled인데 서비스가 죽어 있으면 서비스 재시작 시도 (3) 14일 지난 이벤트 등 주간 정리가 필요한 날이면 실행(문서 5-8) (4) DeadlineScheduler.reschedule 호출.
- 백그라운드에서 포그라운드 서비스를 시작할 수 없는 경우(Android 12 이상 제한)를 처리하세요: 예외(ForegroundServiceStartNotAllowedException 등)를 잡고, 소리 없는 알림 "안부 감지가 멈췄어요. 눌러서 다시 켜 주세요"(contentIntent는 앱 홈 Activity 직접 지정)를 하루 한 번만 띄우세요. 이 제한과 예외 사유는 공식 문서 확인이 필요하다고 주석으로 남기세요.

6. 부팅 후 복구 (notify/BootReceiver.kt)
- BOOT_COMPLETED와 MY_PACKAGE_REPLACED를 받아서: recoverIfNeeded(BOOT), SafetyNetWorker 재등록, monitoringEnabled이면 서비스 시작을 시도하세요(백그라운드 서비스 시작 제한에 걸리면 위 5번과 같은 알림). 매니페스트에 exported=false로 등록하세요.
- 알람은 재부팅 시 사라지므로 DeadlineScheduler.reschedule과 AlertReconciler.reconcile 호출 자리를 남기세요.

7. 디버그 화면 확장 (BuildConfig.DEBUG일 때만)
- 표시 추가: lastHeartbeatTs, aliveSince, 최근 monitoring_gap 5건(reason, 길이, stepEvidence, recoveredAs), 안전망 마지막 실행 시각.
- 버튼 추가: "지금 하트비트 기록", "공백 시뮬레이션(lastHeartbeatTs를 N분 전으로 설정)".

8. 하지 말 것
- 마감 알람, 알림 단계, 알림 액션, SMS는 만들지 마세요. UI 토글 연결도 하지 마세요.

응답 끝에 (1) 바꾼 파일 목록 (2) 공식 문서 확인이 필요한 항목 (3) 실기기 시험 방법(프로세스 강제 종료, 재부팅)을 정리해 주세요.
```

**확인할 것**
- 단위 테스트(`RecoveryPlanner`) 통과.
- **서비스 강제 종료 시험**: 서비스를 켠 뒤 `adb shell am force-stop <패키지>`로 종료 → 앱을 다시 열어 서비스 시작 → 디버그 화면에 monitoring_gap이 기록되는지.
- **재부팅 시험**: 서비스를 켠 채 재부팅 → 부팅 후 서비스가 되살아나거나(허용되는 경우) "멈췄어요" 알림이 뜨는지, gap에 reason=재부팅이 기록되는지.
- **절전 중 오탐 확인**: 화면을 끄고 1~2시간 방치한 뒤 폰을 깨웠을 때, 서비스가 살아 있었다면 **공백이 기록되지 않는지**(보완 사항 1이 작동하는지).

#### [P7 게이트] 24시간 생존 시험 (P8로 넘어가기 전)
서비스를 켠 채 평소처럼 하루 들고 다니고, 다음 날 디버그 화면에서 monitoring_gap과 이벤트 수를 확인하세요. 공백이 자주 생기면 그 기기의 제조사 절전 정책이 서비스를 죽이고 있다는 뜻이고, 이후 단계의 대응(배터리 최적화 안내)이 필요합니다. **이 결과(서비스 생존율)는 보고서의 검증 항목이 됩니다.**

---

## 2. P8: 마감 알람, 알림 단계, SMS

### 공식 문서 대조 항목 (P8 구현 전·후에 확인)

| # | 확인할 것 | 왜 |
|---|---|---|
| 1 | **정확한 알람 권한** (SCHEDULE_EXACT_ALARM, USE_EXACT_ALARM)의 API 31 이상 동작, 기본 부여 여부, `canScheduleExactAlarms()`, 설정 화면 이동 방법 | 권한이 없으면 정확한 알람 예약이 실패합니다. 특히 최신 API에서는 기본 거부일 수 있습니다 |
| 2 | **USE_EXACT_ALARM이 허용되는 앱 범주**와 스토어 정책 | 이 앱이 해당 범주인지, 원스토어 정책은 어떤지 확인 |
| 3 | `setAlarmClock`의 Doze 처리와 권한 요구, 상태바 아이콘 부작용 | SMS 단계 알람의 기본 방식 후보 |
| 4 | `setExactAndAllowWhileIdle` 및 `setAndAllowWhileIdle`의 **Doze 중 호출 빈도 제한** | 소리 단계와 SMS 단계가 몇 분 간격으로 붙어 있어 제한에 걸릴 수 있음 |
| 5 | BroadcastReceiver `goAsync()` 제한 시간 | 알람 수신 후 DB 작업과 SMS 발송 |
| 6 | **알림 트램펄린 제한**(API 31 이상)과 PendingIntent 요구사항(FLAG_IMMUTABLE) | 알림 액션과 콘텐츠 인텐트 구현 |
| 7 | **전체 화면 알림(Full-screen intent)** 의 API 34 이상 제한 | 이번 구현에서는 쓰지 않지만 쓰고 싶을 때 |
| 8 | **알림 채널 설정은 생성 후 앱이 바꿀 수 없음** | 소리·중요도는 출시 전에 확정해야 함 (개발 중에는 앱 삭제 후 재설치로 초기화) |
| 9 | SmsManager 획득 방식(API 31 변경), 멀티 SIM, 전송 결과 PendingIntent | SMS 발송 구현 |
| 10 | **SEND_SMS 권한에 대한 스토어 정책** (Google Play 제한은 알려져 있으나, **원스토어 정책은 직접 확인**) | 심사 거절 위험. 대안(문자 앱 연동) 필요 여부 판단 |
| 11 | POST_NOTIFICATIONS 거부·철회 시 알림 표시 동작 | 안전 정책 경계 사례 |

---

### [P8-A] 마감 시각 알람 + 알림 단계 코어 (SMS는 dry-run)

> 첨부: `anbu_algorithm_and_room_design_v2.md`, `anbu_v2_addendum.md`

```text
(P1~P6의 공통 규칙 블록과 P7·P8 추가 규칙 블록을 여기에 붙여 넣기)

첨부한 설계 문서 anbu_algorithm_and_room_design_v2.md 의 5-4(마감 시각 알람), 5-5(알림 단계), 5-7과 anbu_v2_addendum.md 를 바탕으로 구현해 주세요.
이번 단계(P8-A)에서는 "마감 시각 알람과 알림 단계(무음→소리→SMS 단계)의 코어"를 만듭니다. SMS는 실제로 보내지 말고 DryRunSmsGateway(로그와 알림만)로 구현하고, 알림 액션 버튼의 실제 응답 처리(괜찮아요)와 CheckIn 화면 연결은 P8-B에서 합니다.
P6의 순수 함수(computeDeadline, computeThreshold, planLadder, reconcile, canStartAlert)와 P7의 ActivityRecorder, RecoveryCoordinator, DeadlineScheduler/AlertReconciler 인터페이스를 먼저 읽고 이어서 작업하세요.

1. DAO 추가 (스키마는 바꾸지 말고 쿼리만)
- countAlertsSince(ts), lastResolvedAlertTs(), getAlert(id). 인스트루먼트 테스트 1~2개 추가.

2. 알람 게이트웨이 (notify/AlarmGateway.kt)
- 인터페이스: scheduleDeadline(atMillis), cancelDeadline(), scheduleSound(alertId, atMillis), scheduleSms(alertId, atMillis), cancelStageAlarms(alertId).
- 안드로이드 구현(AndroidAlarmGateway):
  - 마감 알람: 정확한 알람 권한이 있으면 setExactAndAllowWhileIdle, 없으면 setAndAllowWhileIdle로 대체하고 사용한 방식을 로그로 남기세요.
  - 소리 단계: 위와 같은 방식.
  - SMS 단계: Settings의 alarmMode가 ALARM_CLOCK이면 setAlarmClock, EXACT_IDLE이면 setExactAndAllowWhileIdle.
  - 모든 PendingIntent는 FLAG_IMMUTABLE, requestCode는 상수로 구분.
- 정확한 알람 권한 헬퍼(notify/ExactAlarmHelper.kt): canScheduleExact(context), 권한 요청 설정 화면으로 가는 Intent 생성. 이번 단계에서는 화면에 연결하지 말고, 매니페스트에 SCHEDULE_EXACT_ALARM만 선언하세요. USE_EXACT_ALARM은 이 앱이 해당되는지 불확실하므로 선언하지 말고, 이유를 답변 글로 설명하세요(공식 문서 확인 필요).

3. 마감 알람 로직 (logic은 순수 함수, 안드로이드 연동은 어댑터)
- notify/DeadlineScheduler 구현체(RealDeadlineScheduler): P7에서 만든 인터페이스를 구현하세요.
  - reschedule(now): monitoringEnabled가 false이거나 now < pausedUntilTs이면 알람 취소. 아니면 computeThreshold와 computeDeadline으로 마감 시각을 구해 scheduleDeadline.
  - maybeReschedule(now): 새 마감 시각이 이미 예약한 시각과 DEADLINE_RESCHEDULE_MIN(10분) 이상 차이 날 때만 재설정(마지막 예약 시각은 DataStore에 저장).
- notify/DeadlineReceiver.kt: 마감 알람을 받아 goAsync()로 onDeadline(now)을 실행하세요.
  - onDeadline: recoverIfNeeded(ALARM 트리거: P7의 RecoveryPlanner는 WORKER와 같은 규칙을 쓰도록 ALARM을 추가) → 감지 꺼짐/일시정지/수면 시간이면 reschedule 후 종료 → 열린 알림이 있으면 종료 → gap 계산 후 threshold 이상이면 startAlertLadder, 미만이면 reschedule.
- 활동이 기록될 때(ActivityRecorder → ActivityObserver) maybeReschedule을 호출하도록 연결하세요.
- 재부팅과 SafetyNetWorker 실행 시 reschedule과 reconcile이 호출되도록 P7의 인터페이스 구현체를 교체해 연결하세요.

4. 알림 단계 (notify/AlertCoordinator.kt)
- 의존성은 인터페이스로: AlarmGateway, NotificationGateway, SmsGateway, ActivityRepository, SettingsRepository, Clock. (안드로이드 클래스를 직접 쓰지 않아서 JVM 단위 테스트가 가능해야 합니다.)
- startAlertLadder(gap, threshold, now): canStartAlert(하루 MAX_ALERTS_PER_DAY, 쿨다운 COOLDOWN_MIN) 검사 → planLadder → AlertLog 저장(plannedSoundAt, plannedSmsAt, stage=0, signalLevel 포함) → 무음 알림 표시 → 단계 알람 예약.
- reconcileOpenAlerts(now): 열린 알림이 있으면 P6의 reconcile 결과대로 지난 단계를 순서대로 실행(EscalateToSound, SendSms). 알람이 늦게 와도 따라잡아야 합니다. 호출 위치: 단계 알람 수신, 부팅, SafetyNetWorker, 앱 시작, 이벤트 수신.
- escalateToSound: 소리 알림 표시, stage=1, soundAt 기록.
- sendGuardianSms: SmsGateway 호출, stage=2, smsSentAt, smsResult, resolution=시간 초과, resolvedAt 기록. 실패 시 로컬 실패 알림(문구는 P8-C에서 확정, 지금은 TODO).
- 알림 권한 정책: 알림 권한이 없는 상태에서 시작되면 NOTIFICATION_BLOCKED_POLICY 상수(기본 SEND_SMS_AFTER_WAIT, 다른 값 SKIP_AND_WARN)에 따라 동작하게 하고, 어느 쪽인지 주석에 "개발자가 최종 결정"이라고 남기세요.
- notify/StageReceiver.kt: 소리 단계와 SMS 단계 알람을 받아 goAsync()로 reconcileOpenAlerts를 실행하세요.

5. 알림 (notify/NotificationGateway.kt + 안드로이드 구현)
- 채널 두 개 추가(NotificationChannels): "안부 확인(무음)" 중요도 낮음~기본·소리 없음, "안부 확인(소리)" 중요도 높음·기본 알림음. 채널 설정은 생성 후 바꿀 수 없다는 점을 주석으로 남기세요.
- 무음/소리 알림 내용: 제목 "괜찮으신가요?", 본문 "오랫동안 움직임이 없어요. 응답이 없으면 {n}분 뒤 보호자에게 문자를 보내요."(n은 남은 분). 액션 버튼 "괜찮아요"는 이번 단계에서는 자리만 만들고 실제 처리는 P8-B에서 구현합니다. contentIntent는 앱의 MainActivity를 직접 가리키게 하세요(트램펄린 금지).
- 알림 ID와 채널 ID는 상수로 정의하고, 같은 알림을 갱신(업데이트)하세요.

6. DryRunSmsGateway
- SmsGateway 인터페이스: send(phone, message): SmsResult. DryRunSmsGateway는 android.util.Log와 "[테스트] 보호자에게 문자가 발송될 예정이었어요" 알림만 표시하고 성공으로 반환하세요. 이번 단계에서는 이것만 연결합니다.

7. 디버그 도구 (BuildConfig.DEBUG일 때만, 라우트 "debug" 화면 확장)
- 무활동 임계값 덮어쓰기(분 단위, 예: 2분)와 알림 대기 시간 덮어쓰기(초 단위, 예: 60초) 입력. 덮어쓰기는 디버그 빌드에서만 반영됩니다.
- 버튼: "마지막 활동을 N시간 전으로 설정", "마감 알람 지금 실행", "마감 알람 예약 상태 보기(예약 시각과 사용한 방식)", "열린 알림 상태 보기(stage, plannedSoundAt/SmsAt, 실제 soundAt/smsSentAt)".

8. 단위 테스트 (src/test, 가짜 Gateway와 가짜 Clock)
- startAlertLadder: 정상 시작 / 하루 횟수 초과 / 쿨다운 중 / 이미 열린 알림 있음.
- reconcile: 소리 시각 이전 / 소리와 SMS 사이 / 알람이 한참 늦게 와서 두 단계를 한꺼번에 따라잡기.
- DeadlineScheduler: 감지 꺼짐이면 취소 / 일시정지 중이면 취소 / 10분 미만 변화는 재설정 안 함.
- 알림 권한 없음 정책 두 가지 동작.

9. 하지 말 것
- 알림 액션 처리, CheckIn 화면 연결, 실제 SMS 발송, 권한 요청 화면, UI 토글 연결은 만들지 마세요.

응답 끝에 (1) 바꾼 파일 목록 (2) 정확한 알람 권한과 스토어 정책에 대해 확인이 필요한 사항 (3) 실기기 시험 방법을 정리해 주세요.
```

**확인할 것**
- 디버그 화면에서 임계값 2분, 대기 60초로 두고 "마감 알람 지금 실행" → **무음 알림 → 30초 뒤 소리 알림 → 60초 뒤 dry-run 문자 알림** 순서로 나오는지.
- `adb shell dumpsys alarm | grep <패키지>`로 예약된 알람이 보이는지(출력 형식은 Android 버전마다 다릅니다).
- 앱을 강제 종료하거나 재부팅한 뒤에도 열린 알림 단계가 이어서 처리되는지.
- 알림 권한을 끈 상태에서 정책대로 동작하는지.

#### [P8 게이트] 밤샘 방치 시험 (**P8-B로 넘어가기 전 필수**)
1. 디버그 도구로 임계값 30분, 대기 3분으로 설정하고 서비스를 켠 뒤 **충전하지 않고 화면을 끈 채** 폰을 책상에 두세요.
2. 다음 날 알림 기록(alert_log)에서 **plannedSmsAt 대비 실제 smsSentAt 차이**를 확인하세요. 몇 분씩 밀리면 절전(Doze)이 알람을 지연시키는 것이고, 이 값이 이 앱의 핵심 위험 지표입니다.
3. alarmMode를 ALARM_CLOCK과 EXACT_IDLE로 각각 바꿔 같은 시험을 반복해 지연 시간을 비교하세요. 상태바에 알람 아이콘이 뜨는 것이 문제가 되는지도 보세요.
4. **절전 중에 알람이 안 오면 이후 작업이 의미가 없습니다.** 결과가 나쁘면 P8-B로 넘어가지 말고 방식을 바꾸세요.

---

### [P8-B] 알림 액션 · 수동 확인 · CheckIn 화면 연결

```text
(P1~P6의 공통 규칙 블록과 P7·P8 추가 규칙 블록을 여기에 붙여 넣기)

첨부한 설계 문서 anbu_algorithm_and_room_design_v2.md 의 5-1(수동 확인), 5-6(응답과 학습)을 바탕으로 구현해 주세요.
이번 단계(P8-B)에서는 "알림의 '괜찮아요' 액션, 수동 확인(자동 응답 처리), CheckIn 화면의 실제 상태 연결"까지 만듭니다. 실제 SMS 발송은 만들지 마세요(P8-C).
P8-A에서 만든 AlertCoordinator, NotificationGateway, AlarmGateway와 P2의 CheckInScreen(상태를 파라미터로 받는 화면)을 먼저 읽고 이어서 작업하세요.

1. 응답 처리 (AlertCoordinator에 추가)
- resolveAlert(alertId, resolution, now): 단계 알람 취소(cancelStageAlarms), 알림 제거, AlertLog에 resolvedAt과 resolution(버튼 / 자동 확인) 기록, DeadlineScheduler.reschedule 호출.
- 피드백 학습: resolution이 버튼 또는 자동 확인이고 stage가 0 또는 1이면 personal_threshold.feedbackAdjustMin을 P6의 applyFeedback으로 올려 저장(없으면 새로 생성). **stage가 2(SMS 단계)에 도달했던 알림은 임계값을 바꾸지 않습니다.**
- 이미 해결된 알림을 다시 해결하려고 하면 무시(중복 탭, 알림 갱신 지연 대비).

2. 알림 액션 (notify/AckReceiver.kt)
- 알림의 "괜찮아요" 버튼은 PendingIntent.getBroadcast(FLAG_IMMUTABLE)로 AckReceiver에 연결하고, 수신 시 goAsync()로 resolveAlert(BUTTON)을 실행하세요. Activity를 열 필요가 없습니다.
- 알림 본문을 눌렀을 때는 CheckIn 화면으로 이동(Activity 직접 지정, 딥링크 또는 인텐트 extra로 alertId 전달).

3. 수동 확인 (ActivityObserver 구현)
- 열린 알림이 있고 활동 이벤트가 들어왔을 때:
  - UNLOCK이면 AUTO_PASSIVE로 해결.
  - STEP_DELTA는 알림 이후 누적 걸음이 PASSIVE_STEP_THRESHOLD(20) 이상일 때 해결(알림 이후 걸음 누적은 메모리 또는 AlertLog 기준 시각 이후 합계로 계산).
  - 알림 직후 IGNORE_AFTER_ALERT_SEC 동안 들어온 SCREEN_ON은 무시(P7의 AlertStateProvider.lastAlertPostedAt을 실제로 구현).
  - 충전 연결/해제와 움직임 신호는 수동 확인으로 인정하지 않습니다(알림 응답이 아니라 우연히 발생할 수 있음). 이 규칙은 상수로 분리해 바꾸기 쉽게 하세요.

4. CheckIn 화면 연결 (ui/screens/CheckInViewModel.kt)
- ViewModel이 열린 알림(또는 전달받은 alertId의 알림)을 읽어 CheckInUiState를 만드세요: 대기 중(remainingSeconds = plannedSmsAt - now, totalSeconds), 확인됨, 시간 초과(SMS 단계 도달).
- 화면이 보일 때만 1초마다 남은 시간을 다시 계산하세요(타이머는 ViewModel/Composable의 표시용일 뿐, 실제 단계 진행은 알람이 합니다. 남은 시간은 항상 저장된 절대 시각에서 계산).
- "괜찮아요" 버튼 → resolveAlert(BUTTON). 확인됨 상태의 "닫기"는 화면 종료.
- 알림이 이미 해결·만료된 상태로 화면이 열리면 그 상태(확인됨/시간 초과)를 그대로 보여 주고, 열린 알림이 없으면 홈으로 돌아가세요.
- 네비게이션: 알림 contentIntent에서 CheckIn 라우트로 바로 이동하도록 AnbuNavHost에 딥링크를 추가하세요. 앱이 이미 열려 있을 때와 꺼져 있을 때 모두 동작해야 합니다.

5. 단위 테스트 (src/test, 가짜 Gateway)
- resolveAlert: 버튼 → 단계 알람 취소와 알림 제거가 호출됨 / stage 0·1이면 feedbackAdjust 증가(상한 90분) / stage 2이면 증가하지 않음 / 중복 호출 무시.
- 수동 확인: UNLOCK으로 해결 / 걸음 19는 해결 안 됨, 20은 해결 / 알림 직후 SCREEN_ON 무시 / 충전 이벤트는 해결 안 됨.
- CheckInViewModel: 남은 시간 계산, 해결된 알림과 시간 초과 알림 열기, 열린 알림 없음.

6. 하지 말 것
- 실제 SMS 발송, 권한 요청 화면, 홈 화면 토글 연결은 만들지 마세요.

응답 끝에 (1) 바꾼 파일 목록 (2) 공식 문서 확인이 필요한 항목(알림 트램펄린, PendingIntent 등) (3) 실기기 시험 방법을 정리해 주세요.
```

**확인할 것**
- 소리 알림이 뜬 상태에서 **알림 버튼만 눌러도** 알림이 사라지고, 이후 SMS 단계 알람이 취소되는지(dry-run 알림이 안 뜨는지).
- 알림 뒤 폰 잠금을 풀기만 해도 **자동으로 확인 처리**되는지.
- 알림을 눌러 CheckIn 화면이 열릴 때 남은 시간이 알림의 계획과 일치하는지(앱이 꺼진 상태, 켜진 상태 둘 다).
- stage 2까지 간 알림은 feedbackAdjust가 늘지 않는지.

---

### [P8-C] 실제 SMS 발송 · 실패 처리 · 테스트 문자

> 이 단계부터 **실제 문자가 나갑니다.** 개발 중에는 보호자 번호에 **본인 번호나 가족 번호**를 넣고, 디버그 빌드의 dry-run 스위치를 기본 켜짐으로 두세요.

```text
(P1~P6의 공통 규칙 블록과 P7·P8 추가 규칙 블록을 여기에 붙여 넣기)

첨부한 설계 문서 anbu_algorithm_and_room_design_v2.md 의 5-5(sendGuardianSms)와 anbu_v2_addendum.md 를 바탕으로 구현해 주세요.
이번 단계(P8-C)에서는 "실제 SMS 발송, 전송 결과 처리, 실패 알림, 테스트 문자 기능"을 만듭니다. P8-A, P8-B에서 만든 SmsGateway 인터페이스, AlertCoordinator, DryRunSmsGateway를 먼저 읽고 이어서 작업하세요.

1. 매니페스트
- SEND_SMS 권한을 추가하세요. (스토어 정책상 민감한 권한이므로 "권한 사용 목적: 응답이 없을 때 보호자에게 안부 확인 문자 발송"을 주석에 남기세요.)

2. 문자 내용 (strings.xml, 한국어)
- 보호자에게 가는 문자: "[안부지킴이] 안부 확인 알림에 응답이 없어 문자를 드려요. {시각} 이후 휴대폰 움직임이 확인되지 않았어요. 직접 연락해 안부를 확인해 주세요."
- 걸음 수, 위치, 사용자 이름 등 개인정보는 문자에 넣지 않습니다.
- 테스트 문자: "[안부지킴이] 테스트 문자입니다. 보호자로 등록되었어요."
- 문자 길이가 한 건을 넘으면 divideMessage로 처리하세요.

3. 실제 발송 (notify/AndroidSmsGateway.kt)
- SmsManager 획득은 API 31 이상은 시스템 서비스 방식, 그 미만은 기존 방식으로 분기하세요(버전별 근거는 주석, 공식 문서 확인 필요 표시). 멀티 SIM은 기본 SMS 구독을 사용하되 TODO로 남기세요.
- 발송 직전 SEND_SMS 권한을 확인하고, 없으면 발송하지 않고 결과 코드 "권한 없음"을 반환하세요.
- 전송 결과를 알기 위해 sentIntent(PendingIntent, FLAG_IMMUTABLE)와 결과 수신(BroadcastReceiver 또는 동적 등록)을 구현하고, 성공/실패(무서비스, 라디오 꺼짐, 일반 오류)를 AlertLog.smsResult에 기록하세요. 결과 수신이 늦을 수 있으므로 발송 시점에는 "요청됨"으로 기록하고 결과 수신 시 갱신하세요(기존 smsResult 값 체계 0 성공 / 1 실패 / 2 권한 없음에 맞추고, "요청됨"을 위한 값이 필요하면 값을 추가하고 알려 주세요).
- 전화번호는 숫자만 남기도록 정규화하고, 형식이 이상하면 발송하지 않고 실패로 기록하세요.

4. 실패 처리 (조용히 실패하지 않기)
- 실패하면 중요도 높은 알림 "보호자에게 문자를 보내지 못했어요 / 문자 권한과 통신 상태를 확인해 주세요"를 표시하고(contentIntent는 설정 메인 화면), 1회에 한해 5분 뒤 재시도하세요(재시도는 AlarmGateway로 예약, 같은 알림 건당 최대 2회 시도). 재시도 횟수는 상수로 두세요.
- 재시도 시점에 이미 사용자가 응답해 해결된 알림이면 재시도하지 않습니다.

5. 디버그 안전장치
- 디버그 빌드에서는 기본 SmsGateway를 DryRunSmsGateway로 두고, 디버그 화면의 "실제 문자 발송" 스위치를 켠 경우에만 AndroidSmsGateway를 사용하세요. 스위치 상태는 앱 재시작 후에도 기본값(꺼짐)으로 돌아가게 하세요. 릴리스 빌드는 항상 실제 발송입니다.

6. 테스트 문자 기능 (화면 연결은 P9에서)
- sendTestSms(): 하루 최대 3회로 제한(DataStore에 날짜별 카운터를 추가하되, 키 이름과 기본값을 알려 주세요). 발송 결과를 반환값으로 돌려주세요. 보호자 번호가 비어 있으면 거부.

7. 알림 권한 정책 경계 사례
- P8-A의 NOTIFICATION_BLOCKED_POLICY 동작을 이 단계의 실제 발송과 함께 테스트하세요.

8. 단위 테스트 (src/test, 가짜 SmsGateway)
- 발송 결과별(성공 / 실패 / 권한 없음) AlertLog 기록, 재시도(1회 한도, 해결된 알림은 재시도 안 함), 전화번호 정규화, 테스트 문자 하루 3회 제한.

9. 하지 말 것
- 권한 요청 화면, 설정 화면 연결(P9), 스토어 제출용 처리는 만들지 마세요.

응답 끝에 (1) 바꾼 파일 목록 (2) SEND_SMS와 스토어 정책에 대해 확인이 필요한 사항 (3) 실기기 시험 방법(SIM 있는 폰, SIM 없는 폰, 비행기 모드)을 정리해 주세요.
```

**확인할 것**
- **SIM이 있는 폰**에서 본인 번호로 실제 문자가 오는지(디버그 스위치를 켠 상태).
- **비행기 모드**, **SIM 없음**에서 실패 알림이 뜨고 5분 뒤 한 번 재시도하는지.
- 발송 후 AlertLog에 결과가 정확히 기록되는지.
- 사용자가 응답한 뒤에는 문자가 나가지 않는지.
- 개인정보(걸음 수, 위치)가 문자에 없는지.

---

## 3. 실기기 시험 절차 (P7·P8 공통)

### 3-1. 시험 시나리오 표

| # | 시나리오 | 방법 | 기대 결과 | 기록할 것 |
|---|---|---|---|---|
| T1 | 서비스 강제 종료 | `adb shell am force-stop <패키지>` 후 앱 재실행 | gap(공백) 기록, 활동 시계가 정책대로 처리됨 | 복구 시각, recoveredAs |
| T2 | 재부팅 | 서비스 켠 채 재부팅 | 부팅 수신기 동작, 공백 reason=재부팅, 알람 재설정 | 서비스 재시작 성공 여부 |
| T3 | 화면 끈 채 방치 | 충전 없이 8시간 이상 | 마감 알람이 제때 울림 | **plannedSmsAt 대비 실제 지연(분)** |
| T4 | 강제 Doze | `adb shell dumpsys deviceidle force-idle` 후 알람 대기 | 알람 방식별 지연 비교 | 방식별 지연 |
| T5 | 절전 모드 ON | 시스템 절전 켠 채 방치 | 서비스 생존 여부 | 공백 횟수 |
| T6 | 배터리 최적화 ON/OFF | 앱의 최적화 제외 설정 전후 비교 | 제외하면 생존율 개선 여부 | 서비스 생존율 |
| T7 | 알림 권한 해제 | 설정에서 알림 끄고 알림 단계 진행 | 정책대로 동작 | 정책 동작 확인 |
| T8 | SMS 권한 해제 | 권한 철회 후 SMS 단계 | 실패 알림 표시 | 실패 처리 확인 |
| T9 | 비행기 모드 / SIM 없음 | 해당 상태에서 SMS 단계 | 실패 알림, 1회 재시도 | 결과 코드 |
| T10 | 저사양 에뮬레이터 | API 26, RAM 1~2GB | 크래시 없이 서비스 동작 | 메모리, 반응 |
| T11 | 제조사가 다른 폰 | 삼성 외 다른 제조사 또는 구형 폰 | 기기별 차이 기록 | 기기별 생존율 |

> `adb shell dumpsys deviceidle ...`, `dumpsys alarm` 등의 adb 명령은 기기와 Android 버전에 따라 결과가 다를 수 있으니, 동작하지 않으면 공식 문서의 "Doze 테스트" 항목을 확인하세요.

### 3-2. 보고서에 쓸 수치 (검증 항목)

| 지표 | 계산 |
|---|---|
| 서비스 생존율 | `1 - (monitoring_gap 합계 / 전체 사용 시간)` (기기별) |
| 알림 지연 시간 | `smsSentAt - plannedSmsAt` 분포 (알람 방식별, 기기별) |
| 소리 단계 지연 | `soundAt - plannedSoundAt` |
| SMS 성공률 | 성공 / 전체 시도 |
| 오탐 알림 비율 | 소리 단계 이전에 응답된 알림 / 전체 알림 |
| 자동 확인 비율 | AUTO_PASSIVE / 전체 응답 |

---

## 4. 막혔을 때 쓰는 프롬프트

**서비스·알람 오류 (로그 포함)**

```text
아래 오류를 해결해 주세요. 이 오류와 직접 관련된 코드만 수정하고 다른 기능은 바꾸지 마세요.
수정 전에 원인을 먼저 설명해 주세요: 어떤 Android 버전 정책(포그라운드 서비스 제한, 정확한 알람 권한, Doze, 수신기 등록 방식)과 관련이 있는지, 그리고 공식 문서 확인이 필요한 부분이 무엇인지 구분해서 알려 주세요.
확신이 없는 동작은 단정하지 말고 "확인 필요"라고 말해 주세요.

[기기 모델, Android 버전, logcat 오류 전체를 여기에 붙여 넣기]
```

**코드 점검 (수정하지 않고 지적만)**

```text
방금 만든 {파일/클래스}를 점검해 주세요. 수정하지 말고 목록으로만 알려 주세요.
(1) 절전(Doze) 중 동작하지 않을 수 있는 부분 (2) API 31, 33, 34에서 예외가 날 수 있는 부분 (3) 서비스나 수신기에서 메모리·리스너 해제가 빠진 부분 (4) 알람이 재부팅이나 앱 종료 뒤 복구되지 않는 부분 (5) 설계 문서와 다른 부분.
```

---

## 5. 체크리스트

### P7
- [ ] P7-A: 서비스 시작 시 상시 알림 표시, API 34 이상에서도 크래시 없음
- [ ] P7-A: 이벤트가 기록되고 flush 후 슬롯 합계 증가, 센서 없는 환경에서 BASIC/MINIMAL
- [ ] P7-B: 강제 종료와 재부팅 후 공백 기록, 서비스가 살아 있는 절전 중에는 공백 미기록
- [ ] **게이트: 24시간 생존 시험 결과 기록**

### P8
- [ ] P8-A: 무음 → 소리 → dry-run 문자 순서로 진행, 재부팅 후에도 단계 이어짐
- [ ] **게이트: 밤샘 방치로 알람 지연 시간 측정 (알람 방식 두 가지 비교)**
- [ ] P8-B: 알림 버튼과 잠금 해제로 해결, SMS 단계 알람 취소, stage 2는 학습 제외
- [ ] P8-C: 실제 SMS 수신 확인, 실패 알림과 재시도, 개인정보 미포함

### 공통
- [ ] 각 단계 끝에 빌드, 단위 테스트, 실기기 실행, 커밋
- [ ] 공식 문서 대조 항목의 확인 결과를 간단히 메모(보고서의 "기술적 이슈와 대응"에 사용)

---

## 6. 다음 단계

| 단계 | 내용 |
|---|---|
| P9 | 권한 요청 흐름(기기별 단계 건너뛰기), 온보딩·설정·홈 화면에 실제 상태 연결, ViewModel, 감지 ON/OFF 토글, 테스트 문자 버튼, 정확한 알람 권한 안내 |
| P10 | 시스템 스플래시, 배터리 최적화 안내(제조사별), 일시정지 기능, 보호자 대리 설정 흐름 |
| P11 | 적응형 임계값 연결, 오프라인 replay, 베타 지표 집계, 개인정보처리방침, 스토어 제출 자료 |

P8-C까지 끝나면 5주차 계획서의 "7주 백그라운드 서비스 구성, 활동 데이터 누적"과 "9주 본인 확인 알림, 보호자 SMS 발송"의 핵심 기능이 실기기에서 돌아가는 상태입니다.
