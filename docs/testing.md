# 점검 방법

## 안드로이드 자동 백업·복원 (D9)

아래는 디버그 빌드(`com.dodoripyo.app.debug`) 기준이다. 출시 빌드는 `.debug`를 뺀다.

백업 대상은 Room DB와 DataStore 설정이다. 규칙은 `res/xml/data_extraction_rules.xml`(Android 12 이상),
`res/xml/backup_rules.xml`(11 이하)에 있다.

> **주의:** 아래 순서는 앱을 삭제한다. 복원에 실패하면 기록이 사라진다.
> 실사용 폰에서는 먼저 앱의 설정 → `백업 내보내기`로 파일을 만들고 PC에도 복사해 둔다.
> `adb pull /sdcard/Download/<백업 파일 이름>`

삭제 전과 같은 키로 서명한 APK를 다시 설치해야 한다. 같은 PC에서 만든 디버그 APK면 된다.

### 순서

```bash
./gradlew assembleDebug
adb devices                          # 기기가 하나인지 확인 (여럿이면 adb -s <id>)

# 1. 지금 상태를 적어 둔다 (끝나고 되돌린다)
adb shell bmgr enabled
adb shell bmgr list transports       # * 표시가 지금 transport

# 2. 기기 안에 저장하는 테스트용 transport로 바꾼다 (Google 계정 불필요)
adb shell bmgr enable true
adb shell bmgr transport com.android.localtransport/.LocalTransport

# 3. 앱에서 확인할 값을 만든다: 기록 몇 개, 설정 변경(예: 기준음 442, 연속일 20분)

# 4. 백업
adb shell bmgr backupnow com.dodoripyo.app.debug    # "result: Success"가 나와야 한다

# 5. 앱 삭제 → 재설치 (설치할 때 자동으로 복원된다)
adb uninstall com.dodoripyo.app.debug
adb install app/build/outputs/apk/debug/app-debug.apk

# 6. 앱을 열어 기록, 레벨, 설정이 3번과 같은지 확인

# 7. 1번에서 적어 둔 값으로 되돌린다
adb shell bmgr transport <원래 transport>
adb shell bmgr enable <원래 값: true 또는 false>
```

`list transports`에 LocalTransport가 없으면 `android/com.android.internal.backup.LocalBackupTransport`를 쓴다.

설치 뒤에도 비어 있으면 직접 복원한다.

```bash
adb shell bmgr list sets                       # 복원 묶음의 토큰 확인
adb shell bmgr restore <토큰> com.dodoripyo.app.debug
```

### 확인할 것

- [ ] 연습 기록, 곡, 연습 항목, 루틴이 같다
- [ ] 레벨, 연속 연습일, 업적이 같다
- [ ] 설정(기본 악기, 기준음, 표기, 소리, 음량, 강조 색, 연속일 기준)이 같다

### 알아 둘 점

- 실제 폰 교체 복원은 Google 계정 백업이나 기기 간 전송을 쓴다. 위 순서는 규칙 파일을 확인하는 방법이다.
- 옛 스키마의 DB가 복원되면 Migration으로 연다 (`MigrationTest`). 파괴적 마이그레이션은 쓰지 않는다.
- 자동 백업은 기본으로 더 높은 `versionCode`의 백업을 낮은 버전 앱에 복원하지 않는다.
  그래서 스키마를 바꿔 배포할 때는 `versionCode`를 꼭 올린다.
