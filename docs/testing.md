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

## 에뮬레이터를 껐다 켜도 데이터 지키기

에뮬레이터는 정상적으로 끄고 켜면 앱 데이터를 그대로 둔다. 사라졌다면 아래 중 하나다.

| 원인 | 어떻게 보이나 | 막는 방법 |
| --- | --- | --- |
| Quick Boot가 예전 스냅샷을 불러옴 | 앱은 있는데 기록이 며칠 전 상태로 돌아감 | 아래 '설정' 1번이나 2번 |
| 같은 에뮬레이터에서 기기 테스트를 돌림 | 디버그 앱이 지워졌거나 비어 있음 | 테스트용 에뮬레이터를 따로 만든다 |
| Device Manager에서 `Wipe Data`를 누름 | 에뮬레이터 전체가 처음 상태 | 누르지 않는다. `Cold Boot`는 데이터를 지우지 않는다 |
| 앱을 지우고 다시 설치함 | 디버그 앱만 비어 있음 | 지우지 말고 덮어 설치한다(`adb install -r`) |

스냅샷에는 앱 데이터까지 들어 있다. 끌 때 스냅샷이 저장되지 않으면(자동 저장 끔, 강제 종료, PC 종료)
다음에 켤 때 그 이전 스냅샷의 상태로 돌아간다.
([공식 문서](https://developer.android.com/studio/run/emulator-snapshots))

### 설정

1. **권장: 항상 Cold Boot로 켜기.** Device Manager → 에뮬레이터 `⋮` → `Edit` → `Additional settings` →
   `Emulated Performance`에서 `Cold boot`를 고른다. 켜는 시간은 길어지지만 디스크에 있는 최신 데이터로 켜진다.
2. Quick Boot를 계속 쓰려면 에뮬레이터 `⋯` → `Snapshots` → `Settings`에서
   `Auto-save current state to Quickboot`를 `Yes`로 두고, 창을 닫은 뒤 저장이 끝날 때까지 기다린다.
3. 기기 테스트는 다른 에뮬레이터에서만 돌린다. `connectedDebugAndroidTest`는 끝나면 앱을 지운다.

```bash
adb devices                                       # 켜진 에뮬레이터 확인
ANDROID_SERIAL=<테스트용 id> ./gradlew connectedDebugAndroidTest
```

### 확인

1. 연습 기록을 하나 만들고 에뮬레이터를 끈다.
2. 다시 켜서 기록이 남아 있는지 본다.

남겨야 할 기록이 있으면 설정 → `백업 내보내기`로 파일을 만들고 PC로 복사해 둔다. 에뮬레이터 안에만 두면 함께 사라질 수 있다.

```bash
adb pull /sdcard/Download/<백업 파일 이름>
```
