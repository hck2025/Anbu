# LOCAL_CODEX_CHECKLIST.md — 로컬 Codex CLI 연결·시험 체크리스트

> 저장 위치: `docs/LOCAL_CODEX_CHECKLIST.md` (사람용, 1회성. 끝나면 `docs/archive/`로)
> 목적: Cloud가 하던 "브랜치 → 커밋 → push → PR"을 로컬 Codex CLI가 하도록 준비하고 확인한다.
> 표시: ☐ 해야 함 / 명령 아래 `기대:`는 정상일 때의 결과.
> 주의: Codex CLI의 샌드박스·승인 옵션 이름과 기본값은 버전마다 다를 수 있다. 아래 값이 맞지 않으면 `codex --help`와 공식 문서가 우선이다.

---

## A. 설치와 로그인

- ☐ A-1. Codex CLI 설치 확인
  ```
  codex --version
  ```
  기대: 버전 번호 출력. 없으면 공식 문서의 설치 방법(npm 등)으로 설치.
- ☐ A-2. Codex 로그인(ChatGPT 계정 또는 API 키) 후 실행 확인
  ```
  codex
  ```
  기대: 대화 화면이 열린다. 끝내려면 종료 명령 또는 Ctrl+C.
- ☐ A-3. Android Studio 터미널(Terminal 탭)에서 프로젝트 루트로 이동해 실행하는지 확인
  ```
  pwd        # 프로젝트 루트(gradlew가 있는 폴더)
  ```

## B. Git·GitHub 준비 (push와 PR의 전제)

- ☐ B-1. git 사용자 정보
  ```
  git config user.name
  git config user.email
  ```
  기대: 둘 다 값이 나온다. 없으면 설정.
- ☐ B-2. 원격 저장소와 기본 브랜치
  ```
  git remote -v
  git branch --show-current
  ```
  기대: `origin`이 `hck2025/Anbu`. 현재 `main`이고 최신인지 `git pull --ff-only`.
- ☐ B-3. push 인증이 이미 되는지(터미널에서 직접)
  ```
  git ls-remote origin HEAD
  ```
  기대: 암호 입력 없이 SHA가 나온다. 묻거나 실패하면 자격 증명(또는 SSH 키)부터 해결.
- ☐ B-4. GitHub CLI 설치·로그인
  ```
  gh --version
  gh auth login
  gh auth status
  ```
  기대: `Logged in to github.com` 및 저장소 접근 권한. (`repo` 범위 필요)
- ☐ B-5. 저장소 지정 확인
  ```
  gh repo view --json nameWithOwner,defaultBranchRef
  ```
  기대: `hck2025/Anbu`, 기본 브랜치 `main`.
- ☐ B-6. GitHub에서 `main` 보호 (웹: Settings → Branches)
  - ☐ PR 없이 `main`에 push 금지(Require a pull request)
  - ☐ force push 금지
  - 이유: 로컬 Codex는 권한이 넓다. 실수해도 서버가 막게 한다.
- ☐ B-7. 라벨 존재 확인(없으면 만들기)
  ```
  gh label list
  ```
  기대: `needs-human`, `needs-decision`, `blocked`가 보인다.

## C. 샌드박스·승인 설정

Codex는 기본적으로 파일 쓰기를 작업 폴더로 제한하고 네트워크를 막을 수 있다. push와 `gh`는 네트워크가 필요하다.

- ☐ C-1. 현재 모드 확인: Codex 화면에서 `/status` (또는 `codex --help`)
  - 확인할 것: 샌드박스(읽기 전용 / 작업 폴더 쓰기 / 전체), 승인 모드, 네트워크 허용 여부
- ☐ C-2. 둘 중 하나를 고른다. **처음에는 방법 1을 권장.**
  - **방법 1(권장) — 승인 방식:** 작업 폴더 쓰기 + 필요할 때 승인 요청(`on-request` 계열). push·`gh` 명령이 막히면 화면에 승인 요청이 뜨고 사람이 허용한다. 안전하지만 가끔 눌러 줘야 한다.
  - **방법 2 — 네트워크 허용:** 작업 폴더 쓰기 샌드박스에서 네트워크를 켠다. 설정 파일은 `~/.codex/config.toml`이고, 키 이름은 버전별로 다르므로 공식 문서의 sandbox 항목을 확인해서 적는다. 승인 팝업이 줄지만 외부 접속이 열린다. B-6(main 보호)을 먼저 끝내고 쓴다.
  - 전체 권한(`danger-full-access` 계열, 승인 없음)은 쓰지 않는다.
- ☐ C-3. 작업 폴더 밖 쓰기가 막혀 있는지 확인(홈 디렉터리 등에 쓰지 못해야 함)
- ☐ C-4. `.git` 쓰기가 막히는 버전이면: 커밋이 거부될 때 승인으로 허용하거나, "커밋은 사람이 한다"로 정하고 PLAYBOOK에 적는다.

## D. 프로젝트 문서 반영

- ☐ D-1. `docs/DEV_PLAYBOOK.md`, `docs/PROGRESS.md`, 이 파일을 저장소에 넣고 커밋(`main`에 직접 push하지 말고 브랜치 → PR)
- ☐ D-2. `AGENTS.md` 맨 위에 추가: "세션 시작 시 `docs/DEV_PLAYBOOK.md`와 `docs/PROGRESS.md`를 읽는다."
- ☐ D-3. JDK 확인: Android Studio의 Gradle JDK와 터미널의 `java -version`이 같은 버전인지
  ```
  java -version
  ./gradlew --version
  ```
- ☐ D-4. 빌드 기준선
  ```
  ./gradlew testDebugUnitTest
  ```
  기대: 통과(WP-07 병합 상태 기준 40개). 실패하면 Codex에게 시키기 전에 원인을 본다.
- ☐ D-5. (Cloud 작업 이전) 병합 안 된 Cloud 작업의 브랜치 받기
  ```
  git fetch origin
  gh pr list --state open
  ```
  Cloud에서만 있고 브랜치에 안 올라간 작업은 7일 안에 `codex cloud diff <TASK_ID>`로 확인 후 `codex cloud apply <TASK_ID>`로 적용.

## E. 파일럿 (Cloud의 WP-00에 해당)

Codex에 입력:
```
AGENTS.md와 docs/DEV_PLAYBOOK.md를 읽으세요. 그리고 브랜치 codex/0-local-pilot을 main에서 만들고, docs/design/README.md가 없으면 만들어 "# 시안 파일 목록"과 docs/design의 파일명 목록을 쓰세요(있으면 건드리지 마세요). 커밋하고 push한 뒤 Draft PR을 만드세요. 제목은 "[WP-00] 로컬 Codex 파일럿". 단계마다 성공/실패를 PASSED/FAILED로 보고하고, 막히면 같은 시도를 반복하지 말고 이유만 보고하세요. main에는 push하지 마세요.
```

결과 판정:

| 항목 | 확인 방법 | 결과 |
|---|---|---|
| 브랜치 생성 | `git branch` | ☐ |
| 커밋 | `git log -1` | ☐ |
| push | `git ls-remote origin codex/0-local-pilot` | ☐ |
| Draft PR | `gh pr list` | ☐ |
| Issue 코멘트·라벨(선택) | `gh pr edit <번호> --add-label needs-human` 후 제거 | ☐ |
| main 변경 없음 | `git log origin/main -1` 이 파일럿 전과 같음 | ☐ |

막힌 단계가 있으면:
- push에서 막힘 → C-2(승인 또는 네트워크) 또는 B-3(인증) 확인
- PR에서 막힘 → B-4(`gh` 로그인)·권한 확인
- 커밋에서 막힘 → C-4

파일럿 PR은 확인 후 **병합하지 않고 닫는다.** 브랜치도 삭제.

## F. 본 작업 시작

- ☐ F-1. 새 기능 브랜치에서 시작. Codex 첫 프롬프트:
  ```
  AGENTS.md, docs/DEV_PLAYBOOK.md, docs/PROGRESS.md를 읽고 PROGRESS.md의 "다음 작업"부터 이어서 진행하세요. 확인 필요 항목(PR 번호, Room·JDK 버전)은 git과 gh로 직접 확인해 채우세요.
  ```
- ☐ F-2. 첫 작업은 WP-06 막힘 해소(PR #15의 브랜치에서 이어 가기)
- ☐ F-3. 한 번 멈추면 PROGRESS.md의 DIGEST만 읽고 판단. 막힘·결정 항목만 Claude에게 가져온다.

## G. 문제가 생겼을 때

| 증상 | 먼저 볼 것 |
|---|---|
| 같은 명령을 계속 재시도한다 | 중단하고 DEV_PLAYBOOK §5(3회 한도)를 다시 읽게 한다 |
| 의도치 않은 파일을 바꿨다 | `git status`, `git diff`로 확인 후 `git restore`(사람이 판단) |
| Gradle 버전·라이브러리를 바꾸려 한다 | 중단. DEV_PLAYBOOK §4-3(버전 변경은 사람 결정) |
| 승인 팝업이 너무 많다 | C-2 방법 2를 검토(단, B-6 이후) |
| Android Studio와 터미널 빌드 결과가 다르다 | D-3(JDK 일치) 확인 |

## H. 끝나고

- ☐ 파일럿 PR 닫기·브랜치 삭제
- ☐ 위 결과(어느 단계가 막혔고 어떻게 풀었는지)를 `PROGRESS.md` "환경과 버전"에 한 줄씩 기록
- ☐ 이 문서를 `docs/archive/`로 이동
