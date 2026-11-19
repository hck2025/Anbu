# WP-10 기기 실행 한계 (2026-11-18)

- adb 진단 전체와 이번 세션 1회 서버 재시작은 PR #24의 `docs/verification/cr01/RETRY.md`에 있다. adb 37.0.1, SDK platform-tools 경로 1개. 서버 재시작은 다른 adb 사용 도구에 영향을 줄 수 있다.
- WP-10에서는 서버 재시작·AVD 초기화/삭제·키 조작·이미지 다운로드·설치 방식 변경으로 복구를 반복하지 않았다.
- 첫 두 기기 Gradle 실행: API 37 XML 10건, API 35 0건. API 35 online 재확인 후 기기 단독 지정 실행은 10건 통과했다.
- 최종 커밋 `f2241cf` 재검증: API 37 단독 실행 10건 통과, API 35 단독 실행은 BUILD SUCCESSFUL이어도 XML 0건. **후자는 FAILED로 기록하며 테스트 통과가 아니다.**
- 대체 검증: API 35가 device인 상태에서 최종 앱/계측 APK 설치 각각 Success → AndroidJUnitRunner 직접 실행, 10건 모두 status code 0 및 OK (10 tests). 앱 코드는 바꾸지 않았다. Gradle 실행 한계를 숨기지 않는다.
- `connected/GRADLE-api35-zero-tests.xml`은 실패 근거이고, `api35-instrumentation.txt`는 직접 실행 원문이다. `connected/TEST-api35-direct.xml`은 원문의 class/test별 종료 status code 0을 JUnit 형식으로 변환한 것이며 Gradle 생성 XML이 아니다.

## 오류 핵심 출력

오류 출력은 다음 5줄이 전부이므로 없는 20줄을 만들어 채우지 않았다. 이 밖의 정상 Gradle task 나열은 생략했다.

```text
Failed to uninstall package com.kghc4232.anbu. Output:
 Error Output: adb.exe: device 'emulator-5556' not found
Failed to uninstall package com.kghc4232.anbu.test. Output:
 Error Output: adb.exe: device 'emulator-5556' not found
BUILD SUCCESSFUL in 32s
```

최종 실패 XML은 `tests="0" failures="0" errors="0"`이고 실행 시각은 `2026-11-18T08:14:36`이다. Gradle 완료 코드만으로 기기 테스트를 판정할 수 없다. 원인 후보는 API 35 transport의 간헐적 소실/UTP 실행 한계이며 확정 진단은 아니다.

## 사람에게 남기는 일

- 두 AVD가 device 상태인지 확인하고 Android Studio/다른 adb 사용 도구와 서버를 공유한다는 점을 유의한다. 이번에는 API 37·35 모두 직접 UI와 계측이 실행됐지만 간헐 연결 소실은 남아 있다.
- 필요하면 API 35 Gradle runner 재현·진단을 별도 수행한다. 직접 runner 통과와 Gradle 0건 실패를 합쳐서 PASSED로 표시하지 않는다.
- 실기기·API 36·장시간 무활동 마감 자연 발화·시간 변경·Doze·배터리·소리 실제 청취·G-1b/G-2는 MANUAL_REQUIRED.
