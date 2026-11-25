# 제출 변형과 공통 동결

D-24/D-25/D-27에 따라 두 변형을 `common-freeze-v1`의 동일 커밋에서 분기한다. 공통 PR-B는 `codex/common-completion` → `main`이며 merge commit으로 병합한다. 태그는 PR-B 브랜치 끝 커밋을 가리킨다.

| 브랜치 / variant | 연락 동작 | versionName / versionCode | 제출 순서 |
|---|---|---|---|
| main / common | 응답 없으면 보호자별 문자 앱 전환 알림. 사용자가 직접 전송, 앱은 전송 결과를 알 수 없음 | 1.0.0 / 1 | 공통 개발 기준, 제출 대상 아님 |
| release/send-sms / send-sms | 별도 변형 구현 후 권한 허용 시 응답 없는 경우 자동 발송 | 1.0.0 / 1 | 1순위 |
| release/sendto / sendto | 문자 앱에 번호·본문을 채움. 사용자가 직접 전송, 앱은 전송 결과를 알 수 없음 | 1.0.0 / 2 | 1순위 반려 시 즉시 제출 |

값의 단일 원천은 `app/variant.properties`다. versionCode의 원스토어 정책 적합성은 미확인이며 사람이 제출 전 확인한다. 공통 동결은 두 변형의 구현·서명·심사 완료를 뜻하지 않는다.

`release/sendto`에서 `release/send-sms`로의 전환은 기능·보안 보강 후 추가 심사로 진행한다. 문자 앱 전환 게이트웨이 KDoc와 변형별 심사 메모에도 같은 방침을 유지한다.

## 공통 수정과 안전 경계

동결 후 공통 수정은 main 기준 브랜치 → PR → main 병합 후 두 release 브랜치에서 `git merge origin/main`으로 가져온다. release에서 공통 파일을 직접 수정하거나 release를 main·서로에게 병합하지 않는다. release 브랜치용 PR·삭제·rebase·force push를 하지 않는다.

변형 수정 허용 파일은 [목록](BRANCH_SPECIFIC_FILES.md)에 제한한다. main과 문자 앱 전환 브랜치의 앱 소스에는 자동 발송 코드·권한·설명·테스트를 넣지 않는다. `checkVariant`로 소스·병합 매니페스트·의존 AAR·릴리스 APK를 확인한다.

모든 debug·테스트·CI는 실제 문자를 보내지 않는다. 기본 게이트웨이는 DryRun이며 공통 debug의 문자 앱 전환 스위치도 자동 발송을 하지 않는다. 스프린트 §S2-A B의 debug 실제 발송 시험은 AGENTS.md §5와 충돌하므로 수행하지 않는다. 실제 수신 확인은 사람이 자동 발송 변형의 릴리스 APK에서만 본인 번호로 수행한다.

## 로컬 릴리스 산출

`gradlew.bat assembleRelease checkVariant exportReleaseArtifact`를 실행한다. 기존 로컬 `keystore.properties`가 있을 때만 Gradle이 서명을 적용한다. 키 파일·비밀번호를 출력·커밋하지 않으며 없으면 서명 없는 릴리스다. 서명 APK와 SHA-256은 git에서 제외된 `release-out/`에 저장한다. 키 생성·수정은 이 단계 범위가 아니다.

R8은 활성화한다. Room·Compose의 의존 AAR consumer 규칙을 사용하며 앱 전용 규칙은 Room 생성 DB 진입점에 제한한다. 서명·기기 설치가 가능할 때 릴리스의 화면 진입과 DB 사용을 스모크 확인한다.
