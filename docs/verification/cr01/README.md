# CR-01 최신 검증 — 2026-11-18

상태: PASSED, Ready for review. 실기기 정확도·배터리·가방 오탐·Doze 창 전달은 MANUAL_REQUIRED.
실행 SHA 638f92846cfd36e87d19a7aa03f05f8657653ef3(main 병합, 동작 변경 없음).
APK SHA256: 73BC7AAB9F93CD810CAB8159A531132990A4F8FD6DABA1559AA1766D9D285F76.

| 명령 | 결과 |
|---|---|
| testDebugUnitTest | PASSED — 79개/실패0/오류0, --rerun-tasks로 실제 재실행 |
| lintDebug / assembleDebug / assembleDebugAndroidTest | PASSED |
| connectedDebugAndroidTest API37 | PASSED — Pixel_10/emulator-5554, XML 8개/실패0/오류0 |
| connectedDebugAndroidTest API35 | PASSED — Pixel_9/emulator-5556 단독 재실행, XML 8개/실패0/오류0 |

- 최초 API35 XML은0건이어서 통과로 세지 않았고, 서버 재시작 후 ANDROID_SERIAL로 분리 재실행했다. 두 보존 XML은 각각8건이다.
- ADB 경로1개/버전37.0.1-15733141/초기device2대, 원문은 RETRY.md. offline 발생 시 서버 kill/start 1회만 시행(다른 adb 도구 영향 기록), 복귀 후 추가 재시작·reboot·no-streaming 시도 없음.
- 두 API debug 서비스 시작 → 합성 걷기 창0→1 → flush → 실제 DB stepSum 합계10 → 서비스 중지 확인. 실제 센서 걷기를 검증한 것은 아니다.
- API37 sensorservice: 40000us 등록/해제 이력, 중지 후 열린 event connections는 시스템 WM/FaceDownDetector뿐. 과거 Client Listener 목록과 현재 연결을 혼동하지 않음. API35도 해제 이력 확인.
- 권한 집합8개 main과 동일, INTERNET/SEND_SMS 없음, logic Android import 없음.
- [API37 화면](api37-active.png), [API35 화면](api35-active.png), [현재 연결 증거](sensors-api37-stopped.txt), [XML](connected).
- sqlite3 바이너리 미탑재로 DB를 로컬 임시 폴더에만 읽어 aggregate를 조회했다. DB 원본·번호·원시 걸음값은 커밋/출력하지 않았다.

## 2026-11-16 이력 (이하 당시 기록, 현재 상태는 위 결과)
# CR-01 검증 (2026-11-16)

최종 상태: **blocked / Draft**. JVM·빌드는 통과했으나 AVD 설치·재부팅 경로가 응답하지 않아 §5 재시도 한도에서 중단했다.

| 명령·점검 | 최종 결과 |
|---|---|
| testDebugUnitTest | PASSED — 79개, 실패/오류0. [XML](jvm) |
| lintDebug | PASSED |
| assembleDebug | PASSED |
| assembleDebugAndroidTest | PASSED |
| connectedDebugAndroidTest | FAILED — 최종 APK 설치 실패, 실행 테스트0. Gradle의 BUILD SUCCESSFUL을 통과로 사용하지 않음 |
| API35 | MANUAL_REQUIRED — 온라인 기기 없음 |
| 최종 APK 화면·합성 창 debug 주입 | MANUAL_REQUIRED — 설치 실패로 미실행 |
| 실기기 정확도·배터리·G-1b | MANUAL_REQUIRED — [절차](../CR01_DEVICE_CHECK.md) |

초기 CR-01 초안은 API37 계측8개가 통과했지만 이후 선택 권한·강한 증거 연결을 보완한 최종 APK의 결과로 대체하지 않는다.
JVM: 새 분류7개(주기/정지노이즈/단발충격/진동/불완전 창/20 경계/선택 걸음 등급)와 엔진1개(약한 신호 불인정·걸음 이중가산 방지·20단위 확인).
기존 DataStore 테스트 AccessDenied는 앱/테스트/버전을 바꾸지 않고 분리 재실행해 통과했다. [원인·재시도](RETRY.md).

## 구현·미검증 가정

- MovementReader 뒤의 Android 가속도계, Clock 주입, 순수 분산·주기성 분류. 원시 샘플은 창 내 메모리에만 저장.
- MovementPolicy 한 곳: 25Hz,8초 창,60초 시작 간격;150~250표본,유효 기간6~10초,표본간격 최대200ms;분산0.15~12,주파수0.8~2.5Hz,자기상관0.65,단일 피크 에너지 비율0.15. 창10단위/걸음1단위. **모두 미검증 초안**.
- 비기상 inexact 절대시각 AlarmManager로 다음 창을 요청. 서비스/프로세스 생존 중만, Doze 지연 가능. 타이머 폴링·고주파 권한·WAKE_LOCK 추가 없음.
- stop에서 창 Job 취소·리스너 해제·alarm 취소. SIGNIFICANT_MOTION은 기존 active 가드/one-shot 재등록 유지. 실제 프레임워크 해제·배터리는 기기 검증 필요.
- 가속도계가 있으면 live 걸음은 진단/baseline만, 창과 중복 가산하지 않음. 없는 경우 허용된 걸음 단위 사용.
- 자동 확인은 알림 이후 완전히 포함된 강한 증거만20단위 누적. 첫 걸음 batch가 알림 전과 겹치면 보수적으로 제외. 단발 motion·충전은 불인정.
- 공백 소급은 허용된 counter만. 가속도계 FULL이어도 counter 미허용/부재면 기존 readOnce null→시간 기준 증거 없음 리셋. 신규 창을 과거 증거로 사용하지 않음.
- 선택 걸음 요청·건너뛰기, 새 등급 설명, debug 소스 카운트/초안 설정·합성 창 버튼. 합성 버튼은 G-1b 실측 자료가 아니다.
- DB 이름 stepSum/stepEvidence 유지, 이동 단위 주석. schema/version 및 manifest/도구/의존성 변경 없음.
- [병합 권한](permissions.txt)은 CR-02/main과 같은8개. INTERNET/SEND_SMS 없음. logic Android import 없음.

## 다음 작업

사용자가 AVD 또는 연결 기기에서 APK 설치가 정상임을 확인한 뒤 최종 계측·UI·합성 센서 경로를 다시 검증한다.
CR-01 Draft를 검토 가능 상태로 확정한 다음 WP-10을 구현한다. 이번 세션은 WP-10 코드를 시작하지 않았다.
CR-01 병합 후 실제 G-1b를 기록해야 G-2를 시작할 수 있다.
