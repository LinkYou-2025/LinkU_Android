# Proposal

## Why

ViewModel 30개가 상태, 사용자 입력, 일회성 이벤트를 다루는 방식이 서로 다르다. 공통 구조인 `MviContainer`는 로그인에서만 쓰이고, 인터페이스 위임이라 화면에서도 상태를 바꿀 수 있다. 모듈 재구성(#348)이 끝났으므로 공통 기반 클래스를 도입하고, 구조가 단순한 ViewModel부터 같은 방식으로 맞춘다. 파일 화면과 앱 전역의 ViewModel 중첩은 이 기반 위에서 이어서 정리한다.

## What Changes

- `:core:presentation`에 추상 클래스 `BaseViewModel`과 이벤트 수집 함수 `ObserveAsEvents`를 추가한다.
- ViewModel 14개를 `BaseViewModel`로 전환한다.
  - 로그인: `Login`, `EmailAuth`, `ResetPassword`, `SignUp`, `SocialAuth`
  - 큐레이션: `Curation`, `CurationDetail`, `CurationHistory`, `CurationKeyword`, `CurationKeywordLinks`, `CurationRemind`
  - 마이페이지: `Notification`, `MarketingAgree`
  - 홈: `Notice`
- 로그인의 `MviContainer`, `MviContainerImpl`, `UiState`, `UiSideEffect`를 삭제한다.
- 전환한 화면의 타입 이름을 `State`, `Action`, `Event`로, 사용자 입력의 진입점을 `onAction`으로 통일한다.
- 큐레이션 카드 선택이나 회원가입의 "다음"처럼 ViewModel의 판단이 필요 없는 이동은 이벤트를 거치지 않고 화면에서 바로 요청한다.
- 앱이 백그라운드에 있는 동안 생긴 이벤트는 화면이 다시 보일 때 처리한다. 지금은 백그라운드에서도 바로 처리한다.
- `docs/architecture.md`에 화면 상태 규칙과 아직 전환하지 않은 ViewModel을 적는다.

화면의 모양과 문구, 이동 경로, 서버 요청은 바꾸지 않는다.

### 이번에 하지 않을 범위

- 파일 기능의 ViewModel 6개. 화면 하나에 모인 ViewModel 통합과 `FileViewModel` 분리는 다음 변경에서 한다.
- `:app` 모듈의 코드. `AppViewModels` 해체와 `Main`, `Home`, `Link`, `Search`, `MyPage` 전환은 그다음 변경에서 한다.
- `MyPageEdit`, `Alarm`, `AILinkuList`, `AIArticle`, `Splash`. 상태가 나뉘어 있거나 없고, 콜백이나 페이징, 다른 ViewModel과 얽혀 있어 앱 전역 변경에서 함께 검토한다.
- ViewModel의 생명주기 범위 변경과 Navigation 3 전환
- Root와 Screen 컴포저블 분리. 화면은 지금처럼 ViewModel을 인자로 받는다.
- `UiText`, `Result<T, E>` 도입과 `SavedStateHandle`을 이용한 입력값 복원
- 기존에 쓰이지 않던 `ResetPasswordUiState.kt`와 주석 처리된 코드의 정리

## Capabilities

### New Capabilities

- `presentation-mvi`: 화면 상태, 사용자 입력, 일회성 이벤트를 다루는 공통 규칙과 적용 범위

### Modified Capabilities

없음

## Impact

- **코드:** `:core:presentation`과 `:feature:{login,curation,mypage,home}:presentation`. `:app`, `domain`, `data` 모듈은 바뀌지 않는다.
- **공개 범위:** `LoginViewModel`, `ResetPasswordViewModel`, `SocialAuthViewModel`이 쓰는 상태와 이벤트 타입이 `internal`에서 공개로 바뀐다. `AppViewModels`를 해체할 때 다시 좁힌다.
- **의존성:** 새 라이브러리는 없다. `:core:presentation`에 이미 쓰고 있는 Compose와 Lifecycle 의존성을 추가한다.
- **서버 API와 저장 데이터:** 바뀌지 않는다.
- **협업:** 전환한 ViewModel을 고치던 브랜치는 함수 호출을 `onAction`으로 바꿔야 한다.
