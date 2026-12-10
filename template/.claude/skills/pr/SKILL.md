---
name: pr
description: 현재 기능 브랜치로 __APP_NAME__ PR 을 만들거나, 이미 열린 PR 에 후속 커밋을 올린다. PR 전에 마지막 커밋 검사(verify-head.sh: 빌드에 영향이 있으면 lint·빌드·테스트)와 /arch-review(origin/main 기준 전체 범위)를 돌리고, 검증이 실패하거나 처리를 정하지 않은 리뷰 지적(로컬·CI)이 있으면 멈춰서 보고한다. 모든 지적의 처리가 정해진 뒤에만 템플릿을 채워(UI 변경이면 스크린샷(선택)을 직접 찍어 비밀 Gist 에 올려 넣는다) 유형 라벨을 달고 PR 을 열고, 열린 PR 이면 push 뒤 CI 지적에 답한다. push 뒤에는 CI 가 끝날 때까지 지켜보고 실패 원인과 CI 리뷰 지적을 보고한다. 사용자가 /pr 을 지시할 때만 사용한다.
argument-hint: "[draft]"
---

# pr

현재 대화에서 실행된다. PR 본문의 "왜"는 이 대화의 맥락과 커밋을 바탕으로 쓴다. 코드리뷰는 서브에이전트 스킬(/arch-review)에 맡긴다.
/micro-commit 은 커밋만 하므로, 브랜치 마지막 커밋 검사(빌드에 영향이 있으면 lint·빌드·테스트)는 여기서 push 직전에 한 번 한다 (§2). 커밋 뒤에 amend·rebase 를 했어도 실제로 올릴 상태를 검사한다. PR 을 연 뒤에는 CI 가 다시 검증한다.
**이미 열린 PR 에 리뷰 반영 등 후속 커밋을 올릴 때도 이 스킬로 push 한다** ("열린 PR 모드"). CI 는 `.claude/**` 만 바뀐 변경에서 lint·test 를 건너뛰고 settings.json 은 검사하지 않으므로, 로컬 검사(§2)를 거치지 않은 push 는 오류를 그대로 올릴 수 있다. 이 스킬은 force push 하지 않는다 (CONVENTIONS §5 "덮어쓰기 push" 행).

인자: `$ARGUMENTS` — `draft` 가 있으면 초안 PR 로 만든다.

## 1. 사전 확인 — 하나라도 어긋나면 멈추고 보고
```bash
git fetch -q --prune origin
git branch --show-current          # main 이면 중단
git status --short                 # 비어 있어야 한다
git log --oneline origin/main..HEAD
gh pr list --head "$(git branch --show-current)" --state open --json number,url   # 현재 브랜치의 열린 PR
```
- **커밋되지 않은 변경이 있으면 중단한다.** 직접 커밋하지 말고 "커밋이 필요합니다 (/micro-commit 지시 필요)"라고 보고한다.
- origin/main 이후 커밋이 없으면 중단한다.
- `gh pr list` 결과에 PR 이 있으면 **열린 PR 모드**(§3·§4 를 건너뛰고 §5 의 "열린 PR 모드"로 간다), `[]` 면 **새 PR 모드**다. `gh pr list` 자체가 실패하면 멈춘다 (실패를 "PR 없음"으로 보면 열린 PR 에 답을 건너뛴다).
- 브랜치가 `.github/workflows/claude-review.yml` 을 바꿨고(`git diff --quiet origin/main...HEAD -- .github/workflows/claude-review.yml` 이 0 이 아님. 세 점 비교라 main 에서만 바뀐 경우는 들지 않는다), 그 파일이 현재 main 과도 다르면(`git diff --quiet origin/main HEAD -- …` 도 0 이 아님) **CI 리뷰 갈음 PR** 이다 (CONVENTIONS §5 "CI 리뷰 갈음 PR" 행). 진행하되 CI 리뷰 결과는 모으지 않고, 본문에 건너뜀 줄을 적는다 (§4).

## 2. 검증과 코드리뷰
1. 열린 PR 모드면 `gh pr view <N> --json headRefOid,isDraft` 로 원격 head 를 로컬 HEAD 와 비교한다 (실패하면 멈춘다).
   - 같으면 올릴 새 커밋이 없다. `git merge-base --is-ancestor <headRefOid> HEAD` 가 0 이면 올릴 새 커밋이 있다.
   - 그 밖이면(원격에만 있는 커밋이 있다) `git log --oneline HEAD..<headRefOid>` 를 보이고 멈춘다. 가져올지 덮어쓸지는 사용자가 정하고 직접 한다.

   그다음 마지막 커밋 검사를 Bash `run_in_background: true`, `timeout: 1200000`(20분)으로 띄운다. 앞에서 기다리는 Bash 는 10분이 한계라 클린 빌드에서 `make lint`·`make test` 가 도중에 끊길 수 있다.
   ```bash
   .claude/skills/pr/verify-head.sh origin/main
   ```
2. 검사가 도는 동안 다음을 한다. 모든 결과가 온 뒤에 다음 단계로 간다.
   - `/arch-review origin/main <작업 범위>` → PR 전체 범위 리뷰 (서브에이전트). 작업 범위는 이 대화에서 정한 것, 없으면 열린 PR 본문 "범위" 절, 둘 다 없으면 생략한다.
   - 열린 PR 모드이고 갈음 PR 이 아니면 아래 "CI 리뷰 결과 모으기".
   - 새 `@Ignore`: `git diff -U0 -G '@Ignore' origin/main...HEAD -- '*.kt'` 를 파이프 없이 돌린다 (종료 코드가 0 이 아니면 멈춘다). 출력의 `+` 줄 중 `@Ignore` 를 붙인 줄이 새 항목이다 (옮기기만 한 것은 `-` 줄에도 같은 줄이 있다).
   - 검사 결과: 출력 첫 단어가 PASS·SKIP·FAIL 이고, 종료 코드가 0 이 아니면 FAIL 로 본다. 검사 항목은 `verify-head.sh` 머리 주석(CONVENTIONS §5 의 PR 전 검사 행)이다. 중간 커밋은 검사하지 않는다 (CONVENTIONS §5).
3. 결과를 표 하나로 보여 준다: `# | 출처 | 심각도 | 위치 | 문제(발생 조건·사용자 영향) | 결정 | 추천`.
   - 행: 로컬 `/arch-review` 지적과 범위 밖 줄, 이 대화에서 사용자가 요청한 다른 리뷰의 지적, CI 리뷰 지적, 새 `@Ignore`. 같은 지적(CONVENTIONS §5 "같은 지적")은 한 행으로 합치고 출처를 모두 적는다.
   - 심각도는 CONVENTIONS §5 "리뷰 지적 처리" 첫 문단대로 판단한다. 리뷰어 표시와 다르면 근거를 함께 적는다.
   - 결정: **결정됨**(이 대화에서 처리를 정했다) 또는 **결정 필요**(새 지적 / CONVENTIONS §5 "같은 지적"에서 다시 정하는 경우 / `@Ignore` 합의 확인).
   - 추천 (결정 필요 행마다): `고치기(무엇을 어떻게)` / `보류 후보(기준 k: 이유)` / `기각 후보(근거: 파일:줄·실행 결과)` / `범위 밖 후보(후속 또는 Out)` / `확인(합의)`. 쓸 수 있는 처리는 CONVENTIONS §5 "리뷰 지적 처리" 표를 따르고, 맞는 것이 없으면 고치기를 추천한다. 발생 조건·사용자 영향을 리뷰만으로 알 수 없으면 코드를 읽고 추천한다.
4. **6 의 진행 조건을 채우지 못하면 PR 을 만들거나 push 하지 않고 멈춘다.** 원인과 표를 보이고 사용자의 결정이나 수정을 기다린다. 이 스킬 안에서 파일을 수정하지 않는다 (예외: §4 "스크린샷"의 임시 코드. 찍은 뒤 되돌린다).
5. 사용자가 결정하면:
   - 고치기: 결정됨이다. 이번 실행은 여기서 멈춘다. 고친 뒤 커밋은 사용자 지시(/micro-commit)를 기다리고, 고친 뒤 /pr 을 다시 실행한다.
   - 보류·기각·범위 밖: CONVENTIONS §5 "리뷰 지적 처리"(쓸 수 있는 지적, 보류할 수 없다, §3 테스트 누락의 보류 기준)에 맞으면 결정됨이다. 맞지 않으면 걸리는 문장을 말하고 다시 묻는다.
   - `@Ignore` 합의: 합의했으면 본문에 합의 줄(형식 CONVENTIONS §3)을 두고, 합의 여부만 근거인 지적은 CONVENTIONS §5 처리 표의 기각 행대로 처리한다. 합의하지 않았으면 고치기다.
6. 다음을 모두 채우면 새 PR 모드는 "## 3. 라벨", 열린 PR 모드는 "### 열린 PR 모드"로 간다: 검사가 PASS·SKIP 이다, 결정 필요 행이 없다.

### CI 리뷰 결과 모으기
`<N>` 은 §1 의 PR 번호다. 아래 gh 명령의 종료 코드가 0 이 아니면 출력을 쓰지 말고 오류와 함께 멈춘다 (예외: `gh pr checks` 의 `no checks reported` 는 체크 없음, 1 의 표에서 빈 출력과 같다).
1. 원격 head 의 `review` 잡(`.github/workflows/claude-review.yml`) 상태를 본다. 여러 번 돌았으면 하나라도 대기 중이면 `pending`, 아니면 가장 늦게 시작한 실행이다 (대기열의 실행은 `startedAt` 이 비어 정렬로는 고를 수 없다).
   ```bash
   gh pr checks <N> --json name,bucket,startedAt --jq '[.[] | select(.name == "review")] | if length == 0 then empty elif any(.[]; .bucket == "pending") then "pending" else (sort_by(.startedAt) | last | "\(.bucket) \(.startedAt)") end'
   ```
   | 결과 | 할 일 |
   |---|---|
   | `pass` | 2·3 으로 CI 지적을 모은다. 요약이 없으면 아래 "그 밖"과 같다 |
   | `pending` | 올릴 새 커밋이 있으면 CI 지적 없이 진행한다 (push 뒤 새 head 가 리뷰된다). 없으면 기다릴지 묻고, 기다리면 아래 루프를 Bash `run_in_background: true` 로 띄운 뒤 다시 판정한다 |
   | 그 밖 (`fail`·`cancel`·`skipping`, 빈 출력·체크 없음) | 올릴 새 커밋이 있으면 알리고 CI 지적 없이 진행한다. 없으면 상태를 보이고 Actions 에서 다시 돌릴지 이대로 진행할지 묻는다 (초안이면 `skipping` 이 정상이다) |
   ```bash
   while gh pr checks <N> --json name,bucket --jq '.[] | select(.name == "review") | .bucket' | grep -qx pending; do sleep 30; done
   ```
2. 인라인 지적: `claude[bot]` 이 1 의 `startedAt` 뒤에 단 스레드 첫 글(`in_reply_to_id` 가 null).
   ```bash
   gh api --paginate 'repos/{owner}/{repo}/pulls/<N>/comments' --jq '.[] | {id, in_reply_to_id, user: .user.login, path, line, created_at, html_url, body}'
   ```
3. 요약: `claude[bot]` 이 1 의 `startedAt` 뒤에 단 가장 늦은 `## Claude 리뷰` 코멘트. 그 "지적 사항" 표에서 인라인 지적이 없는 행과 `범위 밖:` 줄이 요약-only 지적이다.
   ```bash
   gh api --paginate 'repos/{owner}/{repo}/issues/<N>/comments' --jq '.[] | {id, user: .user.login, created_at, html_url, body}'
   ```

## 3. 라벨
커밋 type 에서 결정한다. 라벨은 커밋 type 과 같은 유형 9종뿐이다: `feat` `fix` `refactor` `test` `build` `style` `ci` `docs` `chore`.
```bash
git log --format=%s origin/main..HEAD | sed -E 's/^([a-z]+)(\([^)]*\))?!?:.*/\1/' | sort -u
```
위 9종에 해당하는 것만 모두 단다.

## 4. 제목과 본문
- 제목: `<대표 type>: <한국어 요약>`. 대표 type 은 PR 의 주 목적이다 (보통 feat/fix > refactor > 나머지). 50자 이내.
- 본문: `.github/pull_request_template.md` 의 섹션을 그대로 채운다.
  - **무엇을 / 왜**: 한두 문장.
  - **범위**: 이 대화에서 정한 작업 범위(In/Out·위협 모델·수용 확인과 결과). 결과는 이 대화의 마지막 실행 결과(CONVENTIONS §6 작업 범위 항목)이고, 대화에 결과가 없으면 `미실행` 으로 적는다. 작업 범위가 없으면 `없음`.
  - **변경 사항**: 사용자 관점의 변화 위주로 3~6줄.
  - **검증 · 리뷰**: `verify-head.sh` 결과(PASS 와 검사 항목, 또는 SKIP) 한 줄, 그 아래 다음 줄들.
    - 처리 줄: CONVENTIONS §5 "리뷰 지적 처리"의 본문 처리 줄.
    - 합의 줄: 새 `@Ignore` 마다 (형식 CONVENTIONS §3).
    - CI 리뷰 갈음 PR 이면 "CI 리뷰는 워크플로 파일 변경으로 건너뜀 (로컬 /arch-review 로 갈음)" 한 줄.
  - **스크린샷 (선택)**: UI 변경이 있으면 사용자에게 첨부를 맡기지 않고 아래 "스크린샷"대로 직접 찍어 올린 이미지를 `![<무엇을 보이는지>](<고정 주소>)` 로 넣는다. UI 변경이 없거나 찍지 못했으면(기기 없음, Gist 권한 없음 등) 비워 두고 주석만 남긴다. 찍지 못한 이유는 §7 보고에 적는다. 스크린샷 때문에 PR 생성·push 를 멈추지 않는다.
- 본문은 임시 파일로 작성해 `--body-file` 로 넘긴다 (본문의 백틱·`$` 가 셸에서 풀리지 않도록).

### 스크린샷
UI 변경은 화면에 보이는 것이 바뀌는 변경이다: `git diff --name-only origin/main...HEAD` 에 Feature·`:app`·UI 라이브러리(ARCHITECTURE §2 모듈 종류)의 `src/main` 이 있고, 그 변경이 그리는 것(composable, 문자열·그림 리소스, 테마)을 바꾼다. 열린 PR 모드에서는 이번에 올릴 새 커밋에 UI 변경이 있을 때만 찍는다. 규칙은 CONVENTIONS §5 의 스크린샷 행이고, 아래는 절차다. 임시 파일은 세션 scratchpad(없으면 `mktemp -d`)에 둔다.
0. 공개 범위: 이미지를 올리는 비밀 Gist 는 주소를 아는 누구나 로그인 없이 볼 수 있다. 찍기 전에 `gh repo view --json visibility --jq .visibility` 를 보고, `PUBLIC` 이 아니면(실패해 빈 값이어도) "공개 레포가 아니라 화면이 주소를 아는 사람에게 보일 수 있다"고 알리고 올릴지 묻는다. 거절하면 스크린샷 없이 진행한다. 열린 PR 모드에서 본문에 이미 Gist 주소가 있으면(이 PR 에서 동의했다) 다시 묻지 않는다.
1. 기기: adb 는 PATH 에 없을 수 있으므로 `adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"` 로 부른다. `"$adb" devices` 에 `device` 상태가 없으면 `"${ANDROID_HOME:-$HOME/Library/Android/sdk}/emulator/emulator" -list-avds` 를 보이고 띄울지, 이번에는 스크린샷 없이 갈지 묻는다 (띄우면 Bash `run_in_background: true` 로 `emulator -avd <이름>`, `"$adb" wait-for-device` 뒤 `"$adb" shell getprop sys.boot_completed` 가 `1` 이 될 때까지 기다린다). 여러 대면 `-s <serial>` 로 하나를 고른다. 실기기에 개인 데이터(사진·연락처·계정)가 있어 화면에 보일 수 있으면 에뮬레이터를 쓴다.
2. 빌드·설치·실행: `mise exec -- ./gradlew --console=plain -q :app:installDebug` (Makefile 처럼 `ANDROID_HOME` 이 없으면 `~/Library/Android/sdk`), `"$adb" shell am start -n __PACKAGE__/.MainActivity`.
3. 보일 상태 열기: 조작은 `"$adb" shell input tap <x> <y>`·`input swipe`·`input text`, 좌표는 `"$adb" exec-out uiautomator dump /dev/tty` 의 `bounds` 로 찾는다. 화면에 보이는 데이터는 직접 만든 샘플만이다 (앱에서 샘플을 입력하거나, 테스트 더블과 같은 값). 조작만으로 열 수 없는 상태(오류·빈 상태·권한 거부 등)는 커밋하지 않는 임시 코드로 연다 (예: `MainActivity` 가 intent extra 를 읽어 샘플 UiState 로 `<Name>Screen` 을 그리는 분기, `am start … --es screen <이름>`). 임시 코드는 찍은 뒤 고친 파일은 `git restore <파일>`, 만든 파일은 지워 되돌리고 `git status --short` 가 비었는지 확인한다 (§1 에서 비어 있었다). 비지 않으면 멈추고 보고한다. 되돌린 뒤 다시 `:app:installDebug` 해 기기에 임시 빌드를 남기지 않는다.
4. 찍기 (파일 이름은 `<번호>-<상태>.png` 처럼 영문·숫자. Gist 는 하위 디렉터리를 두지 못한다):
   ```bash
   "$adb" exec-out screencap -p > <dir>/01-home.png
   file <dir>/01-home.png          # "PNG image data" 여야 한다
   ```
   디스플레이가 여럿인 기기(폴더블 등)는 `screencap` 이 경고 문구를 PNG 앞에 섞어 써서 파일이 깨진다. 그러면 `"$adb" shell dumpsys SurfaceFlinger --display-id` 의 첫 줄 `Display <id>` 로 `screencap -d <id> -p` 를 쓴다.
   움직임(전환·애니메이션)은 녹화해 GIF 로 줄인다. screenrecord 는 화면이 바뀔 때만 프레임을 남겨 실제로는 초당 약 5장이므로, 짧은 움직임은 애니메이션 배율을 10배로 늦춰 찍고 GIF 에서 원래 속도로 되돌린다. 배율은 실패해도 반드시 원래 값으로 되돌린다.
   ```bash
   old=$("$adb" shell settings get global animator_duration_scale)          # 따로 정하지 않았으면 null
   "$adb" shell settings put global animator_duration_scale 10
   "$adb" shell screenrecord --time-limit 15 /sdcard/rec.mp4                 # Bash run_in_background 로 띄우고, 다른 호출에서 조작한다
   "$adb" pull /sdcard/rec.mp4 <dir>/rec.mp4 && "$adb" shell rm /sdcard/rec.mp4
   if [ "$old" = null ]; then "$adb" shell settings delete global animator_duration_scale; else "$adb" shell settings put global animator_duration_scale "$old"; fi
   ffmpeg -loglevel error -y -i <dir>/rec.mp4 -vf "setpts=PTS/10,fps=20,scale=360:-1:flags=lanczos,split[a][b];[a]palettegen[p];[b][p]paletteuse" -loop 0 <dir>/02-transition.gif
   ```
   찍은 이미지는 Read 로 열어 원하는 상태인지, 개인 데이터가 없는지 확인한다.
5. 올리기: 사용자 계정의 비밀 Gist 하나에 PR 의 이미지를 모은다 (열린 PR 모드에서 본문에 이미 Gist 주소가 있으면 그 Gist 를 받아 파일을 더한다). 이미지는 레포(어느 브랜치든)에 커밋하지 않는다. `gh auth status` 의 토큰 범위에 `gist` 가 없으면 스크린샷 없이 진행하고, 보고에 `gh auth refresh -h github.com -s gist` 를 안내한다.
   ```bash
   user=$(gh api user --jq .login)
   printf '# %s PR 스크린샷\n' "$(gh repo view --json nameWithOwner --jq .nameWithOwner)" > <dir>/README.md
   url=$(gh gist create <dir>/README.md --desc "<레포> <브랜치> 스크린샷")   # 기본이 비밀 Gist
   id=${url##*/}
   git -c credential.helper= -c credential.helper='!gh auth git-credential' clone -q "https://gist.github.com/$id.git" <dir>/gist
   find <dir> -maxdepth 1 \( -name '*.png' -o -name '*.gif' \) -exec cp {} <dir>/gist/ \;   # 글롭은 zsh 에서 맞는 파일이 없으면 명령 전체가 실패한다
   git -C <dir>/gist add -A && git -C <dir>/gist commit -q -m "스크린샷"
   git -C <dir>/gist -c credential.helper= -c credential.helper='!gh auth git-credential' push -q
   sha=$(git -C <dir>/gist rev-parse HEAD)
   ```
   본문에 넣는 주소는 커밋 SHA 로 고정한 `https://gist.githubusercontent.com/$user/$id/raw/$sha/<파일>` 이다 (Gist 를 나중에 고쳐도 PR 의 그림이 바뀌지 않는다).
6. 확인: 주소마다 `curl -sI <주소>` 가 `200` 이고 `content-type` 이 `image/png`·`image/gif` 여야 한다. 아니면 그 이미지는 본문에 넣지 않고 §7 보고에 적는다.

## 5. push 와 PR 생성
```bash
git push -u origin HEAD
gh pr create --base main --title "<제목>" --body-file <본문 파일> --label <type> [--label <type> …] [--draft]
```
- push 가 실패하면 PR 생성·본문·라벨·답을 하지 않고 멈춘다. non-fast-forward 로 거절되면(같은 이름의 원격 브랜치가 있거나 원격이 바뀜) `git fetch -q origin` 뒤 `git log --oneline HEAD..origin/<브랜치>` 를 보이고 멈춘다. 가져올지 덮어쓸지는 사용자가 정하고 직접 한다.

### 열린 PR 모드
§2-1 에서 올릴 새 커밋이 있었으면 push 하고, 없으면 push 없이 아래 본문·답만 한다. push 가 실패하면 위 push 실패 항목대로 멈춘다.
```bash
git push origin HEAD
```
- 라벨: 라벨에 없는 type 의 커밋이 새로 생겼으면 `gh pr edit <N> --add-label <type>` 만 한다.
- 본문: `gh pr view <N> --json body --jq .body` 로 받아 "검증 · 리뷰" 절을 고치고, 이 대화에서 작업 범위를 정했으면 "범위" 절도 §4 "범위" 항목대로(결과 포함) 바꾼 뒤 `gh pr edit <N> --body-file <파일>` 로 올린다. `verify-head.sh` 결과 줄과 CI 리뷰 건너뜀 줄은 이번 결과로 바꾼다. 처리 줄·합의 줄은 이 대화에서 새로 정한 것만 덧붙이고, 있는 줄은 고치지 않는다 (CONVENTIONS §5 "리뷰 지적 처리"의 기록 문단).
- **답: 이 대화에서 처리를 정했는데 아직 답하지 않은 CI 지적에 답한다.** 내용은 임시 파일에 쓰고(백틱이 셸에서 풀리지 않도록) CONVENTIONS §5 "리뷰 지적 처리"의 기록 형식으로 시작한다.
  - 인라인 지적: 스레드 첫 글 id 에 Reply 한다.
    ```bash
    gh api -X POST 'repos/{owner}/{repo}/pulls/<N>/comments/<id>/replies' -F body=@<파일> --jq .html_url
    ```
  - 요약-only 지적: 한 번 실행에 코멘트 하나만 단다. 지적마다 요약 코멘트 링크와 인용한 행 한 줄, 그 아래 답을 쓴다.
    ```bash
    gh pr comment <N> --body-file <파일>
    ```
  - 이 둘 말고는 새 코멘트를 달지 않는다. 답이나 본문·라벨 편집이 실패하면 나머지를 계속하고 §7 에서 보고한다 (자동으로 다시 시도하지 않는다).
- 스크린샷: 새 커밋에 UI 변경이 있으면 §4 "스크린샷"대로 찍어 본문 "스크린샷" 절을 이번 이미지로 바꾼다 (이전 이미지 줄은 그 아래 `이전:` 으로 남긴다).

## 6. CI 지켜보기
push 했거나 PR 을 만들었으면 CI 가 끝날 때까지 지켜본다. push 하지 않았으면(열린 PR 모드에서 새 커밋 없음) 건너뛴다. 아래 루프는 Bash `run_in_background: true`, `timeout: 3600000`(1시간)으로 띄우고, 끝났다는 알림이 오면 이어 간다. 시간 초과로 끊기면 마지막 줄이 돌지 않으므로 `gh pr checks <N> --json name,workflow,bucket,state,link,startedAt` 를 한 번 더 돌려 `pending` 인 체크를 보고에 적는다.
```bash
# push 직후에는 PR head 가 아직 이전 커밋이거나(이전 head 의 끝난 체크가 보인다) 새 head 의 체크가 없을 수 있다.
# PR head 가 방금 push 한 커밋이 되고 체크가 생길 때까지 기다린 뒤 모두 끝날 때까지 지켜본다
head=$(git rev-parse HEAD)
for _ in $(seq 30); do [ "$(gh pr view <N> --json headRefOid --jq .headRefOid 2>/dev/null)" = "$head" ] && n=$(gh pr checks <N> --json name --jq length 2>/dev/null) && [ "${n:-0}" -gt 0 ] && break; sleep 10; done
[ "$(gh pr view <N> --json headRefOid --jq .headRefOid)" = "$head" ] || { echo "HEAD_MISMATCH: 새 head 의 CI 가 아직 시작되지 않음"; exit 0; }
n=$(gh pr checks <N> --json name --jq length 2>/dev/null); [ "${n:-0}" -gt 0 ] || { echo "NO_CHECKS: 새 head 의 CI 가 아직 시작되지 않음"; exit 0; }
gh pr checks <N> --watch --interval 30 >/dev/null 2>&1
gh pr checks <N> --json name,workflow,bucket,state,link,startedAt
```
`HEAD_MISMATCH`·`NO_CHECKS` 가 나오면(5분 안에 PR head 가 새 커밋이 되지 않았거나, 새 head 에 체크가 생기지 않았다) 이전 head 의 결과를 보고하지 않고 지켜보기를 멈춰 "새 head 의 CI 가 아직 시작되지 않음"으로 보고한다. `--watch` 의 종료 코드는 쓰지 않고 마지막 JSON 으로 판정한다 (`bucket`: `pass`·`fail`·`pending`·`skipping`·`cancel`).
1. 실패(`fail`·`cancel`)한 체크마다 `link` 의 `/runs/<run id>/` 로 로그를 읽어 원인을 요약한다: 실패한 단계, 오류 원문 몇 줄(파일:줄), 로컬에서 재현할 명령(`make lint`·`make test` 등). `ci-result` 는 다른 잡을 모으는 체크라 원인은 실패한 lint·test 잡에서 찾는다.
   ```bash
   gh run view <run id> --log-failed | tail -n 150
   ```
2. CI 리뷰: 갈음 PR 이나 초안이 아니면 §2 "CI 리뷰 결과 모으기" 1~3 으로 이번 head 의 리뷰 지적을 모은다 (지켜본 뒤라 `pending` 이 아니다). 지적마다 §2-3 표 형식(심각도 판단, 결정, 추천)으로 정리한다. 추천은 CONVENTIONS §5 "리뷰 지적 처리"대로다.
3. 이 단계에서는 고치거나 답하지 않는다. 결정 필요 행의 처리는 사용자가 정하고, 그 뒤 고치기는 고친 커밋과 함께, 보류·기각·범위 밖은 바로 `/pr` 을 다시 실행해 답한다 (§5 "열린 PR 모드").

## 7. 보고
- push 나 PR 생성이 실패했으면 그 오류만 보고한다.
- PR 링크, 제목, 라벨, 검증·리뷰 요약(verify-head 결과, 처리·합의 줄) 한 블록. 열린 PR 모드면 push 한 커밋(없으면 "새 커밋 없음"), 단 답(링크), 실패한 답·편집을 적는다.
- 후속: 이 대화에서 정한 후속(CONVENTIONS §5 "리뷰 지적 처리"의 후속 문단) 중 메모리에 없는 것을 프로젝트 메모리에 옮기고 목록으로 보인다. 사용자가 끝났다고 확인한 후속은 메모리에서 지운다.
- 스크린샷: 넣은 이미지 주소, 또는 넣지 못한 이유(기기 없음, Gist 권한 없음 등). 임시 코드를 썼으면 되돌렸다는 것(`git status --short` 가 비었다).
- CI (§6): 체크마다 결과 한 줄(`이름 · pass/fail/skipping`). 실패한 체크는 원인 요약과 재현 명령. CI 리뷰 지적은 §2-3 형식의 표(추천 포함)로 보이고, 결정 필요 행이 있으면 "처리를 정해 주시면 /pr 을 다시 실행해 답합니다"라고 안내한다. 초안이면 CI 리뷰는 준비 완료로 바꾼 뒤 돈다고 적는다.
- 머지 전 확인 (CONVENTIONS §5 "리뷰 지적 처리"): "머지 전 확인 충족"은 이번 실행이 다음을 모두 만족할 때만 적는다: 원격 head 의 CI 리뷰 요약(push 했으면 §6 에서 지켜본 새 head 의 것, 갈음 PR 은 이번 로컬 리뷰)을 보고 모든 행이 결정됨이다, 실패한 CI 체크가 없다, 실패한 답·본문·라벨 편집이 없다. 충족이면 뒤에 `(해당하는 수동 확인(CONVENTIONS §5 표 "수동 확인" 행)은 머지하는 사용자가 확인)` 을 붙인다. 아니면 남은 조건을 적는다 (예: 새 지적의 처리를 정해 /pr 로 답하기, 실패한 체크 고치기, 초안을 준비 완료로 바꾼 뒤 CI 리뷰 받기).
- 머지는 Merge commit 으로 한다고 덧붙인다. 머지는 하지 않는다.
