# PROGRESS.md — 안부지킴이 진행 상황 (Codex가 매 세션 갱신)

> 저장 위치: `docs/PROGRESS.md`
> 이 파일은 **Cloud 대화에서 로컬 Codex로 넘어오며 사라지는 작업 문맥을 대신한다.** 아래 "확인 필요" 표시는 사람이 첫 실행 전에 채우거나 Codex가 `git log`·PR 목록으로 확인한다.

## 최신 DIGEST (2026-10-16)
- 완료: WP-06(PR #15)의 Room 컴파일 차단 해소 및 emulator-5554 계측 테스트 8개(IT-01/02 포함) PASSED. 기존 JVM 50개·lint·APK 빌드 PASSED.
- 진행 중/막힘: WP-06(PR #15) 및 WP-04(PR #14, OPEN) 사람 검토·병합 대기.
- 결정 필요: 없음. Room 및 도구 버전 변경 없이 Kotlin DAO 생성 옵션으로 해결.
- 사람이 할 일: PR #14/#15 검토·병합, G-1 시험 일정.
- 다음 작업: WP-06 병합 확인 후 WP-08 시작 전 D-14 재검토.

## WP 상태

| WP | 상태 | PR | 비고 |
|---|---|---|---|
| WP-00 파일럿 | 병합 안 함 | #1 | gh 조회: OPEN |
| WP-01 의존성·테마 | 완료 | #2, #4, #7 | 아이콘(WP-02)·docs 정정 포함 |
| WP-02 아이콘 | 완료(사람) | #4 | 32개 모두 있음 |
| WP-03 내비·컴포넌트·홈·본인 확인 | 완료 | #10, #11 | 두 PR 모두 MERGED |
| WP-04 환영·온보딩 | PR 검토 대기 | #14 | OPEN, non-Draft. 병합 전이므로 기존 작업 유지 |
| WP-05 설정 3화면 | 미착수 | | WP-04와 strings.xml·AnbuNavHost 충돌 주의 |
| WP-06 Room·DataStore | 검증 완료, 검토 대기 | #15 | JVM 50개 및 계측 8개(IT-01/02 포함) PASSED |
| WP-07 판정 순수 로직 | 완료 | #6 | 테스트 40개 통과 |
| WP-08 수집 서비스 | 대기 | | WP-06 필요 |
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
- D-19: PR #15에 기록된 사람 승인대로 Room DAO 쓰기 메서드 반환형 Long(삽입)/Int(수정·삭제) 유지. 컴파일 차단 해소 확인. 설계 문서 §3-2 정정은 사람 확인 필요.
- 미결: D-06(SEND_SMS 원스토어 정책, WP-12를 막음), D-02, D-03, D-16, D-18
- 시안 우선순위: 홈 ON/OFF만 HTML 우선. 본인 확인·온보딩 등은 가이드 텍스트 사양 우선(HTML은 시각 참고)
- 병합된 매니페스트에 라이브러리 유입 권한 있음(WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE, DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION). `INTERNET`은 없어야 한다.
- 전화번호 유효성: 정규화 후 ASCII 숫자 10~11자리(PR #15의 Issue 지정 기록 확인, 기존 구현 유지)
- `dayKey`는 현지 날짜의 epoch day(WP-07 구현)
- `computeThreshold`: 가중 평균을 clamp한 뒤 `roundToInt()`. `percentile`은 빈 목록·범위 밖 p에 `IllegalArgumentException`
- `sleepOverlapMinutes`: 수면 시작=종료이면 수면 없음(0분)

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

## 세션 검증 (2026-10-16)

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
| #15 | WP-06 Room·DataStore | JVM・계측 검증 완료, Ready for review 대상 |
| #14 | WP-04 환영·온보딩 | OPEN, non-Draft |

## 사람이 해야 하는 일 (Codex가 대신할 수 없음)

- 실기기 시험(MT-xx), G-1 24시간 생존 시험, G-2 밤샘 시험(DryRun)
- 결정 D-06, D-02, D-03, D-16, D-18
- PR 병합, `needs-human` 라벨 정리
- 원스토어 정책·공식 문서 확인 결과를 결정 기록에 반영

## 다음 작업 (Codex가 이어서 할 것)

1. WP-06 IT-01/02 PASSED. PR #15는 사람 검토·병합 대기.
2. WP-04는 PR #14에서 검토 중이므로 기존 작업을 유지한다.
3. WP-06 PR #15의 사람 병합 후 WP-08(수집 서비스)로 간다. 시작 전 D-14(targetSdk 37) 재검토. 자동 병합하지 않는다.
