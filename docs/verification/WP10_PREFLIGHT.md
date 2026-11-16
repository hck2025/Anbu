# WP-10 착수 전 문서 점검 (2026-10-16)

읽기 전용 사전 검토. 앱 코드·설계 값·매니페스트를 바꾸거나 WP-10을 시작한 기록이 아니다.
G-1은 아직 MANUAL_REQUIRED이며 **PROGRESS.md에 PASSED 기록 전 구현 금지**.

근거: [가이드 §4 WP-10·§5](../anbu_android_studio_setup_and_prompts.md),
[설계 §5-4/5-5·§9 D-03/04/05/09/14/18](../anbu_algorithm_and_room_design_v2.md).
과거 D-14 검토는 [이력](../archive/PROGRESS_HISTORY.md)이며, 아래 공식 Android 문서는 이번에 다시 열람했다.

## 문서 확정 — 다시 승인받을 값이 아님

| 항목 | 현재 문서의 방침 |
|---|---|
| D-03 잠정 | SCHEDULE_EXACT_ALARM + 사용자 안내 + 거부 시 부정확 알람 폴백. USE_EXACT_ALARM 선언 금지. 구현 교체 지점은 한 곳 |
| 마감 | computeDeadline의 저장된 절대 시각. 권한이 있으면 setExactAndAllowWhileIdle, 없으면 setAndAllowWhileIdle |
| D-04 잠정 | 기본 ALARM_CLOCK: DryRun SMS 단계는 setAlarmClock, 소리 단계는 권한에 따라 exact/inexact allowWhileIdle. 상태바 알람 아이콘 가능성을 기록. EXACT_IDLE은 베타 비교 대상 |
| D-09·사다리 | 대기 3/5/10분, SOUND_AT_RATIO=0.5. 단계는 무음→소리→DryRun SMS. 지연 시 reconcile이 지난 단계를 순서대로 수행하며 예정 시각을 새로 미루지 않음 |
| D-05 잠정 | 알림 차단 시 기본 SEND_SMS_AFTER_WAIT 정책. 이번 WP-10의 SmsGateway는 DryRun만. 실제 SMS 발송은 금지 |
| 안전 경계 | immutable PendingIntent, 수신 시 reconcile, 부팅/앱/Worker 복구 연결. 폴링 타이머·trampoline·full-screen intent 금지 |
| D-14 승인 | targetSdk 37 유지. API 37 G-1/G-2 및 출시 전 사람의 원스토어 요건 확인. SDK 하향/상향은 별도 승인 |

정확 알람 권한은 신규 설치에서 기본 부여를 기대하지 않고 canScheduleExactAlarms로 확인한다.
권한 요청 전에 필요성을 설명하고 시스템 특별 접근 화면으로 연결한다. 권한 철회는 앱 정지와 기존 정확 알람 취소를 일으킬 수 있어, 재부여/재진입 시 상태 확인·재예약이 필요하다.
이는 새 앱 정책 제안이 아니라 플랫폼 조건이다. [공식 알람 문서](https://developer.android.com/develop/background-work/services/alarms).

## Doze 9분 제한 — 기존 일정과의 관계

두 allowWhileIdle API는 Doze에서 앱당 9분보다 자주 실행될 수 없다.
setAlarmClock은 별도로 시스템이 전달 시각을 조정하지 않는 사용자 가시 알람으로 설명된다.
9분 제한을 모든 AlarmManager API의 공통 제한으로 해석하지 않는다.
[Doze 공식 문서](https://developer.android.com/training/monitoring-device-state/doze-standby), [알람 공식 문서](https://developer.android.com/develop/background-work/services/alarms).

| 대기 | 소리 예정 | DryRun 예정 | 소리→DryRun 간격 |
|---|---|---|---|
| 3분 | 시작+1.5분 | 시작+3분 | 1.5분 |
| 5분 | 시작+2.5분 | 시작+5분 | 2.5분 |
| 10분 | 시작+5분 | 시작+10분 | 5분 |

모든 간격이 9분보다 짧다. EXACT_IDLE 모드에서 두 단계를 allowWhileIdle로 걸면 두 번째가 지연될 수 있다.
기본 ALARM_CLOCK에서는 DryRun 단계가 같은 제한을 받는다고 단정하지 않지만, 앞선 마감 allowWhileIdle과 소리 단계가 경합해 소리가 늦어질 수 있다(문서 조건에 따른 추론).
권한 거부 시 두 단계의 부정확 allowWhileIdle 폴백도 지연 가능하다.
**기존 처리 유지:** 저장된 시각·3/5/10·비율은 변경하지 않고, 늦은 수신에서 reconcile로 따라잡으며 planned/actual 지연을 기록한다.
늦은 한 번의 수신에서 소리와 DryRun 단계가 같은 시각에 실행되어 실제 응답 여유가 줄 수 있다.
새 타이머/추가 FGS/정확 알람 권한 우회로 해결하지 않는다. 허용 지연 수치와 G-2 합격 판정은 문서에 없다.

## D-18 — 결정이 필요한 채널 세부사항

문서에는 postNotification(silent/sound)와 기본 소리로 개발하라는 지침이 있으나 채널 수·ID·중요도·음원·진동은 확정되지 않았다.
제안 A: “안부 확인(무음)” LOW(소리/진동 없음)와 “안부 확인(소리)” DEFAULT(시스템 기본 알림음, 진동 없음) 2채널.
제안 B: DEFAULT 소리 채널 1개에서 무음 단계만 notification의 silent 설정으로 제어.
권장 A는 단계별 설정·사용자 변경 상태를 구분하기 쉽다. **제안일 뿐 승인/구현하지 않았다.**

채널 생성 후 앱은 중요도·소리 등 동작을 바꿀 수 없으며 사용자가 시스템 설정에서 바꾼다.
이름·설명은 변경 가능하다. 기존 채널 재등록이나 삭제·재생성으로 사용자 설정을 덮어쓰려 하지 않는다.
개발 중 초기화는 원문대로 시험 설치 삭제/재설치이며 실제 사용자 데이터 삭제를 안내하지 않는다.
새 알림 ID/채널 전환으로 무음→소리 업데이트가 실제로 울리는지도 G-2에서 확인해야 한다.
[공식 채널 문서](https://developer.android.com/develop/ui/compose/notifications/channels).

## API 37 백그라운드 소리 — 검증 조건, 승인된 우회 수단 아님

Android 17의 앱 직접 오디오 API는 보이는 Activity 또는 shortService가 아닌 FGS가 필요하다.
target 37의 배경 실행은 추가로 while-in-use 역량이 필요하며, 정확 알람 권한 + USAGE_ALARM 스트림 조건은 그 **추가 WIU 요건만** 면제한다.
FGS 자체 필요성·배경 시작 제한까지 면제하는 뜻이 아니다. 미충족 시 재생/음량 호출이 예외 없이 실패할 수 있다.
부팅에서 시작한 FGS에 사용자 시작과 같은 역량이 있다고 가정하지 않는다.
[공식 Android 17 오디오 문서](https://developer.android.com/about/versions/17/changes/bg-audio).

설계의 소리 단계는 시스템 notification 채널 경로다. 직접 MediaPlayer/음량 강제 변경을 추가하지 않는다.
위 직접 API 요건을 시스템이 재생하는 채널 소리에 그대로 적용하거나, 채널이면 항상 들린다고 단정하지 않는다.
API 37에서 사용자 시작 FGS 생존/서비스 부재, 정확 알람 허용/거부, 채널 변경/알림 차단, 화면 OFF/Doze, 부팅 후 사용자 재진입을 조합해 G-2로 실제 청취·시각 기록이 필요하다(MANUAL_REQUIRED).
추가 FGS 타입·권한·오디오 라이브러리가 필요하다고 판명되면 DEV_PLAYBOOK §4-3에서 멈추고 새 승인을 요청한다.

## 권한 후보와 승인 목록 비교 (이번 변경 없음)

| 후보 | 가이드 WP-10 승인과 차이 |
|---|---|
| SCHEDULE_EXACT_ALARM | 유일한 WP-10 신규 승인 권한. 현재 manifest에는 없음. 향후 구현 시 후보 |
| POST_NOTIFICATIONS / FGS / FGS_SPECIAL_USE / RECEIVE_BOOT_COMPLETED | 기존 선언 또는 병합 권한. WP-10을 위해 새로 추가할 후보 아님 |
| USE_EXACT_ALARM | 승인 목록 밖, D-03에서도 금지. 추가하지 않음 |
| VIBRATE | 진동을 요구할 경우의 조건부 후보. 현재 없음·WP-10 승인 목록 밖. 선택 시 중단/승인 필요(위 권장 A는 진동 없음) |
| FOREGROUND_SERVICE_MEDIA_PLAYBACK / MODIFY_AUDIO_SETTINGS | 직접 재생/음량 제어 방안에서 검토할 수 있으나 승인 목록 밖. 현재 설계 채널 경로를 위해 추가하지 않음 |
| USE_FULL_SCREEN_INTENT / SEND_SMS / INTERNET | WP-10 목록 밖. full-screen 금지, 실제 SMS는 D-06+WP-12 이후, INTERNET 금지 |

## 사람이 답할 항목

PROGRESS.md의 결정 필요 1~3번에 안내 문구, D-18 채널, 지연/G-2 판정 선택지를 기록했다.
폴백 여부·알람 기본 방식·3/5/10·반비율·늦은 단계 순서는 문서 확정 사항이라 질문에서 제외했다.
G-1 통과 기록과 별개로 이번 세션에는 WP-10 구현을 하지 않는다.
