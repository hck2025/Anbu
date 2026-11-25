# S2 공통 통합 검증

검증일: 2026-11-25. 브랜치: `codex/common-completion`. 선행 커밋: `[S1] 73589a8`. S2 코드와 이 결과를 포함하는 끝 커밋은 `common-freeze-v1` 태그로 식별한다. 공통 동결은 기기 검증·서명·변형별 제출 완료를 뜻하지 않는다.

## 실행 결과

| 항목 | 상태 | 확인 방법·관찰 |
|---|---|---|
| 전체 testDebugUnitTest | PASSED | `gradlew.bat testDebugUnitTest --console=plain`. JVM 117개, 실패 0. 문자 앱 요청의 번호 정규화·본문 분리·수신자별 URI·잘못된 번호 거부 시험 포함. |
| lintDebug | PASSED | 첫 실행 FAILED(오류 3개), 수정 후 1회 재시도 PASSED. 최종 오류 0, 경고 42. 알림 SecurityException 처리 명시, Compose 리소스 접근 2곳 수정. baseline·검사 억제 추가 없음. |
| assembleDebug | PASSED | `gradlew.bat assembleDebug --console=plain`. lint 수정 후 debug APK 빌드. |
| assembleRelease / R8 | PASSED | `gradlew.bat assembleRelease checkVariant exportReleaseArtifact --console=plain`. `minifyReleaseWithR8` 실행, mapping 및 축소 APK 생성. Room·Compose AAR의 consumer 규칙과 생성 DB 진입점 규칙 병합 확인. |
| checkVariant | PASSED | 앱 소스·병합 릴리스 매니페스트·의존 AAR 매니페스트·릴리스 APK 권한 검사 통과. |
| 병합/릴리스 APK 권한 집합 | PASSED | 병합 XML과 가드의 aapt2 출력에서 각각 요청 권한 9개, 두 집합 일치. 문자 자동 발송·인터넷 권한 없음. 아래 목록 참조. |
| 서명 / 서명 APK export | NOT_RUN | 로컬 keystore.properties가 없음. Gradle export 작업은 조건에 따라 SKIPPED. 키스토어·비밀번호·local.properties를 읽거나 출력·변경하지 않음. 서명 APK와 SHA-256은 설정이 있을 때만 release-out/에 생성. |
| 릴리스 설치·실행 / R8 기기 스모크 | NOT_RUN | 서명 설정이 없어 서명 없는 APK만 생성. 설치·실행 안정성은 미확인. |
| connectedDebugAndroidTest / 직접 runner | MANUAL_REQUIRED | 로컬 실행 NOT_RUN. 기존 Pixel_10 AVD 1대 실행 후 ADB가 emulator-5554 offline으로 응답. SDK·부팅 완료 조회도 device offline. 스프린트 규칙에 따라 조사·초기화·다른 AVD 실행·이미지 다운로드 없이 계속함. connected 작업을 실행하지 않아 직접 runner 재시도 조건도 발생하지 않음. |
| 에뮬레이터 시나리오 1회 | NOT_RUN | 같은 AVD offline, Windows 화면 조작 도구도 native pipe 연결 불가. 온보딩 → 보호자 3명 → 감지 → 강제 마감 → 소리 → 문자 단계 → 보호자 버튼 → 응답 경로를 실행하지 못함. 문자 앱 설치 유무·실제 인텐트 실행도 미확인. 인텐트 요청 구성은 기존 JVM 시험으로만 확인. |
| 최종 실기기 / 재부팅 / 배터리 | MANUAL_REQUIRED | [FINAL_DEVICE_TEST.md](FINAL_DEVICE_TEST.md)의 사람이 수행하는 1회 시험으로 남김. 실행 요청·대기하지 않음. |

릴리스 빌드의 Gradle configuration cache는 기존 가드가 비호환을 명시하여 폐기되었으나 빌드는 성공했다. 새 export 작업의 캡처를 정리한 뒤 해당 작업만 재확인했고, 기존 릴리스 산출물을 재사용하며 성공·조건부 SKIPPED 및 cache 저장을 확인했다. 외부 의존성·SDK·도구 버전을 바꾸지 않았다. 새 XML·로그·RETRY 기록을 verification 디렉터리에 별도로 복사하지 않았으며, 위 결과의 단일 기록은 이 파일이다.

## 권한 집합

1. android.permission.SCHEDULE_EXACT_ALARM
2. android.permission.ACTIVITY_RECOGNITION
3. android.permission.RECEIVE_BOOT_COMPLETED
4. android.permission.POST_NOTIFICATIONS
5. android.permission.FOREGROUND_SERVICE
6. android.permission.FOREGROUND_SERVICE_SPECIAL_USE
7. android.permission.WAKE_LOCK
8. android.permission.ACCESS_NETWORK_STATE
9. com.kghc4232.anbu.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION

## 산출물과 한계

- 서명 없는 R8 APK: `app/build/outputs/apk/release/app-release-unsigned.apk`.
- APK SHA-256: `58BE9D62606CD36B31B32AA905E499540E71D2D42E211D8FFDB38684AA9B4DC2` (APK가 재생성되면 재확인).
- 스플래시는 splash.html의 초록 배경·동심원·기존 방패 아이콘을 windowBackground 및 API 31+ 플랫폼 테마에 간단히 반영했다. 제목·부제·회전 애니메이션은 구현하지 않았고 강제 대기를 넣지 않았다. 화면의 실제 표시는 기기 미확인이다.
- 공통 개인정보처리방침의 “기기 안에만 저장” 설명에 맞춰 시스템 클라우드 백업과 기기 이전에서 앱 데이터를 제외했다. XML 컴파일·lint는 통과했으나 제조사별 동작은 기기 미확인이다.
- §S2-A B의 debug 실제 발송 요구는 AGENTS.md §5와 충돌한다. 안전 규칙을 우선하여 debug는 DryRun 시험으로 작성했다. 자동 발송 실제 수신 확인은 후속 변형의 릴리스에서만 사람이 본인 번호로 수행한다.
- 원스토어 최신 정책, versionCode 수용 여부, 개인정보처리방침 게시 정보·연락처 및 두 변형의 심사 키트는 아직 확정하지 않았다. 공통 문서의 게시 전 입력 항목과 S3/S4 후속 작업으로 남긴다.
- 사용자 작업 중이던 AGENTS.md, SPRINT_PLAN.md, .idea 파일과 기기 보고서는 변경·커밋 대상에서 제외한다. PROGRESS·DEV_PLAYBOOK·설계 문서·가이드는 이 PR에서 수정하지 않는다.
