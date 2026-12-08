# 개발 계획

프로젝트 소유 문서다. 작업 진행 방식과 완료 기준은 하네스 문서 [docs/harness/WORKFLOW.md](harness/WORKFLOW.md) 에 있다.

## 목표
<!-- new-android-app: 앱 설명에서 제품 목표(무엇을, 누구에게)와 출시 목표가 있으면 적고 이 주석을 지운다 -->

## 핵심 기능 (MVP)
<!-- new-android-app: 앱 설명에서 MVP 기능을 표(영역 · 기능 · 기술 메모)로 적고 이 주석을 지운다 -->

## 로드맵
<!-- new-android-app: 사용자와 정한 단계가 있으면 표(단계 · 기간 · 목표 · 완료 기준)로 적는다. 없으면 "첫 단계: 하네스 확인과 첫 화면"만 두고 이 주석을 지운다 -->

## 출시 전 준비 체크리스트 (코드 외)
| 항목 | 필요 시점 | 상태 |
|---|---|---|
| Google Play Console 개발자 계정 가입, 앱 생성 (패키지 `__PACKAGE__`, 이름 "__DISPLAY_NAME__") | 가능한 빨리 | ☐ |
| 업로드 키 생성·보관, Play 앱 서명 설정, release 서명 설정 | 첫 내부 테스트 배포 전 | ☐ |
| 임시 적응형 아이콘(`app/src/main/res/mipmap-anydpi/ic_launcher.xml`, `drawable/ic_launcher_foreground.xml`, `values/colors.xml` 의 `ic_launcher_background`)을 실제 아이콘으로 바꾼다 | 출시 전 | ☐ |
| 데이터 보안 섹션 작성, 개인정보 처리방침 페이지 | 출시 전 | ☐ |
| 스토어 스크린샷·설명 | 출시 전 | ☐ |

## 위험과 대응
| 위험 | 대응 |
|---|---|
| CI 분 소진 (비공개 무료 플랜 2,000분) | 문서만 바뀐 PR 은 CI 생략. 부족하면 레포 공개나 유료 플랜 검토 |
<!-- new-android-app: 앱 설명에서 보이는 기술·일정 위험이 있으면 행으로 추가하고 이 주석을 지운다 -->
