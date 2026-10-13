# CODEX_BOOTSTRAP.md — 초기 점검·파일럿 실행 지시서

> 저장 위치: `docs/CODEX_BOOTSTRAP.md`
> 사용법(사람): Codex Cloud에 이 저장소를 연결한 뒤, 아래 **"Codex에 붙여 넣을 프롬프트"** 한 줄만 입력합니다.
> 대상(Codex): 이 문서는 **단계 1~3**을 순서대로 스스로 수행하라는 지시서입니다.

## Codex에 붙여 넣을 프롬프트

```text
AGENTS.md를 먼저 읽고, 그다음 docs/CODEX_BOOTSTRAP.md를 읽어 단계 1부터 3까지 순서대로 수행하세요.
각 단계는 문서에 적힌 허용 범위 안에서만 하고, 끝나면 문서 맨 아래 "최종 보고 형식"으로 보고하세요.
확인하지 못한 것은 추측하지 말고 NOT_RUN 또는 MANUAL_REQUIRED로 적으세요.
```

---

## 0. 공통 원칙 (모든 단계에 적용)

- `AGENTS.md`가 이 문서보다 우선한다. 충돌하면 멈추고 보고한다.
- 단계 1·3의 조사 부분은 **읽기 전용**이다. 단계 2와 3의 수정 부분만 파일을 바꾼다.
- 상태 표기는 `PASSED` / `FAILED` / `NOT_RUN` / `MANUAL_REQUIRED` 뿐이다. 실행하지 않은 것을 통과로 쓰지 않는다.
- 비밀 정보(`local.properties`, 키스토어, 토큰 등)를 읽거나 출력하거나 커밋하지 않는다.
- 이 문서가 시키지 않은 기능 구현, 의존성·버전 변경, 권한 추가를 하지 않는다.
- 어떤 단계가 환경 때문에 불가능하면 이유를 적고 **다음 단계로 계속**한다(단, 단계 1의 빌드 실패는 §1-4 규칙을 따른다).
- 사람이 해야 하는 일(GitHub 설정, 계정 연결, 아이콘 추가, 실기기 시험)은 하려고 하지 말고 보고서의 "사람이 할 일"에 모은다.

---

## 단계 1. 환경 점검 (읽기 전용)

코드를 변경하지 않는다.

### 1-1. 저장소·문서 확인
다음이 존재하는지 확인해 표로 보고한다(있음/없음).

```
AGENTS.md, README.md,
docs/anbu_algorithm_and_room_design_v2.md,
docs/anbu_android_studio_setup_and_prompts.md,
docs/design/ (HTML 시안 파일 목록), docs/archive/,
gradlew, gradlew.bat, gradle/wrapper/gradle-wrapper.jar, gradle/wrapper/gradle-wrapper.properties,
gradle/libs.versions.toml, settings.gradle.kts, build.gradle.kts, gradle.properties,
app/build.gradle.kts, app/src/main/AndroidManifest.xml, app/proguard-rules.pro
```

### 1-2. 환경 정보
다음 값을 수집해 보고한다(명령 실패 시 NOT_RUN과 이유).
- `java -version`, Android SDK 경로(`ANDROID_HOME`/`ANDROID_SDK_ROOT`), 설치된 platform·build-tools 목록
- Gradle wrapper가 쓰는 Gradle 버전(`./gradlew --version`)
- `git remote -v`, 현재 브랜치, 최신 커밋 SHA, 작업 트리가 깨끗한지(`git status --short`)

### 1-3. 빌드·테스트
아래를 순서대로 실행하고 각각 `PASSED/FAILED/NOT_RUN`으로 보고한다. 실패하면 오류의 핵심 20줄만 첨부한다.

```
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

### 1-4. 실패 시 규칙
- 빌드 도구·SDK·네트워크 문제로 실패하면 **고치려고 설정을 바꾸지 말고** 원인 후보와 사람이 할 일을 보고하고 **단계 3의 읽기 전용 조사만** 수행한 뒤 종료한다. 단계 2는 건너뛴다.
- 소스 코드 문제(예: 누락된 파일 `app/proguard-rules.pro`)는 단계 3에서 수정 PR로 처리한다.
- 테스트가 0개라서 `testDebugUnitTest`가 "통과"인 경우, 테스트가 없다고 함께 적는다.

---

## 단계 2. 권한 파일럿 (WP-00)

목적: 이 환경에서 **브랜치 push, PR 생성, Issue 코멘트·라벨 변경**이 가능한지 확인한다.

### 2-1. 파일럿 변경
- 브랜치 `codex/0-pilot`을 기본 브랜치에서 만든다.
- `docs/design/README.md`가 없으면 새로 만들고, 있으면 건드리지 않는다. 내용은 첫 줄 `# 시안 파일 목록`과 `docs/design/` 안의 파일명 목록뿐이다.
- 그 외 파일은 변경하지 않는다. 커밋 후 push하고 PR을 만든다. PR 제목은 `[WP-00] 권한 파일럿`.

### 2-2. 가능 여부 점검
각각 `PASSED`(해냄) / `FAILED`(시도했으나 오류, 메시지 첨부) / `NOT_RUN`(수단 없음)으로 보고한다.

| 항목 | 방법 |
|---|---|
| (a) 브랜치 push | 위 push 성공 여부 |
| (b) PR 생성 | PR 링크 |
| (c) Issue 코멘트 | 가능하면 PR이 아닌 Issue에 "WP-00 파일럿" 코멘트. Issue가 없으면 만들지 말고 NOT_RUN |
| (d) 라벨 변경 | 가능하면 PR에 `needs-human` 라벨을 붙였다 떼기. 불가하면 NOT_RUN |

### 2-3. 규칙
- (a)·(b)가 불가능하면 이후 모든 작업은 **결과를 최종 보고로만 전달**하고, 사람 확인이 필요한 항목은 보고 첫 줄에 `[NEEDS-HUMAN]`을 붙인다는 점을 보고에 명시한다.
- 라벨이 불가능하면 AGENTS.md 9번의 `[NEEDS-HUMAN]` 접두사 방식을 쓴다.
- `main`에 직접 push하지 않는다. 파일럿 PR은 병합하지 않는다.

---

## 단계 3. 베이스라인 점검 (WP-01 상태 확인)

목적: 사람이 만든 초기 프로젝트가 WP-01 요건을 충족하는지 **조사**하고, 누락분만 수정 PR로 만든다. 새 기능은 만들지 않는다.

### 3-1. 조사 (읽기 전용) — 표로 보고
각 항목: 충족 / 미충족 / 확인불가 + 근거 파일 경로.

1. `gradle/libs.versions.toml`에 다음이 있다: Navigation Compose, lifecycle-viewmodel-compose, lifecycle-runtime-compose, Room(runtime, ktx, KSP 컴파일러), DataStore Preferences, WorkManager(work-runtime-ktx), JUnit, kotlinx-coroutines-test.
2. 금지 의존성이 없다: Hilt, Dagger, Koin, Retrofit, Firebase, 이미지 로딩 라이브러리, material-icons-extended.
3. 모듈 `build.gradle.kts`에 버전 숫자가 직접 쓰여 있지 않고 version catalog를 쓴다.
4. 패키지가 `data`, `sensor`, `logic`, `notify`, `ui/{theme,components,screens,navigation}` 구조를 따른다(빈 폴더는 없어도 된다).
5. 테마: `AnbuTheme`이 라이트 전용이고 dynamic color를 쓰지 않으며, 색 값이 `docs/anbu_android_studio_setup_and_prompts.md`의 WP-01 사양과 일치한다(불일치 항목만 나열).
6. Typography·Shapes·Spacing 값이 WP-01 사양과 일치한다(불일치 항목만 나열).
7. `AndroidManifest.xml`에 **권한이 하나도 없다**(특히 `INTERNET` 없음).
8. `strings.xml`에 `app_name="안부지킴이"`가 있다.
9. 하드코딩된 한국어 문자열·색 hex가 `ui/theme` 밖 코드에 있는지.
10. minSdk가 26인지, compileSdk/targetSdk 값(수정하지 말고 값만 보고, 결정 D-14 입력용).
11. `.gitignore`가 `local.properties`, `*.jks`, `*.keystore`, `keystore.properties`를 무시하는지, 그리고 `gradle-wrapper.jar`·`app/proguard-rules.pro`를 잘못 무시하지 않는지.
12. Kotlin·AGP·KSP·Compose 관련 버전 값을 **읽어서 목록으로** 보고한다(호환 여부는 단정하지 말고, 빌드 결과가 근거).

### 3-2. 수정 (허용 범위)
조사에서 **미충족**으로 나온 항목 중 아래에 해당하는 것만 `codex/1-baseline-fix` 브랜치에서 고친다.

허용:
- 누락된 version catalog 항목 추가, 모듈의 직접 버전 숫자를 catalog 참조로 변경
- 테마 값(색·타이포·도형·간격)을 WP-01 사양과 일치시키기
- 누락된 `app_name` 문자열, `app/proguard-rules.pro` 빈 파일 추가
- `.gitignore`가 필수 파일을 잘못 무시하는 줄 수정

금지(발견 시 수정하지 말고 보고만):
- Kotlin/AGP/KSP/Gradle/Compose 버전 올리기·내리기, minSdk/compileSdk/targetSdk 변경
- 매니페스트 권한 추가·삭제(권한이 발견되면 보고만 하고 [NEEDS-HUMAN])
- 금지 의존성의 **제거**(보고만. 제거 여부는 사람이 결정)
- 기능 구현, 화면 추가, 리팩터링

### 3-3. 검증과 PR
- 수정이 있으면 단계 1-3의 세 명령을 다시 실행해 결과를 보고한다.
- 수정이 없으면 PR을 만들지 않는다. 있으면 PR 제목 `[WP-01] 베이스라인 점검 수정`, 본문에 변경 이유와 검증 결과를 쓴다. 병합하지 않는다.

### 3-4. 판정
최종 보고에 아래 중 하나를 쓴다.
- `WP-01 충족`: 3-1 전 항목 충족(또는 3-2 수정 후 충족)
- `WP-01 부분 충족`: 남은 미충족 항목 목록과, 새 Issue(WP-01)로 다룰 범위 제안
- `판정 불가`: 단계 1 실패 등으로 조사가 불가능한 항목 목록

---

## 최종 보고 형식 (이 형식 그대로, 한국어)

```
## 요약
- 단계 1: ...  단계 2: ...  단계 3: ...
## 단계 1 결과
- 문서/파일 존재표
- 환경: java / SDK / Gradle / git (SHA 포함)
- testDebugUnitTest: PASSED|FAILED|NOT_RUN (사유)
- lintDebug: ...
- assembleDebug: ...
## 단계 2 결과
- (a) push: ...  (b) PR: <링크>  (c) Issue 코멘트: ...  (d) 라벨: ...
- 이후 보고 방식: 라벨 | [NEEDS-HUMAN] 접두사
## 단계 3 결과
- 조사표 (1~12)
- 수정한 파일 / 수정하지 않고 보고만 한 항목
- 판정: WP-01 충족 | 부분 충족 | 판정 불가
## 사람이 할 일
- (예: GitHub 라벨 생성, 환경 설정 수정, 결정 D-14 입력, 아이콘 추가(WP-02))
## 가정·미확인
- (없으면 "없음")
```

## (사람용) 보고를 받은 뒤
1. 보고의 "사람이 할 일"을 처리한다.
2. `WP-01 충족`이면 WP-02(아이콘, 사람)로 간다. `부분 충족`이면 남은 항목으로 WP-01 Issue를 만든다. 가이드 §4 WP-01 본문을 쓴다.
3. 단계 2 결과에 따라 이후 보고 방식(라벨 vs `[NEEDS-HUMAN]`)을 확정하고, 가이드 §1-4 말미에 기록한다.
4. 이 문서는 일회용이다. 완료 후 `docs/archive/`로 옮긴다.