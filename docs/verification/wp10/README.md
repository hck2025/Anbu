# WP-10 실행 근거 — 2026-11-18

- PR #25, main `5d92dd0` 기준. #22/#23 MERGED, #24와 독립 구현. 사람 병합 순서는 #24 → #25.
- 최종 실행 SHA `f2241cf73b2a5051a2ada8d19b3ee3930585813c` (구현 `b3d9cd7`, 이후 변경은 문서만).
- APK: `app/build/outputs/apk/debug/app-debug.apk`, SHA-256 `B49D5D32AD96AA723DEF6C32FE63946B51BC67E06FAB67BFFB7AD838EFF8328A`.
- adb SDK platform-tools 37.0.1, API 37 Pixel_10/emulator-5554 Android 17, API 35 Pixel_9/emulator-5556 Android 15. 실제 폰은 연결되지 않았다.

## 명령별 결과

| 검증 | 결과·근거 |
|---|---|
| testDebugUnitTest | PASSED — `jvm/TEST-*.xml` 86, 실패0/오류0 |
| lintDebug | PASSED — 최종 4명령 BUILD SUCCESSFUL |
| assembleDebug | PASSED |
| assembleDebugAndroidTest | PASSED |
| connectedDebugAndroidTest API 37 | PASSED — `connected/TEST-Pixel_10(AVD) - 17.xml` 10/실패0/오류0 |
| connectedDebugAndroidTest API 35 | FAILED — 최종 XML 0건, `connected/GRADLE-api35-zero-tests.xml` |
| API 35 직접 AndroidJUnitRunner | PASSED — 최종 APK 10건, `api35-instrumentation.txt` 원문·`connected/TEST-api35-direct.xml` 변환 근거 |

API 35의 예비 Gradle 기기 단독 실행은 10건 통과했지만, 최종 실행은 0건이므로 최종 Gradle 결과를 통과로 쓰지 않는다. 자세한 재시도·설치/transport 한계는 [RETRY](RETRY.md).

## IT별 결과 (API 37 Gradle / API 35 직접 runner 공통)

| 테스트 | 결과 |
|---|---|
| useAppContext | PASSED |
| it01_unreliableGapsAreExcluded | PASSED |
| it01_triggeredGapsAreExcludedAndSamplesAreSorted | PASSED |
| it01_openAlertIsLatestUnresolved | PASSED |
| it01_monitoringOverlapUsesStrictBoundaries | PASSED |
| it01_smsAttemptsLateAckAndResolutionFourRoundTrip | PASSED |
| it01_slotThresholdAndPurgeQueries | PASSED |
| it02_databaseVersionAndSevenTableNames | PASSED |
| recipientRoundTripRetriesAndDuplicateSnapshotDoNotResetResults | PASSED |
| recipientForeignKeyCascadesWithAlertAndCancelClearsRetries | PASSED |

## 실행한 기기 시나리오

최종 APK는 3분 대기를 그대로 사용했다. 디버그 사다리 버튼은 임계값 도달만 생략하며 수면·하루 예산·쿨다운은 유지한다. DB 집계 JSON에는 이름·번호가 없다.

| 항목 | 결과 |
|---|---|
| API 37 사다리 시작 직후 reboot | PASSED — 부팅 후 잠금 해제, 앱 열기 전 단계 알람 복구. `api37-final-boot-alarms.txt` |
| API 37 백그라운드 소리 단계 | PASSED — FGS 없음, soundAt 기록·DEFAULT 채널/시스템 URI/진동 없음. `api37-final-boot-services.txt`, `api37-final-sound-channel.txt` |
| API 37 DryRun 3명 | PASSED — 각 결과4/시도1. `api37-final-dryrun.json`, 소리 지연37ms·문자 지연17ms |
| API 35 무음→소리→DryRun | PASSED — 최종 `api35-final-dryrun.json`·`api35-final-sound-channel.txt`, 3명 결과4/시도1. 소리 지연22ms·문자 지연54ms. 예비 실행은 `api35-dryrun.json` |
| 정확 알람 거부 | PASSED(예비 실행) — 지연 안내 화면 `api37-exact-denied.png`, inexact 예약 `api37-boot-alarms.txt` (flags0x20/넓은 window) |
| 알림 거부 | PASSED(예비 실행) — 소리 단계 후 POST_NOTIFICATIONS 거부, 이후 3명 DryRun. `api37-dryrun.json` |
| 다음 마감 절대 시각 예약 | PASSED — `api37-final-deadline-alarm.txt` |
| 장시간 무활동 마감 자연 발화 / 시간 변경 / Doze 실측 | NOT_RUN — 실제 시간·조건 시험은 G-2 MANUAL_REQUIRED |
| 실제 소리 청취 / API 36 / 실기기·제조사·밤샘 | MANUAL_REQUIRED — 채널 URI 확인을 청취 통과로 쓰지 않음 |

## 경계·스키마·화면

- 병합 매니페스트 기존8 → 9개, 차이는 승인된 SCHEDULE_EXACT_ALARM 하나뿐(`permissions.txt`). INTERNET/SEND_SMS/USE_EXACT_ALARM 없음. logic/ Android import 없음. SDK/의존성/도구 버전 변경 없음.
- D-23 첫 기록이므로 alert_recipient/Room v2/JSON·IT 도입. D-15 destructive migration으로 이전 알림 등 DB 이력이 초기화될 수 있다. DataStore 보호자 키는 유지한다.
- 86 JVM 중 사다리 새 테스트15개: FakeClock, 마감 전/경계·지연 따라잡기·두 차단 정책·예외 격리/실패만 재시도/횟수 제한·lateAck·중단 시 요청 결과 보존·10분 재예약·수면 제외 gap 재확인·일시정지 해제 예약·exact 선택.
- 시안 차이: 설정 권한 영역에 짧은 정확 알람 지연 안내/시스템 설정 버튼 추가. debug는 시험 전용 목록이다. 응답 액션·자동 확인·CheckIn 연결은 WP-11 미착수.
- [G-2 절차](../G2_PROCEDURE.md)의 전제는 CR-01 병합 후 실기기 G-1b. 실제 SMS 경로는 없다.
- GitHub Actions 소스 f2241cf 빌드 PASSED: [run 44266024258](https://github.com/hck2025/Anbu/actions/runs/44266024258), testDebugUnitTest/lintDebug/assembleDebug, 2분43초. 이후 문서 커밋의 재실행은 별도다.
- 시험 종료 시 두 에뮬레이터의 서비스를 화면에서 중지해 감지 OFF·알람 취소로 정리한다. 권한은 시험 중 바꾼 상태이므로 다음 시험에서 다시 기록한다.
