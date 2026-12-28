# Proposal

## Why

`AppViewModels`가 홈, 링크, 파일, 검색, 초대, 마이페이지의 ViewModel을 Activity에 묶는다. 화면을 닫거나 로그아웃해도 이 ViewModel들은 사라지지 않아, 이전 상태를 지우는 코드를 화면마다 손으로 호출한다. 로그아웃과 탈퇴에서는 일부만 지우고, 세션이 만료되면 홈, 파일, 검색, 닉네임, 저장된 탭 화면이 그대로 남아 다음 사용자에게 보일 수 있다. ViewModel을 화면의 생명주기에 묶고, 세션이 끝나는 경로를 하나로 합친다.

## What Changes

**ViewModel의 범위**

- `AppViewModels`를 지운다. Activity 범위에는 `MainViewModel` 하나만 남기고, 나머지 ViewModel은 화면의 백스택 항목에 묶는다.
- `LinkViewModel`을 `SaveLinkViewModel`과 `LinkDetailViewModel`로 나눈다.
- `MyPageEditViewModel`을 `EditProfileViewModel`과 `SharedCustomInfoViewModel`로 나눈다. 목적과 관심사 화면은 `SharedCustomInfoViewModel` 하나를 함께 쓴다.
- 여러 화면이 같은 인스턴스를 쓰는 ViewModel의 이름 앞에 `Shared`를 붙인다. `SharedMyPageViewModel`, `SharedCustomInfoViewModel`, `SharedNotificationViewModel`, `SharedMarketingAgreeViewModel`이 해당한다.
- `DeepLinkHandlerViewModel`을 초대 화면에 묶인 `InvitationViewModel`로 바꾼다. 보류한 초대는 `MainViewModel`이 보관한다.

**화면 사이의 전달**

- 링크를 삭제하거나 수정하면 `LinkuRepository`가 알리고, 살아 있는 목록이 스스로 반영한다. 파일 화면도 같은 삭제 경로를 쓴다.
- 공유폴더 링크 상세와 링크 저장 화면은 필요한 값을 이동 인자로 받는다.
- 로그인 전후로 나뉘어 있던 초대 처리 코드를 하나로 합친다.
- 닉네임은 저장소 한 곳에서 제공하고, 네트워크 감지는 `MainViewModel` 밖으로 옮긴다.

**세션 종료**

- 로그아웃, 탈퇴, 만료가 같은 정리 과정을 거친다. 사용자 정보, 서버 데이터 캐시, 탭 화면을 모두 지운다.

**MVI 전환**

- `MainViewModel`, `HomeViewModel`, `SaveLinkViewModel`, `LinkDetailViewModel`, `SearchViewModel`, `SharedMyPageViewModel`, `SharedCustomInfoViewModel`, `EditProfileViewModel`, `AlarmViewModel`, `AILinkuListViewModel`, `AIArticleViewModel`, `SplashViewModel`을 `BaseViewModel` 기반으로 바꾼다. 새로 만드는 `InvitationViewModel`도 같은 규칙을 따르므로, 이 변경이 끝나면 앱의 모든 ViewModel이 `BaseViewModel`을 쓴다.
- `FileViewModel`과 상태, 액션, 이벤트 타입을 `internal`로 좁힌다.

**사용자에게 보이는 변화**

- 세션이 만료된 뒤 다른 계정으로 로그인해도 이전 사용자의 정보가 보이지 않는다.
- 저장 요청 중에 뒤로 가면 화면을 닫고 요청을 취소한다. 지금은 화면을 닫아도 요청이 이어지고, 끝나면 링크 상세로 이동한다.
- 링크를 삭제하거나 수정하면 홈의 최근 링크와 추천 링크, 파일의 링크 목록, AI 요약 링크 목록에 모두 반영된다. 지금은 일부 목록에만 반영된다.
- 초대를 처리하는 동안 빈 화면 대신 진행 표시가 보인다. 초대로 연 파일 화면에서 뒤로 가면 홈으로 이동한다.
- 공유폴더 링크 상세는 앱이 다시 만들어져도 같은 링크를 보여 준다.
- 링크 상세를 다시 열면 내용을 새로 불러온다. 지금은 60초 안에 다시 열면 이전에 불러온 내용을 먼저 보여 준다.

### 이번에 하지 않을 범위

- Navigation 3 전환
- 로그인 기능의 ViewModel. 여러 화면이 함께 쓰는 `SignUpViewModel`, `SocialAuthViewModel`, `EmailAuthViewModel`에 `Shared`를 붙이는 일과 공개 타입을 `internal`로 좁히는 일은 다음 과제로 남긴다.
- 비밀번호를 포함한 회원가입 입력이 로그인 화면을 닫을 때까지 메모리에 남는 문제. 로그인 ViewModel과 함께 다룬다.
- 시안과 앱의 탭 이름 차이, 선택하지 않은 탭 이름의 명도 대비
- 공통 하단 버튼의 간격, 메모 입력 중 스크롤을 맞추는 방식
- 다크 테마와 넓은 화면

## Capabilities

### New Capabilities

- `session-lifecycle`: 로그아웃, 탈퇴, 만료로 세션이 끝날 때 지울 정보와 이동의 규칙
- `link-save`: 링크 저장 화면의 입력, 외부에서 받은 URL, 저장과 취소의 규칙
- `link-changes`: 링크의 삭제와 수정을 여러 목록에 반영하는 규칙

### Modified Capabilities

- `app-shell`: 탭 화면을 복원하지 않는 조건을 모든 세션 종료로 넓히고, 하단 바의 초대 처리 시나리오와 맞춤 정보 화면의 이동을 고친다.
- `file-navigation`: 로그아웃에만 적용하던 초기화를 모든 세션 종료에 적용한다.
- `shared-folders`: 공유폴더 링크 상세가 다시 만들어질 때와 초대를 처리하는 동안, 처리한 뒤의 동작을 고친다.
- `presentation-mvi`: 여러 화면이 상태를 함께 쓸 때의 이벤트 규칙을 더한다.

## Impact

- **`:app`:** `AppViewModels`, `MainViewModel`, `MainApp`, `navigation/`, `di/ApplicationScopeModule`
- **`:core:domain`, `:core:data`:** 세션 종료 저장소, `LinkuRepository`, `UserRepository`, `TokenAuthenticator`, 앱 전역 코루틴 스코프
- **`:core:navigation`:** `AppNavigator`의 공유폴더 링크 상세 이동
- **`:feature:{home,link,file,search,mypage,splash}:presentation`:** ViewModel, 화면 진입 컴포저블, 내비게이션 그래프
- **`:feature:file:{domain,data}`:** `FolderRepository.deleteLink` 제거
- **`:feature:mypage:domain`:** 로그아웃 UseCase
- **문서:** `docs/architecture.md`
- **의존성:** 이동 테스트용으로 `androidx.navigation:navigation-testing`을 추가한다. 앱에 포함되는 라이브러리, 서버 API, 저장 데이터 형식의 변경은 없다.
