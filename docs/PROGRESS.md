# PROGRESS.md — 안부지킴이

현재 작업의 진입점이다. 과거 상세 기록은 [이력](archive/PROGRESS_HISTORY.md)에 원문 전체를 보존했다.

## 최신 DIGEST (2026-10-16 19:52 KST)

- 완료: WP-09 구현·G-1 절차서·진행 문서 정리([PR #20](https://github.com/hck2025/Anbu/pull/20)). JVM 67개, lint·앱/계측 APK, API 37·35 계측 각 8개 PASSED.
- 진행 중/막힘: WP-09 검토 대기. G-1 실기기 24시간 시험은 MANUAL_REQUIRED. 자동 병합·WP-10 착수 없음.
- 결정 필요: [질문] G-1 수치 합격선이 문서에 없음 [선택지 A: 기존 동작 기준·실측으로 사람 판정 / B: 별도 수치 기준 승인] [권장: A, 임의 수치를 추가하지 않음]. 기존 D-06/D-16/D-18 미결 유지.
- 사람이 할 일: WP-09 PR 검토·병합, G-1 절차에 따라 API 37 포함 실기기·제조사 절전 시험 후 결과·판정을 기록.
- 다음 작업: G-1 결과를 PROGRESS.md에 기록하고 통과 확인 후 WP-10. 이번 세션은 WP-09에서 종료.

## 현재 상태

| WP | 상태 | PR/근거 |
|---|---|---|
| WP-00 | 파일럿 완료, 병합 안 함 | #1 CLOSED, 브랜치 보존 |
| WP-01/02 | 완료 | #2/#4/#7, 아이콘 사람 작업 |
| WP-03 | 완료 | #10/#11 MERGED |
| WP-04 | 완료 | #14 MERGED |
| WP-05 | 완료 | #18 MERGED |
| WP-06 | 완료 | #15 MERGED |
| WP-07 | 완료 | #6 MERGED |
| WP-08 | 완료 | #19 MERGED |
| WP-09 | 구현·자동 검증 완료, 검토 대기 | #20 OPEN, codex/9-heartbeat-recovery |
| G-1 | MANUAL_REQUIRED | 실기기 24시간 생존 시험 |
| WP-10 | 미착수, G-1 통과 대기 | 마감 알람·DryRun 사다리 |
| G-2 | 미착수 | WP-10 후 밤샘 시험 |
| WP-11/12 | 미착수 | G-2 및 D-06 등 선행 필요 |

## 열린 PR·기준점

- main `0f2c6cd`에서 WP-09 브랜치를 생성했다. main에 직접 push하지 않는다.
- 작업 0: git fetch 및 main 최신 확인. PR #17/#18/#19 모두 MERGED.
- 세 PR의 mergeable/mergeStateStatus는 UNKNOWN(병합된 PR). 병합 전 충돌 PR 없음.
- #17 D-14·운영 문서, #18 설정, #19 수집 서비스 병합 확인 후 WP-09 시작.
- 현재 열린 PR: [#20 WP-09](https://github.com/hck2025/Anbu/pull/20). 생성 전 gh pr list는 열린 PR 0개였다.

## 환경·고정 버전

- 패키지 `com.kghc4232.anbu`, 기본 브랜치 main.
- minSdk 26 / targetSdk 37 / compileSdk 37. 이번 세션 변경 없음.
- Kotlin 2.2.10, AGP 9.4.1, KSP 2.3.9, Gradle 9.6.0.
- Compose BOM 2026.02.01, Room 2.6.1(version catalog). 의존성/DB 버전 변경 없음.
- JDK: 셸 Temurin 21.0.9+10, 상승 Gradle launcher 17.0.17+10, daemon Java 25.
- JDK 구분·확인 근거는 [기존 환경 기록](archive/PROGRESS_HISTORY.md)에 보존.
- 이번 AVD: 기존 Pixel_10 API 37/Android 17, Pixel_9 API 35/Android 15.
- AVD/시스템 이미지 생성·다운로드 없음. 실제 기기·API 36 미시험.

## 확정·잠정 결정

- D-01 minSdk 26 잠정. 임의 SDK/도구 버전 변경 금지.
- D-02 잠정: specialUse + 용도 property. 기존 CollectorServicePolicy로 교체 지점 집중.
- D-03 잠정: SCHEDULE_EXACT_ALARM + 안내 + 부정확 알람 폴백. 실제 구현은 WP-10.
- D-09 승인: 대기 3/5/10분. 자동 확인·발송 조건은 임의 변경 금지.
- D-11 승인: Room은 androidTest, 로컬 실행 가능하면 직접 실행. Robolectric 도입 없음.
- D-14 승인 A: targetSdk 37 유지. 이후 문제가 있으면 36 하향 재검토 가능.
- D-14 조건: WP-08 이후 서비스·알람·소리는 API 37 G-1/G-2 검증. 출시 전 원스토어 요건은 사람이 확인.
- D-15 승인: 첫 베타 전 destructive migration 유지, 제거 시점 별도 검토.
- D-17 승인: 홈 통계 카드 한 줄 헤더 아래 값. 홈 ON/OFF만 HTML 우선.
- D-19 승인: DAO 삽입/Upsert Long, 수정/삭제 Int(PR #15, 설계 동기화 #16 MERGED).
- D-20 잠정: Room KSP room.generateKotlin=true, Room 상향 시 재검토.
- D-21 승인: 라이브러리 유입 권한도 병합 매니페스트 기준, INTERNET 없어야 함.
- D-06(SEND_SMS 원스토어), D-16(정정 문자), D-18(소리 채널)은 기존 미결.
- 시안: 본인 확인·온보딩은 가이드 텍스트 우선. 시스템 폰트·Theme 토큰 사용.
- 번호 검증은 정규화 후 ASCII 10~11자리의 기존 Issue 지정 구현 유지.
- dayKey는 현지 epoch day. 임계값은 가중 평균 clamp 후 roundToInt.
- percentile 빈 목록/범위 밖 p는 IllegalArgumentException. 수면 시작=종료는 수면 0분.

## WP-09 검증·구현 범위

- 상세·XML·JSON·화면: [WP-09 검증](verification/wp09/README.md). 코드 커밋 cd8c417(fd5dbff 포함).
- testDebugUnitTest PASSED: 67개, 실패/오류/건너뜀 0. FakeClock 복구 9개·버퍼 회귀 1개 추가.
- lintDebug PASSED(오류 0/경고 30), assembleDebug PASSED, assembleDebugAndroidTest PASSED.
- connectedDebugAndroidTest PASSED: API 37·35 각각 8개, IT-01/02 포함, 실패/오류/건너뜀 0.
- release 컴파일·매니페스트 PASSED. debug 진단/INTERNET/SEND_SMS 없음.
- WorkManager 15분 안전망, 관측 40분 초과 공백, 활동 증거별 리셋/유지, 시계 역행 연결.
- 부팅 goAsync는 8초 이내 작업 등록만 대기. Worker에서 DB·한 번 센서 읽기 수행.
- 살아 있는 서비스는 Worker에서 버퍼 flush. 시작·중지 경합과 복구는 Mutex로 직렬화.
- 서비스 부재 Worker는 마지막 관측을 계속 갱신해 공백을 숨기지 않는다(설계 §5-3 기준).
- 백그라운드 FGS 시작 없음. 조용한 일일 안내 알림·보이는 앱 재진입으로 재개한다.
- 두 API의 실제 reboot 후 BOOT SUCCEEDED/WAITING, 사용자 복귀 전 FGS 없음·복귀 후 재개 확인.
- API 37 am kill은 FGS PID를 남김. 별도 kill -9로 실제 종료 후 Job 프로세스 복귀·FGS 부재 확인.
- force-stop은 stopped 상태와 명시적 사용자 복귀를 구분했다. 자동 회복을 기대하지 않는다.
- 두 API 강제 Doze 진입 확인. API 37 Job은 idle 중 bind 취소·unforce 후 완료.
- API 37 합성 41분 공백의 실제 DB reason=0/증거=-1/recoveredAs=2 확인. 장시간 실측 아님.
- 승인 RECEIVE_BOOT_COMPLETED만 명시(이미 라이브러리로 유입). 병합 권한 집합 추가 없음.
- 정확 알람·권한 안내/폴백·마감 재예약·사다리·실제 SMS는 구현하지 않음(WP-10 이후).
- 단일 센서 읽기 3초 제한은 문서에 없는 구현 선택. 미수신은 기존 증거 없음 정책 적용.
- 실제 40분 초과 종료/Doze·FULL 센서·API 36·실기기·제조사 절전·G-1/G-2 MANUAL_REQUIRED.
- 기존 WP별 상세 검증·D-14 근거·WP-06 막힘은 [이력](archive/PROGRESS_HISTORY.md)으로 이동.
- 이번 재시도: [핵심 오류와 수정](verification/wp09/RETRY_LOG.md). 새 재부팅 테스트 기대값 1회 정정 후 통과.
- UI helper의 출력 철자/인코딩 오판을 정정했으며 중간 실패·빈 파일은 통과 근거에서 제외.
- IDE 설정 두 파일은 사람 변경 그대로 유지, local.properties 등 비밀 파일 미열람·미커밋.

## 결정 필요·사람이 해야 하는 일

- G-1 수치 합격선은 원문에 없다. 위 DIGEST의 A/B를 참고해 실측을 검토하고 사람 판정 기록.
- 기존 D-06/D-16/D-18의 미결 범위는 구현하지 않는다. 이번 WP-09를 막는 새 권한·버전 결정 없음.
- [G-1 절차서](verification/G1_PROCEDURE.md): 설치·알림/배터리 설정·24시간 행동·로컬 내보내기·기록 양식.
- API 37 포함 실기기에서 24시간 정상 사용, 재부팅 1회, 절전·배터리 최적화·제조사 차이를 시험한다.
- 실제 SMS는 시험에서도 발송하지 않는다. 합성 버튼은 G-1 중 누르지 않는다.
- G-1 실행 결과 링크: 없음. 판정: MANUAL_REQUIRED. 사람 확인 전 PASSED로 바꾸지 않는다.
- 출시 전 원스토어 targetSdk·specialUse·SMS 정책 확인. D-14 공식 근거 상세는 이력 참조.

## 다음 작업

1. WP-09 PR을 사람이 검토·병합한다. 자동 병합하지 않는다.
2. 실기기 G-1을 수행하고 기기/API·24시간 기록·관측값·사람 판정을 여기에 기록한다.
3. G-1 통과 기록 후에만 WP-10을 시작한다. 이번 세션은 WP-09에서 종료한다.
4. WP-10은 D-03 잠정 방침을 한 곳의 정책으로 모으고 API 37 G-2까지 검증한다.
