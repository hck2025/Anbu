# S2 공통 통합 검증

검증일: 2026-11-25. 브랜치: `codex/common-completion`. 선행 커밋: `[S1] 73589a8`. S2 코드와 이 결과를 포함하는 끝 커밋은 `common-freeze-v1` 태그로 식별한다. 공통 동결은 기기 검증·서명·변형별 제출 완료를 뜻하지 않는다.

## 실행 결과

| 항목 | 상태 | 확인 방법·관찰 |
|---|---|---|
| 전체 testDebugUnitTest | PASSED | `gradlew.bat testDebugUnitTest --console=plain`. JVM 117개, 실패 0. 문자 앱 요청의 번호 정규화·본문 분리·수신자별 URI·잘못된 번호 거부 시험 포함. |
| lintDebug | PASSED | 첫 실행 FAILED(오류 3개), 수정 후 1회 재시도 PASSED. 최종 오류 0, 경고 42. 알림 SecurityException 처리 명시, Compose 리소스 접근 2곳 수정. baseline·검사 억제 추가 없음. |
| assembleDebug | PASSED | `gradlew.bat assembleDebug --console=plain`. lint 수정 후 debug APK 빌드. |
| assembleRelease / R8 | PASSED | `gradlew.bat assembleRelease checkVariant exportReleaseArtifact --console=plain`. `minifyReleaseWithR8` 실행, mapping 및 축소 APK 생성. Room·Compose AAR의 consumer 규칙과 생성 DB 진입점 규칙 병합 확인. |
| checkVariant | PASSED | 앱 소스·병합 릴리스 매니페스트·의존 AAR 매니페스트·릴리스 APK 권한 검사 통과. |
| 병합/릴리스 APK 권한 집합 | PASSED | 병합 XML과 가드의 aapt2 출력에서 각각 요청 권한 9개, 두 집합 일치. 문자 자동 발송·인터넷 권한 없음. 아래 목록 참조. |
| 서명 / 서명 APK export | NOT_RUN | 로컬 keystore.properties가 없음. Gradle export 작업은 조건에 따라 SKIPPED. 키스토어·비밀번호·local.properties를 읽거나 출력·변경하지 않음. 서명 APK와 SHA-256은 설정이 있을 때만 release-out/에 생성. |
| 릴리스 설치·실행 / R8 기기 스모크 | NOT_RUN | 서명 설정이 없어 서명 없는 APK만 생성. 설치·실행 안정성은 미확인. |
| connectedDebugAndroidTest / 직접 runner | MANUAL_REQUIRED | 로컬 실행 NOT_RUN. 기존 Pixel_10 AVD 1대 실행 후 ADB가 emulator-5554 offline으로 응답. SDK·부팅 완료 조회도 device offline. 스프린트 규칙에 따라 조사·초기화·다른 AVD 실행·이미지 다운로드 없이 계속함. connected 작업을 실행하지 않아 직접 runner 재시도 조건도 발생하지 않음. |
| 에뮬레이터 시나리오 1회 | NOT_RUN | 같은 AVD offline, Windows 화면 조작 도구도 native pipe 연결 불가. 온보딩 → 보호자 3명 → 감지 → 강제 마감 → 소리 → 문자 단계 → 보호자 버튼 → 응답 경로를 실행하지 못함. 문자 앱 설치 유무·실제 인텐트 실행도 미확인. 인텐트 요청 구성은 기존 JVM 시험으로만 확인. |
| 최종 실기기 / 재부팅 / 배터리 | MANUAL_REQUIRED | [FINAL_DEVICE_TEST.md](FINAL_DEVICE_TEST.md)의 사람이 수행하는 1회 시험으로 남김. 실행 요청·대기하지 않음. |

릴리스 빌드의 Gradle configuration cache는 기존 가드가 비호환을 명시하여 폐기되었으나 빌드는 성공했다. 새 export 작업의 캡처를 정리한 뒤 해당 작업만 재확인했고, 기존 릴리스 산출물을 재사용하며 성공·조건부 SKIPPED 및 cache 저장을 확인했다. 외부 의존성·SDK·도구 버전을 바꾸지 않았다. 새 XML·로그·RETRY 기록을 verification 디렉터리에 별도로 복사하지 않았으며, 위 결과의 단일 기록은 이 파일이다.

## 권한 집합

1. android.permission.SCHEDULE_EXACT_ALARM
2. android.permission.ACTIVITY_RECOGNITION
3. android.permission.RECEIVE_BOOT_COMPLETED
4. android.permission.POST_NOTIFICATIONS
5. android.permission.FOREGROUND_SERVICE
6. android.permission.FOREGROUND_SERVICE_SPECIAL_USE
7. android.permission.WAKE_LOCK
8. android.permission.ACCESS_NETWORK_STATE
9. com.kghc4232.anbu.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION

## 산출물과 한계

- 서명 없는 R8 APK: `app/build/outputs/apk/release/app-release-unsigned.apk`.
- APK SHA-256: `58BE9D62606CD36B31B32AA905E499540E71D2D42E211D8FFDB38684AA9B4DC2` (APK가 재생성되면 재확인).
- 스플래시는 splash.html의 초록 배경·동심원·기존 방패 아이콘을 windowBackground 및 API 31+ 플랫폼 테마에 간단히 반영했다. 제목·부제·회전 애니메이션은 구현하지 않았고 강제 대기를 넣지 않았다. 화면의 실제 표시는 기기 미확인이다.
- 공통 개인정보처리방침의 “기기 안에만 저장” 설명에 맞춰 시스템 클라우드 백업과 기기 이전에서 앱 데이터를 제외했다. XML 컴파일·lint는 통과했으나 제조사별 동작은 기기 미확인이다.
- §S2-A B의 debug 실제 발송 요구는 AGENTS.md §5와 충돌한다. 안전 규칙을 우선하여 debug는 DryRun 시험으로 작성했다. 자동 발송 실제 수신 확인은 후속 변형의 릴리스에서만 사람이 본인 번호로 수행한다.
- 원스토어 최신 정책, versionCode 수용 여부, 개인정보처리방침 게시 정보·연락처 및 두 변형의 심사 키트는 아직 확정하지 않았다. 공통 문서의 게시 전 입력 항목과 S3/S4 후속 작업으로 남긴다.
- 사용자 작업 중이던 AGENTS.md, SPRINT_PLAN.md, .idea 파일과 기기 보고서는 변경·커밋 대상에서 제외한다. PROGRESS·DEV_PLAYBOOK·설계 문서·가이드는 이 PR에서 수정하지 않는다.

## F4 공통 UI·활동 표시 수정 — 2026-11-28

- 기준: origin/main b3bc14a, codex/fix-ui-r2. release 브랜치는 변경하지 않았다.
- 원인: HomeViewModel의 이동 표시는 Room 슬롯만 합산하여 flush 전 인정된 이동을 표시하지 못했다. 마지막 활동 시각은 이미 메모리·저장 값의 최댓값을 Flow로 표시하므로 단발 읽기 버그로 판정하지 않았다. 잠금 해제·충전의 저장도 기존에는 flush까지 지연됐다.
- 수정: 시작 시 저장 합계를 읽고 인정된 이동을 메모리 합계에 즉시 반영한다. UI는 같은 날짜의 저장/메모리 합계 중 최댓값을 사용하여 flush 중복을 막는다. 잠금 해제·충전만 즉시 저장하고 걸음·이동 창의 기존 flush 주기는 유지한다. 날짜가 바뀐 재진입도 갱신한다.
- 정상 동작: 화면 켜짐만으로는 활동이 아니며 앱 실행·종료 자체도 활동이 아니다. 잠금 없는 폰은 화면 켜짐 60초 이상 후 꺼질 때 인정한다. 충전·약한 움직임은 알림에 대한 자동 응답 근거에서 제외한다. 인정 규칙·임계값·대기시간은 변경하지 않았다.
- 관련 JVM: PASSED, 39개(CollectorEngineTest 15, ActivityDisplayTest 2, AuxiliaryRulesTest 8, AlertResponseTest 7, MovementClassifierTest 7). 새 분기는 즉시 저장, 메모리 합계, 저장 후 중복 방지, 날짜 변경, 걸음 저장 주기, debug/release 원시 기록 차이를 확인했다.
- assembleDebug / assembleRelease / checkVariant: PASSED. 최종 빌드는 lintVitalAnalyzeRelease·lintVitalReportRelease·lintVitalRelease를 제외했다. checkVariant는 공통 소스·병합 매니페스트·라이브러리·APK 권한 검사를 통과했다. 기존 configuration-cache 직렬화 경고로 캐시만 폐기됐으며 빌드는 성공했다.
- lintDebug / androidTest: NOT_RUN(요청에 따라 생략). 최초 assembleRelease가 자동 의존하는 lintVitalAnalyzeRelease를 시작하여 해당 빌드를 중단했고 이후 제외했다. lint 전체가 전혀 실행되지 않았다고 주장하지 않는다.
- API 37 화면: PASSED. 글꼴 1.3배에서 두 홈 카드 높이 동일, 좌우 종료 버튼, 정확한 알람 온보딩 4/4·건너뛰기 안내, 권한 상태 위 별도 카드와 앱 권한 설정 버튼을 확인했다. 최종 알람 카드는 다른 설정과 동일한 흰 배경·공통 글꼴·중립 테두리·외곽선 버튼이다. 글꼴은 원래 1.0배로 복구했다.
- 시스템 설정: PASSED. 정확한 알람의 필요함 표시→시스템 허용→복귀 시 허용됨 갱신을 확인했다. 앱 권한 설정 버튼은 앱 정보 화면을 열고 해당 화면에 Permissions 항목이 있다. 예외 시 공통 안내를 표시한다.
- debug 비교: 수집 서비스 실행, 잠금/깨우기 입력(SCREEN_ON 확인), dumpsys battery 충전 변경, 원시 이벤트 화면을 확인했다. DB 원시 이벤트 2개·버퍼 이벤트 1개 상태에서 홈이 이동 감지됨으로 바뀌어 flush 전 표시를 확인했다. 배터리 시험 상태는 복구했다.
- 서명 release 비교: PASSED(설치·실행·서비스·충전 시각 갱신·재실행 보존·logcat 스모크). apksigner verify가 통과했다. PID 13551/UID 10242의 난독화 리스너 ha가 40,000us 간격으로 등록되고 8초 후 해제된 sensorservice 기록을 확인했다. 충전 후 5:41 PM 표시가 5:43 PM 재실행 뒤에도 유지됐다. 선택한 AndroidRuntime 로그에서 앱 예외를 발견하지 못했다. R8 수집 경로 파손 근거는 없었다.
- 센서 한계: release에서 가속도 파형을 10초간 121회 주입하고 원래 벡터로 복구했지만 이동 인정은 재현되지 않았다. 에뮬레이터의 실제 걷기·보안 잠금 해제 및 기기별 배치 지연은 MANUAL_REQUIRED이다. 센서 인정 조건을 완화하지 않았다.
- 아이콘: PASSED. 기존 manifest의 icon/roundIcon 참조와 사용자가 추가한 v26 adaptive XML·밀도별 리소스가 연결된다. 실제 런처에서 방패·하트 아이콘을 확인했다. 사용자 이미지와 XML은 수정하지 않고 변경분 및 스토어 아이콘을 그대로 커밋했다.
- 범위: 권한·버전·의존성·DB·변형 전용 파일은 변경하지 않았다. 사용자 변경 .idea 2개, AGENTS.md, 스테이징된 SPRINT_PLAN.md, anbu_icon.png, docs/anbu-g1-report.json은 제외하고 보존했다.
- 실기기 확인 1: 감지를 켜고 잠금 해제 또는 충전 케이블 연결·해제 후 마지막 활동(분 단위 표시)이 갱신되는지 확인한다.
- 실기기 확인 2: 폰을 들고 1~2분 걸은 뒤 홈의 오늘 이동 감지 표시를 확인한다(인정된 이동은 저장 주기까지 기다리지 않고 반영).
- 실기기 확인 3: 앱을 정상 종료하고 재실행해 기록과 감지 상태가 유지되는지 확인한다(강제 중지는 제외).
