# WP-11 — 알림 응답·자동 확인·화면 저장 연결

## 실행 기준

- base: main `0c620856ceec72b8750d9498dcc1f9a380819da7` (#24/#25 병합 후).
- 최종 코드: `f5fe9e36937928f76232f4ce438af963acc7c725`. 이 뒤에는 검증 자료만 커밋한다.
- debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
- APK SHA-256: `B4F8E8B4DF999DFBE6B43C1D156150FB30E9DC110E1D72B09BB3A6CDA33D16B3`.
- 실행일: 2026-11-19 KST. 대상: `emulator-5554`, Pixel_9 AVD, **API 35**.
- API 37은 AVD 오류로 사용자 요청에 따라 **NOT_RUN**. 추가 복구·초기화·다운로드 없음.

## 검증 결과

| 항목 | 상태 | 근거 |
|---|---|---|
| testDebugUnitTest | PASSED | [JVM XML](jvm), 111개·실패0·오류0 (main 기준선94개) |
| lintDebug | PASSED | [최종 로컬 명령](local-build.txt), 종료0 |
| assembleDebug | PASSED | 동일 명령, debug APK 생성 |
| assembleDebugAndroidTest | PASSED | 동일 명령, test APK 생성 |
| connectedDebugAndroidTest | **FAILED** | 3회 한도 후 중지. [시도1](attempt-1/connected) XML tests=0, [시도2](attempt-2/connected) 및 [시도3](attempt-3/connected) 11개·실패1 |
| API35 직접 AndroidJUnitRunner | PASSED | 최종 APK 두 개 install -r 각각 Success. [원문](api35-direct-runner.txt) `OK (13 tests)`, 종료코드 -1, 개별13건 종료상태0 |
| 직접 runner XML | PASSED | [변환 XML](connected/TEST-api35-direct.xml), 원문 상태 레코드에서 **명시적으로 변환**. Gradle 생성 XML이 아님 |
| GitHub Actions | NOT_RUN | 새 PR push·생성 승인 전 |

직접 실행 명령은 `adb -s emulator-5554 shell am instrument -w -r com.kghc4232.anbu.test/androidx.test.runner.AndroidJUnitRunner`다.
기존 IT-01/02를 포함한 10개와 신규 Room 응답·직접 불변 알림 액션·외부 딥링크 회귀 3개가 모두 실행됐다. JVM 테스트는 FakeClock으로 자동 확인·응답 중복·lateAck·남은 시간·기존 알람 후 DryRun 취소·설정 저장을 검증한다.
실행0건/설치 실패는 통과로 세지 않았고, 직접 runner 통과가 Gradle 실패를 대체하지 않는다. Gradle 실패의 근본 원인은 미확정이다. WP-11 PR은 **Draft**로 제안한다. 오류·시도와 20줄 발췌는 [RETRY](RETRY.md)에 보존한다.

## API35 실제 화면·DB 점검

| 항목 | 상태 | 실제 관측·한계 |
|---|---|---|
| 알림 “괜찮아요” | PASSED | 계측 테스트에서 생성된 알림의 불변 액션 전송 → 비공개 Activity → DB resolution0·확인 화면·수신자0. Activity exported=false도 검사 |
| 외부 딥링크 | PASSED | 실제 URI 실행 및 회귀 테스트로 저장된 알림의 [확인 화면](api35-confirmed-deeplink.png) 표시. 외부 URI는 응답 명령이 아님 |
| D-07 비보안 잠금 경로 | PASSED | secure=false 기기에서 화면 ON 60초 이상 유지 후 OFF. resolution1·학습15분·단계32/33 취소 확인. 단순 wake 직후에는 아직 미해결임도 관측 |
| 응답 후 DryRun 없음 | PASSED | [원래 문자 마감 후](api35-past-sms-deadline.json) 205.766초 시점에 smsSentAt/smsResult 없음·수신자0. 테스트는 앱 상수 변경 없이 대기5분 사용 |
| 온보딩·설정 저장 | PASSED | 걸음 권한 건너뛰기·알림 허용·필수1명 등록, 설정에서 합성 보호자3명 및9시간/대기5분 저장. install-r·force-stop 후 재실행해 [설정 복원](api35-settings-restored.png) 확인 |
| 시험 종료 | PASSED | [종료 DB](api35-post-instrumentation-cleanup.json), 활성 알람0·서비스0. 감지 OFF, 합성 QA 설정 보존 |
| 보안 잠금 USER_PRESENT | MANUAL_REQUIRED | 해당 API35 AVD는 secure=false. 보안 잠금 분기는 FakeClock 테스트로만 검증 |
| 실기기 화면 비교 | MANUAL_REQUIRED | 실기기 시안·접근성·제조사별 동작은 이번 자동 점검 범위 밖 |

수동 화면/자동 확인 자료는 코드 `d1fe990`~`789479e`에서 수집했다. 이후 수정은 딥링크 시작·Intent 보존뿐이며 최종 `f5fe9e3`에서 전체13개가 다시 통과했다. 마지막 계측 테스트의 자체 응답 학습으로 최종 DB feedback은45분이다. 자동 확인 단일 시나리오의15분과 구분한다. 실기기 현장 JSON과 이 AVD 합성 자료를 섞지 않는다.

## 시안 차이·가정

- 기존 레이아웃·테마·64dp 입력 높이는 유지했다. 홈은 stepSum의 일반화된 이동 단위를 걸음 수로 오인하지 않도록 “오늘 이동 감지” 유무를 표시한다. 아직 flush 전인 이벤트는 늦게 반영될 수 있다.
- 실제 SMS가 없는 빌드라 홈·CheckIn에 DryRun 안내를 표시한다. D-06 전 SMS 권한 온보딩은 생략하고 설정에는 준비 중을 표시한다. 기기별 선택 걸음/알림 단계와 필수 보호자의 실제 단계 수를 쓴다.
- 남은 시간은 plannedSmsAt 기준 올림 초다. 화면의 대기 상태에서만 프레임 콜백으로 다시 그리며, DB/판정 폴링·긴 지연 타이머는 없다.
- 버튼 응답도 마지막 활동으로 저장하고 Collector 메모리와 동기화한다. stage2 이후는 lateAckAt만 기록하며 학습·정정 문자 없음. 이전 알림의 lateAck는 새 사다리를 취소하지 않는다.

## 변경 경계

- 병합 권한은 [9개](permissions.txt)로 #24 통합 기준과 동일하다. INTERNET/SEND_SMS/USE_EXACT_ALARM 없음. 새 Activity는 비공개이고 PendingIntent는 FLAG_IMMUTABLE이다.
- Room v2 및 schemas JSON diff 없음. 권한·버전·의존성·MovementPolicy·3/5/10·자동 확인20 변경 없음.
- logic/ Android/AndroidX import 없음. trampoline·full-screen intent·실제 SMS·정정 문자 없음.
- 코드 PR은 app/src와 이 verification 폴더만 포함한다. 공유 문서·PROGRESS·현장 사용자 판정은 별도 문서 PR이다. WP-12 미착수, 이후 병합은 사람.
