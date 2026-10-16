# WP-09 재시도 기록 (DEV_PLAYBOOK §5)

## 1. 새 재부팅 테스트의 잘못된 기대값 — 수정 1회

최초 JVM 실행 66개 중 1개 FAILED. 기존 SensorRecoveryTest와 순수 stepDelta가
재부팅 후 raw=3을 delta=3으로 정의하는데 새 테스트만 -1을 기대했다.
구현/기존 테스트는 바꾸지 않고 새 기대값을 3 및 recoveredAs=0으로 정정했다.
다음 66개 실행 PASSED, 하트비트 버퍼 회귀 추가 후 67개 PASSED.
버전·Room·알고리즘 변경이나 테스트 삭제 없음.

원인 핵심 20줄:

```text
java.lang.AssertionError: expected:<-1> but was:<3>
at org.junit.Assert.fail(Assert.java:89)
at org.junit.Assert.failNotEquals(Assert.java:835)
at org.junit.Assert.assertEquals(Assert.java:120)
at org.junit.Assert.assertEquals(Assert.java:146)
at RecoveryCoordinatorTest$rebootIsRecognizedEvenWhenPeriodicWorkerWinsRace$1.invokeSuspend(RecoveryCoordinatorTest.kt:83)
at RecoveryCoordinatorTest$rebootIsRecognizedEvenWhenPeriodicWorkerWinsRace$1.invoke(RecoveryCoordinatorTest.kt)
at RecoveryCoordinatorTest$rebootIsRecognizedEvenWhenPeriodicWorkerWinsRace$1.invoke(RecoveryCoordinatorTest.kt)
at kotlinx.coroutines.test.TestBuildersKt__TestBuildersKt$runTest$2$1$1.invokeSuspend(TestBuilders.kt:318)
at kotlin.coroutines.jvm.internal.BaseContinuationImpl.resumeWith(ContinuationImpl.kt:33)
at kotlinx.coroutines.DispatchedTask.run(DispatchedTask.kt:101)
at kotlinx.coroutines.test.TestDispatcher.processEvent$kotlinx_coroutines_test(TestDispatcher.kt:24)
at kotlinx.coroutines.test.TestCoroutineScheduler.tryRunNextTaskUnless$kotlinx_coroutines_test(TestCoroutineScheduler.kt:99)
at kotlinx.coroutines.test.TestBuildersKt__TestBuildersKt$runTest$2$1$workRunner$1.invokeSuspend(TestBuilders.kt:327)
at kotlin.coroutines.jvm.internal.BaseContinuationImpl.resumeWith(ContinuationImpl.kt:33)
at kotlinx.coroutines.DispatchedTask.run(DispatchedTask.kt:101)
at kotlinx.coroutines.EventLoopImplBase.processNextEvent(EventLoop.common.kt:263)
at kotlinx.coroutines.BlockingCoroutine.joinBlocking(Builders.kt:95)
66 tests completed, 1 failed
Task :app:testDebugUnitTest FAILED
```

## 2. UI helper 판정·실행 준비 오류

앱 시작 직후 `null root node`는 다음 새 dump에서 해소했다.
SAF 파일명이 있는 helper를 PowerShell 5가 ANSI로 읽어 한글 라벨이 깨진 것은 UTF-8 BOM으로 수정했다.
준비 확인 helper는 `UI hierarchy`를 기대했지만 도구 실제 원문은 `UI hierchary dumped to:`였다.
연속 3회 읽기를 실패로 오판한 뒤 원문 조회로 판별했고, 성공 표식을 `dumped to:`로 정정했다.
앱/AVD 장애로 기록했던 중간 판단을 취소한다. helper만 수정했고 최종 독립 JSON 저장에 성공했다.
상대 목적지 pull의 0바이트 파일은 절대 경로 pull 후 실제 길이/JSON을 확인했다.
권한 대화상자나 화면 밖 버튼 때문에 실패한 후속 호출은 해당 시험의 통과 근거에 포함하지 않았다.
최종 추가 API 37 force-stop 내보내기는 화면 밖 DB 버튼으로 미실행. 앱 설정을 우회하거나 테스트를 약화하지 않았다.

```text
ERROR: null root node returned by UiTestAutomationBridge.
Missing UI label: (ANSI로 잘못 해석된 한글)
UI dump not ready after 3 reads
실제 원문: UI hierchary dumped to: /sdcard/anbu-window.xml
정정 후: api37-after-boot.json 457 bytes / api37-synthetic-gap.json 590 bytes
Missing UI label: DB 기록 확인 (추가 내보내기 미실행)
```
