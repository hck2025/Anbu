# PROGRESS.md — 안부지킴이

## 최신 DIGEST (2026-11-16)
- 완료: main 9581b4a, #20/#21 MERGED, 기준선 testDebugUnitTest·assembleDebug PASSED(JVM 67개). D-22/D-23 설계·지침 정정.
- 진행 중/막힘: 문서 PR #22 OPEN. CR-02 구현·검증 완료(JVM71·API37 IT8), CR-01/WP-10 미착수.
- 결정 필요: 새 권한·버전 결정 없음. D-18은 사용자 승인에 따라 개발 잠정값 허용, 출시 전 확정 필요.
- 사람이 할 일: 문서 → CR-02 → CR-01 → WP-10 순서 병합. 문서 병합 후 WP-10 rebase 요청. CR-01 실기기 확인(G-1b) 후 G-2.
- 다음 작업: CR-02 → CR-01 → WP-10. 구현 상한 3개, WP-11 미착수.

## 현재 상태·PR
| 항목 | 상태 | 근거 |
|---|---|---|
| WP-00 | 파일럿 완료, 미병합 | #1 CLOSED, 브랜치 보존 |
| WP-01~09 | 완료 | #20까지 MERGED |
| CI | 완료 | #21 MERGED |
| 문서·지침 | #22 OPEN | codex/docs-cr-design, main 기준 |
| CR-02 | 구현·검증 완료, PR 작성 중 | codex/cr2-multi-guardian, 선행 #22 |
| CR-01 | 미착수 | codex/cr1-motion-sensing 예정 |
| WP-10 | 미착수 | codex/10-deadline-ladder, 문서 PR 위 예정 |
| G-1 | 조건부 통과(사용자 판정) | 기본 센서 인식 양호, 24시간·재부팅 상세 미입력 |
| G-1b | MANUAL_REQUIRED | CR-01 병합 후 새 센싱 경로 실기기 확인 |
| G-2 | MANUAL_REQUIRED | G-1b 확인 후 시작, 밤샘 |
| WP-11/12 | 미착수 | WP-12는 D-06 해소 필요 |

## 승인·고정 경계
- 이번 사용자 프롬프트(2026-11-16)가 CR 방향·G-1 게이트 변경 승인 근거다.
- D-22 승인: SIGNIFICANT_MOTION + 가속도계 저듀티 창 주 수단, 걸음은 이미 허용된 경우만 선택 보조.
- 가속도계 상시 폴링·고주파 권한 금지. 서비스 생존 중만, Clock 주입·순수 분류.
- 25Hz/8초 창/60초 시작 간격, 분산·주기성·환산 10단위/창은 미검증 가정. MovementPolicy 한 곳.
- 자동 확인 20, 공백 복구 30, 대기 3/5/10·임계값 공식 값은 유지. 단발 motion·충전은 자동 확인 불가.
- stepSum/stepEvidence 컬럼 이름 유지, 의미는 이동 단위. 사망 중 소급은 허용된 STEP_COUNTER만.
- D-23 승인: 보호자 최대3, 1 필수·2/3 선택, 정규화 중복 금지·삭제당김, 기존1 키 보존.
- 수신자별 결과/실패만 재시도. 첫 기록 WP에서 테이블 도입 승인(D-15, JSON/IT 갱신). 실제 SMS 금지.
- D-02 specialUse 잠정, D-03 SCHEDULE_EXACT_ALARM+안내+inexact 폴백 잠정, USE_EXACT_ALARM 금지.
- D-18 개발 잠정 채널 정책은 이번 사용자 승인. 소리/중요도는 생성 후 앱 변경 불가, 출시 전 확정.
- D-14 승인: targetSdk37 유지, API37 G-1b/G-2 실측, 출시 전 원스토어 사람 확인.
- D-06(SMS 정책), D-16(정정 문자)은 미결 유지. 승인 밖 권한·도구·새 의존성 변경 시 §4-3 중단.
- min26/target37/compile37, Kotlin2.2.10/AGP9.4.1/KSP2.3.9/Gradle9.6.0/Room2.6.1/Compose BOM2026.02.01 유지.
- JVM daemon Java25. logic/ Android import 금지. INTERNET/SEND_SMS 없음, 비밀·실제 보호자 정보 커밋 금지.
- 기존 D-11/19/20/21 및 UI/번호 규칙은 설계 문서·이력 유지.

## 이번 검증
- 기준선 testDebugUnitTest·assembleDebug PASSED(UP-TO-DATE), XML 67개/실패0/오류0.
- 문서 PR lintDebug·assembleDebugAndroidTest PASSED. connectedDebugAndroidTest FAILED: 두 AVD UNAUTHORIZED, No online devices found.
- 기존 AVD만 실행(Pixel_10/API37, Pixel_9/API35 예정), 이미지 다운로드/생성 없음.
- 권한 집합 및 XML·화면 근거는 각 구현 PR에서 기록. 실제 실행하지 않은 것은 통과로 쓰지 않음.
- 사람 IDE 설정 .idea 두 파일은 미커밋 유지. local.properties·키·홈 설정 미열람.
- [센싱 수단 비교](CR_SENSOR_COMPARISON.md), [G-1 절차](verification/G1_PROCEDURE.md), 과거 [이력](archive/PROGRESS_HISTORY.md).

## 결정 필요·미확인
- 센싱 정확도·배터리·가방 오탐·Doze 창 전달은 미검증, G-1b 사람 판정. 수치 합격선 임의 추가 없음.
- D-03 안내 문구는 기존 짧은 지연 안내 제안, WP-10 정책에 개발 잠정 적용 가능(사용자 승인).
- D-18 개발 잠정: LOW 무음/DEFAULT 시스템 기본 알림음, 진동 없음 2채널. 출시 전 확정 필요.
- Doze allowWhileIdle 앱당9분 제한: 짧은 사다리 지연 시 기존 절대시각/reconcile 유지, planned/actual 기록.
- API37 직접 오디오와 시스템 채널 소리 구분. 직접 재생·음량 강제 변경·추가 FGS 권한 도입 없음.
- G-1 24시간·재부팅 상세 미입력. 조건부 통과는 사용자 판정이며 자동/실측 PASSED로 바꾸지 않음.
- 공식 문서 접근 실패는 [비교표](CR_SENSOR_COMPARISON.md)에 NOT_RUN 표시.

## 다음 작업·사람이 할 일
1. 문서 PR 생성 후 CR-02 → CR-01 → WP-10 순서로 구현, 겹치는 PR은 선행 번호 명시.
2. 사람 병합: 문서 → CR-02 → CR-01 → WP-10. 문서 병합 후 WP-10 rebase 요청.
3. CR-01 병합 후 실기기 새 경로 확인(G-1b). G-1b 뒤에만 G-2 시작.
4. WP-10 구현은 G-1b 전 가능. WP-11은 이번 세션 시작하지 않음.

## CR-02 검증
- testDebugUnitTest/lintDebug/assembleDebug/assembleDebugAndroidTest PASSED, JVM71/실패0/오류0.
- connectedDebugAndroidTest PASSED(API37 IT8). API35는 온라인 연결 불가 MANUAL_REQUIRED.
- 실제 온보딩 보호자 추가·글꼴1.5·스크롤 확인, 구성 변경 슬롯 손실을 saveable로 1회 수정 후 2번 슬롯 보존 확인.
- 권한 집합 main과 동일8개, INTERNET/SEND_SMS 없음, logic Android import 없음. XML/화면 verification/cr02.
