# PROGRESS.md — 안부지킴이

## 최신 DIGEST (2026-11-19 19:50 KST)
- 완료: #27 WP-11 Draft·#28 문서 PR push·생성 완료, 두 PR CI PASSED(아래 실행 SHA/링크). JVM111·lint·두 APK 및 API35 직접 계측13 PASSED. #24/#25 MERGED·#26 CLOSED, G-1/G-1b/G-2 사용자 판정 통과.
- 진행 중/막힘: #27 Draft 유지. connectedDebugAndroidTest FAILED(3회 한도), “알려진 문제”에 #25부터 반복된 증상·후보·직접 runner 우회 결과 기록. 근본 원인 미확정, API37은 사용자 요청 NOT_RUN.
- 결정 필요: D-06 [질문: 실제 SMS 정책] [A: 사람이 확인 후 WP-12 / B: 문자 앱 연동 재설계] [권장: A, 현재 목표 유지]. D-16 [질문: 정정 문자] [A: 미구현 유지 / B: 별도 설계] [권장: A, 추가 발송 방지]. D-18 A 개발 잠정 승인·출시 전 확정 별도.
- 사람이 할 일: #27 → #28 순서 검토·병합. API35 Gradle/UIAutomation·보안 잠금 해제·실기기 화면 확인. JSON 개인정보 발견 없음, 원본 미커밋 보존. 모든 병합은 사람.
- 다음 작업: 두 PR 사람 검토·기기 검증 한계 확인. WP-12는 D-06 해소와 별도 착수 지시 전까지 보류.

## 현재 상태·열린 PR
| 항목 | 상태 | 근거 |
|---|---|---|
| WP-00 | 파일럿 완료, 미병합 | #1 CLOSED·브랜치 보존 |
| WP-01~09·CI | 완료 | #20/#21까지 MERGED |
| CR 문서·CR-02 | 완료 | #22/#23 MERGED |
| WP-10 | 완료 | #25 MERGED, 298b436 |
| CR-01 | 완료 | #24 MERGED, main 0c62085 |
| revert #26 | CLOSED·미병합 | 승인 코멘트로 닫음, 브랜치 보존 |
| WP-11 | [#27 Draft OPEN](https://github.com/hck2025/Anbu/pull/27) | codex/11-actions-autoconfirm, main 0c62085 기준 |
| 현장 결과·지침 | [#28 OPEN](https://github.com/hck2025/Anbu/pull/28) | codex/docs-field-results, 선행 #27, main 기준 |
| WP-12 | 미착수 | D-06 해소 필요, 실제 SMS 금지 |

## 게이트·현장 결과 (2026-11-19)
| 게이트 | 판정 | 근거·한계 |
|---|---|---|
| G-1 | 통과(사용자 판정) | 24시간 이상·배터리 약10% 양호. 측정 방법 미입력 |
| G-1b | 통과(사용자 판정) | 화면 켬/끔·이동·충전 감지 양호. 소스별 개수 JSON 근거 없음 |
| G-2 | 통과(사용자 판정) | DryRun 알람·소리 양호. 밤샘 정시성·Doze 후 따라잡기 JSON 근거 없음 |
- [현장 결과](verification/FIELD_TEST_2026-11-19.md): 로컬 docs/anbu-g1-report.json 읽기 전용 분석, 원본 수정·커밋 없음.
- 이름·전체 번호·기기 식별자 발견 없음. apiLevel35, 기기명/Android 버전 문자열/빌드 SHA/재부팅 여부 미입력.
- JSON의 aliveSince~내보내기 간격은22시간58분28.801초, 공백 배열0건. 사용자24시간 이상 관측과 동일 기간·생존율100%로 단정하지 않음.
- 알림2건 stage2/DryRun, 수신자6행 각1회. 소리/문자 지연10.583/56.217초 및0.077/0.047초.
- 정확도 수치·가방 오탐·배터리 측정 방법·MovementPolicy 초안은 계속 미검증. 사용자 판정으로 WP-11 진행 허용.

## #24 통합·병합 검증
- main 298b436을 CR-01에 통합한 실행120eaee. 양쪽 센싱·사다리 표시/문자열 보존, PROGRESS는 main 채택.
- testDebugUnitTest PASSED(합산94), lintDebug/assembleDebug/assembleDebugAndroidTest PASSED.
- connectedDebugAndroidTest API35 PASSED(10/실패0/오류0). API37은 오류로 사용자 요청에 따라 NOT_RUN.
- 권한9 유지, INTERNET/SEND_SMS/USE_EXACT_ALARM 없음. Room v2/schemas JSON main 대비 diff 없음. logic Android import 없음.
- [CI44490330251](https://github.com/hck2025/Anbu/actions/runs/44490330251) PASSED. 기존 #22/#23 방식인 merge commit으로 #24만 일회 승인 병합.
- 동기화 main 0c620856ceec72b8750d9498dcc1f9a380819da7 앱 소스가 검증 브랜치와 동일함을 diff로 확인했다.
- [통합 XML](verification/cr01/merge-2026-11-19/README.md). 보호 규칙 우회·main 직접 push·force push 없음.

## WP-11 구현·검증
- 소스f5fe9e3: 직접·자동 응답과 DryRun 사다리를 같은 mutex로 직렬화. 비공개 Activity로 불변 알림 액션, 외부 딥링크는 화면 열기만.
- 자동 확인 UNLOCK/이동 단위20, 약한 motion·충전 제외, D-07/보안 잠금 반영. 해결/피드백 중복 방지·수신자 재시도 취소.
- stage2 뒤 응답은 lateAckAt만 기록, 학습·정정 문자 없음. 이전 알림 응답이 새 사다리를 취소하지 않음.
- CheckIn/Home ViewModel 실데이터·plannedSmsAt 남은 시간, 온보딩/설정 DataStore·최대3 보호자·권한 요청 연결.
- testDebugUnitTest PASSED(111), lintDebug/assembleDebug/assembleDebugAndroidTest PASSED.
- 최종 APK 직접 runner13 PASSED(기존10+신규3), 원문 및 명시 변환 XML 보존. Gradle 생성 XML과 구분한다.
- Gradle 계측은0건 및11건/실패1의 빈 failure를 보존, 3회 한도 후 반복 중지. 직접 runner 통과로 Gradle 실패를 감추지 않음.
- 기기 실행: API35 온보딩 필수1·설정 최대3·9시간/5분 저장 확인. 자동 확인 resolution1·학습15분·단계 알람 취소·원래 문자 예정 후 수신자0 확인.
- 원래 예정 시각보다205초 이상 지난 DB에서 smsSentAt/result 없음·수신자0 유지. 실제 SMS 없음.
- 실기기 화면 비교·보안 잠금이 있는 USER_PRESENT 경로·API37은 MANUAL_REQUIRED/NOT_RUN으로 구분한다.
- [WP-11 근거](verification/wp11/README.md), [오류·시도](verification/wp11/RETRY.md). 코드 PR은 app/src·자기 verification만 수정.

### 최신 검증 표

| 항목 | 상태 | 개수·근거 |
|---|---|---|
| 기준선 main | PASSED | #24 앱 소스 동일, JVM94/API35 IT10·CI |
| testDebugUnitTest | PASSED | 111·실패0·오류0, FakeClock 포함 |
| lintDebug | PASSED | 최종 명령 종료0 |
| assembleDebug | PASSED | app/build/outputs/apk/debug/app-debug.apk |
| assembleDebugAndroidTest | PASSED | test APK 생성 |
| connectedDebugAndroidTest | FAILED | 0건/11건 실패1, 3회 후 중지 |
| API35 직접 runner | PASSED | 13개·실패0, 원문+변환 XML |
| API37 | NOT_RUN | 오류로 사용자 제외 요청 |
| #27 CI | PASSED | [44508640144](https://github.com/hck2025/Anbu/actions/runs/44508640144), source2c29fff |
| #28 최초 CI | PASSED | [44508806307](https://github.com/hck2025/Anbu/actions/runs/44508806307), sourcef8a1ef8 |
| 권한·DB·logic | PASSED | 권한9 동일, Room2/JSON 무변경·Android import 없음 |
| API35 실화면·저장 | PASSED | 알림 액션·딥링크·D07 비보안·재시작 복원 |
| 실기기 추가 확인 | MANUAL_REQUIRED | 화면 비교·보안 잠금 경로 |

소스 SHA는 f5fe9e36937928f76232f4ce438af963acc7c725다.
테스트0개·설치 실패·XML0건은 통과로 쓰지 않는다.
최종 AVD는 감지OFF·서비스0·활성 알람0, 합성 QA 설정은 보존했다.
실기기 현장 판정과 API35 AVD의 합성 시험은 별도 근거다.
WP-11 #27은 Gradle 기기 경로 한계 때문에 Draft로 유지한다. 코드·설정은 추가 변경하지 않았다.
Actions는 JVM·lint·assembleDebug만 검증하며 기기 계측은 포함하지 않는다. 문서 상태 후속 커밋의 CI는 PR 본문의 최신 실행을 참조한다.


## 승인·고정 경계
- D-22: 유의미 움직임+저듀티 창 주 수단, 이미 허용된 걸음만 선택 보조. 권한 없이 정상 사용 가능.
- 25Hz/8초/60초·분산/주기성·창10단위는 미검증 가정, MovementPolicy 한 곳. 고주파·위치·GMS 금지.
- 자동 확인20/공백 복구30/대기3·5·10/임계값 공식 유지. stepSum·stepEvidence 이름 유지, 이동 단위 의미.
- D-23: 최대3, 1번 필수, 정규화 중복 금지·삭제 당김. 실패한 수신자만 재시도, 전체 번호 로그 금지.
- D-15: Room v2 유지, 첫 베타 전 destructive migration. WP-11은 DB 스키마·버전·JSON 변경 없음.
- D-02 specialUse, D-03 정확 알람 안내+inexact 폴백, D-04 ALARM_CLOCK 우선, D-05 SEND_SMS_AFTER_WAIT 잠정 유지.
- D-18 A 승인: LOW 무음/DEFAULT 시스템 기본 알림음·진동 없음 잠정 유지. 채널 생성 뒤 앱 변경 불가, 출시 전 최종 확정.
- D-14 target/compile37 유지. 이번 API37 AVD 검증은 사용자 요청으로 제외, 실제 API37 동작의 미확인은 남김.
- min26, Kotlin2.2.10/AGP9.4.1/KSP2.3.9/Gradle9.6.0/Room2.6.1/Compose BOM2026.02.01/daemon Java25 변경 없음.
- 권한9 유지·새 의존성 없음. logic Android import 없음. INTERNET/SEND_SMS/USE_EXACT_ALARM 없음, 모든 gateway DryRun.
- 실제 보호자 정보·비밀·local.properties·IDE 설정 파일 미커밋. 사용자 .idea 두 파일과 원본 JSON 보존.

## 결정 필요·보수적 가정
- D-06 [질문] 실제 SMS 정책 확인 [선택지 A: 사람이 정책 확인 후 WP-12 / B: 문자 앱 연동 재설계] [권장: A, 현재 목표와 맞고 미확인 발송을 막음]. 미결 유지.
- D-16 [질문] 늦은 응답 정정 문자 [선택지 A: 미구현 유지 / B: 별도 승인 뒤 설계] [권장: A, 추가 발송을 승인 없이 만들지 않음]. 미결 유지.
- D-18은 A 승인으로 개발 선택 해소, 출시 최종 설정은 별도. 직접 오디오·강제 음량 변경·추가 FGS 권한 없음.
- [가정] D-06 전 SMS 권한 온보딩은 생략하고 준비 중으로 표시. 선택 걸음/알림+필수 보호자로 실제 단계 수를 표시한다.
- [가정] 홈은 저장된 당일 이동 감지 유무를 표시한다. 이동 단위를 걸음 수로 표시하지 않으며 이벤트 flush 지연이 있을 수 있다.
- [가정] 화면 남은 시간만 보이는 대기 중 프레임 콜백 갱신. DB/판정 폴링·긴 지연 타이머는 없다.
- [가정] 버튼 응답은 활동 시각으로 저장하고 Collector 버퍼와 동기화한다. 값·대기·자동 확인 규칙 변경 없음.

## 다음 작업·사람이 할 일
1. 두 PR 일괄 승인 후 push·생성 완료: #27 Draft, #28 OPEN. 양쪽 본문 “알려진 문제”에 관측/원인 후보/우회 결과를 구분했다.
2. 병합 순서: #27 → #28. 모든 병합은 사람이며 자동 병합하지 않는다.
3. API35 Gradle/UIAutomation 환경·실기기 화면 비교·보안 잠금 해제 경로 확인. API37은 이번 세션 재시도하지 않는다.
4. 원본 JSON 개인정보 발견 없음·미커밋 보존, 보고서만 PR 포함. 기기/빌드/측정 방법·재부팅 상세는 미입력 유지.
5. D-06·D-16은 사람 결정. WP-12는 시작하지 않는다.

## 문서·지침
- [DEV_PLAYBOOK](DEV_PLAYBOOK.md) §12 자율 실행·최종 한 번 승인, §13 공유 문서 단일 PR, §14 #24 일회 병합 기록.
- [G-1 결과](verification/G1_PROCEDURE.md), [G-2 결과](verification/G2_PROCEDURE.md), [현장 보고서](verification/FIELD_TEST_2026-11-19.md).
- 이전 결정 근거·WP별 검증·갱신 전 PROGRESS는 [이력](archive/PROGRESS_HISTORY.md)으로 옮겨 보존했다.
