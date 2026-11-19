# PROGRESS 이력 보관

아래는 WP-09 시작 전 PROGRESS.md 190줄의 원문 전체다. 당시 시점의 상태이며 현재 상태는 ../PROGRESS.md를 따른다. 보존 내용을 유지하고 상대 링크 목적지만 이동 위치에 맞게 조정했다. D-14 근거, WP-06 막힘, WP별 검증을 삭제하지 않고 보존한다.

# PROGRESS.md — 안부지킴이 진행 상황 (Codex가 매 세션 갱신)

> 저장 위치: `docs/PROGRESS.md`
> 이 파일은 **Cloud 대화에서 로컬 Codex로 넘어오며 사라지는 작업 문맥을 대신한다.** 아래 "확인 필요" 표시는 사람이 첫 실행 전에 채우거나 Codex가 `git log`·PR 목록으로 확인한다.

## 최신 DIGEST (2026-10-16 18:36 KST)

- 완료: D-14 승인·운영 문서 [PR #17](https://github.com/hck2025/Anbu/pull/17). WP-05 [PR #18](https://github.com/hck2025/Anbu/pull/18)(JVM 50개·lint·APK PASSED, 화면 실행 확인). WP-08 [PR #19](https://github.com/hck2025/Anbu/pull/19)(JVM 57개·계측 8개·lint·APK PASSED, 서비스·알림·DB·정상 종료 확인).
- 진행 중/막힘: PR #17/#18/#19 검토 대기. WP-09는 WP-08 병합 전 미착수. 자동 병합 없음.
- 결정 필요: 신규 없음. D-14는 A(37 유지) 승인, D-02/D-03은 잠정으로 정정. 기존 D-06/D-16/D-18 미결 유지.
- 사람이 할 일: PR 검토·병합, API 36/37 및 실기기 시험(MANUAL_REQUIRED), API 37 G-1/G-2, 출시 전 원스토어 요건 확인.
- 다음 작업: WP-08 병합 후 WP-09. 이번 세션은 WP-05·WP-08까지 완료하고 종료.

## WP 상태

| WP | 상태 | PR | 비고 |
|---|---|---|---|
| WP-00 파일럿 | 완료, 병합 안 함 | #1 | CLOSED. "파일럿 완료, 병합하지 않음" 코멘트, 원격 codex/0-pilot 브랜치 보존 확인 |
| WP-01 의존성·테마 | 완료 | #2, #4, #7 | 아이콘(WP-02)·docs 정정 포함 |
| WP-02 아이콘 | 완료(사람) | #4 | 32개 모두 있음 |
| WP-03 내비·컴포넌트·홈·본인 확인 | 완료 | #10, #11 | 두 PR 모두 MERGED |
| WP-04 환영·온보딩 | 완료 | #14 | MERGED 2026-10-16 |
| WP-05 설정 3화면 | 구현·검증 완료, 검토 대기 | #18 | JVM 50개·lint·APK PASSED, Android 15 UI 실행 |
| WP-06 Room·DataStore | 완료 | #15 | MERGED, JVM 50개 및 계측 8개 PASSED |
| WP-07 판정 순수 로직 | 완료 | #6 | 테스트 40개 통과 |
| WP-08 수집 서비스 | 구현·검증 완료, 검토 대기 | #19 | JVM 57개·계측 8개·lint·APK PASSED, Android 15 서비스·알림·DB 확인 |
| WP-09 하트비트·복구 | 대기 | | |
| G-1 24시간 생존 시험 | 대기 | | 사람 |
| WP-10 마감 알람·알림 단계 | 대기 | | |
| G-2 밤샘 시험 | 대기 | | 사람 |
| WP-11 알림 액션·자동 확인·화면 연결 | 대기 | | |
| WP-12 실제 SMS | 대기 | | D-06 해소 필요 |

## 환경과 버전 (임의 변경 금지)

- 패키지 `com.kghc4232.anbu`, 기본 브랜치 `main`
- compileSdk 37 / targetSdk 37 / minSdk 26
- Kotlin 2.2.10, AGP 9.4.1, KSP 2.3.9, Compose BOM 2026.02.01, Gradle 9.6.0
- Room 버전: 2.6.1(`gradle/libs.versions.toml` 및 WP-06 브랜치 확인, 변경 없음)
- 로컬 셸 `java -version`: Temurin 21.0.9+10. 권한 상승 Gradle launcher: Temurin 17.0.17+10. Gradle daemon 기준은 Java 25(`gradle/gradle-daemon-jvm.properties`, `gradlew --version` 확인). 셸 JDK와 빌드 JVM을 구분한다.
- 단위 테스트 기준선: WP-03 브랜치 40개 통과(UP-TO-DATE). WP-06 수정 후 50개 실제 실행, 실패/오류 0(XML 확인).

## 확정된 규칙·결정

- D-01 minSdk 26(잠정), D-09 대기 3/5/10분(승인), D-11 Room 테스트는 androidTest(승인), D-14 targetSdk 37 유지(사람 결정 A 승인, API 37 G-1/G-2 검증·출시 전 원스토어 요건 확인, 문제 발생 시 36 재검토 가능), D-15 첫 베타 전 destructive migration(승인), D-17 홈 통계 카드 구조 통일(한 줄 헤더)
- D-19 승인: PR #15의 DAO 쓰기 반환형 Long(삽입/Upsert)/Int(수정·삭제) 유지. 설계 문서 §3-2 및 §9 동기화 PR #16 MERGED.
- D-20 잠정: Room KSP `room.generateKotlin=true`. Room 버전 상향 시 재검토. D-21 승인: 라이브러리 유입 권한은 병합 매니페스트 기준, INTERNET 없음. PR #16 병합으로 반영됨.
- 미결: D-06(SEND_SMS 원스토어 정책, WP-12를 막음), D-16, D-18
- D-02 잠정: specialUse + 용도 property. D-03 잠정: SCHEDULE_EXACT_ALARM + 안내 + 부정확 알람 폴백. 미결 표기는 잘못된 기록으로 정정. WP-08~10 구현 시 정책 상수/객체 한 곳에서 교체 가능하게 둔다.
- 시안 우선순위: 홈 ON/OFF만 HTML 우선. 본인 확인·온보딩 등은 가이드 텍스트 사양 우선(HTML은 시각 참고)
- 병합된 매니페스트에 라이브러리 유입 권한 있음(WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE, DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION). `INTERNET`은 없어야 한다.
- 전화번호 유효성: 정규화 후 ASCII 숫자 10~11자리(PR #15의 Issue 지정 기록 확인, 기존 구현 유지)
- `dayKey`는 현지 날짜의 epoch day(WP-07 구현)
- `computeThreshold`: 가중 평균을 clamp한 뒤 `roundToInt()`. `percentile`은 빈 목록·범위 밖 p에 `IllegalArgumentException`
- `sleepOverlapMinutes`: 수면 시작=종료이면 수면 없음(0분)

## 결정 필요

- 없음(이번 D-14 결정과 별개인 D-06/D-16/D-18은 기존 미결 유지).

## 해결된 결정 / D-14 검토 근거

- D-14 해결됨: 사람 결정 A 승인, targetSdk 37 유지. WP-08 이후 서비스·알람·소리는 API 37의 G-1/G-2로 검증하고 원스토어 요건은 출시 전 사람이 확인한다. 문제 발생 시 36 하향 재검토 가능. 이번 작업에서 SDK/버전 변경 없음.
- 확인 방법·상태: 2026-10-16 developer.android.com 공식 문서 직접 열람 PASSED. 아래는 읽기 전용 검토 자료이며 코드·targetSdk·compileSdk·권한·알람 방식·FGS 타입을 변경하지 않았다. Android 15 에뮬레이터의 Room 테스트 통과는 API 36/37 서비스·알람 검증을 의미하지 않는다.

| 관련 WP / 항목 | 공식 문서에서 확인한 적용 조건 | 이 앱의 검토 사항·37/36 비교 |
|---|---|---|
| WP-08 / FGS 타입 | target 34+는 서비스 타입 및 해당 타입 권한이 필요. specialUse는 FOREGROUND_SERVICE_SPECIAL_USE와 용도 property를 선언하며 타입 자체 런타임 선행 조건은 없음. [FGS 변경](https://developer.android.com/develop/background-work/services/fgs/changes), [서비스 타입](https://developer.android.com/develop/background-work/services/fgs/service-types#special-use) | 37/36 모두 해당. specialUse 적합성과 배포 정책은 D-02 사람 판단 대상. 런타임 선행 조건 없음이 백그라운드 시작 제한 면제라는 뜻은 아니다. 다른 타입으로 임의 변경하지 않음. |
| WP-08/09 / FGS 시작·복구 | target 31+의 백그라운드 FGS 시작은 원칙 금지, 예외만 허용. 사용자 요청의 정확 알람·부팅 등 예외에도 조건이 있음. target 35+는 BOOT_COMPLETED에서 dataSync·camera·mediaPlayback·phoneCall·mediaProjection·microphone 시작 금지. [시작 제한](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start), [부팅 제한](https://developer.android.com/about/versions/15/behavior-changes-15#fgs-boot-completed) | 37/36 공통. Worker에서 수집 FGS를 무조건 재시작할 수 있다고 가정하지 않는다. specialUse가 위 부팅 금지 목록에 없다는 사실만으로 모든 복구 경로가 허용되지는 않는다. G-1에서 경로별 검증 필요. |
| WP-10 / 정확 알람 | Android 14+ 신규 설치의 target 33+ 앱은 SCHEDULE_EXACT_ALARM이 대체로 기본 거부. setAlarmClock/setExact/setExactAndAllowWhileIdle 호출 전 canScheduleExactAlarms 확인·거부 폴백 필요. [정확 알람 변경](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms) | 37/36 공통. D-03·D-04의 권한 안내·재예약·폴백과 지연을 확인해야 한다. USE_EXACT_ALARM 허용 범주/스토어 적합성은 별도이며 승인 없이 추가하지 않는다. |
| WP-08/10/11 / 알림 권한 | Android 13+는 POST_NOTIFICATIONS 런타임 권한. 이 권한 없이도 FGS 시작은 가능하지만 FGS 알림은 필수. 거부 시 FGS 표시는 작업 관리자에 남고 알림 서랍에는 보이지 않음. [알림 권한](https://developer.android.com/develop/ui/compose/notifications/notification-permission) | 37/36 공통. 서비스 생존과 사용자에게 안부 알림이 보이는지 구분하여 D-05 차단 정책·설정 상태 및 응답 경로를 검증해야 한다. |
| WP-09/10 / Doze·작업 할당량 | Doze는 일반 알람·잡을 미룸. allowWhileIdle 두 API는 앱당 9분보다 자주 울릴 수 없음. Android 16+에서는 FGS와 병행하는 WorkManager/JobScheduler도 실행 할당량 적용(target 무관). [Doze](https://developer.android.com/training/monitoring-device-state/doze-standby), [Android 16 전체 앱 변경](https://developer.android.com/about/versions/16/behavior-changes-all#job-quota-optimizations) | 37/36 공통. 15분 Worker는 정확한 하트비트/마감 보장이 아니다. 3/5/10분 사다리를 EXACT_IDLE로 대체하면 짧은 간격에서 제약 가능(문서에 근거한 추론). setAlarmClock 방식과 reconcile, G-1/G-2 지연 실측이 필요하며 값·방식은 이번에 변경하지 않음. |
| WP-10 / Android 17 백그라운드 소리 | Android 17에서는 target 무관하게 직접 백그라운드 오디오 API 사용 시 보이는 Activity 또는 shortService가 아닌 FGS 필요. target 37은 추가로 FGS의 while-in-use 역량이 필요하며, 정확 알람 권한 + USAGE_ALARM 스트림이면 이 추가 요건 면제. 미충족 시 재생/음량 API가 조용히 실패할 수 있음. [오디오 강화](https://developer.android.com/about/versions/17/changes/bg-audio) | 37과 36의 직접 관련 차이. 사용자 시작 수집 서비스와 부팅/Worker 복구 서비스의 역량 차이를 확인해야 한다. 앱 직접 재생과 시스템 알림 채널 소리를 구분하고 API 37에서 무음→소리 단계를 실측해야 한다. 시스템 채널 소리에도 앱 직접 API 제한이 그대로 적용된다고 단정하지 않는다. D-18·G-2 검토 자료이며 오디오/권한 설계 변경은 없음. |
| WP-11 / 화면 진입 | target 37에서 Background Activity Launch 보안 강화 및 IntentSender까지 보호 확장, 광범위 허용 대신 세분화된 opt-in 권고. [Android 17 target 변경](https://developer.android.com/about/versions/17/behavior-changes-17#activity-security) | 알림에서 사용자가 직접 CheckIn으로 들어가는 PendingIntent 경로를 검증한다. trampoline·자동 화면 실행을 도입하지 않는다. 36으로 내려도 기존 백그라운드 Activity 제한은 남음. |
| WP-12 / SMS 권한·정책 | SEND_SMS는 dangerous이면서 installer allowlist가 필요한 hard restricted 권한. [SEND_SMS API](https://developer.android.com/reference/android/Manifest.permission#SEND_SMS). target 37의 표준 SMS OTP 수신 지연은 SMS 읽기/수신 관련 변경. [OTP 변경](https://developer.android.com/about/versions/17/behavior-changes-17#otp-protection-for-standard-sms-messages) | 발신 전용인 현재 앱에 OTP 수신 지연의 직접 영향은 없다는 추론. 37/36 모두 SEND_SMS 배포·설치 조건 확인 필요. Android 문서만으로 원스토어 허용을 확인할 수 없으므로 D-06은 미결, 실제 SMS는 구현/시험하지 않음. |
| WP-08/09 / Android 17 프로세스 생존 | Android 17 RAM 기반 앱 메모리 제한은 target 무관. [전체 앱 변경](https://developer.android.com/about/versions/17/behavior-changes-all#app-memory-limits) | 저사양 폰 수집 서비스의 메모리·종료 후 복구를 G-1에서 확인. target 36으로 낮춰도 OS 자체 제한은 회피되지 않음. |

- MANUAL_REQUIRED: API 36/37에서 서비스 사용자 시작·부팅/Worker 복구, 알림 거부, 정확 알람 거부/재허용, Doze 사다리·직접 소리/채널 소리, 알림→CheckIn 진입. 원스토어 targetSdk·specialUse·SEND_SMS 요건은 미확인(D-02/D-06/D-14). 이번에 실측하지 않음.
- 문서 전용 브랜치 검증: testDebugUnitTest / lintDebug / assembleDebug NOT_RUN(코드·설정 변경 없음). WP-06 브랜치의 기존 JVM·빌드 및 이번 connectedDebugAndroidTest 결과와 구분한다.

## 막힘 기록

### WP-06 Room 생성 코드 컴파일 오류 (PR #15)
- 1차 오류: `[ksp] unexpected jvm signature V` (InternalQueryProcessor.processQuery)
- DAO 쓰기 메서드 반환형을 Long/Int로 바꾸자 해소되었으나, 새 오류: `compileDebugJavaWithJavac` — 생성 DAO `Continuation<Long>` vs Kotlin DAO `Continuation<? super Long>` name clash(41개), 반환형을 바꾸지 않은 `insertAlert`·조회 메서드에서도 발생
- 원인 가설: Room 버전과 KSP·Kotlin 조합 호환 문제(Room이 Java 코드를 생성하고 있을 가능성)
- 2026-10-16 재현: 원격 SHA `98f30fbc1fdad589ba0cdfca38ac90c73d86abbe`를 fetch 후 checkout. 기존 설정에서 testDebugUnitTest FAILED, compileDebugJavaWithJavac의 Continuation wildcard/name clash 41개 재현.
- 실험 1: `app/build.gradle.kts`의 ksp 블록에 `arg("room.generateKotlin", "true")` 추가. 생성물이 ActivityDao_Impl.java → ActivityDao_Impl.kt로 변경되고 testDebugUnitTest PASSED(50개, 실패/오류 0), lintDebug PASSED.
- 핵심 오류(수정 전): `ActivityDao_Impl is not abstract and does not override abstract method purgeMonitoringGaps(long,Continuation<? super Integer>)`; `insertEvent(ActivityEvent,Continuation<Long>) ... Continuation<? super Long> ... same erasure`; `41 errors`.
- Room 버전 상향 실험: NOT_RUN — 첫 실험에서 해결되어 불필요. 기존 승인된 Long/Int DAO 계약을 유지하며 Unit 복귀 실험도 NOT_RUN. SQL·Entity·version 1 스키마 JSON은 변경 없음.
- 확인 근거: [Room 공식 릴리스 문서](https://developer.android.com/jetpack/androidx/releases/room)의 KSP 옵션 room.generateKotlin 및 로컬 생성물/빌드 결과. OS·스토어 정책 확인과는 무관하다.

## WP-06 검증 (2026-10-16, 기존 빌드 및 후속 계측 실행)

- testDebugUnitTest: PASSED — 수정 후 실제 실행, XML 합계 50개(기존 40 + 설정 10), 실패 0/오류 0.
- lintDebug: PASSED — 오류 0, 경고 44개(기존 버전 알림·UI 등, 범위 밖 수정 없음).
- assembleDebug: PASSED.
- assembleDebugAndroidTest: PASSED — 계측 테스트 APK 컴파일·패키징 확인. 기기 실행 결과는 아님.
- IT-01/02: PASSED — 후속 세션에서 emulator-5554(Pixel_9, Android 15)에 연결하여 connectedDebugAndroidTest 실행. 이전 연결 기기 없음 기록을 대체한다.
- MT-xx / G-1 / G-2: MANUAL_REQUIRED — 실기기 및 사람의 시험 필요.
- 스키마 JSON: PASSED — Kotlin 생성 후 git diff 없음, DB version 1 유지.
- 병합 매니페스트 INTERNET 없음, logic의 android import 없음. 권한·UI·판정 로직 변경 없음.

### WP-06 계측 실행 (2026-10-16 17:42 KST)

- PR #15 브랜치 `codex/13-wp06-room-datastore`, 실행 SHA `5964d70acb30746109d62b50651d3c73b861f75c`.
- adb devices: emulator-5554, device. connectedDebugAndroidTest: PASSED, 8개/실패 0/오류 0/건너뜀 0. 최초 실행 통과로 수정 시도 0회. 버전·코드·설정 변경 없음.
- XML 원본: `app/build/outputs/androidTest-results/connected/debug/TEST-Pixel_9(AVD) - 15.xml` (testsuites timestamp 2026-10-16T08:42:11).
- 보존 XML: [verification/wp06-connected-2026-10-16.xml](../verification/wp06-connected-2026-10-16.xml). ActivityDaoTest 7개, ExampleInstrumentedTest 1개. IT-02의 export JSON diff 없음은 기존 빌드 검증 결과이며 아래 테스트는 DB version·테이블 확인이다.

| 테스트 | 결과 |
|---|---|
| it01_monitoringOverlapUsesStrictBoundaries | PASSED |
| it01_smsAttemptsLateAckAndResolutionFourRoundTrip | PASSED |
| it01_slotThresholdAndPurgeQueries | PASSED |
| it01_unreliableGapsAreExcluded | PASSED |
| it02_databaseVersionAndSixTableNames | PASSED |
| it01_openAlertIsLatestUnresolved | PASSED |
| it01_triggeredGapsAreExcludedAndSamplesAreSorted | PASSED |
| ExampleInstrumentedTest.useAppContext | PASSED |

## PR 상태

| PR | 상태 | mergeable |
|---|---|---|
| #14 | MERGED | UNKNOWN(병합 완료) |
| #15 | MERGED | UNKNOWN(병합 완료) |
| #16 | MERGED | UNKNOWN(병합 완료) |
| #17 | OPEN — D-14 승인 및 운영 문서 | MERGEABLE |
| #18 | OPEN — WP-05 설정 화면 | MERGEABLE |
| #19 | OPEN — WP-08 수집 서비스 | UNKNOWN(최종 push 직후 조회, 재계산 대기) |

## 사람이 해야 하는 일 (Codex가 대신할 수 없음)

- 실기기 시험(MT-xx), G-1 24시간 생존 시험, G-2 밤샘 시험(DryRun)
- 결정 D-06, D-16, D-18. D-02/D-03은 잠정 구현 후 정책 확인, D-14는 해결됨.
- PR 병합, `needs-human` 라벨 정리
- 원스토어 정책·공식 문서 확인 결과를 결정 기록에 반영

## 다음 작업 (Codex가 이어서 할 것)

1. PR #17/#18/#19 사람 검토·병합 대기. main 직접 push·자동 병합 없음.
2. WP-08 PR #19 병합 후에만 WP-09 진행. 이번 세션에서 WP-09는 시작하지 않았다.
3. D-03 실제 알람 권한·안내·부정확 알람 폴백은 WP-10에서 정책 객체 한 곳으로 구현. WP-08은 마감 preview만 제공.
4. API 37 서비스·알람·소리는 G-1/G-2에서 검증, 원스토어 targetSdk 요건은 출시 전 사람이 확인. 문제 발생 시 D-14의 36 하향 재검토는 별도 승인 후.

## WP-05 세션 검증 (2026-10-16)

- main f72b95d 기준 codex/5-settings. PR #14/#15 모두 MERGED로 선행 저장소 의존 불필요(정적 UI/콜백만).
- testDebugUnitTest PASSED(50개), lintDebug PASSED(오류 0, 경고 30), assembleDebug PASSED.
- Android 15 emulator-5554: 설정/보호자/감지 3화면 이동, 빈 입력 오류, 시간 선택 대화상자, 9시간·5분 선택, 문자 확인·취소, 글꼴 1.5 화면·스크롤 확인. 최종 입력 필드는 64dp·2dp 테두리. 캡처: [PR #18 검증 자료](https://github.com/hck2025/Anbu/tree/codex/5-settings/docs/verification/wp05).
- 시안 차이: 시스템 폰트와 Theme 토큰, Material 3 시간 선택기. HTML 대신 가이드 우선으로 하단 저장 고정·본문 스크롤. 실제 SMS는 없어 발송 완료 스낵바 대신 준비 중 안내. 상태는 화면 세션에서만 유지, 저장소·권한 연결은 WP-11.
- 매니페스트·의존성·버전·logic 변경 없음. 실기기/전체 화면 fontScale 2.0 MANUAL_REQUIRED.

## WP-08 세션 검증 (2026-10-16)

- main f72b95d 기준 codex/8-collector, PR #19. PR #15 MERGED 확인 후 착수. WP-05와 별도 브랜치다.
- testDebugUnitTest: PASSED — 57개/실패 0/오류 0. 새 수집 엔진 6개 + 설정 수집 상태 일괄 저장/사용자 설정 보존 1개. FakeClock 사용, logic/은 수정하지 않음.
- lintDebug: PASSED — 오류 0, 경고 38. assembleDebug: PASSED. assembleDebugAndroidTest: PASSED.
- connectedDebugAndroidTest: PASSED — API 35/Android 15 emulator-5554, IT-01/02 포함 8개/실패 0/오류 0/건너뜀 0.
- processReleaseMainManifest / compileReleaseKotlin: PASSED. release DEBUG=false 및 DebugActivity/INTERNET/SEND_SMS 없음 확인.
- 실제 화면: 사용자 시작 → specialUse FGS(isForeground=true, type 0x40000000)·알림 서랍 → MINIMAL 폴백 → DryRun 활동·충전 수신 → 실제 Room COUNT(*) 조회 → flush·정상 중지 확인. 최종 DB 5개, 마지막 활동과 저장된 시각 18:33:04 일치. 종료 후 활성 서비스 없음.
- XML·화면·방법: [WP-08 검증 기록](../verification/wp08/README.md). 중간 offline/authorizing 구간은 통과로 세지 않고 재연결 후 최종 APK에서 다시 확인했다.
- API 36/37, 실제 걸음/트리거 센서, 재부팅·제조사 절전·실기기 MT-xx·G-1/G-2: MANUAL_REQUIRED. Android 15 결과로 대체하지 않는다.
- D-02는 manifest 타입을 읽는 CollectorServicePolicy로 교체 지점 집중. D-03은 잠정 방침을 유지하고 실제 알람 예약은 WP-10 범위로 남김. AlarmGateway는 메모리 preview 구현만 사용한다.
- 허용 목록 내 ACTIVITY_RECOGNITION/POST_NOTIFICATIONS/FOREGROUND_SERVICE/FOREGROUND_SERVICE_SPECIAL_USE만 추가. DB 스키마·Room/Kotlin/AGP/KSP/Gradle/SDK·의존성 변경 없음. BuildConfig 생성 활성화만 추가, 원시 이벤트는 debug에서만 저장. 실제 SMS 구현 없음.
- 서비스 시작은 debug 화면의 보이는 사용자 동작에만 연결. 앱 ON/OFF/설정/알림 응답 연결은 WP-11, 자동 복구/Worker/주기 하트비트는 WP-09 범위다. 자동 확인 규칙·대기 시간 변경 없음.
- 작업 0에서 PR #14/#15/#16은 모두 MERGED, mergeable/mergeStateStatus UNKNOWN(이미 병합된 PR). main을 f72b95d로 fast-forward했다. PR #15 충돌 해결 조건은 발생하지 않았다.
- PR #17: AGENTS.md 세션 시작 한 줄 및 기존 미추적 DEV_PLAYBOOK/LOCAL_CODEX_CHECKLIST 포함. IDE 설정과 local.properties는 커밋하지 않았다.

### WP-08 재시도 기록 (§5)

1. 초기 컴파일 FAILED. 서로 다른 오류 두 건을 한 번 수정: Int 상수→Long 변환, 현재 core 1.10.1에 없는 ServiceCompat.startForeground 대신 API 29+ 플랫폼 오버로드 분기. 버전 변경 없음. 다음 실행에서 PASSED.

```text
> Task :app:compileDebugKotlin FAILED
CollectorEngine.kt:95:87 Argument type mismatch: actual type is 'Int', but 'Long' was expected.
CollectorNotificationGateway.kt:33:23 Unresolved reference 'startForeground'.
Execution failed for task ':app:compileDebugKotlin'
BUILD FAILED in 11s
```

2. 추가 충전 해제·중지 확인 중 ADB offline/authorizing 발생. 앱 오류로 단정하지 않음. 새 devices 조회로 device 복귀 확인 후 최종 APK 재설치·독립 실행으로 재검증 PASSED. 관련 실패 구간의 오래된 UI XML/캡처는 근거에서 제외. AVD 생성·이미지 다운로드·버전 변경 없음.

```text
adb.exe: device offline
adb.exe: device still authorizing
adb devices -l: emulator-5554 device (새 transport)
최종 재검증: 서비스 정지 / DB 원시 이벤트 5개 / 저장된 활동 18:33:04
```


---

## WP-09 완료 시 PROGRESS 원문 (2026-10-16 19:52 KST)

# PROGRESS.md — 안부지킴이

현재 작업의 진입점이다. 과거 상세 기록은 [이력](PROGRESS_HISTORY.md)에 원문 전체를 보존했다.

## 최신 DIGEST (2026-10-16 19:52 KST)

- 완료: WP-09 구현·G-1 절차서·진행 문서 정리([PR #20](https://github.com/hck2025/Anbu/pull/20)). JVM 67개, lint·앱/계측 APK, API 37·35 계측 각 8개 PASSED.
- 진행 중/막힘: WP-09 검토 대기. G-1 실기기 24시간 시험은 MANUAL_REQUIRED. 자동 병합·WP-10 착수 없음.
- 결정 필요: [질문] G-1 수치 합격선이 문서에 없음 [선택지 A: 기존 동작 기준·실측으로 사람 판정 / B: 별도 수치 기준 승인] [권장: A, 임의 수치를 추가하지 않음]. 기존 D-06/D-16/D-18 미결 유지.
- 사람이 할 일: WP-09 PR 검토·병합, G-1 절차에 따라 API 37 포함 실기기·제조사 절전 시험 후 결과·판정을 기록.
- 다음 작업: G-1 결과를 PROGRESS.md에 기록하고 통과 확인 후 WP-10. 이번 세션은 WP-09에서 종료.

## 현재 상태

| WP | 상태 | PR/근거 |
|---|---|---|
| WP-00 | 파일럿 완료, 병합 안 함 | #1 CLOSED, 브랜치 보존 |
| WP-01/02 | 완료 | #2/#4/#7, 아이콘 사람 작업 |
| WP-03 | 완료 | #10/#11 MERGED |
| WP-04 | 완료 | #14 MERGED |
| WP-05 | 완료 | #18 MERGED |
| WP-06 | 완료 | #15 MERGED |
| WP-07 | 완료 | #6 MERGED |
| WP-08 | 완료 | #19 MERGED |
| WP-09 | 구현·자동 검증 완료, 검토 대기 | #20 OPEN, codex/9-heartbeat-recovery |
| G-1 | MANUAL_REQUIRED | 실기기 24시간 생존 시험 |
| WP-10 | 미착수, G-1 통과 대기 | 마감 알람·DryRun 사다리 |
| G-2 | 미착수 | WP-10 후 밤샘 시험 |
| WP-11/12 | 미착수 | G-2 및 D-06 등 선행 필요 |

## 열린 PR·기준점

- main `0f2c6cd`에서 WP-09 브랜치를 생성했다. main에 직접 push하지 않는다.
- 작업 0: git fetch 및 main 최신 확인. PR #17/#18/#19 모두 MERGED.
- 세 PR의 mergeable/mergeStateStatus는 UNKNOWN(병합된 PR). 병합 전 충돌 PR 없음.
- #17 D-14·운영 문서, #18 설정, #19 수집 서비스 병합 확인 후 WP-09 시작.
- 현재 열린 PR: [#20 WP-09](https://github.com/hck2025/Anbu/pull/20). 생성 전 gh pr list는 열린 PR 0개였다.

## 환경·고정 버전

- 패키지 `com.kghc4232.anbu`, 기본 브랜치 main.
- minSdk 26 / targetSdk 37 / compileSdk 37. 이번 세션 변경 없음.
- Kotlin 2.2.10, AGP 9.4.1, KSP 2.3.9, Gradle 9.6.0.
- Compose BOM 2026.02.01, Room 2.6.1(version catalog). 의존성/DB 버전 변경 없음.
- JDK: 셸 Temurin 21.0.9+10, 상승 Gradle launcher 17.0.17+10, daemon Java 25.
- JDK 구분·확인 근거는 [기존 환경 기록](PROGRESS_HISTORY.md)에 보존.
- 이번 AVD: 기존 Pixel_10 API 37/Android 17, Pixel_9 API 35/Android 15.
- AVD/시스템 이미지 생성·다운로드 없음. 실제 기기·API 36 미시험.

## 확정·잠정 결정

- D-01 minSdk 26 잠정. 임의 SDK/도구 버전 변경 금지.
- D-02 잠정: specialUse + 용도 property. 기존 CollectorServicePolicy로 교체 지점 집중.
- D-03 잠정: SCHEDULE_EXACT_ALARM + 안내 + 부정확 알람 폴백. 실제 구현은 WP-10.
- D-09 승인: 대기 3/5/10분. 자동 확인·발송 조건은 임의 변경 금지.
- D-11 승인: Room은 androidTest, 로컬 실행 가능하면 직접 실행. Robolectric 도입 없음.
- D-14 승인 A: targetSdk 37 유지. 이후 문제가 있으면 36 하향 재검토 가능.
- D-14 조건: WP-08 이후 서비스·알람·소리는 API 37 G-1/G-2 검증. 출시 전 원스토어 요건은 사람이 확인.
- D-15 승인: 첫 베타 전 destructive migration 유지, 제거 시점 별도 검토.
- D-17 승인: 홈 통계 카드 한 줄 헤더 아래 값. 홈 ON/OFF만 HTML 우선.
- D-19 승인: DAO 삽입/Upsert Long, 수정/삭제 Int(PR #15, 설계 동기화 #16 MERGED).
- D-20 잠정: Room KSP room.generateKotlin=true, Room 상향 시 재검토.
- D-21 승인: 라이브러리 유입 권한도 병합 매니페스트 기준, INTERNET 없어야 함.
- D-06(SEND_SMS 원스토어), D-16(정정 문자), D-18(소리 채널)은 기존 미결.
- 시안: 본인 확인·온보딩은 가이드 텍스트 우선. 시스템 폰트·Theme 토큰 사용.
- 번호 검증은 정규화 후 ASCII 10~11자리의 기존 Issue 지정 구현 유지.
- dayKey는 현지 epoch day. 임계값은 가중 평균 clamp 후 roundToInt.
- percentile 빈 목록/범위 밖 p는 IllegalArgumentException. 수면 시작=종료는 수면 0분.

## WP-09 검증·구현 범위

- 상세·XML·JSON·화면: [WP-09 검증](../verification/wp09/README.md). 코드 커밋 cd8c417(fd5dbff 포함).
- testDebugUnitTest PASSED: 67개, 실패/오류/건너뜀 0. FakeClock 복구 9개·버퍼 회귀 1개 추가.
- lintDebug PASSED(오류 0/경고 30), assembleDebug PASSED, assembleDebugAndroidTest PASSED.
- connectedDebugAndroidTest PASSED: API 37·35 각각 8개, IT-01/02 포함, 실패/오류/건너뜀 0.
- release 컴파일·매니페스트 PASSED. debug 진단/INTERNET/SEND_SMS 없음.
- WorkManager 15분 안전망, 관측 40분 초과 공백, 활동 증거별 리셋/유지, 시계 역행 연결.
- 부팅 goAsync는 8초 이내 작업 등록만 대기. Worker에서 DB·한 번 센서 읽기 수행.
- 살아 있는 서비스는 Worker에서 버퍼 flush. 시작·중지 경합과 복구는 Mutex로 직렬화.
- 서비스 부재 Worker는 마지막 관측을 계속 갱신해 공백을 숨기지 않는다(설계 §5-3 기준).
- 백그라운드 FGS 시작 없음. 조용한 일일 안내 알림·보이는 앱 재진입으로 재개한다.
- 두 API의 실제 reboot 후 BOOT SUCCEEDED/WAITING, 사용자 복귀 전 FGS 없음·복귀 후 재개 확인.
- API 37 am kill은 FGS PID를 남김. 별도 kill -9로 실제 종료 후 Job 프로세스 복귀·FGS 부재 확인.
- force-stop은 stopped 상태와 명시적 사용자 복귀를 구분했다. 자동 회복을 기대하지 않는다.
- 두 API 강제 Doze 진입 확인. API 37 Job은 idle 중 bind 취소·unforce 후 완료.
- API 37 합성 41분 공백의 실제 DB reason=0/증거=-1/recoveredAs=2 확인. 장시간 실측 아님.
- 승인 RECEIVE_BOOT_COMPLETED만 명시(이미 라이브러리로 유입). 병합 권한 집합 추가 없음.
- 정확 알람·권한 안내/폴백·마감 재예약·사다리·실제 SMS는 구현하지 않음(WP-10 이후).
- 단일 센서 읽기 3초 제한은 문서에 없는 구현 선택. 미수신은 기존 증거 없음 정책 적용.
- 실제 40분 초과 종료/Doze·FULL 센서·API 36·실기기·제조사 절전·G-1/G-2 MANUAL_REQUIRED.
- 기존 WP별 상세 검증·D-14 근거·WP-06 막힘은 [이력](PROGRESS_HISTORY.md)으로 이동.
- 이번 재시도: [핵심 오류와 수정](../verification/wp09/RETRY_LOG.md). 새 재부팅 테스트 기대값 1회 정정 후 통과.
- UI helper의 출력 철자/인코딩 오판을 정정했으며 중간 실패·빈 파일은 통과 근거에서 제외.
- IDE 설정 두 파일은 사람 변경 그대로 유지, local.properties 등 비밀 파일 미열람·미커밋.

## 결정 필요·사람이 해야 하는 일

- G-1 수치 합격선은 원문에 없다. 위 DIGEST의 A/B를 참고해 실측을 검토하고 사람 판정 기록.
- 기존 D-06/D-16/D-18의 미결 범위는 구현하지 않는다. 이번 WP-09를 막는 새 권한·버전 결정 없음.
- [G-1 절차서](../verification/G1_PROCEDURE.md): 설치·알림/배터리 설정·24시간 행동·로컬 내보내기·기록 양식.
- API 37 포함 실기기에서 24시간 정상 사용, 재부팅 1회, 절전·배터리 최적화·제조사 차이를 시험한다.
- 실제 SMS는 시험에서도 발송하지 않는다. 합성 버튼은 G-1 중 누르지 않는다.
- G-1 실행 결과 링크: 없음. 판정: MANUAL_REQUIRED. 사람 확인 전 PASSED로 바꾸지 않는다.
- 출시 전 원스토어 targetSdk·specialUse·SMS 정책 확인. D-14 공식 근거 상세는 이력 참조.

## 다음 작업

1. WP-09 PR을 사람이 검토·병합한다. 자동 병합하지 않는다.
2. 실기기 G-1을 수행하고 기기/API·24시간 기록·관측값·사람 판정을 여기에 기록한다.
3. G-1 통과 기록 후에만 WP-10을 시작한다. 이번 세션은 WP-09에서 종료한다.
4. WP-10은 D-03 잠정 방침을 한 곳의 정책으로 모으고 API 37 G-2까지 검증한다.


## CR 착수 전 기록 (2026-11-16, 아래 G-1 금지 문구는 새 승인으로 대체)

# PROGRESS.md — 안부지킴이

현재 진입점. 지난 결정 근거·WP별 검증·이전 DIGEST는 [이력](archive/PROGRESS_HISTORY.md)에 보존한다.

## 최신 DIGEST (2026-10-16 20:24 KST)

- 완료: #20 MERGED 확인·main 기준선 JVM 67개/앱 APK PASSED. CI [PR #21](https://github.com/hck2025/Anbu/pull/21), 로컬 YAML·testDebugUnitTest·lintDebug·assembleDebug 및 최초 Actions 실행 PASSED. WP-10 사전 점검 완료.
- 진행 중/막힘: G-1 조건부 통과(사용자 판정), WP-10 코드 미착수. 후속 문서 커밋 CI는 PR 검사에서 확인. 자동 병합 없음.
- 결정 필요: 1 안내 [A: 짧은 지연 안내+설정 버튼/B: 상세 설명] 권장 A(이해·행동 용이). 2 D-18 [A: 무음/소리 2채널/B: 1채널+무음 제어] 권장 A(설정 구분). 3 G-2 지연 [A: 실측 후 사람 판정/B: 착수 전 수치 승인] 권장 A(문서에 수치 없음). 상세 질문은 아래 1~3번.
- 사람이 할 일: CI PR 검토·병합, 1~3번 검토, API 37 포함 실기기 G-1 시험 후 PASSED/FAILED와 근거 기록.
- 다음 작업: 문서 → CR-02 → CR-01 → WP-10 구현, G-1b 후 G-2. 이번 세션은 CI·읽기 전용 사전 점검에서 종료.

## 현재 상태

| WP | 상태 | PR/근거 |
|---|---|---|
| WP-00 | 파일럿 완료, 병합 안 함 | #1 CLOSED, 브랜치 보존 |
| WP-01/02 | 완료 | #2/#4/#7, 아이콘 사람 작업 |
| WP-03/04 | 완료 | #10/#11/#14 MERGED |
| WP-05/06/07 | 완료 | #18/#15/#6 MERGED |
| WP-08/09 | 완료 | #19/#20 MERGED |
| CI | 구현·로컬 검증 완료 | #21 OPEN, 최초 CI PASSED |
| G-1 | MANUAL_REQUIRED | 실기기 24시간, PASSED 기록 없음 |
| WP-10 | 코드 미착수 | G-1b 전 구현 허용, 사전 문서 점검만 |
| G-2 / WP-11/12 | 대기 | 밤샘 시험·D-06 등 선행 필요 |

## 열린 PR·기준점

- 최신 main `0a0d523`(PR #20 merge). git fetch 후 main fast-forward, codex/ci-android 생성.
- `gh pr view 20`: MERGED, mergedAt=2026-10-16T11:04:15Z, mergeable UNKNOWN(병합된 PR).
- 열린 PR: [#21 Android CI·WP-10 사전 점검](https://github.com/hck2025/Anbu/pull/21). main 직접 push/자동 merge 없음.
- 사람의 .idea/deploymentTargetSelector.xml·.idea/gradle.xml 변경 유지, 미커밋.
- local.properties·키·홈 설정은 읽거나 커밋하지 않음.

## 이번 검증·APK

- 기준선 `gradlew.bat testDebugUnitTest assembleDebug`: PASSED(UP-TO-DATE). XML 67개, 실패/오류 0.
- CI 동등 명령 `gradlew.bat --no-daemon testDebugUnitTest lintDebug assembleDebug`: PASSED.
- YAML: PASSED — 로컬 PyYAML 6.0.3 파싱, 이벤트·권한·40자리 SHA·Java/cache·명령·실패 artifact 확인.
- APK: `app/build/outputs/apk/debug/app-debug.apk` (13,838,451 bytes). 설치는 G-1 절차 참조.
- 실제 Actions: [38892574414](https://github.com/hck2025/Anbu/actions/runs/38892574414) PASSED(SHA 6324a1b), 3개 Gradle 작업 실행 확인, Java 25.0.4+1/Gradle 9.6.0, wrapper·의존성 cache 저장 확인.
- 후속 문서 커밋의 재실행은 PR 검사 참조(위 실행의 통과를 후속 SHA 통과로 간주하지 않음). main push는 미병합으로 NOT_RUN, 실패 artifact 경로는 성공 실행이라 미실행.
- 이번 계측·에뮬레이터: NOT_RUN(요청 범위 제외). G-1·실기기·제조사 절전: MANUAL_REQUIRED.
- 과거 WP-09 검증: [XML/JSON/화면](../verification/wp09/README.md). API 37·35 단기 확인은 G-1 대체 아님.

## 환경·고정 버전

- 패키지 com.kghc4232.anbu. minSdk 26 / targetSdk 37 / compileSdk 37.
- Kotlin 2.2.10, AGP 9.4.1, KSP 2.3.9, Gradle 9.6.0, Room 2.6.1, Compose BOM 2026.02.01.
- daemon 기준 Java 25(gradle/gradle-daemon-jvm.properties). CI도 Temurin 25 사용.
- 로컬 셸/launcher/daemon JDK 구분은 이력 참조. SDK·도구·라이브러리·의존성 변경 없음.

## 확정·잠정 결정

- D-01 minSdk 26 잠정. D-02 specialUse+용도 property 잠정, 기존 정책 교체 지점 유지.
- D-03 잠정: SCHEDULE_EXACT_ALARM + 안내 + 부정확 폴백. 구현 시 정책 한 곳에 집중.
- D-09 승인: 대기 3/5/10분. D-11 승인: Room androidTest, Robolectric 없음.
- D-14 승인 A: targetSdk 37 유지, API 37 G-1/G-2 검증·출시 전 원스토어 사람 확인, 문제 시 36 재검토 가능.
- D-15 첫 베타 전 destructive migration. D-17 홈 한 줄 헤더, 홈 ON/OFF만 HTML 우선.
- D-19 DAO 쓰기 Long/Int 승인. D-20 room.generateKotlin=true 잠정(Room 상향 시 재검토).
- D-21 병합 매니페스트 기준 권한 확인, INTERNET 없음. D-06/D-16/D-18 기존 미결.
- 시스템 폰트·Theme, 번호 ASCII 10~11자리, dayKey 현지 epoch day 등 기존 규칙은 이력·설계 참조.

## WP-10 문서 확정 (읽기 전용)

- 근거·공식 링크·권한 비교 상세: [WP-10 사전 점검](../verification/WP10_PREFLIGHT.md). 설계 본문/값 변경 없음.
- D-03 거부 시 setAndAllowWhileIdle 폴백·지연 기록은 이미 잠정 방침. 폴백 여부를 새 질문으로 올리지 않음.
- D-04 기본 ALARM_CLOCK: DryRun 단계 setAlarmClock, 소리 exact/inexact allowWhileIdle. 상태바 아이콘 가능.
- 대기 3/5/10분·소리 절반(1.5/2.5/5분)·저장된 절대 시각·reconcile 순서 유지. 타이머 우회 없음.
- Doze 앱당 9분 제한은 두 allowWhileIdle API에 해당. 소리→DryRun 간격은 1.5/2.5/5분으로 모두 그보다 짧음.
- ALARM_CLOCK 기본의 DryRun 예약을 동일 9분 제한으로 단정하지 않음. 앞선 마감과 소리 경합·권한 거부 폴백은 지연 가능.
- 늦으면 기존 reconcile로 지난 단계를 순서대로 실행하고 planned/actual 지연 기록. 새 대기 시간이나 허용 지연 수치는 만들지 않음.
- D-05 알림 차단 기본 SEND_SMS_AFTER_WAIT 유지하되 WP-10은 DryRun만. 실제 SMS 금지.
- D-18 채널 생성 후 앱은 소리·중요도 동작 변경 불가(이름/설명 제외), 사용자가 시스템 설정에서 변경.
- API 37 앱 직접 오디오: 보이는 Activity 또는 non-short FGS, 배경 target37은 WIU 역량 추가 필요.
- 정확 알람 허용+USAGE_ALARM은 추가 WIU 요건 면제 조건이며 FGS/시작 제한 전체 면제가 아님.
- 설계는 시스템 채널 알림 경로. 직접 재생 요건을 채널에 그대로 적용하거나 채널 소리가 항상 난다고 단정하지 않음.
- API 37 서비스 부재·권한 거부·알림 차단·Doze·부팅 후 복귀 조합의 소리는 G-2 MANUAL_REQUIRED.
- 권한 후보: SCHEDULE_EXACT_ALARM만 WP-10 신규 승인 목록 안. 아직 manifest에 없음, 이번 추가 없음.
- USE_EXACT_ALARM·VIBRATE·FGS_MEDIA_PLAYBACK·MODIFY_AUDIO_SETTINGS는 목록 밖. 필요 시 §4-3 중단/승인.
- USE_FULL_SCREEN_INTENT·실제 SEND_SMS·INTERNET은 WP-10에서 추가하지 않음. 기존 권한은 재추가 불필요.

## 결정 필요·사람이 해야 하는 일

1. **D-03 안내 문구** [질문] 권한 거부 시 지연 안내와 설정 이동 문구는? [선택지 A: “정확한 알람 권한이 꺼져 있어요. 안부 확인 알림이 늦을 수 있어요.” + “알람 설정 열기” / B: 별도 상세 설명 화면 문구를 사람이 지정] [권장: A, 지연을 알리고 바로 설정으로 이동 가능]. 폴백 정책 자체는 문서 확정이며 다시 묻지 않음. 문구는 제안·미구현.
2. **D-18 채널 구성** [질문] 무음/소리 단계 채널은? [선택지 A: “안부 확인(무음)” LOW 무음·진동 없음 + “안부 확인(소리)” DEFAULT 시스템 기본 알림음·진동 없음의 2채널 / B: DEFAULT 1채널 + 무음 단계 silent 제어] [권장: A, 사용자 설정·단계 동작 구분 용이]. 표시 이름·기본 음원·중요도를 포함한 제안이며 미승인·미구현. 생성 후 앱이 동작을 바꿀 수 없음.
3. **Doze/API 37 G-2 판정** [질문] 소리가 늦어 DryRun 시점과 합쳐지거나 권한 거부로 지연될 때 합격 기준은? [선택지 A: 기존 일정/reconcile을 유지하고 API 37 실제 청취·지연 기록으로 사람 판정 / B: 구현 전 사람이 허용 지연·응답 여유 기준을 별도 승인] [권장: A, 문서에 없는 수치를 임의 추가하지 않음]. 알람 방식·시간 값을 다시 묻는 항목이 아니라 미정 시험 판정 기준임.
- 기존 G-1 수치 기준도 문서에 없음. 실측/동작 기준으로 사람 판정 또는 별도 기준 승인 필요([절차](../verification/G1_PROCEDURE.md)).
- D-06(원스토어 SMS), D-16(정정 문자)은 기존 미결 유지. 새 권한·직접 오디오·FGS 변경 필요 시 별도 승인.
- G-1 결과 링크 없음 / 상태 MANUAL_REQUIRED. WP-10 구현 허용. CR-01 병합 후 G-1b 확인 전 G-2 시작 금지.
- 사람이 API 37 포함 실기기 24시간·재부팅 1회·절전·최적화·제조사 시험 후 결과·판정을 여기에 기록한다.

## 다음 작업

1. CI PR 검토·병합(사람). 실패하면 원인 확인, 버전 문제는 임의 변경 없이 §4-3 중단.
2. G-1 실기기 시험 결과와 PASSED/FAILED 판정을 기록한다. 합성 시나리오를 실제 24시간 자료로 쓰지 않는다.
3. 위 1~3번을 검토하고 G-1 PASSED가 기록된 뒤 WP-10 착수를 검토한다. 이번 세션은 CI·사전 점검까지만.

## CR 진행 (2026-11-16)
- G-1 조건부 통과(사용자 판정): 기본 센서 양호, 24시간·재부팅 상세 미입력.
- D-22/D-23 사용자 승인. 문서 PR 작성 중; CR-02/CR-01/WP-10 미착수.
- 사람 병합 순서: 문서 PR → CR-02 → CR-01 → WP-10. 문서 병합 후 WP-10 rebase 요청.
- CR-01 실기기 G-1b 후에만 G-2. WP-11 미착수. 상세 미검증 가정은 설계 §2.

## 2026-11-19 갱신 전 PROGRESS 보존 (main 0c62085)

이하 내용은 갱신 전 스냅샷이며 현재 지침이 아니다. 상세를 삭제하지 않고 옮겼다. 보존 원문의 상대 링크 기준은 원래 `docs/PROGRESS.md`의 디렉터리인 `docs/`다.

# PROGRESS.md — 안부지킴이

## 최신 DIGEST (2026-11-18 17:22 KST)
- 완료: #22·#23 MERGED. CR-01 [PR #24](https://github.com/hck2025/Anbu/pull/24) Ready(JVM79·API37/35 IT각8). WP-10 [PR #25](https://github.com/hck2025/Anbu/pull/25) 구현·G-2 절차 작성, JVM86·lint·앱/계측 APK PASSED. 계측 API37 Gradle10·API35 직접 runner10 PASSED.
- 진행 중/막힘: API35 최종 connectedDebugAndroidTest는 XML0건으로 FAILED, 직접 계측 통과와 별도 기록. 실기기·청취·Doze·G-1b/G-2는 MANUAL_REQUIRED. WP-11 미착수.
- 결정 필요: D-18 [질문] 출시 채널 소리·중요도 [선택지 A: 개발 2채널 유지 / B: 사람 대안 지정] [권장: A로 베타 실측 후 확정]. 기존 D-06·D-16 미결 유지.
- 사람이 할 일: #24 → #25 순서로 검토·병합. #24 병합 후 #25에 main 반영·충돌 검증 필요(PROGRESS 최신 검증 보존). adb/AVD 간헐 연결 확인, 서버 재시작은 이번 세션 1회(공유 도구 영향). CR-01 실기기 G-1b 후 G-2.
- 다음 작업: [CR-01 실기기 확인](https://github.com/hck2025/Anbu/blob/codex/cr1-motion-sensing/docs/verification/CR01_DEVICE_CHECK.md) → [G-2 밤샘 시험](verification/G2_PROCEDURE.md). 이번 세션은 여기서 멈춤, 자동 병합 없음.

## 현재 상태·PR
| 항목 | 상태 | 근거 |
|---|---|---|
| WP-00 | 파일럿 완료, 미병합 | #1 CLOSED, 브랜치 보존 |
| WP-01~09 | 완료 | #20까지 MERGED |
| CI | 완료 | #21 MERGED |
| 문서·지침 | #22 MERGED | main 5d92dd0에 포함 |
| CR-02 | #23 MERGED | main 5d92dd0에 포함 |
| CR-01 | #24 OPEN, Ready | main 병합 후 기기 검증, 구현 변경 없음 |
| WP-10 | #25 OPEN, Ready | codex/10-deadline-ladder, main 5d92dd0 기준·#24 코드 독립 |
| G-1 | 조건부 통과(사용자 판정) | 기본 센서 인식 양호, 24시간·재부팅 상세 미입력 |
| G-1b | MANUAL_REQUIRED | CR-01 병합 후 새 센싱 경로 실기기 확인 |
| G-2 | MANUAL_REQUIRED | G-1b 확인 후 시작, 밤샘 |
| WP-11/12 | 미착수 | WP-12는 D-06 해소 필요 |

## 승인·고정 경계
- 이번 사용자 프롬프트(2026-11-16)가 CR 방향·G-1 게이트 변경 승인 근거다.
- D-22 승인: SIGNIFICANT_MOTION + 가속도계 저듀티 창 주 수단, 걸음은 이미 허용된 경우만 선택 보조.
- 가속도계 상시 폴링·고주파 권한 금지. 서비스 생존 중만, Clock 주입·순수 분류.
- 25Hz/8초 창/60초 시작 간격, 분산·주기성·환산 10단위/창은 미검증 가정. MovementPolicy 한 곳.
- 자동 확인 20, 공백 복구 30, 대기 3/5/10·임계값 공식 값은 유지. 단발 motion·충전은 자동 확인 불가.
- stepSum/stepEvidence 컬럼 이름 유지, 의미는 이동 단위. 사망 중 소급은 허용된 STEP_COUNTER만.
- D-23 승인: 보호자 최대3, 1 필수·2/3 선택, 정규화 중복 금지·삭제당김, 기존1 키 보존.
- 수신자별 결과/실패만 재시도. 첫 기록 WP에서 테이블 도입 승인(D-15, JSON/IT 갱신). 실제 SMS 금지.
- D-02 specialUse 잠정, D-03 SCHEDULE_EXACT_ALARM+안내+inexact 폴백 잠정, USE_EXACT_ALARM 금지.
- D-18 개발 잠정 채널 정책은 이번 사용자 승인. 소리/중요도는 생성 후 앱 변경 불가, 출시 전 확정.
- D-14 승인: targetSdk37 유지, API37 G-1b/G-2 실측, 출시 전 원스토어 사람 확인.
- D-06(SMS 정책), D-16(정정 문자)은 미결 유지. 승인 밖 권한·도구·새 의존성 변경 시 §4-3 중단.
- min26/target37/compile37, Kotlin2.2.10/AGP9.4.1/KSP2.3.9/Gradle9.6.0/Room2.6.1/Compose BOM2026.02.01 유지.
- JVM daemon Java25. logic/ Android import 금지. INTERNET/SEND_SMS 없음, 비밀·실제 보호자 정보 커밋 금지.
- 기존 D-11/19/20/21 및 UI/번호 규칙은 설계 문서·이력 유지.

## 이전 검증 (2026-11-16, 최신은 아래 재개 검증)
- 기준선 testDebugUnitTest·assembleDebug PASSED(UP-TO-DATE), XML 67개/실패0/오류0.
- 문서 PR lintDebug·assembleDebugAndroidTest PASSED. connectedDebugAndroidTest FAILED: 두 AVD UNAUTHORIZED, No online devices found.
- 기존 AVD만 실행(Pixel_10/API37, Pixel_9/API35 예정), 이미지 다운로드/생성 없음.
- 권한 집합 및 XML·화면 근거는 각 구현 PR에서 기록. 실제 실행하지 않은 것은 통과로 쓰지 않음.
- 사람 IDE 설정 .idea 두 파일은 미커밋 유지. local.properties·키·홈 설정 미열람.
- [센싱 수단 비교](CR_SENSOR_COMPARISON.md), [G-1 절차](verification/G1_PROCEDURE.md), 과거 [이력](archive/PROGRESS_HISTORY.md).

## 결정 필요·미확인
- 센싱 정확도·배터리·가방 오탐·Doze 창 전달은 미검증, G-1b 사람 판정. 수치 합격선 임의 추가 없음.
- D-03 안내 문구는 기존 짧은 지연 안내 제안, WP-10 정책에 개발 잠정 적용 가능(사용자 승인).
- D-18 개발 잠정: LOW 무음/DEFAULT 시스템 기본 알림음, 진동 없음 2채널. 출시 전 확정 필요.
- Doze allowWhileIdle 앱당9분 제한: 짧은 사다리 지연 시 기존 절대시각/reconcile 유지, planned/actual 기록.
- API37 직접 오디오와 시스템 채널 소리 구분. 직접 재생·음량 강제 변경·추가 FGS 권한 도입 없음.
- G-1 24시간·재부팅 상세 미입력. 조건부 통과는 사용자 판정이며 자동/실측 PASSED로 바꾸지 않음.
- 공식 문서 접근 실패는 [비교표](CR_SENSOR_COMPARISON.md)에 NOT_RUN 표시.

## 다음 작업·사람이 할 일
1. #22/#23은 병합됨. #24 → #25 사람 검토·병합. #25는 main 기준이므로 문서 PR rebase 요청은 해소.
2. API35 Gradle XML0건은 직접 runner10 통과와 구분. adb/AVD 진단·재시도는 각 PR RETRY 참조.
3. CR-01 병합 후 실기기 새 경로 확인(G-1b). G-1b 뒤에만 G-2 시작.
4. WP-10 구현은 G-1b 전 가능. WP-11은 이번 세션 시작하지 않음.

## CR-02 검증
- testDebugUnitTest/lintDebug/assembleDebug/assembleDebugAndroidTest PASSED, JVM71/실패0/오류0.
- connectedDebugAndroidTest PASSED(API37 IT8). API35는 온라인 연결 불가 MANUAL_REQUIRED.
- 실제 온보딩 보호자 추가·글꼴1.5·스크롤 확인, 구성 변경 슬롯 손실을 saveable로 1회 수정 후 2번 슬롯 보존 확인.
- 권한 집합 main과 동일8개, INTERNET/SEND_SMS 없음, logic Android import 없음. XML/화면 verification/cr02.

## CR-01 재개 검증 (2026-11-18, #24)
- #22/#23 병합 확인 후 main을 CR-01에 충돌 없이 병합, 동작 변경 없음. 실행 SHA 638f928.
- 기준선·최종 testDebugUnitTest PASSED(JVM79), lintDebug/assembleDebug/assembleDebugAndroidTest PASSED.
- connectedDebugAndroidTest PASSED(API37/35 각8), 실제 서비스·합성 창0→1·이동10단위 DB·중지 후 리스너 해제 확인.
- adb 37.0.1 SDK 경로1개. offline 때 서버 kill/start 1회로 회복, 다른 adb 도구 영향 기록. Ready 전환·push 완료.
- 정확도·배터리·가방 오탐·Doze 창 전달 MANUAL_REQUIRED. 근거·진단은 #24의 verification/cr01.

## WP-10 검증 (2026-11-18, #25)
- 실행 f2241cf(구현 b3d9cd7), 이후 문서만. testDebugUnitTest PASSED(JVM86/실패0/오류0), lintDebug/assembleDebug/assembleDebugAndroidTest PASSED.
- connectedDebugAndroidTest: API37 PASSED(10), API35 FAILED(최종 XML0). API35 직접 AndroidJUnitRunner PASSED(10), 원문→XML 별도.
- 3분 사다리·수신자3 DryRun/각1회. API37 재부팅 후 앱 복귀·FGS 없이 단계 알람 복구·소리 채널·DryRun 확인.
- API35도 실제 무음→소리→DryRun 실행. 예비 API37 알림 거부 후 진행·정확 알람 거부 inexact 예약/안내 확인.
- 자연 무활동 마감 발화·시간 변경·Doze 실측 NOT_RUN, 실기기·API36·청취·G-1b/G-2 MANUAL_REQUIRED.
- D-18 개발 잠정 LOW 무음/DEFAULT 시스템 기본 알림음·진동 없음. 직접 오디오 없음, 출시 전 확정 필요.
- D-23/D-15 승인 Room v2·수신자 결과/실패만 재시도. 이전 DB 이력 초기화 가능, DataStore 키 유지.
- 권한 기존8+SCHEDULE_EXACT_ALARM만=9, INTERNET/SEND_SMS/USE_EXACT_ALARM 없음. logic Android import·버전/의존성 변경 없음.
- APK app/build/outputs/apk/debug/app-debug.apk. [XML·기기 증거](verification/wp10/README.md), [오류·재시도](verification/wp10/RETRY.md), [G-2 절차](verification/G2_PROCEDURE.md).

## 현재 PR별 검증 대조
| 항목 | #24 CR-01 | #25 WP-10 |
|---|---|---|
| testDebugUnitTest | PASSED 79 | PASSED 86 |
| lintDebug | PASSED | PASSED |
| assembleDebug | PASSED | PASSED |
| assembleDebugAndroidTest | PASSED | PASSED |
| connectedDebugAndroidTest API37 | PASSED 8 | PASSED 10 |
| connectedDebugAndroidTest API35 | PASSED 8 | FAILED XML0 |
| API35 직접 AndroidJUnitRunner | NOT_RUN(불필요) | PASSED 10, 변환 XML 별도 |
| 실기기 정확도·배터리·G-1b/G-2 | MANUAL_REQUIRED | MANUAL_REQUIRED |
- #25 소스 f2241cf GitHub Actions PASSED([실행](https://github.com/hck2025/Anbu/actions/runs/44266024258)). 이후 문서 커밋 재실행은 별도.
- 시험 종료 후 두 AVD 감지 OFF·알람 취소, 최종 기기 상태는 verification/wp10에 기록. 실제 SMS 없음.
