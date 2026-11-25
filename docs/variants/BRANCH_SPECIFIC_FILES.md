# 동결 후 변형 전용 파일

`common-freeze-v1` 이후 아래 파일·선언만 release 브랜치에서 수정한다. main에서는 이 변형 전용 지점을 수정하지 않는다.

| 경로 | 허용 범위 |
|---|---|
| app/variant.properties | variant, versionName, versionCode |
| app/src/main/res/values/variant_strings.xml | 실제 변형의 연락 동작·결과 설명 |
| app/src/main/java/com/kghc4232/anbu/notify/SmsGatewayFactory.kt | 게이트웨이·시험 문자·온보딩·설정 확장점 연결 |
| app/src/main/AndroidManifest.xml | 자동 발송 변형에서만 문자 권한, telephony feature(required=false), 결과 receiver(exported=false) 선언 줄 |
| release/send-sms 전용 신규 파일 | 자동 발송 패키지·권한 설명 단계와 해당 변형 전용 리소스·검증 코드. debug·테스트·CI 실제 발송 금지 유지 |
| docs/store/send-sms/ | 자동 발송 제출 자료 |
| docs/store/sendto/ | 문자 앱 전환 제출 자료 |

나머지는 공통 파일이다. 공통 문제는 main 기준 브랜치의 PR로 수정하고 병합한 뒤 두 release 브랜치로 merge commit을 가져온다. 매니페스트 전체를 변형별로 덮어쓰지 않는다. `release/send-sms` 신규 파일은 공통 또는 문자 앱 전환 브랜치에 역병합하지 않는다.
