# WP-08 검증 (2026-10-16)

- Android 15 / API 35 / emulator-5554, targetSdk 37. API 36/37 및 실기기 검증은 MANUAL_REQUIRED.
- `adb shell am start -n com.kghc4232.anbu/.debug.CollectorDebugActivity`로 debug 전용 화면을 열고 승인 목록 안의 걸음·알림 권한을 확인한 뒤 서비스 시작.
- running.png: 실제 서비스 실행, MINIMAL 폴백(에뮬레이터에서 사용 가능한 걸음/트리거 센서·보안 잠금 없음).
- notification.png: 실제 알림 서랍의 수집 알림. dumpsys에서 isForeground=true, foregroundId=8, types=0x40000000(specialUse), sound=null 확인.
- database.png: DryRun 활동 후 실제 Room COUNT(*) 조회로 이벤트 5개 확인. 이전 실행에서는 1개→실제 충전 신호 후 2개도 확인했다.
- stopped.png: 정상 중지 후 DB 5개, 마지막 활동과 저장된 활동 시각 18:33:04 일치. dumpsys에 활성 CollectorService 없음. 강제 종료/부팅 복구는 WP-09 범위이며 이번에 구현하지 않았다.
- 중간 충전 해제·중지 조작은 ADB offline/authorizing으로 검증하지 못한 구간이 있었다. 이 구간 캡처는 근거에서 제외하고 재연결 후 최종 APK에서 시작/활동/저장/중지를 재검증했다. 원인은 확정하지 않았다.
- collector-unit.xml: FakeClock 기반 6개 PASSED. settings-unit.xml: 설정 5개 PASSED(새 collector flush의 사용자 설정 보존 포함). 원본은 app/build/test-results/testDebugUnitTest/. 호스트명만 localhost로 치환했다.
- 전체 JVM: 57개, 실패 0/오류 0. lintDebug: 오류 0/경고 38. assembleDebug 및 assembleDebugAndroidTest PASSED.
- connected.xml: IT-01/02 포함 기존 계측 8개, 실패/오류/건너뜀 0. 원본 app/build/outputs/androidTest-results/connected/debug/TEST-Pixel_9(AVD) - 15.xml.
- release main manifest에 DebugActivity 없음 및 INTERNET/SEND_SMS 없음, release BuildConfig.DEBUG=false, compileReleaseKotlin PASSED.
- BuildConfig.DEBUG에서만 원시 이벤트를 저장하며, release 비저장 동작은 JVM 테스트로도 확인했다. 실제 SMS·단계 알람 예약은 구현하지 않았다. AlarmGateway는 마감 예상 시각을 메모리에 전달하는 preview 구현만 제공한다(WP-10에서 실제 예약).
- 서비스 타입은 매니페스트 한 선언에서 읽어 사용한다(D-02 잠정). D-03의 실제 알람 권한·안내·부정확 폴백은 WP-10에서 정책 한 곳으로 구현하며 이번에는 SCHEDULE_EXACT_ALARM을 추가하지 않았다.
- 서비스 시작/stop/flush를 직접 조작하는 화면과 시나리오는 src/debug에만 있다. release의 테스트 시나리오 액션도 BuildConfig.DEBUG로 차단한다.

공식 문서 확인: [specialUse 타입](https://developer.android.com/develop/background-work/services/fgs/service-types#special-use), [FGS 시작](https://developer.android.com/develop/background-work/services/fgs/launch), [움직임 센서](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion). 정책 적합성/제조사 절전 및 API 37 동작은 확인된 것으로 간주하지 않는다.