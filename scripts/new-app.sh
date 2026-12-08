#!/bin/bash
# template/ 을 복사해 새 Android 앱 프로젝트를 만들고 토큰을 치환한다. git·GitHub 은 건드리지 않는다 (publish.sh 가 맡는다).
# 사용:
#   new-app.sh --dest <디렉터리> --name <AppName> --package <com.example.app> \
#     [--display-name <표시 이름>] [--min-sdk <API 레벨>] [--allow-network]
# 토큰: __APP_NAME__ __DISPLAY_NAME__ __PACKAGE__ __PACKAGE_PATH__ __MIN_SDK__
#   __PACKAGE_PATH__ 는 경로(디렉터리 이름)에만 쓰고, 패키지(com.example.app)를 디렉터리(com/example/app)로 펼친다.
# 블록 표시: ">>> <이름>" ~ "<<< <이름>" 줄 사이. 남길 블록은 표시 줄만, 아니면 블록째 지운다.
#   no-network: --allow-network 면 지운다. 블록을 지운 뒤 package 줄만 남은 Kotlin 파일은 지운다.
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
dest="" name="" display="" package="" min_sdk="26" allow_network=0

usage() { sed -n '2,10p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
while (($#)); do
  case "$1" in
    --dest) dest="${2:?}"; shift 2 ;;
    --name) name="${2:?}"; shift 2 ;;
    --display-name) display="${2:?}"; shift 2 ;;
    --package) package="${2:?}"; shift 2 ;;
    --min-sdk) min_sdk="${2:?}"; shift 2 ;;
    --allow-network) allow_network=1; shift ;;
    -h | --help) usage ;;
    *) echo "알 수 없는 인자: $1" >&2; usage ;;
  esac
done
[[ -n "$dest" && -n "$name" && -n "$package" ]] || usage
display="${display:-$name}"

fail() { echo "new-app: $1" >&2; exit 1; }
[[ "$name" =~ ^[A-Z][A-Za-z0-9]*$ ]] || fail "--name 은 영문 대문자로 시작하는 PascalCase 여야 합니다 (클래스·테마 이름에 쓰임): $name"
[[ "$package" =~ ^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)+$ ]] ||
  fail "--package 는 com.example.app 처럼 소문자·숫자로 된 두 단계 이상이어야 합니다 (applicationId·Kotlin 패키지에 쓰이고, ktlint 가 밑줄을 막는다): $package"
# Kotlin·Java 예약어는 패키지 이름 조각으로 쓸 수 없다.
reserved=" as break class continue do else false for fun if in interface is null object package return super this throw true
  try typealias typeof val var when while abstract assert boolean byte case catch char const default double enum extends final
  finally float goto implements import instanceof int long native new private protected public short static strictfp switch
  synchronized throws transient void volatile "
IFS=. read -ra segments <<<"$package"
for segment in "${segments[@]}"; do
  [[ "$reserved" != *[[:space:]]"$segment"[[:space:]]* ]] || fail "--package 에 예약어 '$segment' 를 쓸 수 없습니다: $package"
done
[[ "$min_sdk" =~ ^[0-9]+$ ]] && ((min_sdk >= 26 && min_sdk <= 37)) || fail "--min-sdk 는 26~37 사이의 API 레벨입니다 (템플릿의 적응형 아이콘이 26 이상을 요구한다): $min_sdk"
[[ "$display" != *[\"\'\\\&\<\>\$]* ]] || fail "--display-name 에 따옴표·역슬래시·&·<·>·\$ 를 쓸 수 없습니다"
[[ "$display" != [@?]* ]] || fail "--display-name 은 @ 나 ? 로 시작할 수 없습니다 (Android 리소스 참조로 읽힘)"
if [[ -e "$dest" ]] && [[ -n "$(ls -A "$dest" 2>/dev/null)" ]]; then
  fail "대상 디렉터리가 비어 있지 않습니다: $dest"
fi

mkdir -p "$dest"
cp -R "$root/template/." "$dest/"
cd "$dest"

# 경로의 패키지 토큰: __PACKAGE_PATH__ 디렉터리를 com/example/app 으로 펼친다.
package_path="${package//.//}"
find . -depth -type d -name '__PACKAGE_PATH__' | while IFS= read -r dir; do
  target="$(dirname "$dir")/$package_path"
  mkdir -p "$target"
  (shopt -s dotglob nullglob && mv "$dir"/* "$target"/)
  rmdir "$dir"
done

# 경로의 앱 이름 토큰 (깊은 경로부터 바꿔야 상위 디렉터리 이름 변경이 하위 경로를 깨지 않는다)
find . -depth -name '*__APP_NAME__*' | while IFS= read -r path; do
  base=$(basename "$path")
  mv "$path" "$(dirname "$path")/${base//__APP_NAME__/$name}"
done

# 내용의 토큰. 치환 값은 정규식이 아닌 글자 그대로 넣는다. 바이너리(gradle-wrapper.jar)는 grep -I 가 건너뛴다.
export APP_NAME="$name" DISPLAY_NAME="$display" PACKAGE="$package" MIN_SDK="$min_sdk"
grep -rlI --exclude-dir=.git -e '__[A-Z_]*__' . | while IFS= read -r file; do
  perl -pi -e 's/__APP_NAME__/$ENV{APP_NAME}/g; s/__DISPLAY_NAME__/$ENV{DISPLAY_NAME}/g;
    s/__PACKAGE__/$ENV{PACKAGE}/g; s/__MIN_SDK__/$ENV{MIN_SDK}/g' "$file"
done

# 선택 블록. 표시 뒤에 이름이 이어지는 경우(no-network-x)와 구분하려고 이름 끝을 확인한다.
block() {
  local tag=$1 keep=$2
  export TAG="$tag"
  { grep -rlI --exclude-dir=.git -E ">>> $tag([^A-Za-z0-9-]|$)" . || true; } | while IFS= read -r file; do
    if ((keep)); then
      perl -ni -e 'print unless /(>>>|<<<) \Q$ENV{TAG}\E(?![\w-])/' "$file"
    else
      perl -ni -e 'print unless />>> \Q$ENV{TAG}\E(?![\w-])/ .. /<<< \Q$ENV{TAG}\E(?![\w-])/' "$file"
    fi
  done
}
block no-network $((!allow_network))

# 블록을 지워 package 줄만 남은 Kotlin 파일(예: 네트워크 금지 lint 규칙)은 지운다.
find . -name '*.kt' -not -path './.git/*' | while IFS= read -r file; do
  if ! grep -qvE '^(package [A-Za-z0-9_.]+)?[[:space:]]*$' "$file"; then rm "$file"; fi
done

# 어느 하네스 버전·입력으로 만들었는지 남긴다. update-app.sh 가 같은 입력으로 다시 만들어 비교 기준으로 쓴다.
{
  echo "# android-harness 로 만들 때의 버전과 입력. /android-harness:update-harness 가 읽고 갱신한다. 직접 고치지 않는다."
  echo "version=$(jq -r '.version' "$root/.claude-plugin/plugin.json")"
  # 하네스 루트가 git 레포의 최상위일 때만 (다른 레포 안에 놓인 사본이면 그 레포의 커밋이 적힌다)
  if [[ "$(git -C "$root" rev-parse --show-toplevel 2>/dev/null)" == "$(cd "$root" && pwd -P)" ]]; then
    echo "commit=$(git -C "$root" rev-parse HEAD)"
  fi
  printf '%s\n' "name=$name" "display_name=$display" "package=$package" "min_sdk=$min_sdk" "allow_network=$allow_network"
} >.harness-version

left=$(grep -rnI --exclude-dir=.git -E '__(APP_NAME|DISPLAY_NAME|PACKAGE|PACKAGE_PATH|MIN_SDK)__|(>>>|<<<) no-network([^A-Za-z0-9-]|$)' . || true)
left+=$(find . -name '*__PACKAGE_PATH__*' -o -name '*__APP_NAME__*')
[[ -z "$left" ]] || fail "치환되지 않은 토큰이 남았습니다:
$left"

# docs/harness 는 하네스 소유라 프로젝트가 채울 자리 표시를 두지 않는다. 생성 결과의 체크섬을 남겨 make lint·CI 가 바뀌었는지 본다.
if [[ -d docs/harness ]]; then
  ! grep -rq 'new-android-app:' docs/harness || fail "docs/harness 에 자리 표시가 있습니다 (프로젝트 문서로 옮겨야 합니다)"
  (cd docs/harness && find . -type f -name '*.md' | LC_ALL=C sort | xargs shasum -a 256 >CHECKSUMS)
fi

echo "생성 완료: $dest ($name, $package, minSdk $min_sdk, 네트워크 $( ((allow_network)) && echo 허용 || echo 금지))"
