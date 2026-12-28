# Proposal

## Why

화면 이동 규칙이 문자열 라우트와 `popUpTo` 호출로 12개 파일에 흩어져 있어, 이동 하나를 고칠 때 백스택이 어떻게 바뀌는지 코드만 보고 알기 어렵다. 로그인만 별도 Activity에 있어서 로그인 중에 다른 앱이 URL을 공유하면 빈 화면에 갇힐 수도 있다. 백스택을 앱이 직접 가진 상태로 바꾸고, 이동 규칙을 한곳에 모은다.

## What Changes

**구조 변경**

- Navigation Compose(Nav2)를 Navigation 3로 바꾼다. 두 라이브러리를 섞어 쓰는 기간 없이 이 변경 안에서 Nav2를 모두 걷어 낸다.
- 우리 코드의 Activity는 `MainActivity` 하나만 남긴다. `AuthActivity`를 지우고 로그인과 회원가입 화면을 앱의 백스택에 직접 넣는다.
- 문자열 라우트를 타입이 있는 키로 바꾸고, 모든 키를 `:core:navigation`에 모은다.
- 탭마다 백스택을 따로 두고, 어떤 화면을 쌓고 비울지 정하는 규칙을 `:core:navigation`에 모은다.
- `AppNavigator`를 인터페이스에서 클래스로 바꾼다. 모든 이동은 이 클래스를 거친다.
- 키와 화면을 잇는 코드는 각 기능 모듈에 둔다. `:core:navigation`에 두면 기능 모듈과 서로 의존하게 되기 때문이다.
- 이동 인자를 `SavedStateHandle`에서 꺼내던 ViewModel 7개가 키의 값을 직접 받게 한다.
- 문자열 라우트, 인코딩 함수, 컴포지션 시점을 맞추려던 우회 코드, 로그인 전용 테마와 Activity 계약을 지운다.

**화면에 보이는 변화**

- **BREAKING** 알림을 눌러도 보던 탭의 화면이 그대로 남는다. 알림을 본 뒤 그 탭을 누르면 보던 링크 상세까지 돌아온다. 지금은 홈 위의 화면이 모두 닫힌다.
- **BREAKING** 큐레이션 상세의 "홈으로"를 누르면 큐레이션 탭도 첫 화면으로 돌아간다.
- **BREAKING** 로그인 첫 화면으로 돌아가면 회원가입에 입력한 내용이 모두 지워진다. 다시 가입하면 약관 동의부터 새로 시작한다. 지금은 약관 동의와 닉네임, 선택한 항목이 남아 있다.
- **BREAKING** 가입 단계에서 앞 단계로 돌아가도 입력한 이메일과 비밀번호가 남는다. 인증을 마친 이메일은 다시 인증하지 않는다. 지금은 두 단계에 들어갈 때마다 입력을 비운다.
- 비밀번호를 재설정한 뒤 이메일 로그인에서 뒤로 가면 로그인 첫 화면이 바로 보인다. 지금은 이메일 로그인이 한 번 더 나온다.

### 이번에 하지 않을 범위

- 화면 디자인 변경과 화면 전환 애니메이션. 지금처럼 전환 효과 없이 바뀐다.
- 예측형 뒤로 가기, 태블릿과 넓은 화면의 레이아웃
- 하단 바와 검색 시트를 Navigation 3의 장면으로 옮기는 일. 앱의 틀은 지금 구조를 유지한다.
- 폴더 알림을 눌렀을 때의 이동. 지금도 동작이 정해지지 않았다.
- 파일 탭 안의 폴더 단계를 백스택으로 옮기는 일. 파일 화면이 지금처럼 직접 관리한다.
- 카카오 SDK가 제공하는 `AuthCodeHandlerActivity`. 로그인에 필요하므로 매니페스트에 남긴다.
- 처리하는 코드가 없는 `linku://auth` 링크

## Capabilities

### New Capabilities

- `app-navigation`: 탭별 화면 기록, 알림과 초대처럼 끼어든 이동, 앱이 다시 만들어질 때의 복원 규칙
- `login-flow`: 로그인, 회원가입, 비밀번호 재설정 화면 사이의 이동과 입력 정리 규칙

### Modified Capabilities

- `app-shell`: 떠난 탭에서 유지하는 범위를 첫 화면의 상태에서 하위 화면까지 넓힌다.
- `module-architecture`: 화면 키와 이동 규칙의 위치, 키와 화면을 잇는 책임을 정하고 앱의 Activity를 하나로 제한한다.

## Impact

- **`:core:navigation`:** 화면 키, 백스택 상태, `AppNavigator`, ViewModel 공유, 초대 링크 해석. Compose와 직렬화 플러그인을 새로 적용한다.
- **`:app`:** `MainActivity`, `MainApp`, `navigation/`, 매니페스트, R8 규칙
- **`:feature:login:presentation`:** `AuthActivity`와 `LoginApp` 삭제, 화면 22개의 연결, 로그인 ViewModel의 범위
- **`:feature:{home,file,curation,link,mypage}:presentation`:** 그래프를 키 연결로 교체, 인자를 받는 ViewModel
- **`build-logic`, 버전 카탈로그:** Navigation 3, `lifecycle-viewmodel-navigation3`, `hilt-lifecycle-viewmodel-compose`, Kotlin 직렬화 플러그인을 추가하고 Nav2와 `hilt-navigation-compose`를 뺀다.
- **문서:** `docs/architecture.md`, `docs/design-system.md`, `CLAUDE.md`
- 서버 API와 저장 데이터의 변경은 없다. `MainActivity`의 이름과 외부에서 앱을 여는 링크, 공유, 알림의 형식도 그대로다.
