# Proposal

## Why

화면 하나를 그리기까지 `MainApp`, `AppShell`, `MainScreen`, `AppNavHost`, 탭별 `NavHost`를 차례로 거친다. 하단 바와 시스템 바의 표시 여부를 약 20곳에서 직접 바꾸고, 여기서 생긴 깜빡임과 배경색 차이를 전용 컴포저블과 콜백으로 덮고 있다. 상단 여백은 상태 바 높이를 읽지 않는 고정값이라 기기에 따라 맞지 않는다. 겹친 구조를 걷어 내고 표준 엣지투엣지 방식으로 바꾼다.

## What Changes

**구조 변경**

- `MainScreen`과 `AppShell`을 `AppScaffold` 하나로 합치고, 쓰지 않는 속성과 하단 바 좌표 측정 코드를 지운다.
- 화면이 하나뿐인 홈과 파일의 내부 `NavHost`를 없앤다. 마이페이지의 하위 화면은 앱의 최상위 그래프로 옮긴다.
- 하단 바 표시와 시스템 바 아이콘 색을 현재 라우트로 정한다. 화면이 직접 바꾸던 콜백은 지운다.
- `EdgeToEdgeSystemBars`, `DesignSystemBars`, `ReportScaffoldBackground`, `CurationFixedGradientBackground`를 지우고 두 Activity에서 `enableEdgeToEdge()`를 쓴다.
- `AppViewModels`에서 쓰는 곳이 없는 `login`을 빼고, `MainActivity`의 `MainViewModel`을 한 경로로만 얻는다.
- 쓰는 곳이 없는 `BackHandlers.kt`를 지운다.

**화면에 보이는 변화**

- 스플래시와 로그인에서도 시스템 바를 숨기지 않고 투명하게 표시한다.
- 상단 여백을 상태 바 높이에 맞춘다. 시안과 같이 상태 바가 38dp인 기기에서는 지금과 같다.
- 하단 바가 없는 화면에서 배경과 목록이 시스템 내비게이션 바 뒤까지 이어진다.
- 약관 화면에서 하단 여백이 두 번 들어가던 문제를 고친다.
- 로그인 버튼 묶음을 시안대로 시스템 내비게이션 바의 70dp 위에 둔다.
- 하단 바의 높이를 시안의 70dp에 맞춘다. 지금은 내용 높이인 약 66dp다.
- 하단 바의 탭이 선택 상태와 탭 역할을 스크린 리더에 알린다. 지금은 모든 아이콘을 "내비게이션 바 아이템 아이콘"으로 읽는다. 가운데 버튼의 이름도 "링크 추가"로 바로잡는다.
- 마이페이지의 하위 화면을 오갈 때 나오던 흐려지는 전환 효과가 없어진다. 앱의 다른 화면과 같아진다.

### 이번에 하지 않을 범위

- `login`을 제외한 `AppViewModels` 해체와 `MainViewModel` 분리. 링크와 파일의 상태를 여러 화면이 함께 쓰므로 삭제 알림, 초대 후 이동, 공유 링크 전달 방법을 먼저 정해야 한다. 다음 변경에서 다룬다.
- 세션 만료나 탈퇴 뒤에 이전 사용자의 정보가 메모리에 남을 수 있는 문제. ViewModel의 생명주기와 함께 다룬다.
- Navigation 3 전환
- 시안과 앱의 탭 이름 차이("폴더"와 "파일"), 선택하지 않은 탭 이름의 낮은 명도 대비
- 공통 하단 버튼의 간격 차이. 시안은 시스템 바에서 10dp, 앱은 약 16dp 떨어져 있다.
- 링크 저장과 상세 화면에서 메모 입력 중 스크롤을 맞추는 방식
- 다크 테마와 넓은 화면

## Capabilities

### New Capabilities

- `app-shell`: 하단 바의 표시와 탭 이동, 앱 전체의 뒤로 가기, 하단 바까지 덮는 표시의 규칙
- `edge-to-edge`: 시스템 바의 표시와 아이콘 색, 상단·하단·키보드 여백의 규칙

### Modified Capabilities

없음. 파일 탭 재선택과 파일 화면의 뒤로 가기는 `file-navigation` 명세를 그대로 따른다.

## Impact

- **`:app`:** `MainActivity`, `MainApp`, `MainScreen`, `AppViewModels`, `navigation/`, `component/`. 계측 테스트를 새로 추가한다.
- **`:core:design-system`:** `util/`의 시스템 바 파일, `BottomGradientButton`
- **`:feature:login:presentation`:** `AuthActivity`, `LoginApp`, 로그인과 회원가입 화면
- **`:feature:mypage:presentation`:** `MyPageApp`, `MyPageGraph`, 하위 화면
- **`:feature:{home,file,curation,link,search,splash}:presentation`:** 화면의 상단과 하단 여백, 홈과 파일의 진입 컴포저블
- **문서:** `docs/architecture.md`, `docs/design-system.md`
- 새 라이브러리, 서버 API, 저장 데이터의 변경은 없다.
