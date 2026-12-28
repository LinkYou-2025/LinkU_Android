# Tasks

섹션마다 커밋을 나누고 섹션 3부터 5까지는 기능별로 다시 나눈다. 섹션이 끝날 때마다 앱이 빌드되며, 섹션 3은 중간 커밋에서 빌드되지 않을 수 있다. 기존 `ApiError`와 `safeApiCall`은 섹션 6까지 남긴다. 테스트와 Fake는 섹션 7에서 고치므로 그 전에는 테스트 코드가 컴파일되지 않는다. 서버 코드의 분류는 design.md의 2번, 기능별 오류는 4번, 문구는 7번 결정에 있는 표를 따른다.

## 1. 결과 타입과 공통 함수

- [x] 1.1 `:core:domain`의 `result` 패키지에 `AppError`, `AppResult`, `EmptyResult`와 확장 함수 `map`, `mapError`, `onSuccess`, `onFailure`, `getOrElse`를 만든다
- [x] 1.2 같은 패키지에 `DataError`와 페이징용 `AppErrorException`을 만든다
- [x] 1.3 `:core:data`의 `network` 패키지에 서버 코드와 HTTP 상태를 `DataError.Network`로 바꾸는 표를 만든다. 오류 본문은 Moshi로 `code`만 읽는다
- [x] 1.4 같은 패키지에 `safeApiCall`과 `toError`를 받는 오버로드, `requireResult()`, `requireSuccess()`, `ApiFailure`, `safeLocalCall`을 만든다. 취소는 다시 던지고, 실패의 원인은 서버 문구 없이 기록한다
- [x] 1.5 `:core:presentation`에 `:core:domain` 의존을 추가하고 `StringResource`와 `DynamicString`을 가진 `UiText`, `DataError.toUiText()`, `common_error_`로 시작하는 공통 문구를 만든다

## 2. 검색 기록

- [x] 2.1 `RecentSearchRepository`의 계약과 구현을 `AppResult`로 바꾼다
- [x] 2.2 `SearchViewModel`과 상태의 오류 문구를 `UiText`로 바꾸고 `SearchBarTopSheet`와 오류 상태의 프리뷰를 맞춘다

## 3. 사용자, 인증, 알림, 큐레이션

- [x] 3.1 `:core:domain`에 `NicknameError`, `EmailCodeError`, `EmailVerifyError`, `PasswordResetError`, `LoginError`, `SignUpError`를 만들고 `NicknameCheckState.Error`가 `DataError`를 담게 한다
- [x] 3.2 `UserRepository`의 계약과 구현을 바꾼다. 로그아웃은 `UNAUTHORIZED`를 이미 끝난 세션으로 보고, 닉네임을 기기에 보관하지 못해도 조회 결과를 성공으로 둔다
- [x] 3.3 `AuthRepository`의 계약과 구현을 바꾼다. 세션 저장은 `safeLocalCall`로 감싸고 `login`의 쓰지 않는 `deviceId`와 `deviceType`을 지운다
- [x] 3.4 `AlarmRepository`의 계약과 구현, `AlarmPagingSource`를 바꾼다. FCM 토큰 조회도 `safeApiCall`로 감싸고, 알림 설정을 기기에 보관하지 못해도 서버 결과를 따른다
- [x] 3.5 `TokenAuthenticator`가 design.md의 5번 표대로 세션을 유지하거나 끝내게 한다
- [x] 3.6 `FirstPushAlarmAllowedUseCase`, `ReRegisterFcmTokenUseCase`, `LogoutUseCase`를 `AppResult`로 바꾼다. 실패를 일부러 버리는 곳에는 이유를 주석으로 적는다
- [x] 3.7 로그인 UseCase를 `AppResult`로 바꾸고 `RecoverAccountOutcome.Failed`를 지운다
- [x] 3.8 로그인 ViewModel 5개와 상태, 이벤트의 문구를 문자열 리소스와 `UiText`로 옮긴다. `LoginErrorMapping`을 기능별 `toUiText()`로 바꾸고 `LoginErrorType`, `SocialAuthState.error`, `ResetPasswordEvent.ShowError`를 지우며, `SocialAuthViewModel`에서 문구를 읽던 `Context`를 뺀다
- [x] 3.9 가입과 소셜 가입에서 이메일이나 닉네임이 중복되면 원인에 맞는 문구를 안내한다
- [x] 3.10 로그인 화면이 `UiText`를 보여 주게 하고 인증, 재설정, 닉네임의 오류 상태 프리뷰를 맞춘다
- [x] 3.11 마이페이지의 프로필, 맞춤 정보, 마케팅 동의, 알림 설정, 계정 ViewModel을 `AppResult`와 `UiText`로 바꾼다. `MyPageState.error`를 지우고, 프로필 저장에서 닉네임이 중복되면 원인을 안내한다
- [x] 3.12 마이페이지 화면이 `UiText`를 보여 주게 하고 오류 상태의 프리뷰를 맞춘다
- [x] 3.13 `CurationRepository`의 계약과 구현을 바꾼다. 서버 요청이 실패하면 기기에 보관한 결과를 쓰는 동작은 유지한다
- [x] 3.14 큐레이션 UseCase를 `AppResult`로 바꾸고, 병렬 요청 가운데 하나가 실패하면 나머지를 취소한 뒤 반환하게 한다
- [x] 3.15 큐레이션 ViewModel 6개의 오류 문구를 문자열 리소스와 `UiText`로 옮기고 화면과 오류 상태의 프리뷰를 맞춘다
- [x] 3.16 `MainViewModel`과 `MainEvent`의 문구를 `UiText`로 바꾸고 `LinkUFireBaseMessageService`의 토큰 등록을 `AppResult`에 맞춘다
- [x] 3.17 홈의 알림과 공지 ViewModel을 바꾸고 `NoticeState.error`를 지운다. `AlarmErrorLayout`은 강제 캐스팅 없이 오류를 꺼내고 프리뷰를 맞춘다
- [x] 3.18 `HomeViewModel`, `LinkDetailViewModel`, `SaveLinkViewModel`에서 사용자 정보를 읽는 부분을 `AppResult`에 맞춘다

## 4. 링크, 카테고리, AI 요약

- [x] 4.1 `:core:domain`에 `SaveLinkError`와 `AiArticleError`를 만든다
- [x] 4.2 `LinkuRepository`의 계약과 구현, `LinkuSearchPagingSource`를 바꾼다. DTO 변환을 `safeApiCall` 안에서 한다
- [x] 4.3 `CategoryRepository`의 계약과 구현을 바꾼다. 색상 변경의 실패를 그대로 반환하고, 색상 조회가 취소를 삼키지 않게 한다
- [x] 4.4 `AIArticleRepository`의 계약과 구현, `AiArticleLinkPagingSource`를 바꾼다
- [x] 4.5 `CheckLinkUseCase`와 `GetAiArticleLinksUseCase`를 바뀐 계약에 맞춘다
- [x] 4.6 `HomeViewModel`과 `RecommendationPagingSource`의 `try`/`catch`를 `AppResult` 처리로 바꾼다
- [x] 4.7 `SaveLinkViewModel`과 `UrlValidationUtil`의 문구를 문자열 리소스와 `UiText`로 옮기고, 영상 링크와 유효하지 않은 링크를 원인에 맞게 안내한다
- [x] 4.8 `LinkDetailViewModel`과 `AIArticleViewModel`을 `AppResult`와 `UiText`로 바꾸고, 링크 화면과 오류 상태의 프리뷰를 맞춘다
- [x] 4.9 `AILinkuListScreen`이 강제 캐스팅이나 서버 문구 없이 페이징 오류를 안내하게 하고 프리뷰를 맞춘다
- [x] 4.10 `FileViewModel`과 `SearchViewModel`에서 링크와 카테고리 저장소를 부르는 부분을 `AppResult`에 맞춘다. 폴더 색상을 바꾸지 못하면 이전 색상을 유지하고 실패를 알린다

## 5. 폴더와 초대

- [x] 5.1 `:feature:file:domain`에 `FolderNameError`와 `InvitationError`를 만든다
- [x] 5.2 `FolderRepository`의 계약과 구현, `FolderLinksPagingSource`를 바꾼다. DTO 변환을 `safeApiCall` 안에서 한다
- [x] 5.3 `InvitationRepository`의 계약과 구현을 바꾼다
- [x] 5.4 `AcceptSharedFolderInvitationUseCase`가 `AppResult<AcceptedInvitation, InvitationError>`를 반환하게 하고 `AcceptSharedFolderInvitationResult`를 지운다. 수락한 뒤 목록을 불러오지 못하면 성공으로 두고 `sharedFolders`를 `null`로 한다
- [x] 5.5 `FileViewModel`과 `ParentFolderSortSaver`의 남은 `try`/`catch`를 `AppResult` 처리로 바꾼다. 이름이 중복된 폴더의 안내를 유지하고 `SharedFolderLoadState.Error`의 문구를 지우며 프리뷰를 맞춘다
- [x] 5.6 `InvitationViewModel`이 `InvitationError`로 로그인 필요, 네트워크 문제, 잘못된 초대를 구분하게 한다

## 6. 기존 오류 구조 정리

- [x] 6.1 `:core:domain`의 `error` 패키지와 `:core:data`의 기존 `safeApiCall` 3종, `mapToApiError`를 지운다
- [x] 6.2 바뀐 구조 때문에 쓰지 않게 된 import, 문자열, 의존성을 지운다
- [x] 6.3 `docs/architecture.md`에 결과와 오류의 위치, `safeApiCall`의 범위, `UiText`와 `messageRes`를 고르는 기준, `DynamicString`을 쓰는 기준을 적고 로그 규칙을 고친다

## 7. 검증

- [x] 7.1 `AppResult` 확장 함수의 단위 테스트를 작성한다
- [x] 7.2 `SafeApiCallTest`를 새 함수에 맞게 고친다. design.md 2번 표의 모든 줄, 표에 없는 코드, 깨진 JSON, 비어 있는 결과, 변환 중 생긴 예외, 취소의 재전파, 로그에 서버 문구가 없는지를 다룬다. `safeLocalCall`이 `IOException`을 네트워크 오류로 바꾸지 않는지도 확인한다
- [x] 7.3 `TokenAuthenticatorTest`에 design.md 5번 표의 모든 경우를 추가한다. 기존 테스트의 기대값은 바꾸지 않는다
- [x] 7.4 `testFixtures`와 테스트 안의 Fake가 실제 저장소처럼 `AppResult.Failure`를 반환하게 고친다
- [x] 7.5 저장소와 `PagingSource`의 단위 테스트를 고치고 추가한다. `AUTH4011`을 받은 로그아웃, 색상 변경 실패, 색상 조회의 취소, 필수 값이 빠진 링크와 폴더 응답, 세션 저장 실패, 기기 보관 실패, 큐레이션의 보관 결과 사용, 이상한 커서를 다룬다
- [x] 7.6 UseCase의 단위 테스트를 고치고 추가한다. 병렬 요청의 실패가 나머지를 취소하는지, 취소가 실패로 바뀌지 않는지, 초대를 수락한 뒤 목록 조회만 실패한 경우를 다룬다
- [x] 7.7 ViewModel의 단위 테스트를 고치고 추가한다. `error-handling`, `link-save`, `login-flow` 명세의 시나리오를 다루고, 폴더 색상 변경 실패, 프로필의 닉네임 중복, 가입의 이메일과 닉네임 중복, 영상 링크의 안내를 포함한다
- [x] 7.8 공통 오류의 문구, 값이 들어가는 `StringResource`, 받은 문자열을 그대로 보여 주는 `DynamicString`을 확인하는 계측 테스트를 작성하고, 로그인, 검색, 파일, 초대, 마이페이지의 기존 계측 테스트를 바뀐 타입에 맞게 고친다
- [x] 7.9 오류 상태의 프리뷰로 문구, 색, 간격, 정렬과 글자 크기 200%에서 잘리는 곳을 확인한다. 모양은 바꾸지 않으므로 기존 화면과 같아야 한다
- [x] 7.10 모든 모듈의 단위 테스트를 통과시킨다
- [x] 7.11 `:app`, `:core:presentation`, `:feature:{curation,file,home,login,mypage,search}:presentation`의 계측 테스트를 통과시킨다
- [x] 7.12 `:app:assembleDebug`와 `:app:minifyReleaseWithR8`을 통과시킨다
- [x] 7.13 코드에 `core.domain.error`, `ApiError`, `displayMessage`와 저장소, UseCase의 Kotlin `Result`가 남지 않았는지, ViewModel과 상태, 이벤트에 직접 적힌 안내 문구가 없는지, `DynamicString`에 오류 문구를 넣은 곳이 없는지 검색한다
- [x] 7.14 `openspec validate introduce-app-result --strict`를 통과시킨다
