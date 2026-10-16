# WP-09 검증 — 2026-10-16

기준 main `0f2c6cd`, 브랜치 `codex/9-heartbeat-recovery`.
PR #17/#18/#19 모두 MERGED, mergeable/mergeStateStatus는 병합된 PR이라 UNKNOWN이었다.
충돌 해결 조건은 발생하지 않았다. 자동 병합하지 않았다.

## 자동 검증

| 명령 | 결과 | 근거 |
|---|---|---|
| testDebugUnitTest | PASSED | [JVM XML](jvm): 67개, 실패/오류/건너뜀 0 |
| lintDebug | PASSED | 오류 0, 경고 30(기존 경고 포함) |
| assembleDebug | PASSED | debug APK 생성 |
| assembleDebugAndroidTest | PASSED | 계측 APK 생성 |
| connectedDebugAndroidTest | PASSED | [계측 XML](connected): API 37/Android 17 Pixel_10, API 35/Android 15 Pixel_9 각각 8개, 실패/오류/건너뜀 0 |
| processReleaseMainManifest / compileReleaseKotlin | PASSED | debug 진단 화면·INTERNET·SEND_SMS 없음 |

JVM은 복구 9개와 수집 엔진 하트비트 1개를 추가했다. FakeClock으로 40분 경계,
살아 있는 서비스의 지연된 WORKER, 0/29/30 걸음, 증거 없음/비FULL, 재부팅 경합,
시계 역행, 하루 알림 제한/권한 거부, 감지 OFF/시작·종료 전환을 확인했다.
XML의 hostname만 `local`로 정규화했다. 테스트 결과·시각·이름은 바꾸지 않았다.

## 실제 에뮬레이터 실행

새 AVD/시스템 이미지는 만들거나 다운로드하지 않았다. 기존 Pixel_10(API 37,
emulator-5554), Pixel_9(API 35, emulator-5556)를 실행했다. 실제 센서는 없어 MINIMAL이었다.

| 점검 | 실제 관측 / 한계 | 상태 |
|---|---|---|
| 사용자 시작·안전망 | API 37/35 실제 FGS, Worker 실행 시각·DB 저장 확인. API 37 [시작 JSON](api37-start.json) | PASSED |
| am kill | API 37 FGS PID 7245가 남았다. 프로세스 종료 성공으로 세지 않음 | PASSED — 명령 의미 확인 |
| 실제 프로세스 종료 | API 37 `run-as com.kghc4232.anbu kill -9 <PID>` 후 PID 소멸, 서비스 없음. 강제 실행한 예약 Job이 새 PID 8135를 만들었지만 FGS 없음 | PASSED |
| 실제 재부팅 | 두 API에서 `adb reboot`, boot_completed=1, 사용자 복귀 전 FGS 없음. BOOT 작업 SUCCEEDED/WAITING, 앱 재진입 후 FGS 재개. [API 37](api37-after-boot.json), [API 35](api35-after-boot.json) | PASSED |
| 복구 안내 | API 37 부팅 후 알림 id=9, monitoring_recovery, IMPORTANCE_LOW=2, sound=null/vibration=false, 직접 Activity PendingIntent 확인 | PASSED |
| force-stop | API 35 force-stop 후 앱 재진입 시 재개([진단](api35-after-force-stop.json)). API 37 PID 소멸·package stopped=true 후 명시적 앱 실행 확인. stopped 중 자동 복구를 기대하지 않음 | PASSED — 단기 재진입 |
| 강제 Doze | 두 API에서 battery unplug + 화면 OFF + force-idle, mState=IDLE 확인, API 35 PID 유지. unforce/battery reset으로 시험 상태 복원 | PASSED — 진입·단기 생존 |
| Doze 중 하트비트 | API 37 강제 Job은 bind 대기 중 취소, unforce 뒤 완료. 짧은 Doze만 실행해 자연 15분 실행·40분 초과 지연을 입증하지 못함 | MANUAL_REQUIRED |
| 공백 DB 쓰기 | API 37 debug 버튼으로 마지막 관측을 41분 전으로 만든 합성 시험. 실제 Worker가 reason=0, stepEvidence=-1, recoveredAs=2 행 저장. [JSON](api37-synthetic-gap.json), [화면](api37-gap.png) | PASSED — 합성 시험 |
| 실제 장시간 종료·Doze | 실제 40분 초과 종료/지연 및 실제 센서 FULL 복구는 실행하지 않음 | MANUAL_REQUIRED |
| 실기기·제조사 절전·API 36·G-1/G-2 | 에뮬레이터 단기 확인으로 대체하지 않음 | MANUAL_REQUIRED |

재부팅과 단기 force-stop은 마지막 하트비트부터 40분 이하이므로 공백 행이 없는 것이 정상이다.
BOOT 작업 결과와 공백 행 생성 여부를 구분했다. 합성 JSON은 G-1 실측 자료가 아니다.
두 API의 부팅 전후 JSON은 UI의 로컬 SAF 저장 후 ADB로 가져왔다. 연락처/원시 누적 걸음값 없음.

## 구현 해석·범위

- 설계 §5-3의 “서비스가 살아 있을 때 하트비트”를 기준으로, 서비스가 없는 정상 시간 구간의 WORKER/BOOT는 마지막 관측 시각을 유지한다. 죽은 워커가 15분마다 갱신해 40분 공백을 숨기지 않게 했다. 실행 시각은 lastSafetyNetRunTs(WORKER), BOOT WorkInfo로 따로 확인한다.
- 부팅 수신기는 8초 제한으로 WorkManager 등록만 기다린다. 센서/DB 처리는 Worker에 위임한다. 부팅·프로세스 종료·Doze에서 FGS를 시작하지 않는다. 설계 §5-3의 조용한 알림/사용자 복귀 대안을 채택했다.
- 근거: [공식 FGS 백그라운드 시작 제한](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)을 직접 열람했다. specialUse를 모든 시작 제한의 면제로 해석하지 않았다.
- 서비스 시작 순서: FGS → 복구 → 생존 표시/하트비트 → 리스너. 정상 종료/초기화 중 Worker는 전환 플래그와 Mutex로 보호한다. 살아 있는 Worker 하트비트는 버퍼도 flush한다.
- 단일 센서 읽기 제한은 3초(문서에 값이 없는 구현 선택), 미수신 시 기존 증거 없음 정책이다. 상시 센서 폴링 없음.
- D-02는 기존 CollectorServicePolicy/manifest, D-03은 WP-10에서 구현. 마감 재예약·reconcileOpenAlerts는 아직 알람 사다리가 없으므로 WP-10 연결 범위다. 실제 SMS 없음.
- 추가 권한은 WP-09 승인 RECEIVE_BOOT_COMPLETED의 명시 선언뿐이며 이미 WorkManager로 병합되던 권한이다. 병합 권한 집합은 늘지 않았다. DB/스키마/버전/의존성/SDK 변경 없음.
- 디버그 전용 진단은 로컬 SAF 내보내기다. 합성 공백 버튼은 실제 G-1 중 사용하지 않는다. 별도 시안 없는 기존 디버그 화면에 진단 항목을 추가했으며 제품 화면 시안 변경은 없다.

## 재시도·미확인

[재시도 기록](RETRY_LOG.md). 최종 자동 검증은 모두 통과했다.
UI 시작 직후 null root, 권한 대화상자, 화면 스크롤 위치를 실행 결과와 구분했다.
검증 helper의 Android 출력 철자 오판은 수정했으며 중간 실패 화면/빈 파일을 근거로 쓰지 않았다.
최종 API 37 force-stop 진단 추가 내보내기는 스크롤 위치 때문에 미실행이고,
기존 부팅/합성 JSON으로 대체했다고 주장하지 않는다.
실제 G-1은 [절차서](../G1_PROCEDURE.md)로 사람이 수행한다. WP-10 미착수.
