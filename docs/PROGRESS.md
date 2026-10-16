# PROGRESS.md — 안부지킴이 진행 상황 (Codex가 매 세션 갱신)

> 저장 위치: `docs/PROGRESS.md`
> 이 파일은 **Cloud 대화에서 로컬 Codex로 넘어오며 사라지는 작업 문맥을 대신한다.** 아래 "확인 필요" 표시는 사람이 첫 실행 전에 채우거나 Codex가 `git log`·PR 목록으로 확인한다.

## 최신 DIGEST (2026-10-16)

- 완료: PR #14/#15/#16 MERGED, main f72b95d 최신화. D-14 승인·운영 문서 PR #17 생성. WP-05 설정 3화면 구현, JVM 50개·lint·assembleDebug PASSED, Android 15 화면 실행 확인.
- 진행 중/막힘: WP-05 PR 준비. 이후 WP-08을 main 기준 별도 브랜치에서 진행.
- 결정 필요: 없음(기존 D-06/D-16/D-18 미결 유지).
- 사람이 할 일: PR 검토·병합, API 37 G-1/G-2 및 실기기 시험, 출시 전 원스토어 요건 확인.
- 다음 작업: WP-08. WP-09는 WP-08 병합 전 미착수.

## WP 상태

| WP | 상태 | PR | 비고 |
|---|---|---|---|
| WP-00 파일럿 | 완료, 병합 안 함 | #1 | CLOSED. "파일럿 완료, 병합하지 않음" 코멘트, 원격 codex/0-pilot 브랜치 보존 확인 |
| WP-01 의존성·테마 | 완료 | #2, #4, #7 | 아이콘(WP-02)·docs 정정 포함 |
| WP-02 아이콘 | 완료(사람) | #4 | 32개 모두 있음 |
| WP-03 내비·컴포넌트·홈·본인 확인 | 완료 | #10, #11 | 두 PR 모두 MERGED |
| WP-04 환영·온보딩 | PR 검토 대기 | #14 | OPEN, non-Draft. 병합 전이므로 기존 작업 유지 |
| WP-05 설정 3화면 | 미착수 | | 작업 4에서 gh pr view 14 재확인: OPEN, mergedAt=null. 요청한 병합 선행 조건 미충족 |
| WP-06 Room·DataStore | 검증 완료, 검토 대기 | #15 | JVM 50개 및 계측 8개(IT-01/02 포함) PASSED |
| WP-07 판정 순수 로직 | 완료 | #6 | 테스트 40개 통과 |
| WP-08 수집 서비스 | 보류 | | D-14 사람 결정 및 PR #15 병합 필요 |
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

- D-01 minSdk 26(잠정), D-09 대기 3/5/10분(승인), D-11 Room 테스트는 androidTest(승인), D-14 targetSdk 37 유지, **WP-08 시작 전 재검토**(잠정), D-15 첫 베타 전 destructive migration(승인), D-17 홈 통계 카드 구조 통일(한 줄 헤더)
- D-19 승인: PR #15의 DAO 쓰기 반환형 Long(삽입/Upsert)/Int(수정·삭제) 유지. 설계 문서 §3-2 및 §9 동기화는 PR #16에서 검토 중.
- D-20 잠정: Room KSP `room.generateKotlin=true`. Room 버전 상향 시 재검토. D-21 승인: 라이브러리 유입 권한은 병합 매니페스트 기준, INTERNET 없음. PR #16에 반영.
- 미결: D-06(SEND_SMS 원스토어 정책, WP-12를 막음), D-02, D-03, D-16, D-18
- 시안 우선순위: 홈 ON/OFF만 HTML 우선. 본인 확인·온보딩 등은 가이드 텍스트 사양 우선(HTML은 시각 참고)
- 병합된 매니페스트에 라이브러리 유입 권한 있음(WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE, DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION). `INTERNET`은 없어야 한다.
- 전화번호 유효성: 정규화 후 ASCII 숫자 10~11자리(PR #15의 Issue 지정 기록 확인, 기존 구현 유지)
- `dayKey`는 현지 날짜의 epoch day(WP-07 구현)
- `computeThreshold`: 가중 평균을 clamp한 뒤 `roundToInt()`. `percentile`은 빈 목록·범위 밖 p에 `IllegalArgumentException`
- `sleepOverlapMinutes`: 수면 시작=종료이면 수면 없음(0분)

## 결정 필요

- D-14 [질문] WP-08~WP-12의 targetSdk를 어떻게 확정할까요? [선택지 A: 37 유지 / B: 36으로 낮춤] [권장: A, 공통 제한은 36에서도 적용되므로 현재 37을 유지하되 API 37 소리 단계·복구 검증과 원스토어 요건 확인 후 사람이 확정]. 이 권장은 승인 결정이 아니다. D-14 결정 및 PR #15 병합 전 WP-08을 시작하지 않는다.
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
- 보존 XML: [verification/wp06-connected-2026-10-16.xml](verification/wp06-connected-2026-10-16.xml). ActivityDaoTest 7개, ExampleInstrumentedTest 1개. IT-02의 export JSON diff 없음은 기존 빌드 검증 결과이며 아래 테스트는 DB version·테이블 확인이다.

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

## 열린 PR

| PR | 내용 | 상태 |
|---|---|---|
| #15 | WP-06 Room·DataStore | JVM・계측 검증 완료, Ready for review 전환 확인 |
| #14 | WP-04 환영·온보딩 | OPEN, non-Draft |
| #16 | 설계 문서 결정 동기화 | OPEN, main 기준 설계 문서 1파일만 변경 |

## 사람이 해야 하는 일 (Codex가 대신할 수 없음)

- 실기기 시험(MT-xx), G-1 24시간 생존 시험, G-2 밤샘 시험(DryRun)
- 결정 D-06, D-02, D-03, D-14, D-16, D-18
- PR 병합, `needs-human` 라벨 정리
- 원스토어 정책·공식 문서 확인 결과를 결정 기록에 반영

## 다음 작업 (Codex가 이어서 할 것)

1. WP-06 IT-01/02 PASSED. PR #15는 사람 검토·병합 대기.
2. WP-04 PR #14가 main에 병합되면 main 최신에서 codex/5-settings 브랜치를 만들어 WP-05 진행. 현재 미병합이므로 시작하지 않았다.
3. WP-06 PR #15의 사람 병합과 D-14 사람 결정 후에만 WP-08(수집 서비스)로 간다. 자동 병합하지 않는다.
4. 문서 동기화 PR #16은 main SHA 2842e2b08ce22dec2372579975c11b2e692f03a7 기준. PowerShell 비교 검사 PASSED: 모든 DAO 시그니처가 PR #15 구현과 일치, SQL 문자열 동일, §0·§3-2·§9 외 설계 내용 동일. PROGRESS 및 XML은 PR #15에서 관리하여 PR #16과 중복 추가 충돌을 피한다. 기존 AGENTS.md·IDE 설정·미추적 운영 문서는 커밋하지 않았다.

## WP-05 세션 검증 (2026-10-16)

- main f72b95d 기준 codex/5-settings. PR #14/#15 모두 MERGED로 선행 저장소 의존 불필요(정적 UI/콜백만).
- testDebugUnitTest PASSED(50개), lintDebug PASSED(오류 0, 경고 30), assembleDebug PASSED.
- Android 15 emulator-5554: 설정/보호자/감지 3화면 이동, 빈 입력 오류, 시간 선택 대화상자, 9시간·5분 선택, 문자 확인·취소, 글꼴 1.5 화면·스크롤 확인. 최종 입력 필드는 64dp·2dp 테두리. 캡처: verification/wp05/.
- 시안 차이: 시스템 폰트와 Theme 토큰, Material 3 시간 선택기. HTML 대신 가이드 우선으로 하단 저장 고정·본문 스크롤. 실제 SMS는 없어 발송 완료 스낵바 대신 준비 중 안내. 상태는 화면 세션에서만 유지, 저장소·권한 연결은 WP-11.
- 매니페스트·의존성·버전·logic 변경 없음. 실기기/전체 화면 fontScale 2.0 MANUAL_REQUIRED.
