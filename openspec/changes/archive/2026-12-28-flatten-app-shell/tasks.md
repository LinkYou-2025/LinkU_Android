# Tasks

섹션마다 커밋을 나누고, 섹션 4와 5는 기능별로 다시 나눈다. 섹션 1은 동작을 바꾸지 않는다. 라우트별 정책, 여백 변환 값, 인셋을 옮기는 순서는 design.md의 2번, 5번, 6번 결정을 따른다. 지우거나 바꾼 코드의 기존 테스트는 8.1에서 고치고 해당 섹션의 커밋에 함께 넣는다.

## 1. 쓰지 않는 코드 삭제

- [x] 1.1 `BackHandlers.kt`와 `DesignSystemBars`를 지운다. `findActivityOrNull`은 3.2까지 남긴다
- [x] 1.2 `AppViewModels`에서 `login`을 지운다
- [x] 1.3 `MainActivity`가 `by viewModels()`로 얻은 `MainViewModel`을 `MainApp`에 넘기게 하고, 빈 `onResume`과 주석 처리된 코드를 지운다
- [x] 1.4 `MainScreen`에서 `CenterButtonProp`, `onCenterButtonClicked`, 하단 바의 좌표와 크기를 재는 코드를 지운다

## 2. 내부 NavHost 제거

- [x] 2.1 `homeGraph`가 `HomeScreen`을, `fileGraph`가 `FileScreen`을 바로 부르게 하고 `HomeApp`과 `FileApp`을 지운다
- [x] 2.2 `MyPageRoute`를 추가하고 마이페이지의 하위 화면 12개를 `myPageGraph`에 `mypage/`로 시작하는 라우트로 등록한다. 맞춤 정보를 저장하면 계정 설정까지 되돌아가게 한다
- [x] 2.3 `NotificationViewModel`과 `MarketingAgreeViewModel`을 마이페이지 첫 화면의 백스택 항목에서 얻어 하위 화면과 공유한다
- [x] 2.4 마이페이지 첫 진입 때 사용자 정보를 두 번 조회하던 중복을 없애고, `MarketingAgreeViewModel`이 이미 불러왔거나 불러오는 중이면 `InitialLoad`를 무시하게 한다
- [x] 2.5 `AILinkuListRoute`가 `NavController` 대신 뒤로 가기 콜백을 받게 하고 `MyPageApp`을 지운다

## 3. 앱 틀과 시스템 바

- [x] 3.1 `RouteUiPolicy.kt`를 라우트로 하단 바 표시와 아이콘 색을 정하는 순수 함수로 바꾼다
- [x] 3.2 `:core:design-system`에 `SystemBarIcons`를 추가하고 `findActivityOrNull`을 옮긴다. `EdgeToEdgeSystemBars`와 `SystemBarPresets.kt`, `SystemBars.kt`를 지운다
- [x] 3.3 `MainActivity`와 `AuthActivity`의 `onCreate`에서 투명한 바와 흰 아이콘으로 `enableEdgeToEdge()`를 부른다
- [x] 3.4 `MainScreen`과 `AppShell`을 `AppScaffold`로 합쳐 값과 콜백만 받게 하고, 상태를 읽는 일은 `MainApp`으로 옮긴다. `SearchBackHandler`는 본문 슬롯에서 `AppNavHost` 뒤에 둔다
- [x] 3.5 `AppState`의 하단 바와 시스템 바 상태를 지우고, 스플래시, 로그인 성공, 로그아웃, 알림 이동, 마이페이지에서 `setShowNavBar`, `onEdgeToEdgeChange`, `onImmersiveTransitionChange`, `onShowNavBarChange`를 모두 지운다
- [x] 3.6 `LoginApp`이 현재 라우트로 아이콘 색을 정해 `LocalStatusBarDarkIcons`를 공급하게 하고 시스템 바를 바꾸던 콜백을 지운다
- [x] 3.7 `AppScaffold`에 상태별 프리뷰를 작성한다. 하단 바 있음, 하단 바 없음, 폴더 메뉴로 어두워진 상태를 다룬다

## 4. 하단과 키보드 인셋

- [x] 4.1 `AppScaffold`와 `AuthScreenShell`이 지금의 하단 여백을 유지한 채 `consumeWindowInsets`로 소비 처리하게 한다
- [x] 4.2 홈의 알림 목록과 공지 상세, 링크의 저장, 상세, 상세 로딩, 공유 링크 상세가 배경을 화면 끝까지 칠하고 하단 인셋을 직접 적용하게 한다
- [x] 4.3 큐레이션의 월별 상세, 키워드 상세, 키워드 링크, 리마인드, 월별 목록과 오류 화면이 같은 방식을 쓰게 하고 `CurationFixedGradientBackground`를 일반 배경으로 바꾼 뒤 지운다
- [x] 4.4 마이페이지의 하위 화면 12개가 같은 방식을 쓰게 한다
- [x] 4.5 로그인의 이메일 로그인, 이메일 인증, 비밀번호 재설정, `SignUpStepLayout`, `SignUpSelectionLayout`, 약관 화면 3개가 같은 방식을 쓰게 한다. `AgreeFooterButton`의 인셋 코드와 `applyNavPadding`을 지운다
- [x] 4.6 로그인 버튼 묶음을 시스템 내비게이션 바 위 70 간격에 두고 키보드 분기를 지운다. 약관 동의 시트는 흰 배경을 화면 아래 끝까지 잇고 내용에만 인셋을 적용한다
- [x] 4.7 `BottomGradientButton`에서 시스템 바가 숨겨진 경우의 24/917 분기를 지운다
- [x] 4.8 `FileContent`에서 하단 여백을 직접 0으로 만드는 코드를 지운다
- [x] 4.9 `AppScaffold`의 `Scaffold`가 하단 바의 높이만 본문에 주도록 바꾸고 `AuthScreenShell`을 지운다. `ReportScaffoldBackground`의 사용처 6곳과 `ScaffoldBackground.kt`를 지운다

## 5. 상단 인셋

- [x] 5.1 홈, 마이페이지, 큐레이션의 상단 바와 큐레이션 헤더, 헤더 스켈레톤, `contentTopOffset`을 넘기는 화면을 변환표에 맞게 바꾼다
- [x] 5.2 파일 탭과 공유폴더 상세의 상단 바 높이와 안쪽 위치, 파일 화면의 토스트 위치를 바꾼다
- [x] 5.3 홈의 알림 목록과 공지 상세, 링크 화면 4개와 그 위에 뜨는 토스트와 메뉴의 위치를 바꾼다
- [x] 5.4 마이페이지의 하위 화면 12개를 바꾼다
- [x] 5.5 회원가입 단계 화면, 이메일 인증, 비밀번호 재설정, 약관 화면 3개를 바꾼다
- [x] 5.6 검색 시트의 높이와 안쪽 위치를 바꾼다

## 6. 하단 바

- [x] 6.1 `LinkuNavigationBar`를 70dp 높이의 내용과 `navigationBarsPadding()`으로 나눈다
- [x] 6.2 탭에 선택 상태와 탭 역할을 넣고 아이콘 설명을 없앤다. 추가 버튼에 버튼 역할과 "링크 추가" 이름을 넣는다
- [x] 6.3 하단 바에 상태별 프리뷰를 작성한다. 네 탭이 각각 선택된 상태와 선택된 탭이 없는 상태를 다룬다

## 7. 문서

- [x] 7.1 `docs/architecture.md`의 검색 조립 설명과 예외 표에서 `MainScreen`, `AppShell`, `AppViewModels`를 다룬 내용을 바뀐 구조에 맞게 고친다. 로그인 ViewModel의 타입을 공개한 이유에서 `AppViewModels`를 뺀다
- [x] 7.2 `docs/design-system.md`의 "창과 상태 바"를 화면이 인셋을 소유하는 규칙과 `SystemBarIcons` 기준으로 다시 쓴다
- [x] 7.3 지운 컴포저블과 콜백을 설명하는 KDoc과 주석을 고친다

## 8. 검증

- [x] 8.1 `ThemeProviderTest`에서 배경색 보고를 다루는 부분을 지우고, `CommonUiTest`, `SearchBarTopSheetTest`, `AILinkuListScreenTest`를 바뀐 여백과 매개변수에 맞게 고친다
- [x] 8.2 라우트 정책의 단위 테스트를 작성한다. 네 탭, 스플래시와 로그인, 모든 하위 라우트, `null`의 하단 바 표시와 아이콘 색을 다룬다
- [x] 8.3 `MarketingAgreeViewModel`의 단위 테스트를 작성한다. 불러온 뒤, 불러오는 중, 실패한 뒤의 `InitialLoad`를 다룬다
- [x] 8.4 `SystemBarIcons`의 계측 테스트를 작성한다. 두 바의 아이콘 색이 따로 바뀌는지 다룬다
- [x] 8.5 `:app`에 하단 바의 계측 테스트를 작성한다. 탭의 이름, 역할, 선택 상태, 누르기, 추가 버튼의 이름과 역할, 시스템 내비게이션 바 인셋이 0dp, 24dp, 48dp일 때의 높이를 다룬다
- [x] 8.6 `AppScaffold`의 계측 테스트를 작성한다. 하단 바 표시에 따라 본문에 남는 인셋, 딤이 하단 바까지 덮는지, 본문에서 나중에 등록한 뒤로 가기가 화면 이동보다 먼저 처리되는지를 다룬다
- [x] 8.7 상단 여백의 계측 테스트를 작성한다. 상태 바 인셋이 24dp, 38dp, 52dp일 때 홈 상단 바의 알림 아이콘, 파일 상단 바의 높이, 검색 시트 입력창의 위치를 다룬다
- [x] 8.8 하단과 키보드 여백의 계측 테스트를 작성한다. `SignUpStepLayout`, `SignUpSelectionLayout`, 약관 화면의 버튼 위치와 AI 요약 링크 목록의 마지막 항목을 시스템 내비게이션 바와 키보드 인셋을 지정해 확인한다
- [ ] 8.9 3.7과 6.3의 프리뷰와 바뀐 화면의 기존 프리뷰를 렌더링해 색, 간격, 정렬을 시안과 대조한다. 프리뷰에는 시스템 바 인셋이 없으므로 시안에서 상태 바 38dp와 이동바 60dp를 뺀 위치를 기준으로 한다
- [x] 8.10 글자 200% 프리뷰에서 하단 바, 상단 바, 하단 버튼의 내용이 잘리지 않는지 확인한다
- [x] 8.11 `:app:assembleDebug`를 통과시킨다
- [x] 8.12 모든 모듈의 단위 테스트를 통과시킨다
- [x] 8.13 `:app`, `:core:design-system`, `:feature:{home,file,curation,login,mypage,search}:presentation`의 계측 테스트를 통과시킨다
- [x] 8.14 `:app:minifyReleaseWithR8`을 통과시킨다
- [x] 8.15 코드 검색으로 지운 컴포저블과 콜백의 참조, 시스템 바를 숨기는 호출, 화면 맨 위를 기준으로 한 고정 여백이 남지 않았는지 확인한다. 하단 바가 없는 모든 화면이 하단 인셋을 한 번만 적용하는지도 확인한다
