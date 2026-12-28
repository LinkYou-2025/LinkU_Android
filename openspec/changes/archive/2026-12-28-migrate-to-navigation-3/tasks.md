# Tasks

섹션마다 커밋을 나누고 섹션 2는 기능별로 다시 나눈다. 섹션 1은 기존 이동의 동작을 바꾸지 않아 혼자서도 빌드된다. 섹션 2부터 4까지는 함께 끝나야 앱이 빌드된다. 이동별 스택의 변화는 design.md의 2번, ViewModel의 부모는 4번 결정에 있는 표를 따른다.

## 1. 키와 스택

- [x] 1.1 버전 카탈로그에 `navigation3-runtime`, `navigation3-ui`, `lifecycle-viewmodel-navigation3`, `hilt-lifecycle-viewmodel-compose`, Kotlin 직렬화 플러그인을 추가하고 최상위 `build.gradle.kts`에 플러그인을 등록한다. `:core:navigation`에 Compose와 직렬화 플러그인을 적용한다
- [x] 1.2 `:core:navigation`에 기능별 키 파일을 만들고 약 50개 화면의 키를 정의한다. 탭의 첫 화면을 구분하는 타입을 두고, 초대와 소셜 가입 키는 `toString()`에서 토큰을 뺀다
- [x] 1.3 탭 스택 네 개와 `entry`를 가진 `NavigationState`와 `rememberNavigationState`를 만든다. 스택과 현재 탭을 저장하고 `currentKey`와 보이는 목록을 계산하게 한다
- [x] 1.4 `AppNavigator`를 `NavigationState`만 바꾸는 클래스로 새로 만들고 design.md의 이동 13개를 구현한다. 기존 인터페이스는 5.2까지 이름을 바꿔 남긴다
- [x] 1.5 ViewModel 보관소를 스택 이름과 `contentKey`로 구분하고 부모의 ViewModel을 함께 쓰게 하는 데코레이터를 만든다
- [x] 1.6 `NavigationState`의 스택마다 항목을 만들어 보이는 목록으로 합치는 함수를 만든다
- [x] 1.7 두 초대 주소를 초대 키로 바꾸는 함수를 만든다. `token`이 없는 주소는 빈 토큰의 키가 되고, 다른 주소는 `null`이 된다

## 2. 기능별 화면 연결

- [x] 2.1 `AndroidFeatureConventionPlugin`의 `hilt-navigation`과 `hilt-navigation-compose`를 `navigation3-runtime`과 `hilt-lifecycle-viewmodel-compose`로 바꾼다. 화면의 `hiltViewModel` import는 이미 새 패키지를 쓰므로 고치지 않는다
- [x] 2.2 홈의 그래프를 `homeEntries`로 바꾸고 `NoticeViewModel`이 공지 ID를 직접 받게 한다. 검색 연결용 컴포저블을 받을 자리를 둔다
- [x] 2.3 파일의 그래프를 `fileEntries`로 바꾸고 검색 연결용 컴포저블을 받을 자리를 둔다. `invitationGraph`를 `invitationEntry`로 바꾸고 `InvitationViewModel`이 토큰을 직접 받게 한다
- [x] 2.4 큐레이션의 그래프를 `curationEntries`로 바꾸고 ViewModel 4개가 월, ID, 키워드, 연도를 직접 받게 한다. "홈으로"는 `returnHome()`을 쓴다
- [x] 2.5 링크의 그래프를 `linkEntries`로 바꾸고 `LinkDetailViewModel`이 링크 ID를 직접 받게 한다. 저장 화면은 고정된 `contentKey`를 쓰고 새 URL을 ViewModel에 전하며, 저장에 성공하면 `finishSaveLink()`를 부른다
- [x] 2.6 마이페이지의 그래프를 `myPageEntries`로 바꾸고 함께 쓰는 ViewModel 4개를 부모 항목에서 얻게 한다. 알림 목록에서 여는 알림 설정은 자기 ViewModel을 쓴다
- [x] 2.7 스플래시의 화면 연결을 `splashEntry`로 만든다

## 3. 로그인 흐름

- [x] 3.1 `LoginApp`의 화면 22개를 `loginEntries`로 옮긴다. 약관 상세 3종은 이메일과 소셜이 화면을 함께 쓰고 키만 나눈다
- [x] 3.2 `SignUpViewModel`과 `EmailAuthViewModel`의 이름 앞에 `Shared`를 붙이고 이메일 로그인을 부모로 둔다. 소셜 가입 화면은 소셜 약관 동의를 부모로 두고, 토큰과 로그인 수단을 키에서 받는다
- [x] 3.3 로그인 이벤트 수집과 계정 복구 안내를 이메일 로그인 항목으로 옮기고 `LoginViewModel`을 그 항목에서 얻는다
- [x] 3.4 약관 시트의 열림 상태를 이메일 로그인 화면의 `rememberSaveable`로 옮기고 소셜 약관 화면의 시트는 항상 열어 두며, 화면 사이에 넘기던 `show_terms_sheet`와 `skip_login_animation`을 지운다
- [x] 3.5 비밀번호 재설정의 완료와 뒤로 가기가 이메일 로그인으로 돌아가게 하고, 소셜 가입 안내는 로그인 첫 화면으로 돌아가게 한다
- [x] 3.6 이메일 인증 이후와 소셜 닉네임 이후의 단계에서 필수 약관 동의가 ViewModel에 없으면 로그인 첫 화면으로 돌아가게 한다
- [x] 3.7 구글과 카카오 로그인이 `MainActivity`의 Context로 동작하게 한다

## 4. 앱 조립

- [x] 4.1 `AppNavHost`를 `NavDisplay`로 바꾸고 기능별 연결 함수를 부른다. 전환 효과는 모두 끈다
- [x] 4.2 `AppState`를 `NavigationState`와 `AppNavigator`로 대신하고, 검색 항목과 파일 탭 재선택처럼 틀에 필요한 상태만 남긴다. `requestSaveLink`와 `currentRoute == null` 확인을 지운다
- [x] 4.3 홈과 파일 항목 안에서 `SearchViewModel`을 얻어 앱의 틀에 알리게 한다. `SearchBackHandler`는 `NavDisplay` 뒤에 둔다
- [x] 4.4 `RouteUiPolicy`가 키로 하단 바와 아이콘 색을 정하게 하고 로그인 화면의 아이콘 색을 합친다
- [x] 4.5 `LoginSuccessNavigation`, `NotificationNavigation`, `RootNavigation`, `SplashGraph`의 스택 조작을 `AppNavigator` 호출로 바꾼다. 로그인 뒤에는 닉네임, 보류한 초대, 홈, 보류한 알림의 순서를 유지한다
- [x] 4.6 `AppEffects`의 닉네임 조회, 공유 URL, 세션 종료를 `currentKey`와 `entry`로 판단하게 한다. 초대 화면에서 만료되면 토큰을 먼저 보관한다
- [x] 4.7 `MainActivity`가 처음 만들어질 때와 `onNewIntent`에서 초대 링크를 해석하고, 처리한 인텐트를 비우게 한다. 초대로 시작하면 스플래시 대신 초대 화면을 연다
- [x] 4.8 탭 스택이 복원된 채 시작하면 인증 상태를 다시 알리고, `DoubleBackToExitIfTop`이 `goBack()`의 결과를 따르게 한다
- [x] 4.9 `app/proguard-rules.pro`에 `NavKey` 구현 클래스의 이름을 유지하는 규칙을 넣는다

## 5. 삭제와 문서

- [x] 5.1 `AuthActivity`, `AuthActivityContract`, `LoginApp`, `LoginGraph`, `LoginRoute`, `NavEntryHelper`, `Theme.LinkU.Auth`, `bg_auth_window.xml`과 매니페스트의 `AuthActivity` 선언을 지운다
- [x] 5.2 기존 `AppNavigator` 인터페이스와 `AppNavigatorImpl`, `LinkuRoute`, `RouteArgument`, 기능별 라우트 객체, `HandleNewIntentDeepLinks`를 지운다
- [x] 5.3 카탈로그와 모든 모듈에서 Nav2, `navigation-testing`, `navigation-compose-jvmstubs`, `hilt-navigation-fragment`, `hilt-navigation-compose`를 지운다. 로그인 모듈에서 쓰는 곳이 없어진 의존성도 지운다
- [x] 5.4 `docs/architecture.md`의 모듈 표, ViewModel의 범위, 화면 사이의 전달, 세션 종료, 검색 조립, 창 테마, 예외 표를 바뀐 구조에 맞게 고치고 새 화면을 추가하는 순서를 적는다
- [x] 5.5 `docs/design-system.md`의 시스템 바 아이콘 설명과 `CLAUDE.md`의 기술 스택을 고친다

## 6. 검증

- [x] 6.1 `AppNavigator`의 단위 테스트를 작성한다. design.md의 이동 13개를 모두 다루고, 탭 보존, 홈 정리, 같은 키 중복 방지, 저장 화면 하나 유지, 로그인 중 초대, 처음부터 초대로 연 경우, 세션 종료 뒤 빈 스택을 확인한다
- [x] 6.2 초대 주소 해석과 키의 `toString()`에 토큰이 없는지 확인하는 단위 테스트를 작성한다. 주소가 `Uri`를 써서 JVM에서 확인할 수 없으면 계측 테스트로 옮긴다
- [x] 6.3 `RouteUiPolicyTest`를 키 기준으로 고치고 로그인과 소셜 약관 동의의 아이콘 색을 추가한다. 모든 키가 저장하고 읽은 뒤 같은 값인지 확인하는 테스트를 작성한다
- [x] 6.4 `InvitationViewModelTest`, `LinkDetailViewModelTest`, `SignUpViewModelTest`, `MainViewModelTest`를 바뀐 생성자와 이름에 맞게 고친다. `InvitationRouteTest`와 `LinkRouteTest`는 6.2와 6.3으로 옮기고 지운다
- [x] 6.5 항목별 ViewModel의 계측 테스트를 작성한다. 두 탭에서 연 같은 링크가 서로 영향을 주지 않는지, 부모를 닫으면 함께 쓰던 ViewModel이 정리되는지, 세션이 끝나면 모든 탭의 ViewModel이 정리되는지 확인한다
- [x] 6.6 `AppNavigationTest`의 기존 시나리오를 모두 옮기고 `app-navigation`과 `app-shell` 명세의 시나리오를 추가한다. 상태를 저장했다가 복원한 뒤의 탭과 화면도 확인한다
- [x] 6.7 로그인 흐름의 계측 테스트를 작성한다. 단계 이동과 뒤로 가기, 약관 시트 유지, 재설정 뒤 뒤로 가기, 가입을 그만둔 뒤의 입력 정리, 입력이 사라진 복원, 가입 중 공유와 초대를 다룬다
- [x] 6.8 `AppScaffoldTest`, `SharedViewModelEventsTest`, `FileScreenTest`, `BottomButtonInsetsTest`, `SignUpStepNavigationTest`를 바뀐 구조에 맞게 고친다
- [x] 6.9 모든 모듈의 단위 테스트를 통과시킨다
- [x] 6.10 `:app`, `:feature:file:presentation`, `:feature:link:presentation`, `:feature:login:presentation`, `:feature:mypage:presentation`의 계측 테스트를 통과시킨다
- [x] 6.11 `:app:assembleDebug`와 `:app:minifyReleaseWithR8`을 통과시키고, R8 매핑에서 `NavKey` 구현 클래스의 이름이 유지되었는지 확인한다
- [x] 6.12 코드에서 `androidx.navigation.`, `hilt.navigation`, `popUpTo`, `AuthActivity`, 문자열 라우트가 남지 않았는지 검색하고, 직접 작성한 Activity가 `MainActivity`뿐인지 확인한다
- [x] 6.13 `openspec validate migrate-to-navigation-3 --strict`를 통과시킨다
