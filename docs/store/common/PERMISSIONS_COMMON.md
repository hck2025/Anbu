# 공통 권한 설명

기준: 공통 빌드의 병합 매니페스트 및 릴리스 APK. 실제 집합 검증 결과는 [최종 검증](../../verification/FINAL_VERIFICATION.md)에 기록한다. 권한 추가·SDK·버전·의존성 변경은 하지 않는다.

| 권한 | 사용하는 이유 |
|---|---|
| POST_NOTIFICATIONS | 안부 확인, 소리 알림과 문자 단계 안내를 표시한다. 허용되지 않으면 감지 시작 안내를 제공한다. |
| SCHEDULE_EXACT_ALARM | 무활동 마감과 알림 단계의 절대 시각 알람을 예약한다. 시스템의 정확한 알람 설정이 필요할 수 있다. |
| RECEIVE_BOOT_COMPLETED | 재부팅 후 저장된 감지 상태를 읽고 복구를 시도한다. |
| ACTIVITY_RECOGNITION | 사용자가 선택 허용한 경우 걸음 카운터를 보조 신호로 사용한다. 거부해도 주 감지 수단은 유지한다. |
| FOREGROUND_SERVICE | 감지 상태를 알리는 지속 알림과 함께 감지 서비스를 실행한다. |
| FOREGROUND_SERVICE_SPECIAL_USE | `specialUse` 유형으로 기기 안의 움직임·무활동 감지 서비스를 유지한다. 위치·고주파 센서 권한을 사용하지 않는다. |
| WAKE_LOCK | WorkManager의 백그라운드 복구 작업을 위한 라이브러리 선언이다. |
| ACCESS_NETWORK_STATE | WorkManager 라이브러리에서 병합된다. 외부 통신 구현 및 인터넷 권한은 없다. |
| com.kghc4232.anbu.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION | AndroidX의 앱 내부 동적 수신자 보호용 signature 권한이다. |

공통 APK는 위 9개를 요청한다. 문자 자동 발송 권한은 공통/문자 앱 전환 빌드에 없다. 공통 `<queries>`는 `ACTION_SENDTO`와 `smsto`를 처리하는 문자 앱을 확인하는 선언이며 권한이 아니다.

원스토어의 정확한 알람·specialUse 및 변형별 문자 권한 심사 요건은 미확인이다. 심사 요청 전에 사람이 실제 APK와 설명 자료를 대조한다.
