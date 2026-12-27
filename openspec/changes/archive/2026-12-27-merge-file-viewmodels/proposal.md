# Proposal

## Why

파일 화면은 하나인데 상태는 ViewModel 5개와 화면의 지역 변수에 흩어져 있다. `FileViewModel`은 1,886줄이고, 하위 컴포넌트 8개가 ViewModel을 직접 받아 프리뷰와 테스트가 어렵다. 요청이 실패해도 화면에 드러나지 않는 등 이 구조에 가려진 버그도 있다. 공통 기반인 `BaseViewModel`이 도입됐으므로(#348) 파일 화면을 ViewModel 하나로 합친다.

## What Changes

**구조 변경**

- `FileViewModel`, `FolderStateViewModel`, `EditStateViewModel`, `DeleteStateViewModel`, `LeaveStateViewModel`을 `BaseViewModel`을 상속한 `FileViewModel` 하나로 합친다.
- 폴더 위치, 모드, 개인 폴더, 공유 폴더, 공유 시트의 상태를 `FileState` 하나에 영역별로 묶는다. 수정, 삭제, 나가기 모드는 Boolean 3개 대신 값 하나로 나타낸다.
- 초대 수락은 `DeepLinkHandlerViewModel`로 옮긴다.
- 하위 컴포넌트에는 상태와 콜백만 전달한다.
- `FileViewModel`에서 호출되지 않는 함수 11개와 화면이 읽지 않는 Flow 12개를 지운다. 저장하는 코드가 없어 실행되지 않는 "보류된 공유 폴더" 경로도 지운다.

**동작이 바뀌는 버그 수정**

- 폴더와 링크 요청이 실패하면 토스트로 알린다. 지금은 아무 표시가 없다.
- 서버가 폴더 이름 중복을 알려도 중복 안내창을 띄운다. 지금은 앱에서 찾은 중복만 안내한다.
- 상위 폴더를 열 때마다 하위 폴더를 첫 페이지부터 조회하고, 이전 폴더의 응답은 버린다. 지금은 직전 폴더의 페이지 위치를 다음 폴더 요청에 보낸다.
- 로그아웃하면 닉네임, 폴더 목록, 폴더 트리, 색상까지 모두 지운다. 지금은 이 값들이 남는다.
- 링크를 분류하는 중에 화면을 떠나도 고른 링크를 끝까지 처리한다. 지금은 남은 링크의 처리가 취소된다.

앞의 네 가지는 구조 변경과 커밋을 나눈다. 링크 분류는 처리를 ViewModel로 옮기면서 함께 바뀐다. 화면의 모양과 기존 문구, 이동 경로는 바꾸지 않는다.

### 이번에 하지 않을 범위

- `AppViewModels` 해체와 `FileViewModel`의 생명주기 축소. `:app`이 하단 탭 재선택, 공유 링크 상세, 초대 후 이동에서 폴더 상태를 쓰므로 지금처럼 Activity 범위를 유지한다. 다음 변경에서 다룬다.
- Navigation 3 전환과 폴더 단계별 목적지 분리. 파일 탭의 목적지는 하나로 유지한다.
- `domain`과 `data` 모듈에서 쓰지 않게 되는 API의 정리
- 프로덕션에서 쓰지 않는 `SaveLinkResultScreen`과 파일 기능의 `AIArticleModal` 삭제
- 카테고리 ID를 색상 맵의 순서로 계산하는 방식의 변경
- 하위 폴더와 미분류 링크의 다음 페이지 불러오기
- 개인 폴더 목록의 전체 화면 오류와 재시도 버튼 추가

## Capabilities

### New Capabilities

- `file-navigation`: 파일 화면의 폴더 위치, 뒤로 가기 순서, 모드, 로그아웃 시 초기화
- `personal-folders`: 나의 폴더의 조회, 정렬, 추가, 수정, 삭제와 링크 분류
- `shared-folders`: 공유폴더의 조회와 나가기, 공유 링크 만들기, 초대 수락

### Modified Capabilities

없음. 파일 화면은 `presentation-mvi`의 기존 규칙을 그대로 따른다.

## Impact

- **코드:** `:feature:file:presentation`과 `:app`의 화면 연결 코드(`AppViewModels`, `MainApp`, `AppShell`, `AppNavHost`, `LoginSuccessNavigation`, `LogoutNavigation`). 테스트용 가짜 저장소는 `:feature:file:domain`과 `:core:domain`의 testFixtures에 추가한다.
- **공개 범위:** `:app`이 `FileViewModel`을 참조하므로 `FileState`, `FileAction`, `FileEvent`와 그 안의 타입을 공개한다. `AppViewModels`를 해체할 때 다시 좁힌다.
- **의존성:** `:feature:file:presentation`에서 Retrofit 의존을 없앤다. 새 라이브러리는 없다.
- **서버 API와 저장 데이터:** 형식은 바뀌지 않는다. 하위 폴더 조회에 이전 폴더의 커서를 보내지 않게 된다.
- **문서:** `docs/architecture.md`의 예외 표와 `docs/design-system.md`의 색상 변경 설명을 고친다.
- **협업:** 파일 화면을 고치던 브랜치와 충돌이 크다. 적용하기 전에 열린 브랜치를 먼저 병합하는 편이 좋다.
