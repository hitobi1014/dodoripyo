# 악기 연습 앱 설계서 (안드로이드)

Dec 12, 2026

## 설계 원칙과 범위

이 문서는 기획서 1.0(MVP) 범위를 Kotlin 네이티브 앱으로 만들기 위한 구조를 정한다. 구현은 Claude Code가 하므로, 여기서 정한 구조와 이름이 그대로 CLAUDE.md와 코드 규칙의 기준이 된다. "D" 번호가 붙은 항목은 MINJUN이 고를 선택지이고, 각 항목에 추천을 적었다.

- **로컬 우선**: 1.0은 서버 없이 기기 안 DB에만 저장한다. 저장 코드는 Repository 뒤에 숨겨 나중에 동기화를 붙여도 화면 코드는 바뀌지 않게 한다.
- **단방향 데이터 흐름**: 화면은 ViewModel이 내보내는 상태 하나를 그리고, 사용자의 행동은 이벤트로 ViewModel에 보낸다. 화면이 DB를 직접 만지지 않는다.
- **동기화 대비**: 모든 id는 UUID, 모든 테이블에 updatedAt, 삭제는 archivedAt(보관)으로 한다.
- **계산 값은 저장하지 않음**: XP, 레벨, 잔디, 연속 연습일은 기록에서 계산한다. 저장하는 것은 원본 기록과 업적뿐이다.
- **위험한 부분 먼저**: 메트로놈 박 정확도와 튜너 음 감지는 화면보다 먼저 작은 실험으로 검증한다.
- **통신**: 앱이 인터넷을 쓰는 곳은 설정의 의견 보내기 하나다 (#184). 나머지 기능은 모두 오프라인으로 동작한다.
- **범위 밖**: 연습 기록을 다루는 서버, 로그인, 동기화, 광고, 캐릭터 그림. 단 데이터 구조는 이들을 막지 않게 만든다.

## 기술 스택

UI는 Jetpack Compose, 화면 구조는 MVVM으로 확정했다. D1\~D9도 모두 추천안대로 확정했고, "추천" 표시는 안드로이드 표준 조합이라 따로 바꾸지 않는 한 그대로 간다. 라이브러리 버전은 프로젝트를 만들 때 최신 안정 버전으로 정하고 Version Catalog(libs.versions.toml)에 모은다.

| 영역 | 선택 | 상태 | 이유 |
| --- | --- | --- | --- |
| 언어 | Kotlin | 확정 |  |
| UI | Jetpack Compose + Material 3 | 확정 | 구글 권장, Kotlin만으로 화면 작성 |
| 화면 구조 | MVVM (ViewModel + StateFlow) | 확정 | 공식 가이드 기본형 |
| 비동기 | Kotlin Coroutines + Flow | 추천 | Room·Compose와 바로 연결됨 |
| 화면 이동 | Navigation Compose (타입 안전 라우트) | 추천 | 공식 라이브러리 |
| 홈 화면 위젯 | Jetpack Glance | 확정 (2026-12-31) | Compose와 비슷하게 쓰고 크기 변화에 맞추기 쉬움 |
| 로컬 DB | Room (KSP) | 추천 | 관계·집계 쿼리, 마이그레이션 |
| 설정 저장 | DataStore (Preferences) | 추천 | 기본 악기, 기준음 같은 키-값 |
| 의존성 주입 | Hilt | 확정 (D1) |  |
| 메트로놈 소리 | AudioTrack 직접 합성 (부족하면 Oboe) | 확정 (D2) |  |
| 튜너 감지 | YIN 직접 구현 | 확정 (D3) |  |
| 백그라운드 | Foreground Service (mediaPlayback) | 추천 | 화면이 꺼져도 메트로놈·세션 유지 |
| 날짜·시간 | java.time | 추천 | 최소 SDK 26부터 기본 제공 |
| 직렬화 | kotlinx.serialization | 추천 | 백업 파일(JSON), 라우트 인자 |
| 모듈 | 단일 모듈 + 패키지 분리 | 확정 (D4) |  |
| 최소 SDK | 26 (Android 8.0) | 확정 (D5) |  |
| 테스트 | JUnit + Turbine(Flow) + Room 인메모리 DB | 추천 | 계산 로직과 DB 쿼리를 먼저 테스트 |
| 코드 규칙 | ktlint (또는 detekt) | 추천 | Claude Code가 지킬 규칙을 도구로 강제 |

## 아키텍처

화면(UI)은 ViewModel의 상태만 그리고, ViewModel이 저장소·성장 계산·오디오 엔진을 조합한다. 화면에서 DB나 오디오를 직접 부르지 않는다.

```mermaid
flowchart TD
  UI["UI: Compose 화면 (feature/*/XxxScreen)"]
  VM["ViewModel: 상태(StateFlow) 하나를 내보내고 이벤트를 받는다"]
  UI -- 이벤트 --> VM
  VM -- 상태 --> UI
  VM --> R["Repository<br/>data/repository"]
  VM --> P["성장 계산<br/>domain/progress, 순수 Kotlin"]
  VM --> A["오디오 엔진<br/>Metronome·Tuner Engine"]
  R -- 읽기·쓰기 --> D["Room DB · DataStore<br/>core/database, core/datastore"]
  S["PracticeService<br/>Foreground Service, 알림"] -- 재생 제어 --> A
```

오디오 엔진은 앱 전체에서 하나(Hilt 싱글톤)이고, 재생 중에는 PracticeService가 Foreground Service로 떠 있어서 화면이 바뀌거나 꺼져도 메트로놈이 끊기지 않는다. 재생 시작·정지는 서비스를 거치고, BPM 같은 설정 값은 정지 중에도 화면이 엔진에서 읽고 바꾼다. 성장 계산은 저장소가 준 기록만 받아 계산하는 순수 함수라 단위 테스트로 검증한다.

## 패키지 구조

단일 모듈(app) 안에서 패키지로 경계를 나누는 안을 추천한다(D4). 기능(feature)마다 화면, ViewModel, 상태를 모으고, 여러 기능이 같이 쓰는 것은 core와 data에 둔다. 패키지 이름의 앞부분은 `com.dodoripyo.app`으로 정했다 (D6).

```text
com.dodoripyo.app
├─ MainActivity.kt, PracticeApp.kt      앱 시작점, Application
├─ navigation/                          하단 탭, 라우트 정의
├─ feature/
│  ├─ log/          기록 탭 홈 (연속일·잔디·시작 버튼·최근 세션)
│  ├─ session/      연습 진행, 세션 요약, 사후 입력
│  ├─ library/      연습 항목·카테고리·루틴 관리, 항목별 이전 기록
│  ├─ metronome/    메트로놈 탭
│  ├─ songs/        곡 목록, 곡 편집, 곡 폴더
│  ├─ books/        교재 목록, 교재 편집, 챕터 완료 체크
│  ├─ tuner/        튜너 탭
│  ├─ instruments/  악기 관리
│  ├─ profile/      프로필 탭 (레벨·내 오케스트라·악기별 연습 시간·업적·설정 진입)
│  ├─ guide/        첫 사용 안내 (기록·라이브러리)
│  ├─ settings/     설정, 백업·복원
│  └─ feedback/     의견 보내기
├─ data/
│  └─ repository/   Song, SongFolder, Book, PracticeItem, Routine, Session, Instrument, Settings, Progress, Feedback 저장소
├─ domain/
│  ├─ model/        화면과 로직이 쓰는 모델 (DB 타입과 분리)
│  └─ progress/     XP·레벨·잔디·연속일·업적 계산 (순수 Kotlin)
├─ core/
│  ├─ database/     AppDatabase, entity/, dao/, migration/
│  ├─ datastore/    설정 저장
│  ├─ audio/        MetronomeEngine, ClickSynth, TunerEngine, PitchDetector
│  ├─ feedback/     FeedbackClient(의견 전송), FeedbackPhotoReader(사진 줄이기)
│  ├─ designsystem/ 테마, 색, 공용 컴포넌트
│  └─ common/       시간·UUID 등 도구
└─ service/
   └─ PracticeService.kt   메트로놈 재생·진행 중 세션을 유지하는 Foreground Service
```

**규칙 (CLAUDE.md에 옮길 내용)**

- 한 기능 패키지는 다른 기능 패키지를 import하지 않는다. 화면 사이 이동은 navigation만 한다.
- 기능 폴더는 `XxxScreen.kt`(Composable), `XxxViewModel.kt`, `XxxUiState.kt`(상태와 이벤트) 세 파일을 기본으로 한다.
- Room 엔티티는 core/database 밖으로 나가지 않는다. Repository가 domain 모델로 바꿔 내보낸다.
- domain/progress는 안드로이드 클래스를 쓰지 않아 단위 테스트로만 검증한다.

## DB 스키마

Room 테이블 16개와 DataStore 설정으로 구성한다. 모든 id는 UUID 문자열, 시각은 epoch 밀리초(Long), 목록 값은 JSON 문자열(TypeConverter)로 저장한다. 표에서 공통 컬럼(id, updated\_at)은 생략했다.

| 테이블 | 주요 컬럼 | 관계·비고 |
| --- | --- | --- |
| instrument | name, color, archived\_at, instrument\_key | instrument\_key는 악기의 조(v13). 비어 있으면 이름에 맞는 조, 모르는 이름이면 C다. 보관(Q11)이 기본. 삭제하면 끝낸 practice\_session을 함께 지우고 song, book, routine의 instrument\_id를 비운다 (#210) |
| song | title, composer, memo, bpm, target\_bpm, beats\_per\_bar, beat\_unit, bpm\_basis, subdivision, accent\_first, rhythm, accents, sound, instrument\_id, favorite, sections, archived\_at | bpm\_basis = 박 단위 또는 점음표 (Q2). instrument\_id 선택 (Q4). favorite은 v8, sections는 v10에서 추가 |
| song\_folder | name, memo, sort\_order, archived\_at | sort\_order는 만든 순서. v9에서 추가 |
| song\_folder\_item | folder\_id, song\_id, sort\_order | (folder\_id, song\_id)는 고유. sort\_order는 연주 순서. folder 삭제 시 함께 삭제. 보관한 곡의 행은 남겨 자리를 지킨다. v9에서 추가 |
| book | title, author, memo, instrument\_id, archived\_at | 제목만 필수. 달성률은 저장하지 않고 챕터에서 계산. v7에서 추가. 삭제하면 섹션·챕터·routine\_item을 지우고 기록의 chapter\_id를 비운다. 기록이 있는 practice\_item은 book\_id를 비워 보관하고 없으면 지운다 (#222) |
| book\_section | book\_id, name, sort\_order, archived\_at | 교재의 섹션. v11에서 추가 |
| book\_chapter | book\_id, section\_id, number, name, done\_at, archived\_at | (book\_id, section\_id, number)는 고유. done\_at은 사용자가 직접 체크한 시각. 챕터 수를 줄이면 보관. v7에서 추가 |
| item\_category | name, sort\_order, kind, archived\_at | kind = SONG, BOOK, CUSTOM. 첫 실행 때 곡·기본기 생성 (Q29). archived\_at은 v2에서 추가. BOOK은 첫 교재를 만들 때 생성. SONG과 BOOK은 보관·이름 변경 불가 |
| practice\_item | category\_id, name, type, default\_targets, rest\_seconds, memo, song\_id, xp\_per\_rep, last\_bpm, last\_beats, last\_subdivision, last\_sound, last\_beat\_unit, last\_rhythm, last\_accents, book\_id, section\_id, archived\_at | 곡을 만들면 SONG 카테고리 항목이 함께 생김 (Q27). song\_id와 section\_id는 고유 |
| routine | name, folder, favorite, instrument\_id, sort\_order, archived\_at |  |
| routine\_item | routine\_id, item\_id, sort\_order, targets, rest\_seconds | routine 삭제 시 함께 삭제. 타입은 항목에서 읽으므로 루틴에 담겼거나 연습 기록이 있는 항목은 타입을 바꾸지 못함 |
| practice\_session | instrument\_id, routine\_id, started\_at, ended\_at, active\_seconds, status, source, routine\_completed, memo | status = IN\_PROGRESS, DONE. source = LIVE, MANUAL (Q23) |
| session\_item | session\_id, item\_id, sort\_order, active\_seconds, metro\_bpm, metro\_beats, metro\_subdivision, metro\_beat\_unit, metro\_rhythm, metro\_accents, memo, rest\_seconds, chapter\_id | chapter\_id는 교재 항목을 담을 때의 현재 챕터. session 삭제 시 함께 삭제 |
| item\_note | item\_id, session\_item\_id, body, created\_at, pinned\_at | v12에서 추가. 항목 메모의 이력. 세션 항목을 지우면 session\_item\_id만 비운다. v11까지의 session\_item.memo는 여기로 옮겼고 그 열은 더 쓰지 않는다 |
| set\_log | session\_item\_id, set\_index, target, actual, bpm, done\_at, timer\_remaining\_ms, chapter\_id | chapter\_id는 그 세트에서 연습한 교재 번호(v11). done\_at이 비어 있으면 미완료. 세션 종료 시 미완료 행 삭제 (Q20) |
| achievement | type, ref\_id, achieved\_at | 한 번 받으면 유지 |
| active\_session\_state | session\_id, current\_item\_index, rest\_ends\_at, paused\_at, paused\_total\_ms, item\_started\_at, set\_timer\_set\_id, set\_timer\_ends\_at | 진행 중 화면 복구용 한 행. rest\_seconds와 일시정지·항목 시각은 v3, 세트 타이머는 v4에서 추가 |

**DataStore 설정**: default\_instrument\_id, a4\_hz, note\_naming(C D E 또는 도레미), tuner\_key(튜너 탭에서 직접 고른 조, 없으면 연습 중인 악기나 기본 악기를 따라감. 기본 악기나 그 조가 바뀌거나 새 연습을 시작하면 지운다. 백업 형식 14부터 담는다), session\_tuner\_on(연습 중 튜너를 켰는지, 기본 꺼짐. 백업 형식 15부터 담는다), default\_sound, volume, accent\_color, streak\_min\_minutes(기본 10), mini\_metronome\_expanded(기본 true), last\_tab, home\_icon(홈에 세워 둔 악기, 없으면 지금 레벨의 악기. 백업 형식 10부터 담는다), reminder\_on(기본 꺼짐), reminder\_time(자정부터의 분), reminder\_days(월 1 ~ 일 7. 백업 형식 11부터 담는다). 백업하지 않는 기기 상태는 last\_opened\_at, reminder\_sent\_at, reminder\_offered(저장 화면에서 권했는지), seen\_guides(이미 본 첫 사용 안내)다. 설정 외에 첫 실행 기본 데이터 생성 여부를 남기는 내부 플래그 default\_data\_initialized와 알림 권한을 물었는지 남기는 notification\_permission\_asked를 둔다. 메트로놈의 마지막 설정은 metronome\_bpm, metronome\_beats\_per\_bar, metronome\_subdivision, metronome\_accent\_first, metronome\_rhythm, metronome\_accents, metronome\_beat\_unit, metronome\_bpm\_basis에 남기고(선택한 곡 id는 metronome\_song\_id), 소리와 음량은 default\_sound, volume을 함께 쓴다. 예비 박과 템포 올리기는 count\_in\_bars, tempo\_trainer\_on, tempo\_trainer\_start\_bpm, tempo\_trainer\_target\_bpm, tempo\_trainer\_step, tempo\_trainer\_every\_bars에, 구간 반복은 section\_loop에 남긴다. 폴리리듬은 polyrhythm\_selected, polyrhythm\_bpm과 줄마다(polyrhythm\_upper, polyrhythm\_lower) \_count, \_sound, \_volume, \_on에 남긴다.

**리듬과 강세(v5)**: rhythm은 패턴 이름, accents는 박마다 0(무음)·1(보통)·2(강)을 이어 쓴 문자열이다. v5에서 더한 열은 모두 비어 있을 수 있고, 비어 있으면 subdivision과 accent\_first로 읽는다. 저장할 때는 예전 열도 함께 채운다. v5의 백업 파일 형식은 2다.

**멈춘 세트 타이머(v6)**: 시간형 세트의 타이머를 켠 채 다른 항목으로 가면 타이머를 멈추고 남은 시간을 set\_log.timer\_remaining\_ms에 남긴다. 돌아와서 타이머를 켜면 그 시간부터 이어지고, 켜거나 세트를 끝내면 비운다. v6의 백업 파일 형식은 3이다.

**교재(v7)**: 교재를 만들면 BOOK 카테고리에 연습 항목이 하나 생기고(book\_id는 고유), 루틴과 세션은 그 항목을 쓴다. 현재 챕터는 완료하지 않은 첫 챕터이고 저장하지 않는다. 세션에 항목을 담을 때 그 챕터를 session\_item.chapter\_id에 남기므로, 루틴을 고치지 않아도 진도를 따라가고 지난 기록은 바뀌지 않는다. 모두 끝냈거나 챕터가 없으면 비워 둔다. 달성률은 완료한 챕터 ÷ 전체 챕터(소수점 버림)다. 사후 입력에는 챕터를 남기지 않는다.

**구간별 템포(v10)**: sections는 구간마다 bars, bpm, rhythm을 담은 JSON 배열이고 구간이 없으면 비어 있다. 늘 곡과 함께 읽으므로 테이블을 나누지 않는다. 구간이 있으면 bpm과 rhythm에는 1구간의 값을 함께 저장한다.

**교재 섹션(v11)**: 교재에 섹션이 있으면 섹션마다 연습 항목이 하나 생기고 practice\_item.section\_id로 이어진다. 섹션이 없는 교재는 지금처럼 section\_id가 빈 항목 하나를 쓴다. 한 세션에서 여러 번호를 연습할 수 있게 번호를 set\_log.chapter\_id에 남기고, 비어 있는 예전 세트는 session\_item.chapter\_id로 읽는다. 사후 입력에는 번호를 남기지 않는다.

**첫 사용 안내(#212)**: 화면은 `Modifier.coachTarget`으로 자리만 알리고, 안내의 순서와 문구는 feature/guide에 둔다. DodoripyoApp이 화면 전체를 덮는 자리에 GuideOverlay를 그린다. 기준 자리(anchor)가 나타나면 시작하고 화면에 없는 자리는 건너뛴다. UI 테스트는 seen\_guides를 채운 DataStore로 시작한다.

**백업 파일 형식**: 지금은 15이고(4에서 미니 메트로놈 펼침 설정, 5에서 교재와 챕터, 6에서 곡 즐겨찾기, 7에서 곡 폴더, 8에서 구간별 템포와 구간 반복, 9에서 폴리리듬, 10에서 홈 캐릭터, 11에서 연습 알림, 12에서 교재 섹션과 세트별 번호, 13에서 항목 메모 이력, 14에서 튜너에서 고른 조, 15에서 악기의 조와 연습 중 튜너를 더함) 1~14 형식도 가져온다.

**인덱스**: practice\_session(started\_at), practice\_session(instrument\_id), session\_item(item\_id), set\_log(session\_item\_id), practice\_item(category\_id). 항목별 이전 기록과 잔디 쿼리가 이 인덱스를 쓴다. 나머지 외래키 컬럼에도 인덱스를 둔다: session\_item(session\_id), routine\_item(routine\_id), routine\_item(item\_id), song(instrument\_id), song\_folder\_item(song\_id), routine(instrument\_id), practice\_session(routine\_id), active\_session\_state(session\_id). practice\_item(song\_id)는 고유 인덱스다.

**마이그레이션**: 스키마 버전 1부터 시작하고 exportSchema를 켜서 스키마 JSON을 저장소에 남긴다. 출시 후 변경은 반드시 Migration을 작성하고, 파괴적 마이그레이션(fallbackToDestructiveMigration)은 쓰지 않는다.

**의견 보내기(#184)**: 쓰는 중인 의견은 DB가 아니라 FeedbackRepository(싱글톤)의 메모리에 둔다. HttpURLConnection으로 `POST https://www.waypointlog.dev/api/feedback`에 JSON을 보내고, 연결 10초·응답 30초까지 기다린다. 의견 id(UUID)는 내용을 고칠 때마다 바꾸고 그대로 다시 보낼 때는 유지해, 서버가 같은 의견을 한 번만 저장한다. 사진은 긴 쪽 2,400px, 2MB 이하 JPEG로 다시 만들어 base64로 담는다. 서버가 사진만 저장하지 못했으면(`photoSaved: false`) 같은 id로 한 번 더 보낸다. 앱에 든 접수 키는 의견을 넣는 것만 할 수 있는 공개 값이다. Waypoint API 키는 앱에 넣지 않는다. 요청 규격은 waypoint 저장소 `backend-nest/README.md`의 "의견함"에 있다.

## 화면별 상태와 이벤트

화면마다 불변 데이터 클래스 하나(UiState)를 ViewModel이 StateFlow로 내보내고, 화면은 사용자 행동을 이벤트 함수로 부른다. 토스트나 화면 이동처럼 한 번만 일어나는 것은 별도 채널(이펙트)로 보낸다.

```kotlin
data class SessionUiState(
    val elapsedSeconds: Long = 0,
    val items: List<SessionItemUi> = emptyList(),
    val currentIndex: Int = 0,
    val restRemainingSeconds: Int? = null,
    val metronome: MiniMetronomeUi? = null,
    val isPaused: Boolean = false,
)

class SessionViewModel(...) : ViewModel() {
    val state: StateFlow<SessionUiState>
    fun onSetChecked(itemIndex: Int, setIndex: Int, actual: Int) { ... }
    fun onNextItem() { ... }
    fun onFinish() { ... }
}
```

| 화면 | 상태의 주요 필드 | 이벤트 |
| --- | --- | --- |
| 기록 홈 | 잔디(날짜별 분), 연속 연습일, 진행 중 세션 여부, 최근 세션 | 루틴으로 시작, 자유 기록 시작, 사후 입력, 악기 필터 |
| 전체 기록 | 달력·목록 구분, 보는 달의 날짜별 악기 시간, 이 달의 악기별 합계, 고른 날과 그날 기록 | 달 넘기기, 날짜 고르기, 악기 필터, 달력·목록 전환, 지난 연습 추가 |
| 이어서 하기 바 (하단 탭 공통) | 지금 항목 이름, 연습·휴식·일시정지 구분, 연습 시간 또는 남은 휴식 시간 | 연습 진행 화면 열기 |
| 연습 진행 | 경과 시간, 항목 목록(세트별 목표·실제·완료), 현재 항목, 지난번 기록, 항목별 메모 이력, 휴식 남은 시간, 미니 메트로놈, 튜너, 일시정지 | 세트 체크·취소, 실제 회수 수정, 세트 추가·삭제, 다음 항목, 항목 추가·순서 변경, 메모 추가·수정·고정·삭제, 메트로놈 조작, 튜너 켜기·크게 보기, 일시정지, 종료 |
| 세션 요약 | 총 시간, 항목별 완료 세트·BPM, 미완료 세트 수, 얻을 XP, 레벨 업 여부, 루틴 변경 여부 | 메모 입력, 저장, 저장하지 않고 끝내기, 루틴에 반영, 돌아가기 |
| 항목·루틴 관리 | 카테고리별 항목, 루틴 폴더·즐겨찾기, 검색어 | 항목·카테고리·루틴 추가·수정·보관, 항목 이전 기록 보기 |
| 메트로놈 | BPM, 박자, 리듬 패턴, 박별 강세, 소리, 음량, 예비 박, 템포 올리기, 재생 중, 예비 박 중, 현재 박, 선택된 곡, 구간과 지금 마디, 폴리리듬 두 줄과 지금 칸 | 재생·정지, 값 변경, 박 누르기, 탭 템포, 빠르기말 고르기, 곡에 저장, 구간에서 시작, 구간 재생 켜기·끄기, 반복, 기본·폴리리듬 전환, 줄 바꾸기 |
| 곡 | 곡 목록(목표 진행률, 즐겨찾기 묶음), 검색어, 정렬, 악기 필터 | 곡 선택(메트로놈 적용), 즐겨찾기, 폴더 만들기, 추가·수정·보관 |
| 곡 폴더 | 이름, 메모, 연주 순서의 곡, 담을 수 있는 곡 | 곡 선택(메트로놈 적용), 여러 곡 담기, 빼기, 순서 변경, 이름·메모 수정, 보관·보관 취소 |
| 튜너 | 마이크 권한, 듣는 중, 음 이름·옥타브, 센트, 기준음 | 시작·정지, 권한 요청, 기준음 변경, 기준음 재생 |
| 프로필 | 전체 레벨·칭호·다음 레벨까지 XP, 누적 연습 시간·횟수, 악기별 연습 시간, 기본 악기, 업적 | 기본 악기 변경, 악기 관리로 이동, 설정 열기 |
| 내 오케스트라 | 악기 자리(만난 레벨, 만났는지, 처음 만난 날), 합주, 홈에 세운 악기 | 악기 소개 보기, 홈에 세우기, 지금 레벨 악기로 돌아가기, 뒤로 |
| 설정 | 기준음, 표기, 기본 소리, 음량, 강조 색(6색, 기본 네온 민트. DataStore에 저장), 연속일 기준, 미니 메트로놈 펼침, 연습 알림 | 값 변경, 백업 내보내기·가져오기 |
| 의견 보내기 | 종류, 내용, 사진, 이메일, 함께 보내는 정보, 보내는 중, 실패한 까닭 | 값 변경, 사진 고르기·빼기, 보내기·다시 보내기 |

## 핵심 엔진

앱의 품질은 세 엔진이 정한다. 세 개 모두 화면과 분리된 클래스로 두고, 화면은 엔진이 내보내는 Flow만 구독한다.

### 메트로놈 엔진 (MetronomeEngine)

- **방식(D2 추천안)**: AudioTrack을 스트리밍 모드로 열고, 전용 오디오 스레드가 PCM 버퍼를 계속 채운다. 클릭 소리(악센트, 일반 박, 세분박)는 미리 만들어 두고 정해진 샘플 위치에 섬는다. 소리는 ClickSynth가 배음과 걸러 낸 잡음을 섞어 만들고(10종), 처음 재생할 때 만든 것을 계속 쓴다. 앞 소리의 여운이 남은 채 다음 소리가 오면 약 3ms 동안 줄여 잡음을 막는다(ClickVoice). 고를 때 들려주는 소리는 ClickPreviewPlayer가 따로 낸다.
- **정확도의 근거**: 박 간격을 타이머가 아니라 샘플 수로 센다. 샘플 간격 = 샘플레이트 × 60 ÷ BPM ÷ 한 박의 칸 수. 리듬 패턴은 칸 수와 울리는 칸으로 나타내고, 울리지 않는 칸도 간격은 같다. 소수점 이하는 누적해 다음 박에 반영하므로 오래 틀어도 밀리지 않는다.
- **BPM·박자 변경**: 재생 중에 바꾸면 다음 박부터 적용한다.
- **화면 표시 동기화**: 현재 박은 AudioTrack의 재생 위치(timestamp)로 계산해 StateFlow로 내보낸다. 버퍼에 쓴 시점이 아니라 실제로 소리가 나는 시점에 점이 깜빡인다.
- **인스턴스는 하나**: 메트로놈 탭과 연습 진행 화면의 미니 메트로놈은 같은 엔진을 쓴다. 두 곳에서 동시에 울리는 일은 없다. 연습을 접었다 다시 열 때, 그 사이 곡을 고쳤으면 고친 곡 설정을 쓰고 메트로놈 탭에서 다른 곡을 불러왔으면 항목의 설정으로 되돌린다.
- **예비 박과 템포 올리기**: 메트로놈 탭과 연습 진행 화면(SessionMetronome)이 재생 직전에 엔진에 넘기고 그 재생 한 번에만 쓴다. BPM은 오디오 스레드가 마디 첫 박에서 바꾸며, 화면 값은 그 박이 들릴 때 맞춘다.
- **구간별 템포**: 구간 목록을 배열로 풀어 둔 SectionPlan을 엔진이 통째로 갈아 끼우고, BeatSequencer가 마디 첫 박에서만 구간을 넘긴다. 재생 중에 바꾼 구간은 다음 마디부터, 끄면 다음 박부터 적용된다. 엔진 설정의 BPM은 1구간 값 그대로 두어 저장값, 곡에 저장, 세트 기록에 다른 구간의 BPM이 섞이지 않는다. 지금 구간과 마디는 박과 함께 실제로 들리는 시점에 내보낸다. 반복을 끄면 마지막 마디 뒤에 엔진이 스스로 멈추고 서비스가 내려간다.
- **폴리리듬**: 같은 엔진에서 렌더러만 바꾼다(ClickRenderer: BeatRenderer, PolyrhythmRenderer). 윗줄 수 × 아랫줄 수로 나눈 격자 하나를 PolyrhythmSequencer가 샘플로 세고 소수점 오차를 이어서 누적하므로 두 줄이 오래 쳐도 어긋나지 않는다. 횟수는 다음 바퀴부터, 나머지는 다음 소리부터 적용된다. 겹친 소리는 부드럽게 눌러 찢어지지 않게 한다. 설정은 기본 메트로놈의 settings와 따로 두고, 연습 화면의 미니 메트로놈과 세트 기록은 메트로놈 탭에서 켠 폴리리듬을 울리는 중으로 세지 않는다. 연습 화면에서 폴리리듬을 골랐는지는 SessionMetronome이 따로 갖는다.
- **연습 화면의 항목별 값**: 폴리리듬 선택과 템포 올리기는 SessionMetronomeOptions에 메모리로만 두고 항목이 바뀌면 처음으로 돌린다. 나머지 설정은 원래 쓰던 자리(항목, 곡, DataStore)에 저장하므로 DB와 백업 형식은 그대로다.
- **백그라운드**: 재생 중에만 PracticeService를 Foreground Service(mediaPlayback)로 올리고 알림에 재생·정지 버튼을 둔다.
- **다른 앱 소리와의 관계**: 음원을 틀어 놓고 같이 치는 연습이 많아서, 다른 앱 음악을 멈추게 할지는 D7.

### 튜너 엔진 (TunerEngine)

- AudioRecord로 모노 PCM을 받아 약 2,048\~4,096 샘플씩 음높이를 구한다. 알고리즘은 YIN 추천(D3).
- 소리가 작으면(RMS 기준 이하) 계산하지 않고, 신뢰도가 낮은 값은 버린다. 최근 몇 개 값의 중앙값으로 바늘 떨림을 줄인다.
- 센트 = 1200 × log2(주파수 ÷ 가장 가까운 음의 주파수). 기준음 A4는 설정값을 쓴다.
- 튜너 화면이나, 튜너를 켠 연습 화면이 보일 때만 마이크를 연다. 화면을 떠나거나 연습을 일시정지하면 즉시 닫는다.
- **인스턴스는 하나**: 튜너 탭과 연습 화면이 같은 엔진을 쓴다. 화면이 바뀔 때 먼저 떠나는 쪽이 새 화면의 마이크를 끄지 않도록 시작한 화면만 멈출 수 있다.
- **연습 중 튜너** (SteadyPitch): 새 음은 0.15초 이어져야 보여 주고, 소리가 끝나면 마지막 음을 1초 동안 흐리게 둔다. 클릭이 들린 뒤 0.18초 동안은 보여 주던 음만 받고, 다른 음과 끊김은 그 뒤까지 이어질 때만 받는다. 클릭 사이가 0.3초보다 짧으면 들을 틈이 없어 가리지 않는다. 값은 실제 악기로 재며 다듬는다. 튜너 탭은 거르지 않는다.
- 웹 프로토타입의 감지 로직을 옮겨 시작점으로 쓸 수 있다.

### 연습 세션 진행·복구 (SessionRepository + SessionViewModel)

- **상태 흐름**: 없음 → 진행 중(연습 ↔ 휴식, 일시정지) → 요약 → 완료. 진행 중 세션은 한 번에 하나만 허용한다.
- **시간은 시각으로 계산**: 타이머를 1초마다 더하지 않고, 시작 시각·일시정지 시각을 저장해 화면에서 계산한다. 앱이 죽었다 살아나도 시간이 맞는다.
- **즉시 저장**: 세트 체크, 항목 추가·이동, 휴식 시작을 바로 DB에 쓴다. 앱을 다시 열면 IN\_PROGRESS 세션과 active\_session\_state로 진행 화면을 복구한다.
- **항목별 시간(Q28)**: 항목이 현재 항목이 된 시각부터 다음 항목으로 넘어갈 때까지(일시정지 제외)를 session\_item.active\_seconds에 더한다. 연습 중 화면에는 보이지 않고(#215) 기록에만 쓴다.
- **알림**: 진행 중에는 "연습 중 12:34"를 보여 주는 고정 알림을 띄운다. Android 13 이상은 알림 권한을 처음 연습을 시작할 때 요청한다.
- **세트 타이머 끝 알림**: 시간형 세트의 타이머가 끝나면 휴식 끝과 다른 소리와 긴 진동 한 번으로 알린다. 울리는 조건은 휴식 끝 알림과 같고, 직접 체크하거나 취소하면 울리지 않는다.
- **휴식 끝 알림**: 앱이 화면에 있거나 메트로놈이 울리는 중이면 바로 진동·소리로 알린다. 앱이 백그라운드일 때의 처리는 D8. 백그라운드 휴식은 '연습 중' 알림과 별도의 카운트다운 알림으로 띄우고, 끝나는 시각에 시스템이 지운다.
- **종료**: 미완료 세트 수를 세어 경고하고, 확인하면 done\_at이 비어 있는 set\_log를 지운 뒤 DONE으로 바꾼다. 업적은 이때 검사한다.

### 연습 알림 (ReminderScheduler, #172)

- **예약**: AlarmManager의 부정확 알람(`setAndAllowWhileIdle`)으로 다음 한 번만 예약한다. 새 라이브러리와 정확한 알람 권한이 필요 없고, 절전 중에는 몇 분 늦을 수 있다. 정한 시각에서 3시간이 지나면 그날은 보내지 않는다.
- **판단**: 울리면 `ReminderCalculator`가 보낼지와 말의 종류를 정하고, 그다음 알람을 예약한다. 숫자는 `ProgressRules`에 둔다.
- **다시 예약**: 앱을 열거나 설정을 바꿀 때, 재부팅·앱 업데이트·시각과 시간대 변경 방송을 `ReminderReceiver`가 받을 때.
- **권한**: 알림을 켤 때 요청한다(Android 13 이상). 거절해도 설정은 켜진 채로 두고, 설정 화면에서 휴대폰의 알림 설정으로 안내한다.

### 홈 화면 위젯 (feature/widget, #173)

- **만드는 방법**: Jetpack Glance(`glance-appwidget`). Glance가 WorkManager를 함께 가져와 `WAKE_LOCK`, `ACCESS_NETWORK_STATE` 권한이 더해진다. 앱 코드에서는 WorkManager를 직접 쓰지 않는다.
- **상태**: `widgetUiState()`가 홈과 같은 `CharacterCalculator`, `StreakCalculator`, `GrassCalculator`로 계산한다. 위젯에 따로 저장하는 값은 없다.
- **갱신**: `WidgetUpdater`가 기록·설정·진행 중 세션을 지켜보다 바뀌면 그린다. 자정에는 폰을 깨우지 않는 알람(`RTC`)으로, 시각과 시간대가 바뀌면 방송으로 그린다. 위젯을 놓지 않았으면 지켜보지 않는다.
- **그림**: 얼굴은 Compose로 그리므로 `levelBadgeBitmap`으로 비트맵을 만들어 넣는다. 위젯에는 앱 글꼴을 쓸 수 없어 시스템 글꼴로 나온다.
- **연습 시작**: `MainActivity`에 `EXTRA_START_PRACTICE`를 보내고 `LaunchViewModel`이 세션을 시작한다.

## 성장 계산 규칙

모든 값은 완료(DONE)된 세션에서 계산하고, 계산식과 구간은 domain/progress의 상수로 둔다. 아래 숫자는 출발점이고, 실제로 써 보며 상수만 바꾼다.

| 값 | 계산 | 비고 |
| --- | --- | --- |
| 전체 XP | 세션 연습 분 합계 + 루틴 완주 보너스(세션당 10) | 연습 1분 = 1 XP |
| 레벨 | k = 레벨 − 1일 때 누적 XP 5k² + 50k 이상인 가장 큰 레벨 (최소 1) | 레벨 4 = 195 XP(약 3시간), 레벨 10 = 855 XP(약 14시간), 레벨 81 = 36,000 XP(600시간). 하루 45분이면 레벨 81까지 약 2년 2개월 (Q13, #44) |
| 레벨 아이콘(칭호) | 오케스트라 악기 26종과 마지막 합주, 모두 27종(`LevelIcon`). 레벨 3개마다 바뀌고 그 안에서 머리 위 음표가 1·2·3개로 늘어난다 | 악기 이름이 칭호를 대신한다. 레벨 81 뒤로는 합주 아이콘을 유지하고 숫자만 오른다. 새 아이콘은 뒤에만 더해 쌓은 레벨의 아이콘이 바뀌지 않게 한다 (#44) |
| 내 오케스트라 | 세션을 시작한 순서대로 전체 XP를 더하며, 악기의 레벨에 처음 닿은 세션의 날을 "처음 만난 날"로 한다 | 저장하지 않고 기록에서 계산한다(`OrchestraCalculator`). 기록을 지우면 함께 되돌아간다 (#170) |
| 홈 캐릭터 | 골라 둔 악기(home\_icon), 없거나 아직 만나지 못한 레벨이면 지금 레벨의 악기. 오늘 연습했거나 연습 중이면 신난 표정, 아니면 졸린 표정 | 저장하지 않고 기록에서 계산한다(`CharacterCalculator`) (#44) |
| 캐릭터의 말 | 오늘 연습했으면 새 악기를 만난 날 → 오늘 연습한 분. 아직이면 3일 이상 쉼 → 다음 레벨까지 15 XP 이하 → 18시 이후이고 연속 3일 이상 → 평소. 앞에서부터 맞는 하나 | 문구는 strings.xml의 배열. 날짜로 첫 말을 고르고, 누르면 악기별 말과 평소 말이 이어진다 (#44) |
| 잔디 | 날짜별 연습 분: 0, 1\~14, 15\~29, 30\~59, 60 이상의 5단계 | 날짜는 세션 시작 시각의 기기 시간대 기준 |
| 연속 연습일 | 하루 합계가 streak\_min\_minutes 이상인 날이 오늘(또는 어제)부터 이어진 수 | 오늘 아직 안 했으면 어제까지로 셈 (Q14) |
| 업적 | FIRST\_SESSION, STREAK\_7, STREAK\_30, TOTAL\_10H, TOTAL\_100H, SONG\_TARGET\_BPM | 세션 종료 때 검사, 한 번 저장하면 유지 (Q15) |
| 사후 입력 상한 | 하루 합계 600분 | 넘치면 저장하지 않고 알림 |

기록이 쌓여 전체를 매번 다시 계산하는 게 느려지면, 날짜별 합계를 SQL 집계로 받아 계산한다. 수천 세션 규모까지는 캐시 없이도 충분하다.

## 결정 필요 항목

아래 9개를 정하면 설계가 닫히고 CLAUDE.md를 쓸 수 있다. D6(앱 이름·패키지명)은 출시 후 바꿀 수 없으므로 가장 신중하게 정한다.

| 번호 | 질문 | 선택지 | 추천 | 결정 |
| --- | --- | --- | --- | --- |
| D1 | 의존성 주입 | ① Hilt ② Koin ③ 수동 주입 | ①. 구글 공식이고 예제가 많아 Claude Code가 일관되게 쓰기 쉽다. 설정 오류가 빌드 때 잡힌다 | 1번 추천대로 |
| D2 | 메트로놈 소리 | ① AudioTrack 직접 합성 (Kotlin) ② Oboe (C++) | ①으로 시작하고, 실험에서 지연이나 흔들림이 보이면 ② | 1번 추천대로 |
| D3 | 튜너 감지 | ① YIN 직접 구현 ② TarsosDSP 등 라이브러리 | ①. TarsosDSP는 GPL이라 비공개 앱에 넣기 어렵다. YIN은 코드가 짧다 | 1번 추천대로 |
| D4 | 모듈 구성 | ① 단일 모듈 + 패키지 ② 기능별 멀티 모듈 | ①. 패키지 규칙으로 경계를 지키고, 커지면 나눈다 | 1번 추천대로 |
| D5 | 최소 SDK | ① 24 (7.0) ② 26 (8.0) ③ 29 (10) | ②. 알림 채널·java.time이 기본이라 분기 코드가 줄고, 오래된 기기도 대부분 포함된다 | 2번 추천대로 |
| D6 | 앱 이름과 패키지명(applicationId) | 예: 앱 이름 ○○, 패키지 com.도메인.앱 | 본인 소유 도메인이나 고유한 이름 기반. 출시 후 변경 불가 | 앱 이름: 도돌이표. 패키지명: com.dodoripyo.app |
| D7 | 메트로놈이 다른 앱 소리와 겹칠 때 | ① 함께 재생 ② 다른 앱을 일시정지 | ①. 음원을 틀어 놓고 연습하는 경우가 많다 | 1번 |
| D8 | 앱이 백그라운드일 때 휴식 끝 알림 | ① 알림에 카운트다운만 표시 ② 정확한 알람(추가 권한) ③ 휴식 중에도 Foreground Service 유지 | ①으로 시작. 연습 중엔 보통 화면을 보고 있고, ②·③은 권한·정책 부담이 있다 | 1번 |
| D9 | 백업 | ① JSON 파일 내보내기·가져오기만 ② ① + 안드로이드 자동 백업 켜기 | ②. 자동 백업은 추가 코드 없이 폰 교체 시 복원된다 | 2번 |

## 구현 순서와 검증 계획

위험한 엔진을 먼저 검증하고, 그다음 데이터가 흐르는 순서(곡 → 항목 → 세션 → 성장)로 만든다. 단계 하나를 PMS 티켓 묶음 하나로 쓰면 된다.

1. **엔진 실험**: 화면 하나짜리 실험 앱으로 메트로놈과 튜너만 만든다.
    - 통과 기준: 120 BPM으로 10분 재생해 녹음했을 때 박이 밀리지 않는다. 화면을 꺼도 계속 울린다. 440Hz 기준음을 들려주면 A4 ±2센트 안으로 보인다.
    - 통과 못 하면 D2·D3를 다시 정한다.
2. **프로젝트 기반**: 패키지 구조, 테마, 하단 탭 내비게이션, 의존성 주입, Room 스키마 v1, DataStore, ktlint, CLAUDE.md.
3. **메트로놈 탭과 곡 라이브러리**: 실험한 엔진을 옮기고, 곡 저장·적용, 곡을 만들면 곡 카테고리 항목이 생기는 것까지.
4. **연습 항목·카테고리·루틴 관리**.
5. **연습 진행과 요약**: 세트 체크, 휴식 타이머, 미니 메트로놈, 앱 종료 후 복구, 미완료 경고. 앱의 중심이라 가장 오래 걸린다.
6. **기록 홈과 성장**: XP·레벨·칭호·잔디·연속일·업적, 항목별 이전 기록, 사후 입력. domain/progress는 단위 테스트부터 쓴다.
7. **튜너 탭**.
8. **설정·악기 관리·백업**.
9. **출시 준비**: 앱 아이콘, 개인정보처리방침(마이크 사용 내용 포함), Play 데이터 보안 양식, 비공개 테스트, 스토어 등록 정보.

**테스트 기준**: 계산 로직(성장, 박 간격, 센트)과 DAO 쿼리는 단위 테스트를 반드시 두고, 화면은 주요 흐름(연습 시작 → 세트 체크 → 종료)만 UI 테스트로 확인한다.
