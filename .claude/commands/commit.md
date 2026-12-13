---
description: 도돌이표 규칙에 맞춰 검사 후 커밋 메시지를 만들고 커밋한다
argument-hint: "[티켓 번호 예: M1-2] [추가 설명]"
allowed-tools: Bash(git status:*), Bash(git diff:*), Bash(git log:*), Bash(git branch:*), Bash(git add:*), Bash(git commit:*), Bash(./gradlew:*)
---

# 커밋 만들기

## 현재 상태

- 브랜치: !`git branch --show-current`
- 상태: !`git status --short`
- 스테이징된 변경: !`git diff --cached --stat`
- 스테이징 안 된 변경: !`git diff --stat`
- 최근 커밋: !`git log --oneline -10`

사용자 입력: $ARGUMENTS

## 1. 티켓 번호 정하기

티켓은 사용자 PMS(Waypoint)에서 관리하고, 번호는 `M{마일스톤}-{순번}` 형식이다 (예: `M1-2`, `M2-3`). PMS 내부 번호(#17 같은)는 쓰지 않는다.

1. `$ARGUMENTS`에 티켓 번호가 있으면 그것을 쓴다.
2. 없으면 브랜치 이름에서 찾는다 (`feature/M1-2-ktlint` → `M1-2`).
3. 둘 다 없으면 사용자에게 묻는다. 티켓과 무관한 작업(문서 오타, 설정 정리)이라고 사용자가 답하면 번호 없이 커밋한다.

## 2. 커밋 전 검사

1. 변경 파일이 이번 티켓 범위인지 확인한다. 관련 없는 파일이 섞여 있으면 커밋하지 말고 목록을 보여 주며 사용자에게 묻는다.
2. 아래 파일은 절대 스테이징하지 않는다. 보이면 멈추고 알린다.
    - `local.properties`, `*.jks`, `*.keystore`, `keystore.properties`, 서명 비밀번호나 API 키가 든 파일
    - `build/`, `.gradle/`, `.idea/` 아래 파일 (이미 `.gitignore` 대상이어야 함)
3. Room 스키마를 바꿨다면 `app/schemas/` 아래 새 스키마 JSON과 Migration이 함께 들어 있는지 확인한다. 빠졌으면 커밋하지 않는다.
4. 다음을 실행해 모두 통과해야 커밋한다. 실패하면 커밋하지 말고 실패 내용을 보여 준다. 테스트를 건너뛰거나 지워서 통과시키지 않는다.
   ```bash
   ./gradlew ktlintCheck
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```
   ktlint만 실패하면 `./gradlew ktlintFormat`으로 정리한 뒤 다시 검사해도 된다. 정리로 바뀐 파일이 이번 변경 밖이면 사용자에게 먼저 묻는다.

## 3. 메시지 형식

```
[티켓] 타입(범위): 제목

본문 (선택)
```

- **티켓**: `[M1-2]`. 번호가 없는 작업이면 대괄호째 생략한다.
- **타입** (하나만):

  | 타입 | 쓰는 때 |
    | --- | --- |
  | feat | 사용자가 느끼는 새 기능 |
  | fix | 버그 수정 (재현 테스트 포함) |
  | refactor | 동작 변화 없는 구조 변경 |
  | test | 테스트만 추가·수정 |
  | style | ktlint 정리, 포맷만 변경 |
  | build | Gradle, `libs.versions.toml`, 플러그인, 의존성 |
  | db | Room 엔티티·DAO·스키마·Migration |
  | ui | 테마, 디자인 시스템, 문구(`strings.xml`)만 변경 |
  | docs | `docs/`, `CLAUDE.md`, README |
  | chore | 그 밖의 정리 |

- **범위**: 패키지 구조의 이름을 그대로 쓴다. 여러 곳이면 가장 중심인 하나만.
  `log`, `session`, `library`, `metronome`, `songs`, `tuner`, `instruments`, `settings`, `navigation`, `repository`, `model`, `progress`, `database`, `datastore`, `audio`, `designsystem`, `common`, `service`, `app`(전체·Application·Gradle)
- **제목**: 한국어, 50자 안쪽, 마침표 없이, 명사형으로 끝낸다 (~추가, ~수정, ~계산, ~분리).
  좋음: `메트로놈 박 간격을 샘플 수로 계산`
  나쁨: `수정`, `작업 중`, `MetronomeEngine.kt 변경`
- **본문** (변경이 한 줄로 설명되지 않을 때만):
    - 왜 바꿨는지, 기획·설계와 다르게 한 점이 있으면 그 이유와 사용자 승인 여부
    - 스키마 버전 변경(`v1 → v2`), 새 라이브러리 추가(사용자 승인 받은 것만)는 반드시 적는다
    - 한 줄 72자 안쪽, 목록은 `- `로 시작

### 예시

```
[M1-2] build(app): ktlint Gradle 플러그인 추가
```

```
[M1-4] feat(audio): AudioTrack 합성 메트로놈 엔진 추가

- 박 간격을 샘플 수로 계산하고 소수점 오차를 다음 박에 누적
- 120 BPM 10분 재생 테스트 통과 (실기기)
```

```
[M2-1] db(database): Room 스키마 v1과 기본 DAO 추가

- 스키마 JSON app/schemas/1.json 커밋
- 악기·항목·곡·루틴에 archived_at 보관 컬럼
```

```
[M2-3] fix(metronome): 화면 회전 시 BPM이 초기화되는 문제 수정

ViewModel 상태가 아닌 Composable remember에 BPM을 두고 있었음.
재현 테스트 MetronomeViewModelTest.rotationKeepsBpm 추가.
```

## 4. 커밋하기

1. 커밋 단위는 "한 가지 이유의 변경"이다. 성격이 다른 변경(예: 의존성 추가 + 화면 구현)이 섞여 있으면 나눠 커밋하자고 제안하고, 나누는 안을 보여 준다.
2. 이미 스테이징된 파일이 있으면 그것만 커밋한다. 없으면 이번 티켓 관련 파일만 골라 `git add <파일>`로 추가한다. `git add -A`나 `git add .`는 쓰지 않는다.
3. 메시지를 보여 준 뒤 `git commit`으로 커밋한다. 본문이 있으면 HEREDOC으로 넘긴다.
4. `--amend`, `--no-verify`, `push`, `rebase`, `reset`은 사용자가 따로 요청할 때만 한다.
5. 끝나면 커밋 해시, 메시지, 검사 결과(ktlint·테스트·빌드)를 짧게 보고한다.
