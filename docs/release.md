# 출시 빌드

## 업로드 키 (한 번만)

저장소 밖에 만든다. 비밀번호는 명령이 물어볼 때 입력한다.

```bash
mkdir -p ~/keys
keytool -genkeypair -v -keystore ~/keys/dodoripyo-upload.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

`keytool`이 없으면 `"/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool"`을 쓴다.

keystore 파일과 비밀번호는 비밀번호 관리자 등에 따로 백업한다. Play Console에서 **Play 앱 서명**을 쓰면
업로드 키를 잃어도 재설정을 요청할 수 있다.

## 서명 값

`local.properties`(커밋 금지)에 넣는다. 경로는 절대 경로로 쓴다.

```properties
release.storeFile=/Users/<이름>/keys/dodoripyo-upload.jks
release.storePassword=<비밀번호>
release.keyAlias=upload
release.keyPassword=<비밀번호>
```

환경 변수 `DODORIPYO_STORE_FILE`, `DODORIPYO_STORE_PASSWORD`, `DODORIPYO_KEY_ALIAS`,
`DODORIPYO_KEY_PASSWORD`로 넣어도 된다. 네 값 중 하나라도 없으면 **서명 없이** 빌드된다.

## 만들기

```bash
./gradlew bundleRelease     # app/build/outputs/bundle/release/app-release.aab (Play에 올림)
./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk (기기 점검용)
jarsigner -verify app/build/outputs/bundle/release/app-release.aab   # "jar verified."
```

- `app/build/outputs/mapping/release/mapping.txt`는 난독화를 되돌리는 파일이다. 올린 버전마다 보관한다.

## 버전 규칙

- `versionName`: `주.부.수`. 큰 개편은 주, 기능 추가는 부, 수정만 있으면 수를 올린다. 첫 출시는 `1.0.0`.
- `versionCode`: Play에 올릴 때마다 1씩 올린다. 되돌리거나 다시 쓰지 않는다.
  DB 스키마를 바꾼 배포는 특히 꼭 올린다(자동 백업 복원이 버전 번호를 본다).

## 실기기 점검

> **주의:** 디버그 키로 서명한 `com.dodoripyo.app`이 이미 있으면 출시 APK를 덮어 설치할 수 없다.
> 삭제하면 기록이 사라지므로 **먼저 설정 → `백업 내보내기`로 파일을 만들고**, 삭제·설치 뒤 `백업 가져오기`로 되돌린다.

```bash
adb install app/build/outputs/apk/release/app-release.apk
```

- [ ] 연습 시작 → 세트 체크 → 종료 → 저장, 기록 상세
- [ ] 메트로놈 재생·정지, 화면 끄고 재생, 알림의 정지
- [ ] 튜너 (마이크 권한, 음 감지, 기준음)
- [ ] 연습 중 튜너: 메트로놈을 스피커로 켜고 롱톤, 일시정지하거나 화면을 벗어나면 마이크 표시등이 꺼짐
- [ ] 곡·연습 항목·루틴 추가와 수정
- [ ] 백업 내보내기 → 가져오기
- [ ] 의견 보내기: 사진을 붙여 보내고 Waypoint 의견함에서 확인. 비행기 모드에서 보내면 쓴 내용이 남고 [다시 보내기]가 보임
- [ ] 앱을 끄고 다시 켜서 진행 중 연습 이어하기
