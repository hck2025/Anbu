# WP-11 검증 중 수정 기록

## 1. Kotlin R import 충돌 — 해결

- 첫 전체 검증: compileDebugKotlin FAILED. 여러 wildcard import의 R 클래스 후보가 겹쳤다.
- 수정 1회: `com.kghc4232.anbu.R` 명시 import. 버전/의존성 변경 없음.
- 재실행: testDebugUnitTest/lintDebug/assembleDebug/assembleDebugAndroidTest PASSED.
- 오류 핵심 20줄(경로는 저장소 상대 경로로 축약):

```text
> Task :app:compileDebugKotlin FAILED
e: ui/navigation/AnbuNavHost.kt:57:60 None of the following candidates is applicable:
class R : Any
class R : Any
class R : Any
class R : Any
class R : Any
class R : Any
e: ui/navigation/AnbuNavHost.kt:57:62 Unresolved reference 'string'.
e: ui/navigation/AnbuNavHost.kt:60:39 None of the following candidates is applicable:
class R : Any
class R : Any
class R : Any
class R : Any
class R : Any
class R : Any
e: ui/navigation/AnbuNavHost.kt:60:41 Unresolved reference 'string'.
FAILURE: Build failed with an exception.
Execution failed for task ':app:compileDebugKotlin' (registered by plugin 'com.android.internal.application').
BUILD FAILED in 19s
```

## API 37 제외

사용자가 API 37 AVD 오류 때문에 API 35만 시험하도록 지정했다. API 37 NOT_RUN, 추가 복구·초기화·다운로드하지 않는다.

## 2. API35 Gradle 실행0건 / 직접 runner의 UI idle 실패

- 첫 connectedDebugAndroidTest는 BUILD SUCCESSFUL과 달리 XML의 tests=0·adb offline이므로 FAILED. `attempt-1/connected` 보존. 코드 테스트 통과로 쓰지 않았다.
- device 상태 확인 후 직접 runner: 설치 각각 Success, TestRunner 로그에서 12 tests/1 failed. 클라이언트 출력은 action 테스트 중 끊겼고 최종 UiAutomation disconnect DeadObjectException도 있었다. 불완전 실행을 PASSED로 쓰지 않았다.
- 원인: 확인 완료 후에도 화면 프레임 작업이 계속되어 Compose idle에 도달하지 못했다.
- 수정1회: 카운트다운을 보이는 대기 상태·남은 시간 양수인 동안만 갱신하고 확인/시간 초과/백그라운드에서 종료. 응답·불변 PendingIntent·DB·화면 표시 assert는 그대로 유지했다.
- 오류 핵심(원문 일부, 20줄):

```text
Caused by: androidx.test.espresso.IdlingResourceTimeoutException: Wait for [Compose-Espresso link] to become idle timed out
at androidx.test.espresso.IdlingPolicy.handleTimeout(IdlingPolicy.java:4)
at androidx.test.espresso.base.UiControllerImpl$5.resourcesHaveTimedOut(UiControllerImpl.java:1)
at androidx.test.espresso.base.IdlingResourceRegistry$Dispatcher.handleTimeout(IdlingResourceRegistry.java:4)
at androidx.test.espresso.base.IdlingResourceRegistry$Dispatcher.handleMessage(IdlingResourceRegistry.java:6)
at android.os.Handler.dispatchMessage(Handler.java:103)
at androidx.test.espresso.base.Interrogator.loopAndInterrogate(Interrogator.java:14)
at androidx.test.espresso.base.UiControllerImpl.loopUntil(UiControllerImpl.java:8)
at androidx.test.espresso.base.UiControllerImpl.loopMainThreadUntilIdle(UiControllerImpl.java:16)
at androidx.test.espresso.Espresso$1.run(Espresso.java:1)
at java.util.concurrent.Executors$RunnableAdapter.call(Executors.java:487)
at java.util.concurrent.FutureTask.run(FutureTask.java:264)
at android.os.Handler.handleCallback(Handler.java:959)
at android.os.Handler.dispatchMessage(Handler.java:100)
at android.os.Looper.loopOnce(Looper.java:232)
at android.os.Looper.loop(Looper.java:317)
at android.app.ActivityThread.main(ActivityThread.java:8705)
at java.lang.reflect.Method.invoke(Native Method)
at com.android.internal.os.RuntimeInit$MethodAndArgsCaller.run(RuntimeInit.java:580)
at com.android.internal.os.ZygoteInit.main(ZygoteInit.java:886)
```

- 위 프레임 수정 후 직접 runner 전체12건 PASSED(원문과 변환 XML 보존).
- 최종 Gradle 재실행은 11건/실패1·빈 failure, 결과 protobuf에는 `Test failed with status -1`/`java.lang.RuntimeException`만 있었다. action Activity 시작·확인 후 닫기와 ActivityScenario 정리 단계까지 진행한 기기 로그가 있으나 원인은 확정하지 않는다.
- 다음 1회는 UI/DB/불변 PendingIntent assert를 그대로 유지하고, 테스트가 소유한 MainActivity를 직접 finish한 뒤 DESTROYED를 확인하여 정리 Activity 의존성을 줄인다. 버전·AVD·키를 변경하지 않는다. 동일 문제면 더 반복하지 않고 한계를 기록한다.
- 위 정리 실험도 Gradle11건/실패1로 동일했고 실험 코드는 원복했다. Gradle 경로는 더 반복하지 않는다.

## 3. 실제 딥링크 시작 경로 — 회귀 수정

- 첫 URI 기기 실행에서 NavGraph의 시작 경로에 실제 인자 경로를 넣어 `NoSuchElementException: Sequence is empty`가 발생했다.
- 수정1: 시작은 Home/Welcome 고정, 검증된 ID만 내부 경로로 이동. 기기 URI로 확인 완료 화면이 표시됨을 확인했다.
- 추가 회귀 테스트는 ActivityScenario가 PRE_ON_CREATE에 멈췄다. Activity의 Intent를 정규화해 바꾸면서 테스트의 lifecycle 식별과 맞지 않았다.
- 수정2: 원래 Intent는 보존하고, Manifest→MainActivity 파서 한 곳에서 URI를 처리한다. NavGraph의 중복 URI 선언은 제거했으며 외부 URI 진입·대상 DB·확인 화면 assert는 유지한다.
- 최종 `f5fe9e3`: 네 로컬 검증 명령 PASSED(JVM111), APK 두 개 설치 Success. 직접 runner 전체13개 PASSED. 원문·개별 상태를 검증해 변환 XML로 보존했다. Gradle connected 경로는 한도 뒤 추가 실행하지 않았으므로 FAILED 상태를 유지한다.
- 오류 핵심(상대 경로·메서드 발췌):

```text
java.util.NoSuchElementException: Sequence is empty.
at kotlin.sequences.SequencesKt___SequencesKt.last(_Sequences.kt:248)
at androidx.navigation.NavGraph$Companion.findStartDestination(NavGraph.kt:417)
at androidx.navigation.NavController$handleDeepLink$2.invoke(NavController.kt:1428)
at androidx.navigation.NavController$handleDeepLink$2.invoke(NavController.kt:1416)
at androidx.navigation.NavOptionsBuilderKt.navOptions(NavOptionsBuilder.kt:30)
at androidx.navigation.NavController.handleDeepLink(NavController.kt:1416)
at androidx.navigation.NavController.onGraphCreated(NavController.kt:1283)
at androidx.navigation.NavController.setGraph(NavController.kt:1199)
at androidx.navigation.NavController.setGraph(NavController.kt:100)
at androidx.navigation.compose.NavHostKt.NavHost(NavHost.kt:206)
at androidx.navigation.compose.NavHostKt.NavHost(NavHost.kt:128)
at ui.navigation.AnbuNavHostKt.AnbuNavHost(AnbuNavHost.kt:126)
java.lang.AssertionError: Activity never becomes requested state "[STARTED, RESUMED, DESTROYED, CREATED]" (last lifecycle transition = "PRE_ON_CREATE")
at androidx.test.core.app.ActivityScenario.waitForActivityToBecomeAnyOf(ActivityScenario.java:449)
at androidx.test.core.app.ActivityScenario.launchInternal(ActivityScenario.java:375)
at androidx.test.core.app.ActivityScenario.launch(ActivityScenario.java:235)
at notify.ResponseIntegrationTest.externalDeepLinkShowsThePersistedResolvedAlertWithoutGraphCrash(ResponseIntegrationTest.kt:37)
java.lang.RuntimeException: Error while disconnecting UiAutomation
Caused by: android.os.DeadObjectException
```
