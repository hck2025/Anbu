# AGENTS.md — 안부지킴이 (Anbu Jikimi)

이 파일은 Codex(Cloud 포함)가 이 저장소에서 작업할 때 **항상 먼저** 읽는 규칙이다.
간결하게 유지한다. 상세 사양은 `docs/`를 참조한다.

세션 시작 시 docs/DEV_PLAYBOOK.md와 docs/PROGRESS.md를 읽는다
자율 실행과 세션당 한 번의 push·PR 승인 절차는 docs/DEV_PLAYBOOK.md §12를 따른다.

## 1. 프로젝트 목적과 비목표

- 목적: 휴대폰 안의 신호(잠금 해제, 걸음 수 등)로 장시간 무활동을 감지하고, 사용자에게 안부를 먼저 묻고, **응답이 없을 때만** 보호자에게 SMS를 보내는 안드로이드 앱.
- 대상: 고연령층, 저사양·구형 폰. 오프라인 동작, 서버·계정 없음. 원스토어 출시 목표.
- 비목표(하지 말 것): 서버/클라우드 연동, 로그인/계정, 광고·분석 SDK, 위치 추적, 건강 진단·의료 판단 표현, 보호자용 별도 앱.

## 2. 문서 우선순위와 충돌 처리

충돌 시 위에서 아래 순으로 따른다.

1. 이 `AGENTS.md`
2. 현재 작업 Issue에서 승인된 범위
3. `docs/anbu_algorithm_and_room_design_v2.md` (알고리즘·Room·복구·결정 기록 D-xx)
4. `docs/anbu_android_studio_setup_and_prompts.md` (WP 목록·절차)
5. `docs/design/` (시안 HTML). 단, **홈 화면 ON/OFF는 시안 HTML이 우선**
6. `docs/archive/`는 참고 전용. 따르지 않는다.

문서끼리 충돌하거나 Issue가 문서와 어긋나면 **임의로 고르지 말고** 3번 항목(사람 판단)의 절차로 보고한다.

## 3. Cloud 환경 원칙

- 작업 공간은 이전 작업에서 이어지지 않는다. 상태는 Issue·브랜치·PR에만 있다. 이어서 작업할 때는 Issue가 알려 준 브랜치와 SHA를 명시적으로 fetch/checkout한다.
- 에뮬레이터·실기기·Android Studio 도구가 없다고 가정한다. 이를 요구하는 검증은 `MANUAL_REQUIRED`로 남긴다.
- 외부 사이트에서 아이콘·폰트·이미지를 받지 않는다. 아이콘은 사람이 Vector Asset으로 추가한다(WP-02).
- 공식 문서·스토어 정책을 확인하지 못했으면 **확인했다고 쓰지 않는다.** 결정 기록에 "미확인"으로 둔다.

## 4. 기술·구조

- Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room, DataStore Preferences, WorkManager, AlarmManager.
- minSdk 26(D-01). minSdk/targetSdk/Gradle/AGP/Kotlin 버전을 임의로 올리거나 내리지 않는다. 의존성은 version catalog(`gradle/libs.versions.toml`)로만 추가하고, 추가 시 이유를 PR에 쓴다.
- 판단 로직은 `logic/` 패키지의 **순수 Kotlin**으로 둔다. Android 클래스를 import하지 않고 `Clock`을 주입받는다.
- 시스템 의존은 인터페이스 뒤에 둔다: `AlarmGateway`, `NotificationGateway`, `SmsGateway`, `StepReader`.
- DI는 수동(생성자 주입 + 단순 `AppContainer`). Hilt/Dagger/Koin 도입 금지.

## 5. 개인정보·권한·안전 경계

다음은 **현재 Issue에서 명시 승인된 경우에만** 변경한다. 아니면 중단하고 보고한다.

- `AndroidManifest.xml`의 권한 추가. WP별 승인 권한은 setup 문서 §4를 따른다. `INTERNET`은 어떤 경우에도 추가 금지(별도 승인 전).
- SMS 발송 조건, 대기 시간(3/5/10), 임계값 공식, 자동 확인 규칙, 정확 알람 방식, 포그라운드 서비스 타입, DB 스키마·버전.
- 비밀 정보는 커밋하지 않는다: `local.properties`, `*.jks`, `*.keystore`, `keystore.properties`, 비밀번호, API 토큰, Discord Webhook URL, 실제 보호자 정보(이름·번호).
- D-23: 보호자 최대 3명(1번 필수), 수신자별 결과·실패만 재시도, 전체 번호 로그 금지.
- **디버그 빌드·테스트·CI는 실제 SMS를 절대 보내지 않는다.** debug의 `SmsGateway` 기본은 `DryRunSmsGateway`. 실제 발송 구현은 WP-12 이후, D-06 해소 뒤에만.
- 로그에 보호자 번호, 원시 걸음 수, 사용자 식별 정보를 남기지 않는다.
- 외부 전송·원격 저장 코드를 만들지 않는다.

## 6. Android 동작 규칙

- 긴 지연에 `Handler.postDelayed`, `Timer`, `Thread.sleep`, 코루틴 `delay`를 쓰지 않는다. 마감·단계 알람은 AlarmManager의 **절대 시각** 알람으로 건다. 알람 수신 시 `reconcile`로 놓친 단계를 따라잡는다.
- 가속도계 상시 폴링 금지, D-22의 서비스 생존 중 저듀티 창 샘플링 허용(미검증 초안 상수 한 곳). TYPE_SIGNIFICANT_MOTION 주 수단과 선택 허용 TYPE_STEP_COUNTER 보조만 사용. 고주파 권한·위치·GMS 금지. 재부팅 시 걸음 카운터 리셋(`isRebooted`)을 처리한다.
- `BroadcastReceiver`는 `goAsync()` 사용 시 10초 이내에 끝낸다. 무거운 작업은 위임한다.
- `PendingIntent`는 `FLAG_IMMUTABLE`(변경이 필요하면 사유를 PR에 기재).
- 알림 trampoline(알림 → BroadcastReceiver/Service → Activity 시작) 금지. 알림 액션은 앱이 직접 처리한다. full-screen intent 사용 금지.
- 백그라운드에서 포그라운드 서비스 시작은 API 31+ 제한을 고려해 알람/부팅 경로를 설계한다.
- API 레벨별 동작을 확신하지 못하면 단정하지 말고 `MANUAL_REQUIRED`와 결정 기록에 남긴다.

## 7. UI 규칙

- 모든 사용자 문구는 `strings.xml`. 하드코딩 금지. 한국어 기본.
- 색·타이포는 Theme 토큰만 사용한다(임의 hex 금지). 팔레트: primary `#096444`, primaryContainer `#2E7D5B`, secondary `#994700`, tertiary `#B00B0B`, background `#FCF9F8`, text `#1B1B1C`.
- 터치 영역 ≥ 48dp. 본문 ≥ 18sp. 홈 캡션은 시안의 15sp를 따르되(D-17) 그 외는 16sp 미만 금지.
- 상태는 색만으로 구분하지 않는다(아이콘 + 글자 병기).
- 프로필·계정 아이콘, 개인정보 공유/보호자 정보 공유에 대한 **사실이 아닌 문구**를 넣지 않는다. 시스템 폰트 사용(D-10).

## 8. 코드·테스트 규칙

- 변경은 Issue 범위 안에서 최소로. 관련 없는 리팩터링·포맷 일괄 변경 금지.
- `logic/`을 건드리면 JVM 단위 테스트(UT-xx)를 같이 추가·갱신한다. 시간은 항상 `FakeClock`.
- 테스트를 지우거나 약화시켜 통과시키지 않는다.
- 사용하지 않는 코드, 주석 처리된 코드, TODO 방치 금지(필요하면 Issue 번호와 함께).

## 9. 사람 판단이 필요한 경우

다음에 해당하면 **구현을 멈추거나 해당 부분을 건너뛰고** 보고한다.

- 위 §5 경계 항목의 변경이 필요할 때
- 문서 간 충돌, Issue와 문서의 불일치
- 정책(SMS 권한·원스토어), OS 동작에 대한 확인 불가 사항
- 결정 기록 D-xx 상태에 따른 처리: **승인** → 그대로 구현 / **잠정** → 구현하되 교체 지점을 한 곳(상수·정책 객체)에 모은다 / **미결** → 구현하지 말고 질문한다. (현재 미결: D-06, D-16, D-18(개발 잠정 설정은 사용자 승인, 출시 전 확정))

보고 방법: Issue 코멘트에 `needs-human`(또는 `needs-decision`, `blocked`) 라벨을 요청한다. Issue/라벨을 만들 수 없는 환경이면 PR 제목/최종 보고 맨 앞에 `[NEEDS-HUMAN]`을 붙이고 이유와 선택지를 쓴다.

## 10. 브랜치·커밋·PR

- 브랜치: `codex/<issue번호>-<짧은-이름>`. 사람 통합 브랜치는 `human/<issue번호>-review`.
- `main`에 직접 push, 자동 merge, force push 금지. 항상 PR로.
- 사람이 수정한 파일·커밋을 덮어쓰지 않는다. 시작 시 최신 상태를 fetch하고 충돌하면 보고한다.
- 한 PR = 한 WP(또는 Issue). 커밋 메시지는 간결한 명령형 한국어/영어 중 하나로 통일.
- PR 본문: 목적, 변경 요약, 영향 파일, 검증 결과(§11 표기), 사람 확인 필요 항목, 관련 Issue/결정 ID.

## 11. 검증 명령과 상태 표기

실행 가능한 범위에서 순서대로 실행한다.

```
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

결과는 항목별로 다음 넷 중 하나로만 쓴다.

- `PASSED` — 실제로 실행했고 통과
- `FAILED` — 실행했고 실패(원인 요약 첨부)
- `NOT_RUN` — 실행하지 않음(이유 첨부)
- `MANUAL_REQUIRED` — 에뮬레이터/실기기/사람 확인이 필요

**실행하지 않은 것을 통과했다고 쓰지 않는다.** androidTest(IT-xx)와 실기기 시험(MT-xx)은 항상 `MANUAL_REQUIRED`.

## 12. 문서 갱신 규칙

- `docs/`의 설계 문서를 조용히 고치지 않는다. 사양을 바꿔야 하면 Issue로 제안하고 승인 후 별도 커밋으로 변경하며, 변경 이력(§0)과 결정 기록을 함께 갱신한다.
- 구현 중 알게 된 사실(예: 특정 API 레벨 동작)은 결정 기록/PR에 "확인 방법·상태"와 함께 적는다.

## 13. 완료 보고 형식

작업을 끝낼 때 마지막 메시지에 아래를 쓴다.

```
## 요약
- (한두 문장)
## 변경 파일
- ...
## 검증
- testDebugUnitTest: PASSED|FAILED|NOT_RUN|MANUAL_REQUIRED (사유)
- lintDebug: ...
- assembleDebug: ...
- MANUAL_REQUIRED 항목: (IT-xx / MT-xx 목록)
## 사람 확인 필요
- (없으면 "없음")
## 가정·미확인
- (없으면 "없음")
```
