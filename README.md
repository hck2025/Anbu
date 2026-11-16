# 안부지킴이 (Anbu Jikimi)

휴대폰 안의 신호(잠금 해제, 걸음 수 등)로 **평소와 다른 장시간 무활동**을 감지하고, 먼저 본인에게 안부를 묻고, **응답이 없을 때만** 보호자에게 SMS를 보내는 안드로이드 앱입니다.

- 오프라인 동작: 서버·계정·광고·분석 SDK 없음, `INTERNET` 권한 없음
- 대상: 고연령층, 구형·저사양 휴대폰
- 배포 목표: 원스토어
- 과목 프로젝트: 컴퓨터공학특강 DD831 (2026년 2학기)

> 이 앱은 의료기기나 응급 구조 서비스가 아닙니다. 보조적인 안부 확인 도구입니다.

## 동작 요약

1. 수집 서비스가 화면·걸음·움직임 신호를 기록한다.
2. 개인별 평소 공백 시간을 기준으로 **마감 시각**을 계산해 알람을 건다.
3. 마감이 지나면 알림으로 먼저 묻는다("괜찮으신가요?").
4. 설정한 대기 시간(3/5/10분) 안에 응답(알림 버튼, 잠금 해제, 걸음)이 없으면 보호자에게 SMS를 보낸다.

상세 알고리즘, Room 설계, 복구 규칙, 결정 기록은 `docs/anbu_algorithm_and_room_design_v2.md`를 보세요.

## 기술 스택

Kotlin, Jetpack Compose(Material 3), Navigation Compose, Room, DataStore Preferences, WorkManager, AlarmManager.
의존성 버전은 `gradle/libs.versions.toml` 한 곳에서만 관리합니다. minSdk 26.

## 저장소 구조

```
AGENTS.md                      Codex(AI) 작업 규칙 — 항상 먼저 읽음
README.md                      이 파일
docs/
  anbu_algorithm_and_room_design_v2.md        알고리즘·Room·복구·결정 기록
  anbu_android_studio_setup_and_prompts.md    환경 세팅, 작업 패키지(WP) 목록
  design/                      최종 시안(HTML·스크린샷)
  archive/                     구버전(참고 전용)
app/                           앱 모듈
  src/main/java/.../
    data/      Room, DataStore, Repository
    sensor/    수집 서비스, 센서
    logic/     판정 엔진(순수 Kotlin, android.* 금지)
    notify/    알림, 알람, SMS
    ui/        theme, components, screens, navigation
gradle/libs.versions.toml      버전 카탈로그
```

## 빌드와 검증

필요: JDK(프로젝트가 요구하는 버전), Android SDK(Android Studio로 설치). 저장소를 열 때 Gradle Wrapper를 사용하세요.

```bash
./gradlew testDebugUnitTest   # JVM 단위 테스트 (판정 로직)
./gradlew lintDebug           # 정적 점검
./gradlew assembleDebug       # 디버그 APK 빌드
```

- androidTest(Room 등)와 실기기 시험(백그라운드 동작, 알람, 알림)은 로컬 에뮬레이터·실기기에서 사람이 수행합니다.
- 검증 결과는 `PASSED` / `FAILED` / `NOT_RUN` / `MANUAL_REQUIRED` 로만 표기합니다.

## 개발 방식

Codex Cloud가 GitHub Issue 단위(작업 패키지 WP-00~WP-12)로 구현하고 PR을 올리면, 사람이 로컬에서 실행·검수한 뒤 병합합니다.

- 브랜치: `codex/<issue번호>-<이름>`(Codex), `human/<issue번호>-review`(사람 통합)
- `main`에는 직접 push하지 않고 PR로만 병합
- 작업 목록·순서·완료 기준: `docs/anbu_android_studio_setup_and_prompts.md`
- 규칙·금지 사항: `AGENTS.md`

## 안전 규칙 요약

- 디버그 빌드·테스트·CI는 **실제 SMS를 보내지 않습니다**(`DryRunSmsGateway` 기본).
- `local.properties`, 키스토어(`*.jks`, `*.keystore`, `keystore.properties`), 토큰, 실제 보호자 정보는 커밋하지 않습니다.
- 매니페스트 권한은 작업 Issue에서 승인된 것만 추가합니다.

## 현재 상태

개발 초기. 진행 상황은 GitHub Issues/PR을 보세요.
미결 결정 사항은 설계 문서 §9(결정 기록)에 있습니다.

## 2026-11-16 변경 승인

G-1 조건부 통과(사용자 판정): 기본 센서 인식 양호, 24시간·재부팅 상세 기록 미입력.
이전의 G-1 PASSED 전 WP-10 금지는 이번 조건부 승인으로 대체한다.
CR-02 최대3 보호자(1 필수/2·3 선택), CR-01 저듀티 이동 창+선택 걸음 적용.
CR-01 병합 후 새 센싱 경로 실기기 G-1b를 확인해야 G-2 시작 가능. WP-10 구현은 그 전 허용.
권한·센서·배터리 정확도는 실기기 사람 판정, 실제 SMS는 시험에서도 발송하지 않는다.
