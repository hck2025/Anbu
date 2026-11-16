# PROGRESS.md — 안부지킴이

현재 진입점. 지난 결정 근거·WP별 검증·이전 DIGEST는 [이력](archive/PROGRESS_HISTORY.md)에 보존한다.

## 최신 DIGEST (2026-10-16 20:24 KST)

- 완료: #20 MERGED 확인·main 기준선 JVM 67개/앱 APK PASSED. CI [PR #21](https://github.com/hck2025/Anbu/pull/21), 로컬 YAML·testDebugUnitTest·lintDebug·assembleDebug 및 최초 Actions 실행 PASSED. WP-10 사전 점검 완료.
- 진행 중/막힘: G-1 MANUAL_REQUIRED, WP-10 코드 미착수. 후속 문서 커밋 CI는 PR 검사에서 확인. 자동 병합 없음.
- 결정 필요: 1 안내 [A: 짧은 지연 안내+설정 버튼/B: 상세 설명] 권장 A(이해·행동 용이). 2 D-18 [A: 무음/소리 2채널/B: 1채널+무음 제어] 권장 A(설정 구분). 3 G-2 지연 [A: 실측 후 사람 판정/B: 착수 전 수치 승인] 권장 A(문서에 수치 없음). 상세 질문은 아래 1~3번.
- 사람이 할 일: CI PR 검토·병합, 1~3번 검토, API 37 포함 실기기 G-1 시험 후 PASSED/FAILED와 근거 기록.
- 다음 작업: G-1 PASSED 기록 확인 후 WP-10 착수 검토. 이번 세션은 CI·읽기 전용 사전 점검에서 종료.

## 현재 상태

| WP | 상태 | PR/근거 |
|---|---|---|
| WP-00 | 파일럿 완료, 병합 안 함 | #1 CLOSED, 브랜치 보존 |
| WP-01/02 | 완료 | #2/#4/#7, 아이콘 사람 작업 |
| WP-03/04 | 완료 | #10/#11/#14 MERGED |
| WP-05/06/07 | 완료 | #18/#15/#6 MERGED |
| WP-08/09 | 완료 | #19/#20 MERGED |
| CI | 구현·로컬 검증 완료 | #21 OPEN, 최초 CI PASSED |
| G-1 | MANUAL_REQUIRED | 실기기 24시간, PASSED 기록 없음 |
| WP-10 | 코드 미착수 | G-1 PASSED 전 금지, 사전 문서 점검만 |
| G-2 / WP-11/12 | 대기 | 밤샘 시험·D-06 등 선행 필요 |

## 열린 PR·기준점

- 최신 main `0a0d523`(PR #20 merge). git fetch 후 main fast-forward, codex/ci-android 생성.
- `gh pr view 20`: MERGED, mergedAt=2026-10-16T11:04:15Z, mergeable UNKNOWN(병합된 PR).
- 열린 PR: [#21 Android CI·WP-10 사전 점검](https://github.com/hck2025/Anbu/pull/21). main 직접 push/자동 merge 없음.
- 사람의 .idea/deploymentTargetSelector.xml·.idea/gradle.xml 변경 유지, 미커밋.
- local.properties·키·홈 설정은 읽거나 커밋하지 않음.

## 이번 검증·APK

- 기준선 `gradlew.bat testDebugUnitTest assembleDebug`: PASSED(UP-TO-DATE). XML 67개, 실패/오류 0.
- CI 동등 명령 `gradlew.bat --no-daemon testDebugUnitTest lintDebug assembleDebug`: PASSED.
- YAML: PASSED — 로컬 PyYAML 6.0.3 파싱, 이벤트·권한·40자리 SHA·Java/cache·명령·실패 artifact 확인.
- APK: `app/build/outputs/apk/debug/app-debug.apk` (13,838,451 bytes). 설치는 G-1 절차 참조.
- 실제 Actions: [38892574414](https://github.com/hck2025/Anbu/actions/runs/38892574414) PASSED(SHA 6324a1b), 3개 Gradle 작업 실행 확인, Java 25.0.4+1/Gradle 9.6.0, wrapper·의존성 cache 저장 확인.
- 후속 문서 커밋의 재실행은 PR 검사 참조(위 실행의 통과를 후속 SHA 통과로 간주하지 않음). main push는 미병합으로 NOT_RUN, 실패 artifact 경로는 성공 실행이라 미실행.
- 이번 계측·에뮬레이터: NOT_RUN(요청 범위 제외). G-1·실기기·제조사 절전: MANUAL_REQUIRED.
- 과거 WP-09 검증: [XML/JSON/화면](verification/wp09/README.md). API 37·35 단기 확인은 G-1 대체 아님.

## 환경·고정 버전

- 패키지 com.kghc4232.anbu. minSdk 26 / targetSdk 37 / compileSdk 37.
- Kotlin 2.2.10, AGP 9.4.1, KSP 2.3.9, Gradle 9.6.0, Room 2.6.1, Compose BOM 2026.02.01.
- daemon 기준 Java 25(gradle/gradle-daemon-jvm.properties). CI도 Temurin 25 사용.
- 로컬 셸/launcher/daemon JDK 구분은 이력 참조. SDK·도구·라이브러리·의존성 변경 없음.

## 확정·잠정 결정

- D-01 minSdk 26 잠정. D-02 specialUse+용도 property 잠정, 기존 정책 교체 지점 유지.
- D-03 잠정: SCHEDULE_EXACT_ALARM + 안내 + 부정확 폴백. 구현 시 정책 한 곳에 집중.
- D-09 승인: 대기 3/5/10분. D-11 승인: Room androidTest, Robolectric 없음.
- D-14 승인 A: targetSdk 37 유지, API 37 G-1/G-2 검증·출시 전 원스토어 사람 확인, 문제 시 36 재검토 가능.
- D-15 첫 베타 전 destructive migration. D-17 홈 한 줄 헤더, 홈 ON/OFF만 HTML 우선.
- D-19 DAO 쓰기 Long/Int 승인. D-20 room.generateKotlin=true 잠정(Room 상향 시 재검토).
- D-21 병합 매니페스트 기준 권한 확인, INTERNET 없음. D-06/D-16/D-18 기존 미결.
- 시스템 폰트·Theme, 번호 ASCII 10~11자리, dayKey 현지 epoch day 등 기존 규칙은 이력·설계 참조.

## WP-10 문서 확정 (읽기 전용)

- 근거·공식 링크·권한 비교 상세: [WP-10 사전 점검](verification/WP10_PREFLIGHT.md). 설계 본문/값 변경 없음.
- D-03 거부 시 setAndAllowWhileIdle 폴백·지연 기록은 이미 잠정 방침. 폴백 여부를 새 질문으로 올리지 않음.
- D-04 기본 ALARM_CLOCK: DryRun 단계 setAlarmClock, 소리 exact/inexact allowWhileIdle. 상태바 아이콘 가능.
- 대기 3/5/10분·소리 절반(1.5/2.5/5분)·저장된 절대 시각·reconcile 순서 유지. 타이머 우회 없음.
- Doze 앱당 9분 제한은 두 allowWhileIdle API에 해당. 소리→DryRun 간격은 1.5/2.5/5분으로 모두 그보다 짧음.
- ALARM_CLOCK 기본의 DryRun 예약을 동일 9분 제한으로 단정하지 않음. 앞선 마감과 소리 경합·권한 거부 폴백은 지연 가능.
- 늦으면 기존 reconcile로 지난 단계를 순서대로 실행하고 planned/actual 지연 기록. 새 대기 시간이나 허용 지연 수치는 만들지 않음.
- D-05 알림 차단 기본 SEND_SMS_AFTER_WAIT 유지하되 WP-10은 DryRun만. 실제 SMS 금지.
- D-18 채널 생성 후 앱은 소리·중요도 동작 변경 불가(이름/설명 제외), 사용자가 시스템 설정에서 변경.
- API 37 앱 직접 오디오: 보이는 Activity 또는 non-short FGS, 배경 target37은 WIU 역량 추가 필요.
- 정확 알람 허용+USAGE_ALARM은 추가 WIU 요건 면제 조건이며 FGS/시작 제한 전체 면제가 아님.
- 설계는 시스템 채널 알림 경로. 직접 재생 요건을 채널에 그대로 적용하거나 채널 소리가 항상 난다고 단정하지 않음.
- API 37 서비스 부재·권한 거부·알림 차단·Doze·부팅 후 복귀 조합의 소리는 G-2 MANUAL_REQUIRED.
- 권한 후보: SCHEDULE_EXACT_ALARM만 WP-10 신규 승인 목록 안. 아직 manifest에 없음, 이번 추가 없음.
- USE_EXACT_ALARM·VIBRATE·FGS_MEDIA_PLAYBACK·MODIFY_AUDIO_SETTINGS는 목록 밖. 필요 시 §4-3 중단/승인.
- USE_FULL_SCREEN_INTENT·실제 SEND_SMS·INTERNET은 WP-10에서 추가하지 않음. 기존 권한은 재추가 불필요.

## 결정 필요·사람이 해야 하는 일

1. **D-03 안내 문구** [질문] 권한 거부 시 지연 안내와 설정 이동 문구는? [선택지 A: “정확한 알람 권한이 꺼져 있어요. 안부 확인 알림이 늦을 수 있어요.” + “알람 설정 열기” / B: 별도 상세 설명 화면 문구를 사람이 지정] [권장: A, 지연을 알리고 바로 설정으로 이동 가능]. 폴백 정책 자체는 문서 확정이며 다시 묻지 않음. 문구는 제안·미구현.
2. **D-18 채널 구성** [질문] 무음/소리 단계 채널은? [선택지 A: “안부 확인(무음)” LOW 무음·진동 없음 + “안부 확인(소리)” DEFAULT 시스템 기본 알림음·진동 없음의 2채널 / B: DEFAULT 1채널 + 무음 단계 silent 제어] [권장: A, 사용자 설정·단계 동작 구분 용이]. 표시 이름·기본 음원·중요도를 포함한 제안이며 미승인·미구현. 생성 후 앱이 동작을 바꿀 수 없음.
3. **Doze/API 37 G-2 판정** [질문] 소리가 늦어 DryRun 시점과 합쳐지거나 권한 거부로 지연될 때 합격 기준은? [선택지 A: 기존 일정/reconcile을 유지하고 API 37 실제 청취·지연 기록으로 사람 판정 / B: 구현 전 사람이 허용 지연·응답 여유 기준을 별도 승인] [권장: A, 문서에 없는 수치를 임의 추가하지 않음]. 알람 방식·시간 값을 다시 묻는 항목이 아니라 미정 시험 판정 기준임.
- 기존 G-1 수치 기준도 문서에 없음. 실측/동작 기준으로 사람 판정 또는 별도 기준 승인 필요([절차](verification/G1_PROCEDURE.md)).
- D-06(원스토어 SMS), D-16(정정 문자)은 기존 미결 유지. 새 권한·직접 오디오·FGS 변경 필요 시 별도 승인.
- G-1 결과 링크 없음 / 상태 MANUAL_REQUIRED. **PASSED 기록 전 WP-10 코드 구현 금지.**
- 사람이 API 37 포함 실기기 24시간·재부팅 1회·절전·최적화·제조사 시험 후 결과·판정을 여기에 기록한다.

## 다음 작업

1. CI PR 검토·병합(사람). 실패하면 원인 확인, 버전 문제는 임의 변경 없이 §4-3 중단.
2. G-1 실기기 시험 결과와 PASSED/FAILED 판정을 기록한다. 합성 시나리오를 실제 24시간 자료로 쓰지 않는다.
3. 위 1~3번을 검토하고 G-1 PASSED가 기록된 뒤 WP-10 착수를 검토한다. 이번 세션은 CI·사전 점검까지만.
