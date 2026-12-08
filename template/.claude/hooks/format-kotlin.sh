#!/bin/bash
# PostToolUse(Edit|Write|MultiEdit): 수정된 Kotlin 파일(.kt·.kts)에 ktlint 자동 수정을 적용한다 (.editorconfig 기준).
# 실패해도 편집 흐름을 막지 않는다. 최종 검사는 make lint 와 CI 가 한다.
file=$(jq -r '.tool_input.file_path // empty')
[[ ("$file" == *.kt || "$file" == *.kts) && -f "$file" ]] || exit 0
cd "$CLAUDE_PROJECT_DIR" && mise exec -- ktlint --format "$file" >/dev/null 2>&1
exit 0
