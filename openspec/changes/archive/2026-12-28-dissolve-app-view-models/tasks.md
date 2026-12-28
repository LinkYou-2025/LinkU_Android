# Tasks

1~2번에서 세션과 저장소를 먼저 만들고, 3~6번에서 ViewModel의 범위를 화면으로 옮긴 뒤, 7번에서 MVI로 바꾼다. 3~6번을 마칠 때까지는 기존 상태와 콜백의 모양을 유지해 범위 변경과 MVI 전환을 섞지 않는다. 새로 만드는 `InvitationViewModel`만 처음부터 `BaseViewModel`로 작성한다. 테스트와 빌드는 8번에서 한 번에 한다.

## 1. 세션 종료

- [x] 1.1 `ApplicationScope` 한정자를 `:core:domain`으로, 스코프를 제공하는 Hilt 모듈을 `:core:data`로 옮기고 `LinkUFireBaseMessageService`의 참조를 바꾼다
- [x] 1.2 `:core:domain`에 `SessionEndReason`과 `SessionRepository`를 추가한다
- [x] 1.3 `:core:data`에 사용자 정보, 닉네임, 세션 번호를 보관하는 `UserSessionCache`를 만들고 `UserRepositoryImpl`이 쓰게 한다. 이전 세션에서 시작한 조회의 결과는 저장하지 않는다
- [x] 1.4 `SessionRepositoryImpl.endSession`을 메모리, Room, 종료 이유, `authPreference.clear()` 순서로 구현한다
- [x] 1.5 `UserRepositoryImpl`의 로그아웃과 탈퇴, `TokenAuthenticator`의 재발급 거절이 `endSession`을 쓰게 하고 각자 지우던 코드를 없앤다
- [x] 1.6 로그아웃 UseCase와 탈퇴 요청을 앱 전역 스코프에서 실행하고 호출한 쪽은 결과만 기다리게 한다
- [x] 1.7 `MainViewModel`이 `isLoggedIn`의 직전 값을 `SavedStateHandle`에 두고, `true`에서 `false`로 바뀌면 종료 이유를 담아 알리게 한다
- [x] 1.8 `SessionNavigationEffect`와 `handleLogoutToLogin`을 하나로 합쳐, 저장된 세 탭의 백스택을 지우고 로그인 화면으로 이동하며 이유에 맞는 완료 안내를 띄우게 한다. 마이페이지의 `onLogoutToLogin`과 완료 토스트를 지운다. 화면 ViewModel을 비우는 호출은 3~5번에서 각 ViewModel의 범위를 옮길 때 지운다

## 2. 저장소의 공통 정보

- [x] 2.1 `UserRepository`에 `nickname`을 추가해 저장된 값, 조회 결과, 수정 결과를 반영한다. 프로필을 수정하면 사용자 정보를 다시 조회하게 한다
- [x] 2.2 `MainViewModel`과 `FileViewModel`이 저장소의 닉네임을 쓰게 하고 `MainViewModel`의 닉네임 보관과 초기화 코드를 지운다
- [x] 2.3 `LinkuRepository`에 `linkChanges`를 추가하고 삭제와 수정이 성공하면 알린다
- [x] 2.4 파일 기능이 `LinkuRepository.deleteLink`를 쓰게 하고 `FolderRepository.deleteLink`와 `FakeFolderRepository`의 구현을 지운다
- [x] 2.5 네트워크 감지를 `:app`의 `NetworkMonitor`로 옮기고 `MainViewModel`이 `AndroidViewModel`을 상속하지 않게 한다

## 3. 링크 화면

- [x] 3.1 `LinkViewModel`을 `SaveLinkViewModel`과 `LinkDetailViewModel`로 나눠 각 화면의 백스택 항목에 묶는다. 상세의 60초 캐시와 저장 입력 초기화 코드를 지운다
- [x] 3.2 저장 라우트를 `savelink?url={url}`로 바꾸고, 화면이 받은 URL을 ViewModel에 전달하게 한다. ViewModel은 마지막으로 받은 URL과 같으면 무시한다
- [x] 3.3 저장 중에 뒤로 가면 화면을 바로 닫고 요청을 취소하게 한다
- [x] 3.4 저장과 상세 화면이 직업을 각자 조회하게 하고, 저장 화면은 보관된 사용자 정보의 직업을 처음 값으로 쓴다. `UserBasicsEffect`를 지운다
- [x] 3.5 공유 링크 상세가 제목, URL, 이미지, 태그, 카테고리 ID를 이동 인자로 받게 하고 `AppNavigator.navigateToSharedLinkDetail`과 파일 화면의 호출을 바꾼다. `FileState`의 `selectedLink`를 지운다

## 4. 홈, 검색, 마이페이지

- [x] 4.1 `HomeViewModel`을 홈 항목에 묶고 `linkChanges`를 최근 링크와 추천 링크에 반영한다. 홈에서 링크를 직접 삭제하게 하고 `refreshAfterLogin`, `clearData`, 앱이 넘기던 삭제 콜백을 지운다
- [x] 4.2 앱이 조건을 확인한 클립보드 후보를 `homeGraph`에 람다로 넘기고 홈 화면이 ViewModel에 전달하게 한다
- [x] 4.3 `SearchViewModel`을 현재 탭(홈 또는 파일)의 항목에서 얻어 `SearchOverlay`, `SearchBackHandler`, 각 화면의 검색 열기에 연결한다. `reset`을 지운다
- [x] 4.4 `MyPageViewModel`, `NotificationViewModel`, `MarketingAgreeViewModel`에 `Shared`를 붙이고 마이페이지 첫 화면의 항목에 묶는다. 테스트의 이름도 함께 바꾼다
- [x] 4.5 `MyPageEditViewModel`을 `EditProfileViewModel`과 `SharedCustomInfoViewModel`로 나눈다. 관심사 화면은 목적 화면의 항목에서 ViewModel을 얻고, 이미 조회한 정보를 다시 조회하지 않는다
- [x] 4.6 `AILinkuListViewModel`이 링크를 직접 삭제하고 `linkChanges`를 목록에 반영하게 한다

## 5. 파일 화면과 초대

- [x] 5.1 `FileViewModel`을 파일 항목에 묶고 `linkChanges`를 보고 있는 링크 목록에 반영한다. `OnLogout`과 `clearUserData`를 지운다
- [x] 5.2 `ParentFolderSortSaver`가 앱 전역 스코프에서 저장하게 한다
- [x] 5.3 폴더 메뉴의 펼침 여부는 콜백으로, 파일 탭 재선택은 `AppState`의 신호로 전달한다. 화면을 떠날 때 딤이 남지 않게 한다
- [x] 5.4 `MainViewModel`이 보류한 초대 토큰을 `SavedStateHandle`에, 파일 화면이 처음 열 위치를 메모리에 보관하게 한다. 토큰은 로그아웃과 탈퇴에서만 지운다
- [x] 5.5 `DeepLinkHandlerViewModel`을 초대 항목에 묶인 `InvitationViewModel`로 바꿔 토큰을 한 번만 처리하고 결과를 이벤트로 보내게 한다. 토큰이 없는 링크도 유효하지 않은 초대로 다룬다
- [x] 5.6 초대 처리 화면에 진행 표시를 넣고 스크린 리더에 처리 중임을 알린다. 처리 중 상태의 프리뷰를 작성한다
- [x] 5.7 초대로 파일을 열 때 저장된 파일 탭의 백스택을 지우고 홈 위에 파일을 쌓게 한다. 인증이 표시되지 않은 상태면 함께 표시한다
- [x] 5.8 로그인에 성공하면 보류한 초대, 보류한 알림, 홈 순서로 하나를 열게 한다. 보류한 초대는 초대 화면을 다시 열어 처리하고 `handleLoginSuccess`의 초대 분기와 `invitationLinkRoute`를 지운다

## 6. 조립 정리

- [x] 6.1 `AppViewModels.kt`를 지우고 `MainApp`, `AppNavHost`, `AppNavigatorImpl`, `SplashGraph`에서 화면 ViewModel의 전달을 없앤다
- [x] 6.2 `FileViewModel`과 상태, 액션, 이벤트 타입을 `internal`로 좁힌다. 모듈 밖에서 쓰지 않는 홈, 링크, 마이페이지의 ViewModel도 `internal`로 좁힌다

## 7. MVI 전환과 문서

- [x] 7.1 `MainViewModel`을 `BaseViewModel`로 바꾼다. 인증, 닉네임, 공유 URL을 상태로 모으고 세션 종료, 알림 이동, 푸시 안내창, 토스트를 이벤트로 보낸다
- [x] 7.2 `HomeViewModel`을 `BaseViewModel`로 바꾼다. 추천 목록의 페이징은 상태와 따로 공개한다
- [x] 7.3 `SaveLinkViewModel`과 `LinkDetailViewModel`을 `BaseViewModel`로 바꾸고 성공, 실패 콜백을 이벤트로 바꾼다
- [x] 7.4 `SearchViewModel`을 `BaseViewModel`로 바꾼다. 검색 결과의 페이징은 상태와 따로 공개한다
- [x] 7.5 `SharedMyPageViewModel`, `SharedCustomInfoViewModel`, `EditProfileViewModel`을 `BaseViewModel`로 바꾼다. 함께 쓰는 ViewModel의 이벤트는 각 화면이 `ObserveAsEvents`로 받는다
- [x] 7.6 `AlarmViewModel`과 `AILinkuListViewModel`을 `BaseViewModel`로 바꾼다. 페이징 목록은 상태와 따로 공개하고, `AlarmIntent`와 `AlarmSideEffect`를 `AlarmAction`과 `AlarmEvent`로 바꾼다
- [x] 7.7 `AIArticleViewModel`과 `SplashViewModel`을 `BaseViewModel`로 바꾼다. 스플래시의 알림 권한 요청과 첫 화면 이동은 이벤트로 보내고, 첫 화면은 한 번만 정하게 한다
- [x] 7.8 바뀐 화면의 프리뷰를 새 상태와 액션에 맞게 고치고, 프리뷰가 없는 로딩, 빈 상태, 오류의 프리뷰를 작성한다
- [x] 7.9 `docs/architecture.md`에 ViewModel의 범위와 `Shared` 이름 규칙, 화면 사이의 전달 방법, 세션 종료 흐름을 적는다. 이벤트 수집 규칙에 여러 화면이 함께 쓰는 경우를 더한다
- [x] 7.10 `docs/architecture.md`의 검색 조립 설명을 고치고, 예외 표에서 해결된 항목을 지운다. 다음 과제인 로그인 ViewModel의 이름과 회원가입 입력 문제를 적는다

## 8. 검증

- [x] 8.1 `SessionRepositoryImpl`의 단위 테스트를 작성한다. 세 이유의 삭제 범위, Room 삭제 실패, 이미 끝난 세션, 이유를 바꾸지 않는 경우를 다룬다
- [x] 8.2 `UserRepositoryImpl`과 `TokenAuthenticator`의 단위 테스트를 작성한다. 이전 세션의 늦은 응답, 요청 중 호출한 쪽의 취소, 로그아웃과 탈퇴의 실패, 이미 만료된 세션의 로그아웃, 재발급의 거절과 일시적 실패를 다룬다
- [x] 8.3 `LinkuRepositoryImpl`의 단위 테스트를 작성한다. 삭제와 수정이 성공할 때만 알리는지 다룬다
- [x] 8.4 `MainViewModel`의 단위 테스트를 작성한다. 세션 종료를 한 번만 알리는지, 화면이 다시 만들어진 뒤의 종료, 이유에 따른 초대 토큰의 유지와 삭제, 파일의 첫 위치를 한 번만 꺼내는지, 공유 URL과 알림의 보류를 다룬다
- [x] 8.5 `SaveLinkViewModel`과 `LinkDetailViewModel`의 단위 테스트를 작성한다. 새 URL과 같은 URL, 중복 저장, 잘못된 URL, 저장 실패, 저장 중 취소, 상세의 로딩과 오류, 수정과 삭제의 결과를 다룬다
- [x] 8.6 `HomeViewModel`의 단위 테스트를 작성한다. 최근 링크의 로딩, 빈 상태, 오류, 삭제와 수정 알림, 삭제 전에 시작한 조회의 늦은 결과를 다룬다
- [x] 8.7 `SharedMyPageViewModel`, `SharedCustomInfoViewModel`, `EditProfileViewModel`의 단위 테스트를 작성한다. 로그아웃과 탈퇴 실패, 단계별 저장과 실패, 관심사로 넘어갈 때 다시 조회하지 않는지, 닉네임 중복 확인을 다룬다
- [x] 8.8 `DeepLinkHandlerViewModelTest`를 `InvitationViewModel`의 테스트로 바꾼다. 수락, 목록 갱신 실패, 로그인 필요, 만료된 세션, 유효하지 않거나 없는 토큰, 네트워크 실패를 다룬다
- [x] 8.9 파일, 검색, AI 요약 목록의 기존 단위 테스트를 바뀐 범위와 타입에 맞게 고친다. 파일과 AI 요약 목록에는 삭제와 수정 알림을 받는 경우를, AI 요약 목록에는 삭제의 성공과 실패를 더한다. `FileViewModelLogoutTest`는 세션이 끝나도 정렬 순서가 저장되는지를 확인하게 바꾼다
- [x] 8.10 `AlarmViewModel`, `AIArticleViewModel`, `SplashViewModel`의 단위 테스트를 작성한다. 읽음 표시와 실패 시 되돌리기, 알림 종류별 이동, AI 요약의 로딩, 빈 결과, 오류, 권한 요청 여부, 자동 로그인의 성공과 실패, 자동 로그인 중 다시 온 요청을 다룬다
- [x] 8.11 저장과 공유 링크 상세의 경로 단위 테스트를 작성한다. 쉼표, `&`, `%`, 한글, 빈 태그, 이미지와 카테고리가 없는 경우를 다룬다
- [x] 8.12 버전 카탈로그에 `androidx-navigation-testing`을 등록하고 `:app`과 `:feature:mypage:presentation`의 `androidTestImplementation`에 추가한다
- [x] 8.13 `:app`에 `TestNavHostController`로 이동의 계측 테스트를 작성한다. 세션 종료 뒤 세 탭의 화면이 복원되지 않는지, 뒤로 가기로 돌아가지 않는지, 초대로 연 파일 화면의 뒤로 가기와 탭 이동, 저장 화면이 열린 채 새 URL을 받으면 화면이 하나로 유지되고 인자만 바뀌는지를 다룬다
- [x] 8.14 `:feature:mypage:presentation`에 함께 쓰는 ViewModel의 이벤트를 다루는 계측 테스트를 작성한다. `TestNavHostController`로 화면을 겹쳐 쌓고, 보이는 화면만 한 번 처리하는지 확인한다
- [x] 8.15 초대 처리 화면과 파일 화면의 계측 테스트를 작성한다. 진행 표시의 시맨틱, 탭 재선택, 폴더 메뉴를 펼친 채 화면을 떠날 때의 딤을 다룬다
- [x] 8.16 초대 처리 화면의 프리뷰를 렌더링해 색, 정렬, 글자 200%를 확인하고, 상태 타입이 바뀐 화면의 프리뷰가 이전과 같은 모양인지 시안과 대조한다 (시안 대조는 하지 않기로 결정함. 프리뷰와 배치 코드의 변경 여부로 확인)
- [x] 8.17 `:app:assembleDebug`를 통과시킨다
- [x] 8.18 모든 모듈의 단위 테스트를 통과시킨다
- [x] 8.19 `:app`과 `:feature:{home,file,search,mypage}:presentation`의 계측 테스트를 통과시킨다
- [x] 8.20 `:app:minifyReleaseWithR8`을 통과시킨다
- [x] 8.21 코드 검색으로 확인한다. Activity 범위에서 얻는 ViewModel이 `MainViewModel`뿐인지, 모든 ViewModel이 `BaseViewModel`을 상속하는지, `AppViewModels`와 지운 콜백의 참조가 남지 않았는지, 세션 종료와 로그인 도중의 임시 토큰 정리 말고 `authPreference.clear()`를 직접 부르는 곳이 없는지, URL, 초대 토큰, 닉네임을 로그로 남기지 않는지 확인한다 (전부터 있던 디버그 빌드 전용 로그는 예외로 두기로 결정함. `FolderRepositoryImpl`의 응답 로그, `SaveLinkResultScreen`의 URL 로그, 네트워크 본문 로그)
