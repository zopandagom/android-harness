# 로컬·CI·Claude Code 가 모두 이 타깃을 쓴다. 명령을 바꿀 때는 여기만 고친다.
SHELL := /bin/bash
MISE := mise exec --
GRADLE := $(MISE) ./gradlew --console=plain

# Android SDK: 환경 변수가 없으면 Android Studio 기본 위치(macOS)를 쓴다. CI(ubuntu)는 러너가 ANDROID_HOME 을 정한다.
ifeq ($(ANDROID_HOME),)
export ANDROID_HOME := $(HOME)/Library/Android/sdk
endif

.PHONY: bootstrap build test android-test test-hooks lint ktlint android-lint check-harness-docs format clean

## 최초 1회: 도구(JDK·ktlint) 설치 + git 훅 연결
bootstrap:
	mise install
	git config core.hooksPath .githooks

## BUILD_LOG=<경로> 를 주면 빌드 로그는 그 파일에 쓰고 종료 코드와 실패 줄(최대 20줄)만 출력한다 (팀 구현의 구현자, CONVENTIONS §6).
build:
ifdef BUILD_LOG
	@mkdir -p '$(dir $(BUILD_LOG))'; $(GRADLE) assembleDebug >'$(BUILD_LOG)' 2>&1; status=$$?; \
		echo "exit $$status"; grep -m 20 -e '^e: ' -e 'FAILED' -e 'What went wrong' '$(BUILD_LOG)'; exit $$status
else
	$(GRADLE) assembleDebug
endif

## 전체 모듈 빌드 + 로컬 단위 테스트(JVM) + git 훅 테스트. 결과 XML 은 */build/test-results 에 남는다
test:
	$(MAKE) --no-print-directory test-hooks
	$(GRADLE) assembleDebug test

## 기기·에뮬레이터에서 도는 UI 테스트(androidTest). 연결된 기기가 있어야 하고 make test·CI 에는 포함하지 않는다
android-test:
	$(GRADLE) connectedDebugAndroidTest

## git 훅 동작 테스트: 임시 레포에서 main 커밋·머지 커밋·push 차단과 기능 브랜치 통과 확인 (make test 가 포함)
test-hooks:
	./.githooks/test-hooks.sh

## docs/harness 는 하네스 소유라 생성·업데이트한 그대로여야 한다 (CONVENTIONS §6 "하네스 문서"): 문서(*.md) 내용과 목록이 CHECKSUMS 와 같은지 (.DS_Store 같은 OS 파일은 보지 않는다). CI harness-docs 잡도 같은 파일로 본다
check-harness-docs:
	@cd docs/harness && shasum -a 256 -c --quiet CHECKSUMS && \
		[[ "$$(find . -type f -name '*.md' | LC_ALL=C sort)" == "$$(awk '{print $$2}' CHECKSUMS)" ]] || { echo "docs/harness 는 하네스 소유라 고치지 않습니다. 이 앱의 규칙은 docs/PRODUCT.md 에 쓰고, 되돌리려면 git checkout -- docs/harness 를 실행하세요." >&2; exit 1; }

# KTLINT_ARGS: 추가 인자 (CI 는 SARIF 보고서를 함께 쓴다)
KTLINT := $(MISE) ktlint --relative $(KTLINT_ARGS) '**/*.kt' '**/*.kts' '!**/build/**'

## 포맷(ktlint, .editorconfig) + Android Lint(아키텍처 규칙 포함). 모듈 경계 위반은 Gradle 구성 단계에서 먼저 실패한다.
## make -k lint 면 하나가 실패해도 나머지를 마저 돌린다 (CI 가 쓴다)
lint: check-harness-docs ktlint android-lint

ktlint:
	@mkdir -p build
	$(KTLINT)

android-lint:
	$(GRADLE) --continue lint

## ktlint 자동 수정. 고치지 못한 위반은 출력에 남는다
format:
	$(KTLINT) --format

clean:
	$(GRADLE) clean
