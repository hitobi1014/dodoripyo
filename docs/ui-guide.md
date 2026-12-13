# 도돌이표 UI 가이드

저장소 위치: `docs/ui-guide.md`. 화면을 만들거나 고칠 때 이 문서를 먼저 읽는다.
와이어프레임 원본은 Claude 디자인 캔버스에 있다(사람만 열람, Claude Code는 볼 수 없음). 화면 캡처는 `docs/screens/*.png`에 둔다.

## 1. 원칙

- 분위기: 따뜻하고 귀여운 악보 느낌. 둥근 모서리, 여백 넉넉히, 카드 위주.
- 메인 색은 민트 하나. 보조 포인트는 샌드 하나만 쓴다.
- 1.0은 라이트 테마만. 다크 테마는 추후(색 토큰을 Material3 역할로 묶어 두어 나중에 추가하기 쉽게).
- 터치 영역 최소 48dp. 본문 대비 4.5:1 이상.
- 모든 문구는 `strings.xml`(한국어). 아이콘은 Material Symbols Rounded(외곽선), 이모지 금지.

## 2. 색 토큰

| 토큰 | 값 | 용도 | Material3 역할 |
|---|---|---|---|
| mint | `#1F7F6D` | 주 버튼, 선택 탭, 진행 바, 완료 체크 | `primary` |
| onMint | `#FFFFFF` | 주 버튼 글자 | `onPrimary` |
| mintDeep | `#17604F` | 민트 글자, 테두리 버튼 글자, 링크 | `primaryContainer` 위 글자 / `onPrimaryContainer` |
| mintSoft | `#D3EDE5` | 아이콘 원 배경, 휴식 배너, 칩 배경 | `primaryContainer` |
| sand | `#B5803A` | 보조 포인트(두 번째 악기 등) | `secondary` |
| sandSoft | `#F3E6D3` | 기본기 칩 배경 | `secondaryContainer` |
| sandText | `#7A4E14` | 기본기 칩 글자 | `onSecondaryContainer` |
| background | `#F2F8F5` | 화면 바탕 | `background` |
| surface | `#FFFFFF` | 카드, 하단 탭 | `surface` |
| ink | `#1E2A27` | 본문 글자 | `onBackground`, `onSurface` |
| inkMuted | `#56665F` | 보조 글자, 비선택 탭 | `onSurfaceVariant` |
| outline | `#DCE9E3` | 카드 테두리 | `outlineVariant` |
| outlineStrong | `#C9DCD4` | 입력칸·보조 버튼 테두리 | `outline` |
| track | `#E3EEE9` | 진행 바 바탕, 구분선 | `surfaceVariant` |
| warnBg / warnText | `#FDF0DC` / `#6B4510` | 미완료 세트 경고 | 커스텀 |
| offPitch | `#C0662F` | 튜너 음 어긋남 바늘 | 커스텀 |

잔디 5단계(0분, 1–14, 15–29, 30–59, 60분 이상): `#E3EDE9`, `#BCE3D7`, `#7CCAB6`, `#2E9E88`, `#1A6556`.

악기 색은 사용자가 고른다(instrument.color). 기본 팔레트 첫 두 개: mint, sand. 이어서 주황 `#C0662F`, 파랑 `#3F6FA8`, 보라 `#8A5A9E`, 장미 `#B8506B`.

## 3. 글꼴

| 스타일 | 글꼴 | 크기 | 쓰임 |
|---|---|---|---|
| display | Jua | 96sp | 메트로놈 BPM |
| displayNote | Jua | 120sp | 튜너 음 이름 |
| headline | Jua | 26–28sp | 화면 제목, 항목 이름 |
| number | Jua | 20–24sp | 타이머, 레벨, 요약 숫자 |
| titleSmall | Noto Sans KR Bold | 15sp | 섹션 제목 |
| body | Noto Sans KR Regular/Medium | 14sp | 본문, 목록 |
| label | Noto Sans KR | 12–13sp | 보조 설명, 탭 이름 |

- 두 글꼴 모두 SIL OFL. `res/font/`에 넣는다(Noto Sans KR은 Regular, Medium, Bold만). 오픈소스 라이선스 화면에 표기.
- Jua는 숫자와 제목에만. 긴 문장에는 쓰지 않는다.

## 4. 모양과 간격

- 모서리: 카드 20dp, 목록 행·버튼 16dp, 칩 10dp, 원형 버튼 50%.
- 화면 좌우 여백 20dp, 카드 안 여백 14–16dp, 섹션 사이 12–16dp.
- 카드: surface + 1dp outline 테두리, 그림자 없음.
- 주 버튼 높이 56dp, 보조 버튼 44–48dp.

## 5. 공통 컴포넌트

- `DodoBottomBar`: 탭 4개 기록·메트로놈·곡·튜너. 선택 탭은 mint + Bold.
- `DodoCard`, `PrimaryButton`(mint 채움), `OutlineButton`(흰 바탕, mint 1.5dp 테두리, mintDeep 글자), `CategoryChip`(곡 = mintSoft/mintDeep, 기본기 = sandSoft/sandText).
- `XpBar`(높이 6–8dp, track 위에 색), `GrassGrid`(15열 × 7행, 칸 간격 4dp, 모서리 4dp), `MiniMetronome`(− BPM + 재생, 박 표시 막대).

## 6. 화면별 구성

**기록 홈 (시작 화면)**: 위에서부터 앱 이름 + 설정 버튼, 전체 레벨 카드(레벨·칭호·연속 연습일·XP 바), 연습 잔디(최근 15주), 오늘 연습할 악기 선택 칩, [루틴으로 시작](주) [자유 기록](테두리) 두 버튼, 악기별 성장(레벨·칭호·바), 최근 기록 1건. 하단 탭.

**연습 진행 (전체 화면, 하단 탭 없음)**: 상단에 접기 버튼, 세션 총 시간, [종료]. 항목 진행 막대(2/4). 현재 항목 카드(카테고리 칩, 이름, 항목 시간, 지난번 기록과 메모). 세트 목록(세트 번호, 회수, 완료 체크 원형 버튼, 현재 세트는 mint 테두리) + 세트 추가. 휴식 배너(남은 시간, +15초, 건너뛰기). 미니 메트로놈 카드. 맨 아래 [메모] [다음 항목 · 이름].

**세션 요약**: 제목 "오늘 연습 끝". 미완료 세트 경고(있을 때만). 숫자 카드 3개(연습 시간, 완료 세트, 얻은 XP). 레벨 업·칭호 카드(캐릭터 자리는 1.1). 연습한 항목 목록. 오늘 메모 입력. [계속 연습] [저장하고 끝내기].

**메트로놈**: 제목 + [곡 설정 불러오기]. 박 표시 칸(첫 박 강세). 큰 BPM(누르면 직접 입력)과 빠르기말. −5 −1 / 슬라이더 / +1 +5. [탭] [재생] [곡에 저장]. 설정 목록(박자 칩 2/4·3/4·4/4·6/4, 세분박, 첫 박 강세, 소리).

**튜너**: 상태 문구(맞았어요 / 조금 낮아요 / 높아요), 음 이름과 옥타브, Hz와 센트, 바늘 게이지(±50센트, 가운데 ±10센트 구간 mintSoft). 기준음 A4 조절, 음 이름 표기. 마이크 안내 문구.

**곡·연습 항목·루틴 (곡 탭)**: 세그먼트 3개. 곡 = 제목·작곡가·박자·지금/목표 BPM + 메트로놈 바로가기. 연습 항목 = 카테고리별 묶음, 횟수형/시간형 표시. 루틴 = 이름·악기·항목 수·예상 시간 + [시작]. 오른쪽 아래 떠 있는 추가 버튼(탭마다 문구 다름).
