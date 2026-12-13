---
description: 현재 브랜치의 변경으로 도돌이표 PR 제목과 본문을 만든다
argument-hint: "[티켓 번호 예: M2-1] [기준 브랜치, 기본 main]"
allowed-tools: Bash(git status:*), Bash(git diff:*), Bash(git log:*), Bash(git branch:*), Bash(git merge-base:*), Bash(./gradlew:*)
---

# PR 메시지 만들기

## 현재 상태

- 브랜치: !`git branch --show-current`
- 커밋되지 않은 변경: !`git status --short`
- main 이후 커밋: !`git log --oneline main..HEAD`
- main 대비 변경 파일: !`git diff --stat main...HEAD`

사용자 입력: $ARGUMENTS

기준 브랜치는 `$ARGUMENTS`에 따로 없으면 `main`이다. 다른 기준 브랜치를 받았으면 위 비교를 그 브랜치로 다시 한다.

## 1. 준비

1. 커밋되지 않은 변경이 있으면 먼저 알리고, PR에 넣을지(`/commit` 먼저) 사용자에게 묻는다.
2. 티켓 번호(`M{마일스톤}-{순번}`, 예 `M2-1`)는 `$ARGUMENTS` → 브랜치 이름(`feature/M2-1-room-v1`) → 커밋 메시지의 `[M2-1]` 순서로 찾는다. 여러 티켓이 섞여 있으면 사용자에게 알린다 (한 PR = 한 티켓이 원칙).
3. `git diff main...HEAD` 전체와 커밋 목록을 읽고 무엇이 왜 바뀌었는지 파악한다. 커밋 메시지만 보고 쓰지 않는다.
4. `docs/planning.md`, `docs/design.md`에서 이 티켓과 관련된 부분(Q·D 결정 번호, 구현 순서 단계)을 찾아 실제 변경과 대조한다.
5. 검사를 실행한다. 이미 이번 대화에서 같은 코드로 통과했다면 그 결과를 쓴다.
   ```bash
   ./gradlew ktlintCheck
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```

## 2. PR 제목

```
[M2-1] Room 스키마 v1과 기본 DAO 추가
```

- 티켓 번호 + 한국어 요약, 50자 안쪽. 타입·범위 접두어는 쓰지 않는다 (커밋에만 씀).
- 티켓 제목과 같을 필요는 없지만, 이 PR이 실제로 한 일을 적는다.

## 3. PR 본문 양식

아래 양식을 채운다. 해당 없는 섹션은 "없음"으로 적고 지우지 않는다. 추측으로 채우지 말고 확인한 것만 적는다.

```markdown
## 티켓
- Waypoint: [M2-1] 티켓 제목
- 설계서 구현 순서: 2단계 프로젝트 기반

## 요약
이 PR이 무엇을 왜 하는지 2~3문장.

## 변경 내용
- `core/database`: AppDatabase v1, InstrumentEntity, SongEntity …
- `data/repository`: SongRepository (엔티티 → domain 모델 변환)
- 패키지(범위)별로 묶어 적는다. 파일 나열이 아니라 역할 중심으로.

## 기획·설계와의 차이
- 없음 / 또는 "설계서 D? 와 다르게 ~함. 이유: ~. 사용자 확인: 예/아니오"

## 데이터·스키마
- Room 스키마: 변경 없음 / v1 → v2, Migration(1, 2) 추가, `app/schemas/2.json` 포함
- DataStore 키 추가·변경: 없음 / 키 이름
- 새 라이브러리: 없음 / 이름·버전 (`libs.versions.toml`), 사용자 승인 받음

## 테스트
- [x] `./gradlew ktlintCheck`
- [x] `./gradlew testDebugUnitTest` (N개 통과, 새로 추가: `XxxTest`)
- [x] `./gradlew assembleDebug`
- [ ] 실기기 확인: 기기명 / 확인한 흐름 (해당 시)

## 화면
UI 변경이 있으면 확인할 화면과 상태(빈 상태, 다크 모드 등)를 적는다. 스크린샷 자리는 `<!-- 스크린샷 -->`로 남긴다. UI 변경이 없으면 "없음".

## 규칙 확인
- [ ] feature 패키지끼리 import 없음, 이동은 navigation으로만
- [ ] Composable에서 Repository·DAO·오디오 엔진 직접 호출 없음
- [ ] Room 엔티티가 `core/database` 밖으로 나가지 않음
- [ ] `domain/progress`에 android.* import 없음
- [ ] 화면 문구는 `strings.xml`, 색·간격은 `core/designsystem` 테마 값
- [ ] `!!` 없음, 와일드카드 import 없음
- [ ] 삭제 대신 `archived_at`, 계산 값(XP·레벨·잔디·연속일) 저장 안 함
- [ ] (오디오) 박 간격은 샘플 수 기준, 오디오 스레드에서 할당·로그·락 없음

## 남은 일
- 이번 PR에 넣지 않은 것, 다음 티켓으로 넘길 것. 없으면 "없음".
```

## 4. 규칙 확인 채우기

"규칙 확인" 항목은 diff를 직접 보고 체크한다. 지켜진 것은 `[x]`, 해당 없는 항목은 줄 끝에 "(해당 없음)"을 붙여 `[x]`로 둔다. 어긴 것이 있으면 `[ ]`로 두고 PR 메시지보다 먼저 사용자에게 알린다.

## 5. 출력

1. 제목과 본문을 각각 코드 블록으로 보여 줘서 복사할 수 있게 한다.
2. PR을 직접 만들거나 push하지 않는다. 사용자가 원하면 `gh pr create --title "..." --body-file <파일>` 명령을 제안만 한다.
