# #24와 main(WP-10) 통합 검증 — 2026-11-19

실행 소스 `120eaeea2eccb54120a0a085c0c240c4f6e32e0c`, main `298b436` 병합.
디버그 화면의 센싱 카운터·사다리/정확 알람 안내, 양쪽 문자열을 보존했다.
CollectorEngine/Service의 자동 병합 결과도 확인했다. PROGRESS는 main 내용으로 채택했고 CR-01 고유 검증 문서를 보존했다.

| 검증 | 결과 |
|---|---|
| testDebugUnitTest | PASSED — 합산 94, 실패0/오류0, jvm XML |
| lintDebug | PASSED |
| assembleDebug | PASSED |
| assembleDebugAndroidTest | PASSED |
| connectedDebugAndroidTest API35 | PASSED — Pixel_9, emulator-5554, 10/실패0/오류0, connected XML |
| API37 | NOT_RUN — AVD 오류로 2026-11-19 사용자 요청에 따라 API35만 검증 |
| 병합 매니페스트 | PASSED — 기존8+SCHEDULE_EXACT_ALARM=9, permissions.txt. INTERNET/SEND_SMS/USE_EXACT_ALARM 없음 |
| Room | PASSED — v2 유지, main 대비 AppDatabase·schemas JSON diff 없음 |
| logic/ Android import | PASSED — 없음 |

이후 추가는 검증 문서뿐이다. CI 통과 뒤 기존 방식인 merge commit으로 #24만 병합하도록 사용자가 이번 한 번 승인했다. 그 외 병합은 사람 몫이다.
실제 연결 실기기의 앱 설치·데이터는 변경하지 않았다. API37 AVD는 추가 복구하지 않는다.
