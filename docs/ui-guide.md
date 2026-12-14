# 도돌이표 UI 가이드

저장소 위치: `docs/ui-guide.md`. 화면을 만들거나 고칠 때 이 문서를 먼저 읽는다.
와이어프레임 원본은 Claude 디자인 캔버스에 있다(사람만 열람, Claude Code는 볼 수 없음). 화면 캡처는 `docs/screens/*.png`에 둔다.

> 2026-12-14 디자인 변경 확정. 색·글꼴·모서리·빛 번짐·설정의 색 선택까지 적용했다. `docs/screens/*.png`는 이전 디자인이라 **배치만** 참고하고, 색·글꼴·모서리는 이 문서를 따른다.

## 1. 원칙

- 분위기: 차분하고 어두운 바탕에 네온 포인트. 모던하고 시크하게, 살짝 각진 모서리, 카드 위주.
- 포인트 색은 한 번에 하나. 기본은 네온 민트이고 설정에서 6색 중 고른다. 바탕과 글자는 무채색이다.
- 다크 전용. 휴대폰의 라이트/다크 설정을 따르지 않는다.
- 앱 아이콘은 바탕 `#0E1012` 위의 네온 민트 도돌이표(`:‖`)이고 시작 화면도 같다. 스토어 원본은 `docs/store/`.
- 빛 번짐은 XP 바, 주 버튼, 메트로놈의 현재 박, 튜너의 음이 맞은 상태에만 약하게 넣는다.
- 터치 영역 최소 48dp. 본문 대비 4.5:1 이상.
- 모든 문구는 `strings.xml`(한국어). 아이콘은 Material Symbols(외곽선), 이모지 금지.
- 다른 앱의 화면이나 그림을 베끼지 않는다. 글꼴·아이콘은 상업 이용이 가능한 라이선스만 쓴다.

## 2. 색 토큰

| 토큰 | 값 | 용도 | Material3 역할 |
|---|---|---|---|
| accent | 선택한 색 | 주 버튼, 선택 탭, 진행 바, 완료 체크, 링크 | `primary` |
| onAccent | `#0E1012` | 주 버튼 글자 | `onPrimary` |
| accentSoft | surface 위에 accent 16% | 아이콘 원 배경, 휴식 배너, 선택 칩 | `primaryContainer` (글자는 accent) |
| sand | `#E0B070` | 보조 포인트(기본기 칩) | `secondary` |
| sandSoft | `#2E2618` | 기본기 칩 배경 | `secondaryContainer` |
| background | `#0E1012` | 화면 바탕 | `background` |
| surface | `#171A1E` | 카드, 하단 탭 | `surface` |
| surfaceHigh | `#1F2429` | 대화상자, 바텀 시트, 메뉴 | `surfaceContainerHigh` |
| ink | `#ECEEF1` | 본문 글자 | `onBackground`, `onSurface` |
| inkMuted | `#8D949E` | 보조 글자, 비선택 탭 | `onSurfaceVariant` |
| outline | `#272C32` | 카드 테두리 | `outlineVariant` |
| outlineStrong | `#3A414A` | 입력칸·보조 버튼 테두리 | `outline` |
| track | `#272C32` | 진행 바 바탕, 구분선 | `surfaceVariant` |
| warnBg / warnText | `#2E2410` / `#FFC861` | 미완료 세트 경고 | 커스텀 |
| offPitch | `#FF8A4C` | 튜너 음 어긋남 바늘 | 커스텀 |

선택할 수 있는 accent (설정, 기본은 민트):

| 이름 | 값 |
|---|---|
| 네온 민트 (기본) | `#3DF5B0` |
| 일렉트릭 바이올렛 | `#A584FF` |
| 아이스 시안 | `#36D6FF` |
| 애시드 라임 | `#C6FF3D` |
| 코랄 핑크 | `#FF6B8F` |
| 앰버 | `#FFB938` |

설정 화면의 색 점을 누르면 바로 적용하고 DataStore `accent_color`에 저장한다. 값은 `core/designsystem`의 `AccentColor.color`에 있다.

잔디 5단계(0분, 1–14, 15–29, 30–59, 60분 이상): `#23282E`, accent 25%, 45%, 70%, 100%.

악기 색은 사용자가 고른다(instrument.color). accent를 바꿔도 따라 바뀌지 않는다. 기본 팔레트는 `#3DF5B0`, `#E0B070`, `#FF9A5C`, `#5CA8FF`, `#C08BFF`, `#FF7FA0`. 밝은 테마 때 저장한 색은 DB를 바꾸지 않고 같은 순서의 새 색으로 그린다.

## 3. 글꼴

| 스타일 | 글꼴 | 크기 | 쓰임 |
|---|---|---|---|
| display | Space Grotesk Bold | 96sp | 메트로놈 BPM |
| displayNote | Space Grotesk Bold | 120sp | 튜너 음 이름 |
| headline | Pretendard Bold | 24–26sp | 화면 제목, 항목 이름 |
| number | Space Grotesk Bold | 20–28sp | 타이머, 레벨, XP, 요약 숫자 |
| titleSmall | Pretendard Bold | 15sp | 섹션 제목 |
| body | Pretendard Regular/Medium | 14sp | 본문, 목록 |
| label | Pretendard | 12–13sp | 보조 설명, 탭 이름 |

- 두 글꼴 모두 SIL OFL. `res/font/`에 넣고 라이선스 원문을 `docs/licenses/`에 둔다. 설정의 오픈소스 라이선스 화면은 직접 관리하는 목록(`feature/settings/OpenSourceList.kt`, 원문은 `res/raw/`)이며, 라이브러리나 글꼴을 바꾸면 함께 고친다.
- Space Grotesk에는 한글이 없다. 숫자와 영문 표기(Lv, XP, BPM)에만 쓰고 한글이 섞이면 Pretendard로 나눈다.
- 기존 Jua, Noto Sans KR은 교체 후 지운다.

## 4. 모양과 간격

- 모서리: 카드·버튼·목록 행·입력칸 8dp, 칩 4dp, 잔디 칸·진행 바 2dp. 악기 색 점과 완료 체크는 원형.
- 화면 좌우 여백 20dp, 카드 안 여백 14–16dp, 섹션 사이 12–16dp.
- 카드: surface + 1dp outline 테두리, 그림자 없음.
- 주 버튼 높이 56dp, 보조 버튼 48dp.

## 5. 공통 컴포넌트

- `DodoBottomBar`: 탭 4개 기록·메트로놈·곡·튜너. 선택 탭은 accent + Bold.
- `DodoCard`, `PrimaryButton`(accent 채움, 약한 번짐), `OutlineButton`(바탕 투명, accent 1dp 테두리·글자), `CategoryChip`(곡 = accentSoft/accent, 기본기 = sandSoft/sand).
- `XpBar`(높이 6–8dp, track 위에 accent), `GrassGrid`(15열 × 7행, 칸 간격 3–4dp), `MiniMetronome`(− BPM + 재생, 박 표시 막대).

## 6. 화면별 구성

**기록 홈 (시작 화면)**: 위에서부터 앱 이름 + 설정 버튼, 전체 레벨 카드(레벨·칭호·연속 연습일·XP 바), 연습 잔디(최근 15주), 오늘 연습할 악기 선택 칩, [루틴으로 시작](주) [자유 기록](테두리) 두 버튼, 악기별 성장(레벨·칭호·바), 최근 기록 1건. 하단 탭.

**연습 진행 (전체 화면, 하단 탭 없음)**: 상단에 접기 버튼, 세션 총 시간, [종료]. 항목 진행 막대(2/4). 현재 항목 카드(카테고리 칩, 이름, 항목 시간, 지난번 기록과 메모). 세트 목록(세트 번호, 회수, 완료 체크 원형 버튼, 현재 세트는 accent 테두리) + 세트 추가. 휴식 배너(남은 시간, +15초, 건너뛰기). 미니 메트로놈 카드. 맨 아래 [메모] [다음 항목 · 이름].

**세션 요약**: 제목 "오늘 연습 끝". 미완료 세트 경고(있을 때만). 숫자 카드 3개(연습 시간, 완료 세트, 얻은 XP). 레벨 업·칭호 카드(캐릭터 자리는 1.1). 연습한 항목 목록. 오늘 메모 입력. [계속 연습] [저장하고 끝내기].

**메트로놈**: 제목 + [곡 설정 불러오기]. 박 표시 칸(첫 박 강세). 큰 BPM(누르면 직접 입력)과 빠르기말. −5 −1 / 슬라이더 / +1 +5. [탭] [재생] [곡에 저장]. 설정 목록(박자 칩 2/4·3/4·4/4·6/4, 세분박, 첫 박 강세, 소리).

**튜너**: 제목 + "크로매틱". 카드 하나에 상태 문구(맞았어요(±10센트) / 조금 낮아요 / 조금 높아요, 소리가 없으면 "소리를 들려주세요"), 음 이름(displayNote)과 옥타브, Hz와 센트, 바늘 게이지(±50센트, 가운데 ±10센트 구간 accentSoft, 바늘은 맞으면 accent와 약한 번짐, 어긋나면 offPitch). 아래 카드에 기준음 A4 −/+(430–450Hz), 기준음 듣기, 음 이름 표기. 마이크 안내 문구. 권한이 없으면 첫 카드 자리에 안내와 버튼.

**곡·연습 항목·루틴 (곡 탭)**: 세그먼트 3개. 곡 = 제목·작곡가·박자·지금/목표 BPM + 메트로놈 바로가기. 연습 항목 = 카테고리별 묶음, 횟수형/시간형 표시. 루틴 = 이름·악기·항목 수·예상 시간 + [시작]. 오른쪽 아래 떠 있는 추가 버튼(탭마다 문구 다름).
