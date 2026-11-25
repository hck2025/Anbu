# 안부지킴이 개발 가이드 v3 (Codex Cloud 중심)

> 이 문서는 사람(환경 세팅·검수)과 Codex(구현)가 함께 쓴다. 저장 위치: `docs/anbu_android_studio_setup_and_prompts.md`
> 규칙의 최상위는 저장소 루트 `AGENTS.md`다. 알고리즘·Room·복구·결정 기록(D-xx)은 `docs/anbu_algorithm_and_room_design_v2.md`(v2.1)를 따른다.
> 라이브러리 버전, API별 동작, 스토어 정책은 확인하지 못했다. 구현 전에 공식 문서로 확인하고 결과를 결정 기록에 남긴다.

**v2 → v3 변경 요약**: Gemini 중심 → Codex Cloud 중심. 프롬프트 P1~P8을 **GitHub Issue 단위의 작업 패키지(WP-00~WP-12)** 로 재구성(구 P7·P8 병합). 공통 규칙 블록은 `AGENTS.md`로 이동. 에뮬레이터·아이콘·공식문서 확인은 사람 작업으로 분리. 상태 표기 `PASSED/FAILED/NOT_RUN/MANUAL_REQUIRED` 도입.

---

## 0. 역할 분담과 Cloud의 한계

| 주체 | 맡는 일 |
|---|---|
| **Codex Cloud** | 코드 구현, 단위 테스트, `./gradlew` 검증, 브랜치 push, PR 생성 |
| **GitHub** | Issue(작업 지시·상태), PR(검수), 라벨, Actions(알림) |
| **Android Studio (사람, 로컬)** | 프로젝트 최초 생성, 아이콘 추가(Vector Asset), 에뮬레이터·실기기 실행, 충돌 해결, `human/` 브랜치 통합 |
| **Gemini in Android Studio (선택)** | 로컬에서 막힌 오류를 보조로 묻는 용도. 규칙의 근거는 AGENTS.md |
| **Discord** | GitHub 이벤트를 받아 알림만 중계(판단·실행 없음) |
| **사용자(본인)** | 결정 기록 승인, 실기기 시험(MT-xx), 최종 병합 |

**Cloud의 한계(작업 설계에 반영)**
1. 이전 작업의 작업 공간을 이어받지 않는다 → 이어서 시킬 때는 브랜치명·SHA·남은 일을 프롬프트에 적는다.
2. 에뮬레이터·실기기가 없다 → androidTest·UI 실행·백그라운드 시험은 `MANUAL_REQUIRED`.
3. Android Studio 도구(Vector Asset 등)가 없다 → 아이콘은 사람이 추가(WP-02).
4. 외부 문서·사이트 접근이 보장되지 않는다 → 공식 문서 확인은 사람 작업, 결과는 결정 기록에.
5. GitHub 쓰기 권한(push, PR, Issue·라벨 생성)은 환경마다 다르다 → **WP-00에서 시험**한다.
6. 자동 이어하기·자동 알림은 없다 → Discord는 GitHub Actions로 이벤트를 중계할 뿐이다.

---

## 1. 환경 세팅

### 1-1. 로컬 (사람)
1. Android Studio **Stable** 설치, SDK Platform(최신 안정) + **API 26** 플랫폼·이미지, Build-Tools, Platform-Tools, Emulator.
2. 에뮬레이터 2개: 최신 API 1개, API 26 전후 1개(RAM 1~2GB로 낮춤).
3. 실기기 USB 디버깅 연결. 백그라운드 동작 검증은 에뮬레이터만으로 안 되므로 가능하면 구형 폰 1대 추가.
4. New Project → Empty Activity(Compose) → Kotlin, **minSdk 26**, Kotlin DSL. 패키지명은 스토어 등록 후 변경 불가이므로 신중히(`com.<본인식별자>.anbu`). 저장 경로는 영문.
5. 빌드·실행 성공 확인 후 첫 커밋 `chore: initial project`. 환경 문제는 Codex에 맡기기 전에 로컬에서 해결.

### 1-2. GitHub 저장소 (사람)
1. **private** 저장소 생성 후 push. `.gitignore`에 `local.properties`, `*.jks`, `*.keystore`, `keystore.properties` 확인.
2. 폴더 구조:
```
/AGENTS.md
/README.md                (선택: 별도 요청 시 작성)
/docs/anbu_algorithm_and_room_design_v2.md
/docs/anbu_android_studio_setup_and_prompts.md
/docs/design/             (최종 시안 HTML·스크린샷)
/docs/archive/            (구버전: v1, v2 pre-codex, 구 P7·P8, 애드엔덤 등)
/.github/workflows/       (Android CI, Discord 알림: 별도 요청 시 작성)
```
3. 시안 HTML(홈 ON/OFF, 본인 확인 3상태, 설정 3종, 온보딩 3단계, 환영, 로딩)을 `docs/design/`에 저장. **홈 ON/OFF 시안이 홈 화면의 최종 기준.**
4. 라벨 생성: `needs-human`, `needs-decision`, `blocked`, `wp`(선택).
5. `main` 브랜치 보호: 직접 push 금지, PR 필수(가능한 플랜이면).

### 1-3. Codex Cloud 환경 (사람)
1. Codex에서 이 저장소를 연결하고 환경을 만든다(JDK·Android SDK가 준비되는 설정을 선택/지정. 정확한 방법은 현재 Codex 화면·공식 문서 기준으로 확인).
2. **환경 점검 작업**(아래 프롬프트)을 실행해 `./gradlew testDebugUnitTest`, `lintDebug`, `assembleDebug`가 되는지 본다. 안 되면 환경 설정(SDK 라이선스, 캐시, 인터넷 허용 범위)부터 고친다.

```text
코드를 변경하지 말고 읽기 전용으로 점검만 해 주세요.
1) AGENTS.md와 docs/ 파일이 보이는지 목록으로 알려 주세요.
2) java -version, Android SDK 경로(ANDROID_HOME 등), Gradle wrapper 버전을 알려 주세요.
3) ./gradlew testDebugUnitTest, ./gradlew lintDebug, ./gradlew assembleDebug 를 각각 실행하고 PASSED/FAILED/NOT_RUN 으로 보고해 주세요. 실패하면 오류 핵심 20줄만 첨부하세요.
4) git remote, 현재 브랜치, 최신 커밋 SHA를 알려 주세요.
5) 실행하지 않은 것을 통과했다고 쓰지 마세요.
```

### 1-4. WP-00 권한 파일럿 (사람이 Issue로 실행)
작은 작업으로 **브랜치 push → PR 생성 → Issue 코멘트·라벨 가능 여부**를 확인한다.

```text
[WP-00] 권한 파일럿
docs/design/README.md 파일 한 개를 새로 만들어 "시안 파일 목록" 제목만 한 줄 넣고,
브랜치 codex/0-pilot 에서 PR을 만들어 주세요. 다른 파일은 건드리지 마세요.
완료 보고에 (a) push 성공 여부 (b) PR 생성 성공 여부 (c) Issue 코멘트/라벨 변경 가능 여부를 각각 적어 주세요.
불가능한 것은 이유와 함께 NOT_RUN으로 적고, 그 경우 AGENTS.md 9번의 [NEEDS-HUMAN] 접두사 방식으로 보고하세요.
```

결과에 따라 이후 보고 방식(라벨 vs `[NEEDS-HUMAN]`)이 정해진다.

### 1-5. 로컬 검증 루프
Codex PR이 올라오면: 브랜치 fetch → Android Studio에서 열기 → Sync/Build → 에뮬레이터·실기기 실행 → MANUAL_REQUIRED 항목 확인 → 문제가 있으면 `human/<issue>-review` 브랜치에서 직접 수정하거나 Issue에 후속 지시. 사람 수정은 Codex가 덮어쓰지 않는다(§2-3 통합 템플릿).

### 1-6. (선택) Gemini 보조
로컬에서 빌드 오류 해석, 코드 설명(발표 대비)에 쓴다. Gemini가 만든 코드도 AGENTS.md 규칙을 따라야 하며, 큰 변경은 Codex Issue로 돌린다. 키·보호자 번호는 입력하지 않는다.

---

## 2. Issue 기반 작업 방식

### 2-1. 라벨
`needs-human`(사람 확인 필요) / `needs-decision`(결정 기록 미결) / `blocked`(선행 작업 대기).

### 2-2. Issue 본문 템플릿 (WP마다 복사)
```text
제목: [WP-xx] <한 줄 목표>
## 목표
## 참조 문서 (섹션까지)
## 범위 (할 것)
## 하지 말 것
## 승인된 권한/스키마 변경 (없으면 "없음")
## 완료 기준 (Acceptance)
## 자동 검증 (Cloud)
## MANUAL_REQUIRED (사람)
## 관련 결정 ID
## 선행 WP / 병렬 불가 WP
```

### 2-3. Codex 작업 프롬프트 템플릿
```text
AGENTS.md를 먼저 읽고 따르세요. 아래 Issue #<번호>를 수행해 주세요.
- 브랜치: codex/<번호>-<이름> (main에서 생성)
- 기준 커밋: <SHA 또는 main 최신>
- Issue 본문: (붙여 넣기)
범위 밖 변경 금지. 마지막에 AGENTS.md 13번 형식으로 보고하고 PR을 만드세요.
```

**이어서 작업(연속) 템플릿** — Cloud는 공간을 이어받지 않으므로 상태를 적는다:
```text
Issue #<번호> 이어서 진행합니다.
- 브랜치 codex/<번호>-<이름> 을 fetch하고 SHA <SHA>를 checkout하세요.
- 지금까지 한 일: ...
- 남은 일: ...
- 사람이 바꾼 부분(덮어쓰기 금지): ...
AGENTS.md를 다시 읽고 이어서 하세요.
```

**사람 수정 통합 템플릿**:
```text
브랜치 human/<번호>-review (SHA <SHA>)에서 사람이 수정했습니다. 이 브랜치를 기준으로 PR #<번호>의 남은 항목만 처리하세요.
사람 수정 파일은 되돌리지 말고, 충돌 시 멈추고 보고하세요.
```

**오류 수정 템플릿**:
```text
아래 오류를 해결해 주세요. 이 오류와 직접 관련된 코드만 수정하고 다른 기능은 바꾸지 마세요.
(로그 전체)
수정 후 검증 결과를 PASSED/FAILED/NOT_RUN으로 보고하세요.
```

**점검(검수) 프롬프트**:
```text
코드를 수정하지 말고, PR #<번호>를 AGENTS.md와 docs/ 기준으로 검토해 위반 항목(권한, INTERNET, 하드코딩 문자열·색, android.* import in logic, 테스트 약화, 범위 밖 변경)을 목록으로 알려 주세요.
```

### 2-4. PR 검수 체크리스트 (사람)
- [ ] 한 PR = 한 WP, 범위 밖 변경 없음
- [ ] 매니페스트 권한이 Issue 승인 범위와 일치(INTERNET 없음)
- [ ] 하드코딩 문자열·색 없음, `logic/`에 android.* 없음
- [ ] 완료 보고의 검증 결과가 사실(직접 `./gradlew testDebugUnitTest` 확인)
- [ ] 실제 SMS 발송 경로가 debug에서 DryRun인지
- [ ] MANUAL_REQUIRED 항목 수행 후 PR에 결과 기록
- [ ] 결정 기록(D-xx) 상태와 구현이 일치(잠정은 교체 지점 한 곳)

---

## 3. 작업 패키지(WP) 순서와 의존성

| WP | 내용 | 선행 | 담당 | 병렬 |
|---|---|---|---|---|
| WP-00 | 권한 파일럿 | — | Cloud | — |
| WP-01 | 의존성·패키지·테마 | 1장 완료 | Cloud | 단독 |
| WP-02 | 아이콘 추가 | WP-01 | **사람** | WP-06,07과 병렬 가능 |
| WP-03 | 내비·공통 컴포넌트·홈·본인 확인 | WP-01, 02 | Cloud | WP-06,07과 병렬 가능(파일 겹침 없음) |
| WP-04 | 환영·온보딩 | WP-03 | Cloud | WP-05와 병렬 |
| WP-05 | 설정 3화면 | WP-03 | Cloud | WP-04와 병렬 |
| WP-06 | Room·DataStore | WP-01 | Cloud | WP-03과 병렬 |
| WP-07 | 순수 판정 로직 + 테스트 | WP-01 | Cloud | WP-03과 병렬 |
| WP-08 | 수집 서비스·신호 등급·디버그 화면 | WP-06, 07 | Cloud | 단독 |
| WP-09 | 하트비트·복구·안전망 워커·부팅 | WP-08 | Cloud | 단독 |
| **G-1** | 24시간 생존 시험 | WP-09 | **사람(MT)** | 게이트 |
| CR-02 | 보호자 최대3 | WP-04/05/06 | Local | D-23 |
| CR-01 | 저듀티 이동·선택 걸음 | WP-08/09 | Local | D-22, CR-02 후 |
| WP-10 | 마감 알람·알림 단계(DryRun) | G-1 통과 | Cloud | 단독 |
| **G-2** | 밤샘 시험(DryRun) | WP-10 | **사람(MT)** | 게이트 |
| WP-11 | 알림 액션·자동 확인·CheckIn 연결 | WP-10 | Cloud | 단독 |
| WP-12 | 실제 SMS·실패 안내·재시도·테스트 문자 | G-2, **D-06 해소** | Cloud | 단독 |
| WP-13+ | 개요(§4-13) | WP-12 | — | — |

**충돌 회피**: 병렬 WP는 서로 다른 패키지만 건드리게 한다. `AndroidManifest.xml`, `libs.versions.toml`, `strings.xml`, `AnbuNavHost.kt`는 충돌 지점이므로 같은 시간에 두 WP가 고치지 않게 한다. 충돌 시 사람이 `human/` 브랜치에서 통합.

---

## 4. WP 상세 (Issue 본문으로 사용)

공통: 모든 WP는 `AGENTS.md`를 따르고, 완료 보고는 AGENTS.md 13번 형식. 아래의 "권한"은 해당 WP에서만 승인되는 매니페스트 항목이다.

### WP-01 의존성 · 패키지 구조 · 테마
- **목표**: 기반 구조만. 다른 기능 금지.
- **사양**
  - 의존성(version catalog): Navigation Compose, lifecycle-viewmodel-compose, lifecycle-runtime-compose, Room(runtime, ktx, KSP 컴파일러), DataStore Preferences, WorkManager(work-runtime-ktx), JUnit, kotlinx-coroutines-test. 버전은 현재 Kotlin/AGP와 호환되는 값. 확신이 없으면 TODO로 표시하고 보고. Hilt·Retrofit·Firebase·이미지 로더·material-icons-extended 금지.
  - 패키지: `data`, `sensor`, `logic`, `notify`, `ui/{theme,components,screens,navigation}`. 빈 폴더는 만들지 않고 파일이 생기는 위치만.
  - 테마(`AnbuTheme`, 라이트 전용, dynamic color 없음, 시스템 글꼴): ColorScheme — primary #096444 / onPrimary #FFFFFF / primaryContainer #2E7D5B / onPrimaryContainer #D0FFE3 / secondary #994700 / onSecondary #FFFFFF / secondaryContainer #FD8120 / onSecondaryContainer #602A00 / tertiary #B00B0B / onTertiary #FFFFFF / tertiaryContainer #D42C22 / onTertiaryContainer #FFF1EE / error #BA1A1A / onError #FFFFFF / errorContainer #FFDAD6 / onErrorContainer #93000A / background #FCF9F8 / onBackground #1B1B1C / surface #FCF9F8 / onSurface #1B1B1C / onSurfaceVariant #3F4943 / surfaceVariant #E5E2E1 / outline #6F7A72 / outlineVariant #BEC9C1 / surfaceContainerLowest #FFFFFF / Low #F6F3F2 / (기본) #F0EDED / High #EAE7E7 / Highest #E5E2E1. 앱 전용 `AnbuColors`: softGreen #A4F3CA, warningTint #FFDBC8.
  - Typography(sp/lineHeight/굵기): headlineLarge 32/44 Bold, headlineMedium 24/34 Bold, titleLarge 22/30 Bold, labelLarge 20/26 Bold, bodyLarge 20/30 Medium, bodyMedium 18/28 Normal, labelMedium 16/22 Bold. Shapes: small 8dp, medium 12dp, large 16dp. `Spacing`: xs 8, sm 12, md 16, lg 24, xl 32, screenMargin 20(dp).
  - MainActivity: "안부지킴이" 텍스트 임시 화면 + @Preview fontScale 1.0/1.5. `strings.xml`의 `app_name="안부지킴이"`.
- **하지 말 것**: 권한 추가, 다크 테마, 글꼴 파일.
- **완료 기준**: 빌드 성공, INTERNET 없음.
- **자동 검증**: `testDebugUnitTest`, `lintDebug`, `assembleDebug`.
- **MANUAL_REQUIRED**: 로컬 실행, 프리뷰 확인.
- **결정 ID**: D-01, D-10, D-14(targetSdk는 템플릿 기본값 유지).

### WP-02 아이콘 추가 (사람 작업)
Cloud는 아이콘을 받아올 수 없으므로 **사람이 Android Studio에서** 추가한다. `res/drawable` 우클릭 → New → Vector Asset → Clip Art 검색 → 이름 `ic_<이름>`. 색은 그대로 두고 코드에서 tint. 세트에 없으면 비슷한 아이콘으로 대체하되 이름은 목록대로.
```text
health_and_safety, settings, check, check_circle, close, schedule, directions_walk, sensors,
info, lock, supervisor_account, warning, notifications_active, sms, waving_hand, arrow_back,
arrow_forward, chevron_right, pause, pause_circle, bedtime, wb_sunny, expand_more, send, call,
person, policy, touch_app, payments, smartphone, battery_alert, error
```
이후 커밋·push하고 Issue에 "아이콘 추가 완료(SHA)"를 적는다. 대체한 아이콘은 목록으로 남긴다.

### WP-03 내비게이션 · 공통 컴포넌트 · 홈 · 본인 확인
- **목표**: 상태를 파라미터로 받는 **정적 UI**. ViewModel·센서·DB·알람 금지.
- **아이콘**: `painterResource(R.drawable.ic_*)`. 없으면 임의 대체하지 말고 보고. 사용 아이콘 표를 보고에 첨부.
- **내비**: 라우트 `welcome`, `onboarding/{step}`, `home`, `checkin`, `settings`, `settings/guardian`, `settings/detection`. 시작은 임시로 `home`, 분기 자리는 TODO.
- **컴포넌트**
  - `AnbuButton(text, onClick, style: Primary|Tonal|Outlined, leadingIcon?)`: 높이 64dp, 16dp 모서리. Primary=primaryContainer 배경+흰 글자, Tonal=softGreen 배경+primary 글자, Outlined=흰 배경+2dp 테두리.
  - `AnbuSwitchRow(title, statusText, checked, onCheckedChange)`: 높이 80dp, 흰 배경, 12dp 모서리, **2dp 테두리 primaryContainer**, 제목 22sp Bold, 상태줄(아이콘+문구 18sp Bold), 오른쪽 64×40dp 스위치(OFF: 배경 surfaceContainerHighest, 2dp outline 테두리, 32dp 흰 썸+close 아이콘; ON은 primary 계열+check 아이콘).
  - `StatCard(icon, label, value)`: §아래 홈 사양 참조.
  - `InfoCaption(icon, text)`: 카드 없이 20dp 아이콘 + **15sp** 보조색 글자(D-17: 시안 기준).
  - `AnbuTopBar(title, onBack)`: 높이 64dp, 뒤로 화살표+제목 22sp Bold. **프로필 아이콘 금지**.
- **홈 화면** `HomeScreen(state, onToggle, onOpenSettings, onOpenGuardian)`, `sealed interface HomeUiState { Normal(lastActivityText, stepsText), Off, Paused(resumeAtText), Interrupted }`
  - **ON/OFF는 `docs/design/`의 최종 시안 HTML이 기준**이다. 아래는 시안에서 읽은 값이다.
  - 화면 배경 #FCF9F8, 좌우 패딩 20dp(상 16, 하 20), 요소 간격 14dp, 상단바 없음.
  - a) 헤더 행(높이 48dp): 왼쪽 `ic_health_and_safety` 28dp(primary) + "안부지킴이" 24sp Bold(자간 -0.3), 오른쪽 48dp 원형 버튼(surfaceContainer 배경)에 `ic_settings` 26dp. contentDescription "설정".
  - b) 히어로 카드(모서리 20dp, 패딩 22×20dp, 가운데 정렬, 약한 그림자):
    - **Off(시안 확정)**: 배경 #E5E2E1, 테두리 2dp #BEC9C1. 96dp 원(흰 50%) 안 80dp 원(흰 70%)에 `ic_pause_circle` 56dp(#3F4943). 제목 "안부 감지가\n꺼져 있어요" 32sp Bold(onSurface). 하단 알약(흰 70%, 패딩 6×16dp, 점 8dp #6F7A72) "켜면 다시 지켜드려요" 18sp Medium #3F4943.
    - **Normal(시안 확정)**: 배경 primaryContainer(#2E7D5B), 글자 흰색. 큰 원/작은 원은 흰색 투명도. `ic_check_circle` 56dp 흰색. "오늘도 잘 지내고\n계세요" 32sp Bold. 알약(흰 24% 배경) 점 + "안부 감지 중" 18sp.
    - **Paused(제안, 시안 없음)**: 배경 warningTint, `ic_pause_circle`, "잠시 쉬는 중이에요", 알약 "{resumeAtText}에 다시 시작해요". Off와 같은 구조.
    - **Interrupted(제안, 시안 없음)**: 배경 warningTint, `ic_warning`, "감지가 잠시 멈췄어요", 알약 "아래 스위치를 켜서 다시 시작해 주세요". 같은 구조.
  - c) 통계 카드 2개(같은 너비, 간격 12dp, 흰 배경, 12dp 모서리, 패딩 14×16dp, 약한 그림자). **카드 구조(D-17, ON 시안 기준)**: 한 줄 헤더(아이콘 24dp primary + 라벨 16sp Medium #3F4943) 아래 값 24sp Bold. 좌: `ic_schedule` "마지막 활동", 우: `ic_directions_walk` "오늘 걸음 수". Off/Paused/Interrupted에서 값은 "—".
  - d) `AnbuSwitchRow("안부 감지")`: Normal=켜짐("켜짐" + check), 그 외=꺼짐("꺼짐" + `ic_close` 20dp #6F7A72). Off 시안에서 카드 테두리는 primaryContainer 2dp(켜기를 유도).
  - e) 캡션 2줄(15sp, 줄간 1.35, 아이콘 20dp #3F4943)
    - Off: (`ic_info`) "감지를 꺼 두면 안부 확인 알림도, 보호자 문자도 가지 않아요." / (`ic_lock`) "모든 정보는 이 휴대폰 안에서만 처리돼요."
    - Normal: (`ic_info`) "움직임이 오래 없으면 먼저 본인에게 확인하고, 응답이 없을 때만 보호자에게 문자를 보내요." / (`ic_lock`) 동일.
  - f) 하단 고정 버튼: 전폭, 높이 64dp, 16dp 모서리, 배경 softGreen(#A4F3CA), `ic_supervisor_account` 26dp + "보호자 설정" 20sp Bold, 색 primary(#096444).
  - 화면이 작거나 글꼴이 커지면 본문만 세로 스크롤, 하단 버튼은 스크롤 밖 고정.
- **본인 확인 화면** `CheckInScreen(state, onConfirm, onClose)`, `CheckInUiState { Waiting(remainingSeconds, totalSeconds), Confirmed, TimedOut }`. 타이머 로직을 Composable에 넣지 말고 `remainingSeconds`를 파라미터로 받는다.
  - Waiting: warningTint 원 안 `ic_warning`, 제목 "괜찮으신가요?"(headlineLarge), 부제 "오랫동안 움직임이 없어 확인드려요"(bodyLarge). 높이 80dp Primary 버튼 "괜찮아요"(`ic_check_circle`). 카드: 진행 바 + 남은 시간 mm:ss + "안에 응답이 없으면" + "등록된 보호자에게 안부 확인 문자가 전송됩니다".
  - Confirmed: softGreen 원 `ic_check_circle`, "확인되었어요", "계속 지켜드릴게요", Outlined "닫기". **보호자에게 무언가 전송된다는 문구 금지.**
  - TimedOut: tertiary 계열 `ic_sms`, "보호자에게 문자를 보냈어요", "응답이 없어 안부 확인 문자를 전송했어요", Primary "괜찮아요, 지금 확인할게요", 작은 문구 "보호자에게 직접 연락해 안심시켜 주세요".
- **프리뷰**: 모든 상태별. HomeScreen Normal/Off, CheckIn Waiting은 fontScale 1.0/1.5/2.0 추가.
- **하지 말 것**: 권한, ViewModel, 센서, DB, 알람.
- **완료 기준**: 빌드·프리뷰 컴파일, 문자열은 strings.xml, 색은 토큰.
- **MANUAL_REQUIRED**: 시안과 나란히 비교(홈 ON/OFF), fontScale 2.0에서 잘림 확인, 48dp 터치 영역.
- **결정 ID**: D-10, D-17.

### WP-04 환영 · 온보딩
- **목표**: 정적 UI와 콜백만. 권한 요청·ViewModel·센서 금지(권한 요청은 TODO).
- `WelcomeScreen(items: List<WelcomeItem>, onStart)`: 구형 OS에서 항목이 빠질 수 있으므로 목록을 파라미터로. 위쪽 112dp softGreen 원+`ic_waving_hand` 60dp. "환영해요"(headlineLarge), "온보딩 설정을 도와드려요"(titleLarge, primary), "안부를 확인하려면 몇 가지 허용이 필요해요"(bodyMedium). 흰 카드 "설정할 {개수}가지": 40dp softGreen 원 아이콘 + 라벨 18sp + 설명 16sp — 걸음 수(`ic_directions_walk`)/활동이 있었는지 확인해요, 알림(`ic_notifications_active`)/안부를 먼저 물어봐요, 문자(`ic_sms`)/응답이 없을 때만 보호자에게 보내요. 하단 고정 Primary "시작하기"(`ic_arrow_forward`) + 16sp "각 단계에서 이유를 설명해 드려요". 건너뛰기 없음.
- `enum OnboardingStep { STEPS, NOTIFICATION, SMS }`, `OnboardingStepScreen(step, index, total, onAllow, onLater, onBack)`. 진행: total칸 둥근 세그먼트(채움 primaryContainer, 나머지 surfaceContainerHigh) + "{index} / {total}". 공통: 뒤로 화살표만 있는 얇은 상단 행, 진행 표시, 96dp softGreen 원+큰 아이콘, 제목(headlineLarge, 가운데), 흰 설명 카드(줄마다 아이콘+20sp), 하단 고정 영역(보조색 18sp "다음 화면에서 '허용'을 눌러 주세요", Primary 64dp, 텍스트 버튼 "나중에 하기", 16sp 안내).
  - STEPS: `ic_directions_walk`, "걸음 수 접근 허용"; (`ic_info`) "활동이 있었는지 확인하려면 걸음 수 정보가 필요해요." / (`ic_smartphone`) "걸음 수는 이 휴대폰 안에만 저장되고, 보호자에게 전송되지 않아요."; 버튼 "허용하기"; 안내 "나중에 하면 안부 감지가 작동하지 않아요".
  - NOTIFICATION: `ic_notifications_active`, "알림 허용"; (`ic_info`) "움직임이 오래 없을 때 '괜찮으신가요?' 알림으로 먼저 물어봐요." / (`ic_touch_app`) "알림에서 '괜찮아요' 버튼만 누르면 바로 응답할 수 있어요."; 카드 아래 "알림 예시" 미리보기(surfaceContainerLow, 앱 아이콘, "안부지킴이", "괜찮으신가요?", 초록 "괜찮아요"); 버튼 "허용하기"; 안내 "나중에 하면 안부 확인 알림을 받을 수 없어요".
  - SMS: `ic_sms`, "문자 발송 허용"; (`ic_info`) "응답이 없을 때만 보호자에게 안부 확인 문자를 보내요." / (`ic_lock`) "문자는 이 용도로만 사용하고, 걸음 수나 위치는 보내지 않아요." / (`ic_payments`) "요금제에 따라 문자 요금이 발생할 수 있어요."; 버튼 "허용하고 시작하기"; 안내 "나중에 하면 보호자에게 문자를 보낼 수 없어요".
  - 전체 세로 스크롤, 하단 영역은 스크롤 밖.
- 내비: `welcome → onboarding/{step}` 이동만 연결. 기기별 단계 건너뛰기는 TODO.
- **MANUAL_REQUIRED**: 시안 비교, fontScale 1.5. **결정 ID**: D-06(SMS 문구는 정책 확인 후 조정될 수 있음).

### WP-05 설정 3화면
- **목표**: 정적 UI + 콜백 + 상태 파라미터. 저장·권한 요청·SMS 발송 금지. 프로필 아이콘 금지.
- **SettingsMainScreen**(상단바 "설정", 행 높이 ≥72dp: softGreen 원 아이콘, 굵은 제목, 회색 요약, `ic_chevron_right`): 섹션 "알림 대상" — `ic_supervisor_account` "보호자 설정"/요약(없으면 "아직 등록하지 않았어요"); "감지 방식" — `ic_schedule` "감지 설정"/요약(예: "6시간 · 수면 오후 11:00~오전 7:00 · 대기 3분"), `ic_sensors` "감지 정확도"/높음·보통·낮음+한 줄 설명; "권한 상태" 카드 3행(걸음 수 접근·알림·문자 발송, "허용됨"(`ic_check_circle`, primary)/"허용 안 됨"(`ic_warning`, secondary), 허용 안 됨 행은 설정 이동 콜백); 경고 행(필요시): warningTint, `ic_battery_alert` "배터리 최적화 해제 필요"/"앱이 꺼지면 안부 감지가 멈출 수 있어요"/Outlined "해제하러 가기"(56dp); "정보" — `ic_policy` "개인정보 처리방침", `ic_info` "앱 정보"/"버전 {versionName}". `SettingsUiState` 데이터 클래스. 하단 버튼 없음.
- **GuardianSettingsScreen**(상단바 "보호자 설정"): 안내 카드 "내가 응답하지 못할 때 연락받을 가족이나 지인의 번호를 적어 주세요."; 입력 2개(64dp, 2dp 테두리): "보호자 이름"(`ic_person`, 예 "예: 딸 김민지"), "보호자 전화번호"(`ic_call`, 숫자 키패드, 예 "010-1234-5678"); 안내(`ic_info`) "이 번호로 문자 메시지가 발송됩니다. 응답이 없을 때만 보내요."; 문자 권한 행(허용: `ic_check_circle` "문자 발송 권한 허용됨"+"응답이 없을 때 보호자에게 문자를 보내는 데만 사용해요" / 아니면 `ic_warning` "문자 발송 권한이 필요해요"); Outlined "테스트 문자 보내기"(`ic_send`) → 확인 대화상자("테스트 문자를 보낼까요?"/"보호자 번호로 실제 문자가 발송돼요."/"보내기"·"취소") → 콜백만 호출, 스낵바 "테스트 문자를 보냈어요"; 하단 고정 "저장"(`ic_check`), 스낵바 "저장되었어요", 이름·번호가 비면 필드 아래 오류 문구.
- **DetectionSettingsScreen**(상단바 "감지 설정"): "무활동 기준 시간" 2열 그리드 3/6/9/12시간(높이 56dp, 비선택: 흰 배경+2dp outline 테두리, 선택: primary 배경+흰 글자+`ic_check_circle`), 요약 18sp "{선택값} 동안 움직임이 없으면 먼저 본인에게 확인해요"; "수면 시간대" `ic_bedtime` 취침/`ic_wb_sunny` 기상 시간 버튼(앞자리 0 없는 "오후 11:00"), Material 3 TimePicker 대화상자, 안내 "이 시간에는 감지하지 않아요"; "본인 확인 대기 시간" 3열 3/5/10분(1분 옵션 금지 — D-09), 같은 선택 스타일; 하단 "저장". 상태 호이스팅, 저장은 만들지 않는다.
- **프리뷰**: 각 화면 + fontScale 1.5. 문자열 strings.xml.
- **MANUAL_REQUIRED**: 시안 비교, 대화상자 동작. **결정 ID**: D-06, D-09.

### WP-06 Room · DataStore · Repository
- **참조**: v2.1 §2(DataStore 키 표), §3(Entity·DAO·스키마 규칙). **문서가 정답**이며 필드명·타입·기본값을 그대로 구현한다.
- **범위**: `data/db`(ActivityEvent, SlotSummary, GapLog(reliable), MonitoringGap, AlertLog(plannedSoundAt, plannedSmsAt, soundAt, signalLevel, **smsAttempts, lateAckAt**, 해소 코드 4 포함), PersonalThreshold, ActivityDao(`getAlert`, `countAlertsSince`, `lastResolvedAlertTs` 포함), AppDatabase version 1·`exportSchema=true`·싱글턴 object·`fallbackToDestructiveMigration`+"첫 베타 전 제거" TODO(D-15)); `data/settings`(SettingsRepository: v2.1 §2 키 전부, Flow 읽기·suspend 쓰기, enum은 문자열 저장); `ActivityRepository`.
- **하지 말 것**: 센서·알람·화면 연결, 권한.
- **자동 검증**: 빌드·lint. androidTest(a gap reliable 제외, b triggeredAlert gap 제외, c openAlert, d overlapsMonitoringGap 경계, e lateAckAt/smsAttempts 갱신)는 **작성하되 `MANUAL_REQUIRED`**(D-11 미결: Robolectric 도입 여부는 질문).
- **MANUAL_REQUIRED**: IT-01/02를 로컬 에뮬레이터에서 실행, 생성된 스키마 JSON 확인.
- **결정 ID**: D-11, D-15.

### WP-07 판정 엔진 (순수 Kotlin) + 단위 테스트
- **참조**: v2.1 §2(Params), §4(신호 등급), §5-1~5-10.
- **범위**(모두 `logic/`, android.* 금지, `Clock` 주입, ZoneId 파라미터): `Clock`, `SignalLevel`, `DayType`, `Params`(등급별 하한 맵, `HEARTBEAT_INTERVAL_MIN=15`, `HEARTBEAT_TOLERANCE_MIN=40`, `WAIT_OPTIONS_MIN=[3,5,10]`, `SMS_MAX_ATTEMPTS=2`, `SMS_RETRY_DELAY_MIN=5`, `TEST_SMS_DAILY_LIMIT=3`, `STEP_REBOOT_TOLERANCE_MS=120_000`), `sleepOverlapMinutes`, `computeDeadline`(최대 반복 제한), `percentile`, `computeThreshold`, `dayKey/slotOf/dayTypeOf`, `isRebooted`, `stepDelta`, `shouldCountScreenOffAsUnlock`(60초 규칙, D-07), `detectSignalLevel`, `RecoveryPlanner`/`decideRecovery`(§5-3, 트리거 SERVICE_START/BOOT/WORKER/ALARM, aliveSince), `planLadder`, `reconcile`(EscalateToSound, SendSms, 재시도 포함), `onSmsResult`, `canStartAlert`, `applyFeedback`/`decayFeedback`, passive confirm 규칙(UNLOCK 또는 걸음 ≥20), `NotificationBlockedPolicy`/`NOTIFICATION_BLOCKED_POLICY`.
- **단위 테스트(JVM, UT-01~11 + 보조 규칙)**: v2.1 §7-1의 UT-01~UT-11. 시간대 Asia/Seoul 고정, `FakeClock` 사용. 핵심: 자정 넘김 수면, 마감이 수면 안에 떨어질 때, 샘플 8개 미만/20개 이상 임계값과 clamp·12시간 상한, 걸음 30/0/-1 복구, 재부팅 판정, `reconcile`의 소리 이전/사이/한참 뒤 따라잡기, `canStartAlert`, 피드백 상한 90분·감쇠가 0 미만 불가.
- **WP-07 범위 밖(이후 WP)**: UT-12(AlertCoordinator), UT-13(DeadlineScheduler), UT-14~17(설정 검증·온보딩 단계·CheckInViewModel·테스트 문자), `onSmsResult`·`retrySms`·`onLateAck`처럼 Gateway·저장소가 필요한 처리는 WP-10~12에서 만든다. 이 WP는 상태가 없는 순수 함수만 다룬다.
- **수치 규칙(확정)**: `computeThreshold`는 가중 평균을 Double로 계산하고 하한·상한으로 clamp한 뒤 `roundToInt()`로 정수 분을 만든다. `percentile`은 빈 목록이면 `IllegalArgumentException`(`computeThreshold`는 샘플이 `MIN_SAMPLES_TO_START` 이상일 때만 호출).
- **하지 말 것**: 테스트 약화, Android 클래스.
- **자동 검증**: `testDebugUnitTest` 전부 PASSED가 완료 조건.
- **MANUAL_REQUIRED**: 없음(코드 리뷰).
- **결정 ID**: D-05, D-07, D-08, D-09, D-13.

### WP-08 수집 서비스 · 신호 등급 · 디버그 화면
- **참조**: v2.1 §4, §5-1, §5-2, §5-11.
- **범위**: 포그라운드 수집 서비스(화면 켜짐/꺼짐/잠금 해제/충전 이벤트 리시버, `TYPE_STEP_COUNTER`, `TYPE_SIGNIFICANT_MOTION` 트리거 센서 재등록, 상시 가속도계 폴링 금지), 신호 등급(FULL/BASIC/MINIMAL) 감지·저장, 이벤트 기록(ActivityEvent), `onSignal`/`onActivity` 연결, `AlarmGateway`/`StepReader` 인터페이스와 구현, 디버그 화면(debug 빌드 전용): 현재 신호 등급, 마지막 이벤트, 임계값, 마감 시각, 강제 시나리오 버튼(DryRun).
- **승인 권한**: `ACTIVITY_RECOGNITION`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, FGS 타입 권한(D-02 잠정: `specialUse` — 대안·정책은 사람이 확인, 교체 지점은 한 곳).
- **하지 말 것**: 알람·알림 단계·SMS, INTERNET, 위치.
- **자동 검증**: 빌드·lint·단위 테스트(logic 변경분).
- **MANUAL_REQUIRED**: 실기기에서 서비스가 뜨고 알림이 보이는지, 신호 등급 표시, 재부팅 후 걸음 카운터 처리(MT-xx).
- **결정 ID**: D-01, D-02, D-14.

### WP-09 하트비트 · 복구 · 안전망 워커 · 부팅
- **참조**: v2.1 §5-3, §5-10, `ServiceAliveTracker`.
- **범위**: 15분 하트비트 기록, 15분 WorkManager 안전망(서비스가 죽었으면 복구 시도·`monitoring_gap` 기록), `BOOT_COMPLETED` 리시버(`goAsync()` ≤10초), `recoverIfNeeded`와 `RecoveryPlanner` 연결, `ServiceAliveTracker`(정상 종료와 비정상 종료 구분으로 가짜 공백 방지), 하트비트 허용 오차 40분 초과 시 공백 기록, 복구 후 활동 증거에 따른 리셋/유지.
- **승인 권한**: `RECEIVE_BOOT_COMPLETED`.
- **하지 말 것**: 알림 단계, SMS, 정확 알람.
- **MANUAL_REQUIRED**: **게이트 G-1 — 24시간 생존 시험**(MT): 화면 끈 채 정상 사용 24시간, 재부팅 1회, 절전 모드 진입 후 공백 기록·복구가 기대대로인지 로그로 확인. 통과 전 WP-10 금지.
- **결정 ID**: D-02, D-03(미사용 확인).

### WP-10 마감 알람 · 알림 단계 (DryRun)
- **참조**: v2.1 §5-4, §5-5, §5-6, §5-11.
- **범위**: 마감 시각 알람(`computeDeadline` 기반 **절대 시각**, 폴링 금지), 단계 사다리(1단계 조용한 알림 → 소리 알림 → SMS 단계), 매 알람 수신 시 `reconcile`로 놓친 단계 따라잡기, `NotificationGateway` 구현, `SmsGateway` 인터페이스 + **`DryRunSmsGateway`(기본, 로그/DB에만 기록)**, 알림 차단 시 `NOTIFICATION_BLOCKED_POLICY`(D-05 잠정 SEND_SMS_AFTER_WAIT) 적용, 알람 방식 `setAlarmClock` 우선(D-04) 및 `SCHEDULE_EXACT_ALARM` 미허용 시 폴백 정책, `PendingIntent` `FLAG_IMMUTABLE`, 알림 채널 정의(D-18 A 승인: LOW 무음/DEFAULT 시스템 기본 알림음·진동 없음 2채널 개발 잠정, 출시 전 최종 확정).
- **승인 권한**: `SCHEDULE_EXACT_ALARM` (D-03; `USE_EXACT_ALARM`은 승인 전 추가 금지).
- **하지 말 것**: 실제 SMS, trampoline, full-screen intent, 폴링 타이머.
- **자동 검증**: `reconcile`·사다리 단위 테스트, 빌드·lint.
- **MANUAL_REQUIRED**: **게이트 G-2 — 밤샘 시험(DryRun)**: 밤새 마감 알람이 정시에 울리는지, Doze 후 늦게 와도 단계가 따라잡히는지, 사다리 로그 확인. 통과 전 WP-11·12 금지.
- **결정 ID**: D-03, D-04, D-05, D-09, D-18.

### WP-11 알림 액션 · 자동 확인 · CheckIn 연결
- **참조**: v2.1 §5-1(passive confirm), §5-6.
- **범위**: 알림의 "괜찮아요" 액션은 불변 PendingIntent로 비공개 Activity를 직접 연다. 자동 확인은 UNLOCK 또는 이동 단위≥20(D-22), 단발 motion·충전 제외, D-07·`KeyguardManager.isDeviceSecure` 반영. resolve/중복 방지·stage2 이후 lateAck(학습·정정 문자 없음), CheckIn ViewModel/딥링크(`plannedSmsAt` 기준 remainingSeconds), Home ViewModel 실데이터, 설정·온보딩 저장(DataStore, 보호자 최대3)과 알림/선택 걸음 권한 요청을 연결한다. 실제 SMS가 없다는 안내를 유지한다.
- **하지 말 것**: 실제 SMS, 스키마 변경.
- **MANUAL_REQUIRED**: 알림에서 응답, 잠금 해제 자동 확인, 응답 후 SMS 미발송(DryRun 로그), 실기기 화면 비교.
- **결정 ID**: D-07, D-16(미결: 정정 문자는 구현하지 않음).

### WP-12 실제 SMS · 실패 안내 · 재시도 · 테스트 문자
- **선행**: G-2 통과 + **D-06 해소(SEND_SMS 원스토어 정책 사람 확인)**. D-06이 미결이면 이 WP를 시작하지 않고 `needs-decision`으로 보고.
- **범위**: `SmsManager` 기반 `SmsGateway` 실구현(릴리스 전용; debug 기본은 DryRun 유지), 발송 결과 수신(`onSmsResult`), 실패 시 5분 후 1회 재시도(`SMS_MAX_ATTEMPTS=2`), 최종 실패 알림, 테스트 문자(하루 3회 제한 `TEST_SMS_DAILY_LIMIT`), 보호자 번호 검증, 문자 본문 확정(사람 승인 필요).
- **승인 권한**: `SEND_SMS`(D-06 해소 후 Issue에 명시).
- **하지 말 것**: debug·테스트·CI에서 실제 발송, 보호자 번호 로깅, 정정 문자(D-16).
- **MANUAL_REQUIRED**: 본인 번호를 보호자로 등록해 실기기 발송 시험, 응답/무응답/실패·재시도 시나리오.
- **결정 ID**: D-05, D-06, D-13, D-16.

### 4-13. WP-13+ 개요 (후속)
- **P9**: 학습(주간 슬롯 요약·임계값 갱신, v2.1 §5-7~5-9)과 `PersonalThreshold` 갱신 작업.
- **P10**: 사용자 피드백 UI(너무 잦아요/적당해요), 일시정지, 감지 정확도 표시 연결.
- **P11**: 릴리스 준비 — 개인정보 처리방침, 원스토어 정책 점검, 서명, 최종 시험(OS 버전별 표 v2.1 §6 채우기), destructive migration 제거(D-15).
  각각 시작 전에 Issue 본문을 별도 작성한다.

---

## 5. 환경·진행 체크리스트

**시작 전**: [ ] 저장소·AGENTS.md·docs 배치 [ ] 시안 HTML 저장 [ ] 라벨 생성 [ ] Codex 환경 점검 PASSED [ ] WP-00 결과 기록 [ ] D-06 확인 일정 잡음

**WP마다**: [ ] Issue 본문 작성 [ ] Codex 실행 [ ] PR 검수 체크리스트(§2-4) [ ] 로컬 빌드·실행 [ ] MANUAL_REQUIRED 수행 [ ] 병합 [ ] 결정 기록 갱신

**공식 문서 확인(사람, 결과를 결정 기록에 반영)**: 포그라운드 서비스 타입과 `specialUse` 적합성(D-02), 정확 알람 권한(D-03), `setAlarmClock` 동작(D-04), `SEND_SMS` 원스토어 정책(D-06), 알림 trampoline·FGS 시작 제한(API 31/34), 걸음 센서·`TYPE_SIGNIFICANT_MOTION` 기기별 동작, 제조사 절전 정책.
## CR 승인 정정 (2026-11-16, 해당 WP 상세에 우선 적용)

순서: WP-09 → G-1 조건부 통과(사용자 판정, 상세 미입력) → CR-02 → CR-01 → WP-10 → G-1b 후 G-2 → WP-11 → WP-12.
- WP-04: 걸음 권한은 선택·건너뛰기 가능. 보호자1 필수 + 선택 접힘 2·3.
- WP-05: 최대3 편집/삭제당김·중복거부·기존1 보존. 걸음 선택 및 새 등급 설명.
- WP-08: 권한 불필요 SIGNIFICANT_MOTION/저듀티 창 주 수단, 허용된 STEP_COUNTER만 보조. manifest 변경 없음.
- WP-09: 공백 소급은 허용된 걸음만, 없으면 증거 없음 시간 기준 리셋. 실시간 창을 과거 증거로 쓰지 않음.
- WP-10: G-1 조건부 통과로 구현 허용. D-18 개발 잠정 2채널 정책 객체, 출시 전 확정. 모든 수신자 DryRun 개별 결과/재시도; 첫 결과 저장 시 D-23 DB v2 허용. 정확 알람 권한만 추가 승인. 부팅/시간변경 재예약.
- WP-11: 이동 단위20 강한 증거로 자동 확인, 단발 motion·충전 등 제외. 3/5/10 값 유지.
- WP-11 보수적 방침: D-06 전 SMS 권한 단계·요청은 생략하고 준비 중으로 안내한다. 온보딩은 기기별 선택 걸음/알림 단계+필수 보호자 등록을 실제 개수로 표시한다. 알림 거부 상태에서는 홈 감지 켜기를 막고 안내하며, 걸음 거부는 사용을 막지 않는다. 저장·권한 변경은 실행 중 서비스에도 반영한다.
- WP-12: D-06 해소 후 수신자별 실제 전송, 실패만 재시도·일부/전원 실패 구분. debug는 DryRun 유지.
- CR-02/01은 main 기준, 겹치는 미병합 구현 PR은 선행 브랜치에 쌓고 본문에 선행 번호 기록.
- WP-10은 문서 PR 위에서 시작, 문서 → CR-02 → CR-01 → WP-10 병합 순서. 문서 병합 후 WP-10 rebase는 사람 요청.

## 2026-11-19 현장 결과와 현재 게이트

G-1/G-1b/G-2 **통과(사용자 판정)**, WP-11 진행 허용. [현장 결과](verification/FIELD_TEST_2026-11-19.md)에 JSON 근거·미입력을 구분했다. 이전의 조건부 게이트 표기보다 이번 사용자 판정이 우선한다.
D-18 A의 개발 2채널을 잠정 유지하고 출시 전 최종 확정은 별도다. MovementPolicy 초안·정확도·가방 오탐은 미검증 유지, 밤샘 정시성·Doze 후 따라잡기는 JSON 근거 없음.
#25 유지, #26 CLOSED, #24를 main에 통합·검증 후 일회 승인 병합했다. 이후 병합은 사람, 이번 PR 순서는 WP-11 → 문서다. WP-12는 D-06 해소 전 시작하지 않는다.
구현 PR은 코드/자기 verification만, PROGRESS·공유 문서는 세션당 문서 PR 하나에서 갱신한다. 자율 실행·마지막 한 번의 push/PR 승인은 DEV_PLAYBOOK §12~14를 따른다.
