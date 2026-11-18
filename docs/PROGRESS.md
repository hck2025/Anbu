# PROGRESS.md — 안부지킴이

## 최신 DIGEST (2026-11-18)
- 완료: #22/#23 MERGED, CR-01 #24 기기 검증 재개 완료(JVM79·lint·앱/계측 APK·API37/35 각 IT8 PASSED), Ready for review.
- 진행 중/막힘: WP-10 구현 준비. CR-01 실기기 정확도·배터리·가방·Doze는 MANUAL_REQUIRED. 자동 병합 없음.
- 결정 필요: D-18 개발 잠정 유지, 출시 전 확정. 신규 승인 밖 권한·버전 결정 없음.
- 사람이 할 일: #24 → WP-10 PR 순서 검토·병합, adb/AVD 상태 확인, CR-01 실기기 G-1b 후 G-2.
- 다음 작업: WP-10은 main 기준 독립 구현, WP-11 미착수.
## 현재 상태·PR
| 항목 | 상태 | 근거 |
|---|---|---|
| WP-00 | 파일럿 완료, 미병합 | #1 CLOSED, 브랜치 보존 |
| WP-01~09 | 완료 | #20까지 MERGED |
| CI | 완료 | #21 MERGED |
| 문서·지침 | #22 OPEN | codex/docs-cr-design, main 기준 |
| CR-02 | 구현·검증 완료, PR 작성 중 | codex/cr2-multi-guardian, 선행 #22 |
| CR-01 | 검증 통과, #24 Ready | codex/cr1-motion-sensing, 선행 #22/#23 |
| WP-10 | 미착수 | codex/10-deadline-ladder, 문서 PR 위 예정 |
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

## 이번 검증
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
1. 문서 PR 생성 후 CR-02 → CR-01 → WP-10 순서로 구현, 겹치는 PR은 선행 번호 명시.
2. 사람 병합: 문서 → CR-02 → CR-01 → WP-10. 문서 병합 후 WP-10 rebase 요청.
3. CR-01 병합 후 실기기 새 경로 확인(G-1b). G-1b 뒤에만 G-2 시작.
4. WP-10 구현은 G-1b 전 가능. WP-11은 이번 세션 시작하지 않음.

## CR-02 검증
- testDebugUnitTest/lintDebug/assembleDebug/assembleDebugAndroidTest PASSED, JVM71/실패0/오류0.
- connectedDebugAndroidTest PASSED(API37 IT8). API35는 온라인 연결 불가 MANUAL_REQUIRED.
- 실제 온보딩 보호자 추가·글꼴1.5·스크롤 확인, 구성 변경 슬롯 손실을 saveable로 1회 수정 후 2번 슬롯 보존 확인.
- 권한 집합 main과 동일8개, INTERNET/SEND_SMS 없음, logic Android import 없음. XML/화면 verification/cr02.

## CR-01 이전 중단 기록 (2026-11-16)
- testDebugUnitTest PASSED:79개/실패0/오류0. lintDebug/assembleDebug/assembleDebugAndroidTest PASSED.
- connectedDebugAndroidTest FAILED: 최종 APK 설치 실패·테스트0, Gradle 성공 문구와 구분. API35 연결 없음 MANUAL_REQUIRED.
- 스트리밍→파일 복사 설치→AVD 재부팅까지 응답 실패, §5에 따라 중단. [원문·재시도](verification/cr01/RETRY.md).
- 초기 초안 IT8 통과를 최종 APK 결과로 쓰지 않음. 최종 UI·합성 주입·실제 센서 해제는 MANUAL_REQUIRED.
- [79개 XML·권한·설명](verification/cr01/README.md), [G-1b 절차](verification/CR01_DEVICE_CHECK.md). 권한8개 동일, logic Android import 없음.
- WP-10 브랜치/구현 PR 미생성. 준비용 ignored 파일은 앱 소스·커밋에 포함하지 않음. G2 절차서는 WP-10 재개 시 작성.
## CR-01 이전 막힘 원문 (§5, 2026-11-16)
JVM AccessDenied는 테스트 수정 없이 분리 재실행 통과. 현재 막힘은 설치 경로다.
최종 계측 원문은 아래8줄 전부이며, 실행 테스트가0이므로 PASSED로 보고하지 않는다.
```
AndroidTestRunner failed on emulator-5554
java.lang.RuntimeException: Failed to install APK app-debug.apk: Performing Streamed Install
adb.exe: failed to install app-debug.apk:
at AdbApkInstaller.installApk(AdbApkInstaller.kt:162)
at AndroidTestRunner.run(AndroidTestRunner.kt:74)
at AndroidDeviceDescriptor$execute$runnerThread$1.run(AndroidDeviceDescriptor.kt:329)
at java.base/java.lang.Thread.run(Thread.java:1474)
BUILD SUCCESSFUL in 35s
```
1. 스트리밍 설치 실패: 앱 테스트는 시작되지 않음.
2. --no-streaming 파일 복사 성공 후 설치 응답 없음: 중단, 테스트 실행 안 됨.
3. adb reboot도 응답 없음: 클라이언트 중단, 실제 재부팅 성공으로 기록하지 않음.
- AVD/사용자 데이터 초기화, 인증 키 조작, 시스템 이미지 다운로드/삭제는 하지 않았다.
- 재개 시 먼저 같은 APK가 정상 설치되는지 사람이 확인하고 기기/API/실행 SHA를 기록한다.
- 기기가 정상화되기 전 반복 빌드·설치로 통과를 추정하지 않는다. CR-01 Draft를 유지한다.

## CR-01 구현 확인 위치
- logic/MovementClassifier.kt: 순수 분산·주기성 분류, 초안은 MovementPolicy에 집중.
- collector/AndroidMovementReader.kt: 비기상 절대 알람·짧은 창·취소/해제, 실제 Doze 전달은 미확인.
- collector/AndroidStepReader.kt: 선택 허용 counter, one-shot trigger active 가드·재등록 유지.
- collector/CollectorEngine.kt: 이동 단위·이중 가산 방지·알림 이후 강한 증거만20단위.
- collector/RoomCollectorStore.kt: 같은 알림인지 확인 후 자동 확인 저장. 단계 UI 응답은 WP-11 범위 유지.
- recovery/AndroidRecoveryPorts.kt: counter 권한/존재 없으면 null, 과거 가속도계 증거를 만들지 않음.
- ui/screens/SettingsScreens.kt·Onboarding: 걸음 선택 안내와 건너뛰기, 정확도 설명 변경.
- debug/CollectorDebugActivity.kt: 소스별 카운트·미검증 설정·합성 걷기 창 버튼(최종 기기 실행 미완료).
- test: MovementClassifierTest7 + CollectorEngineTest 추가1, 총 JVM79 통과.
- DB/권한/버전/의존성은 변경하지 않음. stepSum/stepEvidence 주석만 의미 정정.
## CR-01 재개 결과 (2026-11-18)
- SHA638f928, JVM79 실제 재실행·lint·앱/계측APK PASSED. API37·35 각각 IT8 PASSED(XML).
- ADB1개·device2개. offline 중 서버재시작1회, 복귀 후 API35 단독재검증. 두 API 합성 이동단위10·중지해제 확인.
- 이전 blocked 이력은 보존, 현재 Ready. 실기기 G-1b는 MANUAL_REQUIRED. WP-10은 이 검증과 독립 진행.
