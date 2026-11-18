# D-22 센싱 수단 비교 (2026-11-16)

아래 가용성·배터리·적합성 평가는 API 설명에 근거한 설계 추론이며 실기기 성능 확인이 아니다.
공식 열람: [motion](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion), [overview](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview), [Sensor API](https://developer.android.com/reference/android/hardware/Sensor), [위치](https://developer.android.com/develop/sensors-and-location/location/permissions), [Wi-Fi](https://developer.android.com/develop/connectivity/wifi/wifi-scan).

| 수단 | 필요 권한 | 저사양 가용성 | 배터리 | FGS/Doze | 사망 중 소급 | 소지 이동 적합 | 자동 확인 적합 | 채택/제외 이유 |
|---|---|---|---|---|---|---|---|---|
| SIGNIFICANT_MOTION | 없음 | 기기별 조회 | 저전력 트리거 | wake-up·one-shot, 재등록, 앱 종료 후 복구 보장 안 함 | 없음 | 대략적 이동 | 단발 불가 | 채택, 약한 활동 |
| MOTION_DETECT/STATIONARY_DETECT | 기기 구현/API 요구 조회, 추가 권한 미사용 | API24+, 존재 보장 없음 | 구현 의존 | one-shot 특성/배경 제한, G-1b 필요 | 없음 | 전환 신호 | 단독 불가 | 제외, 범용성·걷기 증거 부족 |
| 저듀티 가속도계 | 25Hz에서 추가 권한 없음 | 대부분 있으나 조회 필수 | 창·주기 의존, 미측정 | 서비스 생존 중만, Doze/CPU 절전 지연 가능, 깨우기 보장 없음 | 없음 | 분산+주기성으로 추정, 가방 오탐 한계 | 검증된 창의 환산만 | 채택, 초안 미검증 |
| STEP_COUNTER | API29+ ACTIVITY_RECOGNITION | 없는 기기 있음 | 하드웨어 저전력 | 허용·활성 상태 및 기기 구현 의존 | 유일한 누적 보조, 재부팅 처리 | 걸음만 인식 | 환산 1=1 | 선택 허용 시 채택, 권한 요청 강제 없음 |
| STEP_DETECTOR | 같은 ACTIVITY_RECOGNITION | 기기별 | 구현 의존 | 개별 이벤트, 배경 제한 | 누적 소급 불가 | 걸음 | 추가 이득 작음 | 제외, 동일 권한·누적 없음 |
| Play 서비스 Activity Recognition | ACTIVITY_RECOGNITION/GMS | GMS 의존 | 미측정 | 서비스 API 의존 | 앱의 지속 소급 증거로 채택 안 함 | 분류 가능 | 이번 미채택 | 제외, 오프라인·GMS·권한 원칙. developer.android.com 해당 경로 열람 NOT_RUN(접근 실패), 세부 동작 확인했다고 주장 안 함 |
| 위치·Wi-Fi·기지국 | 위치 및 각 API 권한 필요 | 기기/설정 의존 | 위치/스캔 비용 | 배경 위치·스캔 제한 | 별도 수집 없으면 없음 | 가능해도 추적·개인정보 부담 | 이번 불가 | 제외, 위치 비목표. 기지국 API 직접 열람 NOT_RUN(시간 초과) |

200Hz 초과를 위한 HIGH_SAMPLING_RATE_SENSORS는 금지. 가속도계 창은 서비스 종료 시 해제하며 실제 배터리/Doze 전달률은 G-1b 사람 판정.
