# CR-01 재시도

1. 편집 helper 문자열 오류 1회 정정(앱 코드 적용 전).
2. 제 검증 두 개가 겹쳐 connected logcat 파일 잠금 FAILED. 이전 실행 중단, 이후 계측 단독 실행.
3. 기존 DataStore 재생성 테스트의 Windows atomicMove AccessDenied FAILED. 테스트/버전 수정 없이 전체 종료 후 JVM과 계측을 분리해 재실행.

원인 20줄(로컬 경로 정규화):
java.nio.file.AccessDeniedException: [local-temp] -> [local-temp]
	at java.base/sun.nio.fs.WindowsException.translateToIOException(WindowsException.java:89)
	at java.base/sun.nio.fs.WindowsException.rethrowAsIOException(WindowsException.java:103)
	at java.base/sun.nio.fs.WindowsFileCopy.move(WindowsFileCopy.java:310)
	at java.base/sun.nio.fs.WindowsFileSystemProvider.move(WindowsFileSystemProvider.java:287)
	at java.base/java.nio.file.Files.move(Files.java:1319)
	at okio.NioSystemFileSystem.atomicMove(NioSystemFileSystem.kt:78)
	at androidx.datastore.core.okio.OkioStorageConnection.writeScope(OkioStorage.kt:140)
	at androidx.datastore.core.DataStoreImpl.writeData$datastore_core_release(DataStoreImpl.kt:356)
	at androidx.datastore.core.DataStoreImpl$transformAndWrite$2.invokeSuspend(DataStoreImpl.kt:345)
	at kotlin.coroutines.jvm.internal.BaseContinuationImpl.resumeWith(ContinuationImpl.kt:33)
	at kotlinx.coroutines.DispatchedTask.run(DispatchedTask.kt:101)
	at kotlinx.coroutines.test.TestDispatcher.processEvent$kotlinx_coroutines_test(TestDispatcher.kt:24)
	at kotlinx.coroutines.test.TestCoroutineScheduler.tryRunNextTaskUnless$kotlinx_coroutines_test(TestCoroutineScheduler.kt:99)
	at kotlinx.coroutines.test.TestBuildersKt__TestBuildersKt$runTest$2$1$workRunner$1.invokeSuspend(TestBuilders.kt:327)
	at kotlin.coroutines.jvm.internal.BaseContinuationImpl.resumeWith(ContinuationImpl.kt:33)
	at kotlinx.coroutines.DispatchedTask.run(DispatchedTask.kt:101)
	at kotlinx.coroutines.EventLoopImplBase.processNextEvent(EventLoop.common.kt:263)
	at kotlinx.coroutines.BlockingCoroutine.joinBlocking(Builders.kt:95)
	at kotlinx.coroutines.BuildersKt__BuildersKt.runBlocking(Builders.kt:69)
4. 최종 단독 connected 실행의 APK 설치 실패(테스트 0). 아래는 실제 오류 전체(원문이20줄보다 짧음).

```
AndroidTestRunner failed on emulator-5554
java.lang.RuntimeException: Failed to install APK app/build/outputs/apk/debug/app-debug.apk: Performing Streamed Install
adb.exe: failed to install app-debug.apk:
at com.android.tools.androidtest.testengine.adb.AdbApkInstaller.installApk(AdbApkInstaller.kt:162)
at com.android.tools.androidtest.testengine.adb.AndroidTestRunner.run(AndroidTestRunner.kt:74)
at com.android.tools.androidtest.testengine.descriptor.AndroidDeviceDescriptor$execute$runnerThread$1.run(AndroidDeviceDescriptor.kt:329)
at java.base/java.lang.Thread.run(Thread.java:1474)
BUILD SUCCESSFUL in 35s
```

설치 복구 시도: (1) Gradle 스트리밍 설치 실패 (2) adb install --no-streaming -r로 APK 복사 성공 후 설치 응답 없음, 중단 (3) 기존 AVD adb reboot도 응답 없음, 클라이언트 중단. 데이터 초기화·AVD 삭제·이미지/버전 변경·호스트 인증 키 조작 없음. §5에 따라 중단, 사용자 기기 상태 확인 필요.

## 2026-11-18 재개 진단(설치 전)



Name   : adb.exe
Source : C:\Users\ditmd\AppData\Local\Android\Sdk\platform-tools\adb.exe
Path   : C:\Users\ditmd\AppData\Local\Android\Sdk\platform-tools\adb.exe




Android Debug Bridge version 1.0.41
Version 37.0.1-15733141
Installed as C:\Users\ditmd\AppData\Local\Android\Sdk\platform-tools\adb.exe
Running on Windows 10.0.26200

List of devices attached
emulator-5554          device product:sdk_gphone16k_x86_64 model:sdk_gphone16k_x86_64 device:emu64xa16k transport_id:1
emulator-5556          device product:sdk_gphone64_x86_64 model:sdk_gphone64_x86_64 device:emu64xa transport_id:3


Get-Command adb -All 결과는 SDK platform-tools 1개. 여러 adb 경로 없음. 두 기기는 device이므로 kill/start-server 하지 않음.
2026-11-18 API35 UI 점검 중 device offline. 다른 adb 도구에 영향을 줄 수 있음을 기록하고 사용자 지침에 따라 kill/start-server를 이번 세션 1회만 수행.
List of devices attached
emulator-5554          device product:sdk_gphone16k_x86_64 model:sdk_gphone16k_x86_64 device:emu64xa16k transport_id:1
emulator-5556          device product:sdk_gphone64_x86_64 model:sdk_gphone64_x86_64 device:emu64xa transport_id:5

