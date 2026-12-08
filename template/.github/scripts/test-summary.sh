#!/bin/bash
# 모든 모듈의 JUnit XML(*/build/test-results/**/*.xml)을 PR 코멘트용 마크다운으로 요약해 stdout 으로 낸다. CI test 잡이 쓴다.
# 사용: .github/scripts/test-summary.sh [프로젝트 루트]   (기본: .)
# 결과 XML 이 없거나 테스트가 하나도 돌지 않았으면 빌드 또는 훅 테스트 실패로 본다 (make test 는 Gradle 전에 훅 테스트를 돌리고, 실패하면 XML 없이 멈춘다).
# 실패 메시지에 ``` 가 들어 있어도 깨지지 않도록 코드 블록은 백틱 4개, 테스트 이름은 이중 백틱으로 감싼다.
set -uo pipefail

root="${1:-.}"
run_url="${GITHUB_SERVER_URL:-https://github.com}/${GITHUB_REPOSITORY:-}/actions/runs/${GITHUB_RUN_ID:-}"

python3 - "$root" "$run_url" <<'PY'
import glob, os, sys
import xml.etree.ElementTree as ET

root, run_url = sys.argv[1], sys.argv[2]
max_failures, max_text = 20, 1000
files = [f for f in glob.glob(os.path.join(root, "**/build/test-results/**/*.xml"), recursive=True)
         if f"{os.sep}build{os.sep}test-results{os.sep}" in f]

total = failed = skipped = 0
seconds = 0.0
failures = []
for path in sorted(files):
    try:
        suite = ET.parse(path).getroot()
    except ET.ParseError:
        continue
    for case in suite.iter("testcase"):
        total += 1
        seconds += float(case.get("time") or 0)
        problem = case.find("failure")
        if problem is None:
            problem = case.find("error")
        if problem is not None:
            failed += 1
            module = os.path.relpath(path, root).split(f"{os.sep}build{os.sep}")[0].replace(os.sep, ":")
            text = (problem.get("message") or problem.text or "").strip()
            failures.append((module, case.get("classname", "").rsplit(".", 1)[-1], case.get("name", ""), text))
        elif case.find("skipped") is not None:
            skipped += 1

if total == 0:
    print("### ❌ 빌드 또는 훅 테스트 실패")
    print(f"테스트 결과가 없습니다. [실행 로그]({run_url})에서 빌드 오류(`e: `·`What went wrong` 줄)나 훅 테스트의 `FAIL` 줄을 확인하세요.")
    sys.exit(0)

seconds = int(seconds)
print("### ✅ 테스트 통과" if failed == 0 else "### ❌ 테스트 실패")
print()
print("| 전체 | 통과 | 실패 | 건너뜀 | 테스트 시간 |")
print("|---|---|---|---|---|")
print(f"| {total} | {total - failed - skipped} | {failed} | {skipped} | {seconds // 60}분 {seconds % 60}초 |")
print()
print(f"로컬 단위 테스트(JVM) · [실행 로그]({run_url})")
if failures:
    print()
    print(f"<details open><summary>실패한 테스트 ({len(failures)})</summary>")
    print()
    for module, cls, name, text in failures[:max_failures]:
        clipped = text if len(text) <= max_text else text[:max_text] + "…"
        print(f"**{module}** › `` {cls} › {name} ``")
        print("````")
        print(clipped)
        print("````")
        print()
    if len(failures) > max_failures:
        print(f"외 {len(failures) - max_failures}건은 실행 로그를 확인하세요.")
    print("</details>")
PY
