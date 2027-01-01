# 도돌이표 (com.dodoripyo.app)

악기 연습 기록 + 메트로놈 + 튜너 안드로이드 앱. 헬스 앱처럼 "세션 → 연습 항목 → 세트"로 연습을 기록하고, 곡별 메트로놈 설정을 저장하며, 연습량에 따라 레벨이 오른다.

- 기획: `docs/planning.md` (화면, 기능, 데이터 모델, MVP 범위, 결정 Q1~Q29)
- 설계: `docs/design.md` (기술 스택, 패키지 구조, DB 스키마, 화면 상태, 엔진, 성장 계산, 결정 D1~D9)
- 작업 단위(티켓)는 사용자가 별도 PMS에서 관리한다. 요청받은 티켓 범위만 작업한다.

기획·설계와 다르게 구현해야 할 이유가 생기면, 코드를 바꾸기 전에 먼저 사용자에게 묻는다.

## 기술 스택 (확정)

- Kotlin, Jetpack Compose + Material 3, MVVM (ViewModel + StateFlow)
- Coroutines + Flow, Navigation Compose (타입 안전 라우트)
- Room (KSP) + DataStore Preferences, Hilt, kotlinx.serialization
- 오디오: 메트로놈은 AudioTrack 직접 합성, 튜너는 AudioRecord + YIN 직접 구현
- 단일 모듈(app), minSdk 26
- 테스트: JUnit, Turbine, Room 인메모리 DB. 코드 규칙: ktlint

새 라이브러리는 사용자 승인 없이 추가하지 않는다. 버전은 `gradle/libs.versions.toml`에서만 관리한다.

## 명령어

```bash
./gradlew assembleDebug        # 빌드
./gradlew testDebugUnitTest    # 단위 테스트
./gradlew ktlintCheck          # 코드 규칙 검사
./gradlew ktlintFormat         # 자동 정리
./gradlew connectedDebugAndroidTest  # 기기·에뮬레이터 테스트 (연결 필요)
```

기기 테스트는 끝나면 앱을 지워 데이터가 사라진다. 실사용 폰이 아닌 에뮬레이터에서 돌린다.

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest
# 연습 주요 흐름 UI 테스트만
ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.dodoripyo.app.PracticeFlowTest
```

작업을 마치기 전에 빌드, 단위 테스트, ktlintCheck가 통과해야 한다.

## 패키지 구조

```
com.dodoripyo.app
├─ navigation/      하단 탭(기록·라이브러리·메트로놈·튜너·프로필), 라우트
├─ feature/         log, session, library, metronome, songs, books, tuner, instruments, settings, feedback, profile, guide
├─ data/repository/ 저장소 (Room 엔티티 ↔ domain 모델 변환)
├─ domain/model/    화면과 로직이 쓰는 모델
├─ domain/progress/ XP·레벨·잔디·연속일·업적 계산 (순수 Kotlin)
├─ core/database/   AppDatabase, entity/, dao/, migration/
├─ core/datastore/  설정
├─ core/audio/      MetronomeEngine, ClickSynth, TunerEngine, PitchDetector
├─ core/feedback/   의견 전송, 사진 줄이기 (앱에서 인터넷을 쓰는 유일한 곳)
├─ core/designsystem/ 테마, 공용 컴포넌트
├─ core/common/     시간·UUID 도구
└─ service/         PracticeService (Foreground Service)
```

## 아키텍처 규칙

- feature 패키지끼리 서로 import하지 않는다. 화면 이동은 navigation으로만 한다.
- 기능 폴더는 `XxxScreen.kt`, `XxxViewModel.kt`, `XxxUiState.kt`를 기본으로 한다.
- 화면은 ViewModel의 `StateFlow<XxxUiState>` 하나만 구독하고, 사용자 행동은 ViewModel의 `onXxx()` 함수로 보낸다. 한 번만 일어나는 일(토스트, 화면 이동)은 별도 이펙트 채널로 보낸다.
- Composable에서 Repository, DAO, 오디오 엔진을 직접 부르지 않는다.
- Room 엔티티는 `core/database` 밖으로 나가지 않는다. Repository가 domain 모델로 바꿔 내보낸다.
- `domain/progress`는 android.* 를 import하지 않는다. 단위 테스트로 검증한다.
- 오디오 엔진은 Hilt 싱글톤 인스턴스 하나다. 재생 시작·정지는 PracticeService를 거치고, 서비스가 재생 중 Foreground 상태를 관리한다. 메트로놈 탭과 미니 메트로놈은 같은 엔진을 쓴다.

## 데이터 규칙

- 모든 id는 UUID 문자열. 모든 테이블에 `updated_at`. 시각은 epoch 밀리초(Long).
- 사용자 데이터는 삭제하지 않고 `archived_at`으로 보관한다 (악기, 항목, 곡, 루틴). 악기와 교재만 사용자가 원하면 아예 삭제할 수 있다. 악기는 그 악기의 연습 기록도 함께 지우고, 교재는 연습 기록을 남긴다.
- XP, 레벨, 잔디, 연속 연습일은 저장하지 않고 기록에서 계산한다. 업적만 저장한다.
- 스키마 변경은 버전을 올리고 Migration을 작성한다. `fallbackToDestructiveMigration`은 쓰지 않는다. `exportSchema = true`로 스키마 JSON을 커밋한다.
- 백업 파일(`core/backup`): DB 구조나 백업 형식을 바꿀 때마다 `BackupData.FORMAT_VERSION`을 올리고, 같은 작업에서 (1) `BackupMigrations.kt`에 `이전 버전 → 새 버전` 변환 함수를 더하고 (2) 이전 버전 앱이 내보낸 샘플 JSON을 `app/src/test/resources/backup/format-N.json`에 두고 가져오기 테스트(`BackupCompatibilityTest`)를 추가한다. 새 필드는 모두 기본값을 둔다.
- 백업 가져오기 규칙: `ignoreUnknownKeys = true`, `formatVersion`이 현재보다 낮으면 버전별 변환을 거쳐 받고 높을 때만 거부한다. `appVersion`은 기록용이라 검사에 쓰지 않는다.
- 진행 중 세션은 세트 체크·항목 이동마다 즉시 DB에 쓴다. 경과 시간은 타이머 누적이 아니라 저장된 시각으로 계산한다.

## 오디오 규칙

- 메트로놈 박 간격은 타이머(delay, Handler)가 아니라 샘플 수로 계산한다. 소수점 오차는 누적해 다음 박에 반영한다.
- 오디오 스레드에서 메모리 할당, 로그, 락을 피한다.
- 화면의 박 표시는 AudioTrack 재생 위치(timestamp) 기준으로 맞춘다.
- 튜너는 튜너 화면이나, 튜너를 켠 연습 화면이 보일 때만 마이크를 연다. 권한이 없으면 요청 화면을 보여 준다.
- 다른 앱 소리와 함께 재생한다 (D7). 오디오 포커스로 다른 앱을 멈추지 않는다.

## 코드 스타일

- ktlint 기본 규칙을 따른다. 와일드카드 import 금지.
- 화면에 보이는 문구는 모두 `res/values/strings.xml`(한국어)에 둔다. 코드에 한글 문자열을 하드코딩하지 않는다.
- 색, 글꼴, 간격은 `core/designsystem`의 테마 값을 쓴다.
- `!!` 금지. nullable은 명시적으로 처리한다.
- 공개 함수와 클래스 이름은 영어, 주석과 커밋 메시지는 한국어 가능.

## 테스트

- 필수: `domain/progress` 계산, 메트로놈 박 간격 계산, 센트 계산, DAO 쿼리(인메모리 Room).
- 버그를 고칠 때는 재현 테스트를 먼저 쓴다.
- 테스트를 건너뛰거나 지워서 통과시키지 않는다.

## 작업 방식

- 한 번에 한 티켓. 관련 없는 파일은 고치지 않는다.
- 큰 변경(스키마, 패키지 구조, 새 라이브러리) 전에는 계획을 먼저 말하고 확인받는다.
- 작업이 끝나면 바뀐 내용, 테스트 결과, 남은 일을 짧게 정리한다.
