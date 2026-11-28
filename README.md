# 안부지킴이 (Anbu Jikimi)

휴대폰의 장시간 무활동을 감지해 사용자에게 안부를 묻고, 응답이 없으면 보호자 연락 단계로 이어지는 안드로이드 앱입니다.

[![Android CI](https://github.com/hck2025/Anbu/actions/workflows/android.yml/badge.svg)](https://github.com/hck2025/Anbu/actions/workflows/android.yml)

## 개발 목적

혼자 사는 어르신 등이 오랫동안 움직임이 없을 때 먼저 안부를 확인하고, 응답하기 어려운 상황에서는 보호자에게 알리기 위한 보조 수단입니다.
구형·저사양 휴대폰에서 서버·계정 없이 오프라인으로 감지합니다. 보호자 문자에는 이동통신 서비스가 필요합니다.
의료기기·의료 판단 도구·응급 구조 서비스가 아니며, 안전이나 연락 성공을 보장하지 않습니다.

## 핵심 기능

| 기능 | 동작 |
|---|---|
| 활동 신호 | 선택 허용한 걸음 센서, 잠금 해제, 화면 사용, 충전 연결·해제, 큰 움직임과 저듀티 이동 감지를 사용합니다. |
| 위험 판단 | 설정한 기준 시간에서 수면 시간을 제외하고, 평소 쉬는 패턴을 학습하며 확인 응답을 오탐 피드백으로 반영합니다. |
| 3단계 알림 | 조용한 안부 확인 → 소리 알림 → 보호자 문자 단계. 대기는 3·5·10분 중 선택하며 소리 단계는 대기의 절반 시점입니다. |
| 보호자 | 사용자가 직접 최대 3명을 등록합니다. 1번은 필수이며 중복 번호는 저장하지 않습니다. |
| 감지 기록 | 최근 28일·최대 5,000건을 날짜별로 표시하며 전체 삭제와 서비스 상태 확인·다시 시작을 제공합니다. |
| 감지 제어 | 홈에서 감지를 켜고 끕니다. 저장된 일시정지 상태의 알람 취소·재개 시각 표시를 처리합니다. |
| 중단 복구 | 재부팅·서비스 중단 시 저장 상태와 관측 공백을 확인하고 복구 작업·다시 시작 안내를 제공합니다. |
| 화면 | 본문 18sp·제목 30sp의 큰 글씨, 상태 아이콘·문구, 홈에서 뒤로 가기 시 앱 종료 확인을 제공합니다. |

**문자 방식은 빌드별로 다릅니다.** 자동 발송은 `release/send-sms`의 권한 허용 경로에만 있습니다.
`main`과 `release/sendto`는 연락 알림을 누르면 번호·본문이 채워진 문자 앱을 엽니다.
사용자가 문자 앱에서 **직접 보내기를 눌러야 하며**, 안부지킴이는 전송 여부·성공 여부를 알 수 없습니다.

## 동작 흐름

```mermaid
flowchart TD
    A[활동 감지] --> B[무활동 마감 알람]
    B --> C[조용한 안부 확인 알림]
    C -->|무응답| D[소리 알림]
    D -->|무응답| E[보호자 문자 단계]
    C -->|응답 또는 자동 확인| F[현재 알림 종료]
    D -->|응답 또는 자동 확인| F
```

문자 단계 전에 버튼 응답이나 조건에 맞는 잠금 해제·이동 신호로 자동 확인되면 현재 알림을 종료합니다.
수면·감지 해제·일시정지 상태는 판단에서 반영합니다. 문자 단계의 실제 처리는 아래 제출 빌드 표를 따릅니다.

## 핵심 코드

| 역할 | 파일 | 설명 |
|---|---|---|
| 활동 수집 서비스 | [CollectorService.kt](app/src/main/java/com/kghc4232/anbu/collector/CollectorService.kt) | 화면·충전 이벤트와 걸음·움직임 센서를 수집합니다. |
| 활동 처리·마감 시각 | [CollectorEngine.kt](app/src/main/java/com/kghc4232/anbu/collector/CollectorEngine.kt), [SleepTime.kt](app/src/main/java/com/kghc4232/anbu/logic/SleepTime.kt) | 활동 저장, 수면 제외, 마감 시각 계산을 담당합니다. |
| 개인별 위험 판단 | [Threshold.kt](app/src/main/java/com/kghc4232/anbu/logic/Threshold.kt), [Types.kt](app/src/main/java/com/kghc4232/anbu/logic/Types.kt) | 평소 패턴·피드백과 판단 상수를 관리합니다. |
| 알람·알림 단계 | [LadderCoordinator.kt](app/src/main/java/com/kghc4232/anbu/notify/LadderCoordinator.kt), [AlertLadder.kt](app/src/main/java/com/kghc4232/anbu/logic/AlertLadder.kt), [AndroidLadderPorts.kt](app/src/main/java/com/kghc4232/anbu/notify/AndroidLadderPorts.kt) | 절대 시각 알람, 단계 진행·따라잡기, 수신자별 처리를 담당합니다. |
| 문자 게이트웨이 | [SmsGateway.kt](app/src/main/java/com/kghc4232/anbu/notify/SmsGateway.kt), [SmsComposeGateway.kt](app/src/main/java/com/kghc4232/anbu/notify/SmsComposeGateway.kt) | 문자 처리 인터페이스·디버그 모의 처리·문자 앱 전환입니다. |
| Room 저장 | [AppDatabase.kt](app/src/main/java/com/kghc4232/anbu/data/db/AppDatabase.kt), [ActivityLogRepository.kt](app/src/main/java/com/kghc4232/anbu/data/ActivityLogRepository.kt) | 활동·집계·알림·수신자 기록과 보관 정리를 담당합니다. |
| DataStore 설정 | [SettingsRepository.kt](app/src/main/java/com/kghc4232/anbu/data/settings/SettingsRepository.kt) | 보호자·감지·수면·대기 설정과 복구 상태를 저장합니다. |
| 복구 | [RecoveryCoordinator.kt](app/src/main/java/com/kghc4232/anbu/recovery/RecoveryCoordinator.kt), [SafetyNetWorker.kt](app/src/main/java/com/kghc4232/anbu/recovery/SafetyNetWorker.kt) | 관측 공백 판단, 부팅·주기 작업과 정리를 담당합니다. |
| 화면 | [HomeScreen.kt](app/src/main/java/com/kghc4232/anbu/ui/screens/HomeScreen.kt), [SettingsScreens.kt](app/src/main/java/com/kghc4232/anbu/ui/screens/SettingsScreens.kt), [ActivityLogScreen.kt](app/src/main/java/com/kghc4232/anbu/ui/screens/ActivityLogScreen.kt) | 홈·설정·감지 기록 화면입니다. |
| 변형 확장점 | [SmsGatewayFactory.kt](app/src/main/java/com/kghc4232/anbu/notify/SmsGatewayFactory.kt), [variant.properties](app/variant.properties) | 문자 구현·추가 권한 화면과 변형·버전 정보를 분리합니다. |
| 변형 가드·CI | [check-variant.gradle.kts](scripts/check-variant.gradle.kts), [VariantGuard.java](scripts/check-variant/src/main/java/anbu/build/VariantGuard.java), [android.yml](.github/workflows/android.yml) | 소스·병합 매니페스트·의존 라이브러리·APK 권한을 검사합니다. |

## 브랜치와 제출 빌드

| 브랜치 | 심사·문자 방식 | versionName / versionCode | 최신 제출 후보 태그 |
|---|---|---|---|
| [main](https://github.com/hck2025/Anbu/tree/main) | 공통 코드. 자동 발송 코드와 권한이 없으며 문자 앱 전환을 사용합니다. | 1.0.0 / 1 | — |
| [release/send-sms](https://github.com/hck2025/Anbu/tree/release/send-sms) | 1차 제출용. 권한·기기 조건 충족 시 무응답 보호자 문자를 자동 발송합니다. | 1.0.0 / 1 | [rc-send-sms-1.0.0-r4](https://github.com/hck2025/Anbu/tree/rc-send-sms-1.0.0-r4) |
| [release/sendto](https://github.com/hck2025/Anbu/tree/release/sendto) | 대안 제출용. 문자 앱에서 사용자가 전송하며 자동 발송 권한은 없습니다. | 1.0.0 / 2 | [rc-sendto-1.0.0-r4](https://github.com/hck2025/Anbu/tree/rc-sendto-1.0.0-r4) |

제출 전략은 자동 발송 버전을 먼저 심사 요청하고, 반려 시 문자 앱 전환 버전을 제출하는 순서입니다.
디버그의 기본 문자 처리는 `DryRunSmsGateway`이며 앱의 자동 발송 구현으로 실제 문자를 보내지 않습니다.

## 권한과 사용 이유

세 브랜치의 릴리스 병합 매니페스트 기준입니다. 공통 9개이며 `release/send-sms`에만 `SEND_SMS`가 추가됩니다.
일반·서명 권한에는 별도의 사용자 허용창이 없습니다.

| 권한 | 사용 이유·적용 빌드 | 허용하지 않을 때 |
|---|---|---|
| `ACTIVITY_RECOGNITION` | 선택한 걸음 센서 보조 신호 · 공통 | 걸음 보조 신호 없이 다른 감지 수단을 사용합니다. |
| `POST_NOTIFICATIONS` | 안부·소리·연락·서비스 상태 알림 · 공통 | 새 감지 시작을 안내·제한합니다. 시작 후 차단되어도 현재 정책상 대기 후 연락 단계가 진행될 수 있습니다. |
| `SCHEDULE_EXACT_ALARM` | 마감·단계별 절대 시각 알람 · 공통 | 부정확 알람으로 대체하여 지연될 수 있고 설정 안내를 표시합니다. |
| `RECEIVE_BOOT_COMPLETED` | 재부팅 후 복구 작업 예약 · 공통 | 일반 권한. 부팅 이벤트를 받지 못하면 해당 복구 경로가 제한됩니다. |
| `FOREGROUND_SERVICE` | 지속 알림과 함께 감지 서비스 실행 · 공통 | 일반 권한. 서비스 실행에 필요합니다. |
| `FOREGROUND_SERVICE_SPECIAL_USE` | 기기 내부 감지용 `specialUse` 서비스 · 공통 | 일반 권한. 해당 유형의 서비스 실행에 필요합니다. |
| `WAKE_LOCK` | WorkManager 백그라운드 작업 · 공통·라이브러리 병합 | 일반 권한. 사용자 개별 허용창이 없습니다. |
| `ACCESS_NETWORK_STATE` | WorkManager 라이브러리 선언 · 공통·라이브러리 병합 | 일반 권한. 인터넷 통신 권한을 부여하지 않습니다. |
| `com.kghc4232.anbu.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | AndroidX의 앱 내부 동적 수신자 보호 · 공통·라이브러리 병합 | 서명 권한. 사용자 개별 허용창이 없습니다. |
| `SEND_SMS` | 무응답 보호자 문자·사용자 요청 시험 문자 · `release/send-sms`만 | 자동 발송 대신 문자 앱 전환을 제공합니다. 직접 보내기를 눌러야 합니다. |

세 빌드 모두 `INTERNET` 권한과 문자 읽기·수신 권한이 없습니다. 연락처 목록·위치 권한도 요청하지 않습니다.
공통 `SENDTO`·`smsto:` 조회 선언은 처리할 문자 앱을 확인하는 용도이며 권한이 아닙니다.

## 자동 발송 권한 사용 근거

아래 내용은 **`release/send-sms` 릴리스의 권한 허용 경로** 기준입니다.

| 항목 | 구현·검토 내용 |
|---|---|
| 목적·조건 | 장시간 무활동과 조용한 알림·소리 단계의 무응답이 겹칠 때 보호자에게 안부 확인을 요청합니다. 대기는 3·5·10분입니다. |
| 수신자 | 사용자가 직접 등록한 보호자 최대 3명입니다. 임의 번호나 연락처 목록을 사용하지 않습니다. |
| 본문 | 고정 문구이며 이름·위치·걸음 수를 본문에 넣지 않습니다. |
| 오남용 방지 | 안부 건마다 수신자별 최대 2회 시도, 실패한 수신자만 5분 뒤 한 번 재시도합니다. 자동 시험 문자는 실패 포함 하루 3회 요청까지입니다. |
| 사전 설명·거부 | OS 권한 요청 전에 목적·조건·거부 시 동작을 팝업으로 설명합니다. 거부·철회·기기 기능 제한 시 문자 앱 전환을 제공합니다. |
| 대안 검토 | 문자 앱 전환은 사용자의 전송 조작이 필요하므로, 사용자가 쓰러져 응답할 수 없는 상황의 자동 연락 목적을 달성할 수 없다고 검토했습니다. |

안부 본문: “안부지킴이 알림: 이 번호의 휴대폰에서 오랫동안 움직임이 감지되지 않았습니다. 안부를 확인해 주세요.”
시험 본문: “[안부지킴이] 테스트 문자입니다.” 시험 문자는 사용자의 버튼 요청으로 보내는 예외입니다.
고정 본문도 무활동 사실을 알리며, 통신사·수신자는 발신·수신 번호와 본문을 처리합니다.
휴대폰의 발송 처리 결과는 보호자의 수신·열람 확인이 아닙니다.

상세: [권한 사용 사유서](https://github.com/hck2025/Anbu/blob/release/send-sms/docs/store/send-sms/PERMISSION_JUSTIFICATION.md) · [심사 메모](https://github.com/hck2025/Anbu/blob/release/send-sms/docs/store/send-sms/REVIEW_MEMO.md) · [문자 관련 개인정보 안내](https://github.com/hck2025/Anbu/blob/release/send-sms/docs/store/send-sms/PRIVACY_POLICY_SMS_CLAUSE.md).
이 자료는 권한 사용 근거이며 스토어 승인 결과를 뜻하지 않습니다.

## 보안 요약

| 항목 | 적용 내용·근거 |
|---|---|
| 오프라인·최소 권한 | 인터넷·위치·문자 읽기·수신 권한이 없으며, CI의 변형 가드가 소스·병합 매니페스트·APK의 금지 권한과 라이브러리의 문자 권한 유입을 검사합니다. |
| 기기 내부 저장 | Room·DataStore와 앱 전용 설정 저장소에 기록합니다. 운영자 서버 전송·원격 저장을 구현하지 않습니다. |
| 백업 제외 | [매니페스트](app/src/main/AndroidManifest.xml)의 `allowBackup=false`, [백업 규칙](app/src/main/res/xml/backup_rules.xml)·[데이터 추출 규칙](app/src/main/res/xml/data_extraction_rules.xml)으로 클라우드 백업·기기 이전 제외를 설정합니다. |
| 내부 구성요소 보호 | 앱이 선언한 수신기·수집 서비스는 `exported=false`, 동적 수신기는 비공개 등록입니다. 앱의 알람·알림·문자 결과 `PendingIntent`는 `FLAG_IMMUTABLE`을 사용합니다. |
| 문자·비밀 정보 | 문자 본문에 이름·위치·걸음 수를 넣지 않습니다. [.gitignore](.gitignore)에서 로컬 설정·서명 설정·키스토어·`release-out/`을 제외합니다. |
| CI·릴리스 | [Android CI](.github/workflows/android.yml)는 JVM 테스트·lint·디버그 빌드·변형 가드를 실행하도록 구성되어 있습니다. [릴리스 설정](app/build.gradle.kts)은 R8 최적화와 `proguard-android-optimize.txt`를 사용합니다. |

## 개인정보 처리방침

운영자 서버로 수집·전송하는 정보와 원격 사본이 없으며, 계정·위치 추적·광고·분석 SDK를 사용하지 않습니다.
운영자에게 수집하거나 광고·분석 목적으로 제3자에게 제공하는 정보가 없습니다.
보호자 연락에는 통신사·수신자에게 번호·본문이 전달되며, 문자 앱 전환 시 해당 문자 앱에도 번호·본문이 전달됩니다.

| 기기 안의 저장 항목 | 보관·정리 기준 |
|---|---|
| 현재 보호자 이름·번호, 감지·수면·대기 설정 | 사용자가 변경·삭제하거나 앱 데이터를 삭제할 때까지 |
| 감지 기록 | 28일·최대 5,000건 |
| 활동 집계 | 90일 |
| 쉬는 구간·감지 중단 구간 | 56일 |
| 알림·문자 단계 기록과 당시 수신자 정보·처리 결과 | 해결된 기록의 90일 정리 기준. 미해결·최근 응답 기록은 유지 |
| 자동 발송 버전의 시험 문자 사용량·최근 결과, 결과 콜백 관리 정보 | 앱 전용 설정에 저장하며 콜백 처리가 끝난 임시 항목은 제거 |

기간 상수와 삭제 조건은 [ActivityLogPolicy.kt](app/src/main/java/com/kghc4232/anbu/logic/ActivityLogPolicy.kt) 기준입니다.
앱·서비스 시작과 주기 정리에서 기간 지난 기록을 정리하므로, 기간 도달 즉시 삭제되는 방식은 아닙니다.
앱 안에서는 감지 기록 전체 삭제와 보호자 수정·추가 보호자 삭제가 가능합니다. 필수 보호자 1명은 유지해야 합니다.
감지 기록 삭제는 집계·알림 기록 전체 삭제가 아니며, 전체 앱 데이터 삭제는 OS 설정 또는 앱 삭제로 할 수 있습니다.
이미 발송한 문자와 외부 문자 앱·통신사·수신 기기의 정보는 이 삭제 범위에 포함되지 않습니다.

[개인정보 처리방침 전문](https://pricey-occupation-b0e.notion.site/426b920d8b4b8044a998f996111c9222)은 자동 발송 지원 버전 기준입니다.
문자 앱 전환 버전용 처리방침은 해당 빌드를 제출할 때 별도로 게시합니다.

## 심사관 참고

로그인·계정은 필요 없습니다. 최초 실행 순서는 실제 화면 연결 기준으로 다음과 같습니다.

1. 앱 소개 → 선택 걸음·알림 권한 안내 → 보호자 등록 → 정확한 알람 안내.
2. 자동 발송 버전에서는 이어서 문자 권한 설명 팝업 → OS 권한 요청 → 홈으로 이동합니다.
3. 설정 → 보호자 설정에서 등록 정보를 확인한 뒤 시험 문자를 요청합니다. 시험 문자는 최초 실행 중 자동으로 발송되지 않습니다.

확인은 제출용 릴리스와 동의한 시험 수신 기기로 진행합니다. 권한 거부 시 문자 앱 전환, 무응답 시 단계 진행, 응답 시 종료, 보호자별 결과를 확인합니다.
세부 절차: [REVIEWER_TEST_STEPS.md](https://github.com/hck2025/Anbu/blob/release/send-sms/docs/store/send-sms/REVIEWER_TEST_STEPS.md).

| 알려진 한계 | 영향 |
|---|---|
| 사람 대신 휴대폰 신호를 관측 | 폰을 두고 외출하면 오탐할 수 있고, 휴대폰 움직임이 사람의 안전을 증명하지 않습니다. |
| 제조사 절전·OS·권한 제한 | 감지 서비스·알림·알람·복구가 지연되거나 제한될 수 있습니다. |
| 문자 서비스 상태 | SIM·통신사·요금제·수신 상태에 따라 실패·지연·비용이 생길 수 있습니다. |
| 문자 앱 전환 | 사용자가 직접 전송해야 하므로 응답 불능 상황의 연락을 보장하지 못합니다. |
| 보조 도구 | 의료 판단·응급 구조 서비스를 대체하지 않습니다. |

## 빌드 방법

Android Studio에서 프로젝트를 열고 Gradle Wrapper를 사용합니다. Gradle 데몬과 CI의 JDK 설정은 **25**입니다.
근거: [데몬 JVM 설정](gradle/gradle-daemon-jvm.properties), [버전 카탈로그](gradle/libs.versions.toml), [앱 빌드 설정](app/build.gradle.kts).

| 항목 | 저장소 설정 |
|---|---|
| Gradle / AGP | 9.6.0 / 9.4.1 |
| Kotlin·Compose 플러그인 카탈로그 값 | 2.2.10 |
| Compose BOM / Room | 2026.02.01 / 2.6.1 |
| minSdk / targetSdk / compileSdk | 26 / 37 / 37 |

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew :app:checkVariant
```

`checkVariant`는 릴리스 빌드에 의존하며, 모든 빌드 명령에 자동으로 붙는 검사는 아닙니다.
서명 릴리스는 로컬 `keystore.properties`의 설정으로만 서명합니다. 파일이 없으면 릴리스 서명 설정을 적용하지 않습니다.
서명 키·비밀번호를 저장소에 넣지 않습니다.

## 개발자용 문서

- [개발자 참고·이전 README 작업 규칙과 이력](docs/DEVELOPER_NOTES.md)
- [알고리즘·Room·복구·결정 기록](docs/anbu_algorithm_and_room_design_v2.md)
- [개발 환경·작업 패키지 안내](docs/anbu_android_studio_setup_and_prompts.md)
- [변형 운영 안내](docs/variants/VARIANTS.md)
