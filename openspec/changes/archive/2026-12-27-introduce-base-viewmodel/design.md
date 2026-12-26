# Design

## Context

배경은 proposal.md의 Why를, 지켜야 할 규칙은 `specs/presentation-mvi/spec.md`를 참고한다. 접근 방식에 영향을 주는 현재 상태는 다음과 같다.

- 로그인 5개는 `MviContainer`를 위임받아 `updateState`와 `postSideEffect`가 외부에 공개된다.
- 큐레이션은 `handleIntent`, 마이페이지는 `sendIntent`로 입력을 받고 상태와 이벤트 채널을 각자 만든다.
- `Notification`과 `MarketingAgree`는 입력을 채널에 넣어 하나씩 처리한다. 마케팅 동의 API는 바꿀 값을 받지 않고 호출만 받는다.
- `SignUp`은 화면 상태와 별도로 `signUpState`를 노출하고, 폼을 고치는 람다를 외부에서 받는다.
- 이벤트는 `LaunchedEffect` 안에서 바로 수집하므로 앱이 백그라운드에 있어도 처리된다.
- `SignUp`과 `SocialAuth`는 로그인 그래프 범위라 여러 단계의 화면이 이벤트 채널 하나를 함께 수집한다.
- 전환 대상 14개에는 ViewModel 단위 테스트가 없다.

## Goals / Non-Goals

**Goals:**

- 상태를 바꾸고 이벤트를 보내는 권한을 ViewModel 안으로 제한한다.
- 기능별로 나눠 리뷰하고 되돌릴 수 있게 한다.
- 이어질 파일 화면과 앱 전역 변경이 같은 기반을 그대로 쓰게 한다.

**Non-Goals:**

- 로딩, 오류, 재시도 같은 공통 처리를 `BaseViewModel`에 넣지 않는다. 화면마다 요구가 달라 상태와 이벤트 전달만 맡긴다.
- 전환하는 ViewModel의 비즈니스 로직과 오류 문구를 개선하지 않는다.

## Decisions

### 1. BaseViewModel은 추상 클래스로 둔다

```kotlin
abstract class BaseViewModel<S, A, E>(initialState: S) : ViewModel() {

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _events = Channel<E>(Channel.UNLIMITED)
    val events: Flow<E> = _events.receiveAsFlow()

    abstract fun onAction(action: A)

    protected fun updateState(reducer: S.() -> S) {
        _state.update(reducer)
    }

    protected fun sendEvent(event: E) {
        _events.trySend(event)
    }
}
```

- **위치:** `com.linku.core.presentation.mvi`. 여러 기능이 쓰므로 `module-architecture` 명세에 따라 `:core:presentation`에 둔다.
- **추상 클래스:** 인터페이스 위임은 모든 멤버가 공개되지만, 추상 클래스는 `protected`로 제한할 수 있다. ViewModel이 다른 클래스를 상속할 수 없게 되지만, 대상 가운데 `AndroidViewModel`을 쓰는 `LoginViewModel`은 `Application`을 사용하지 않는다.
- **`updateState`의 형태:** 스킬 예시의 `it.copy(...)` 대신 로그인이 쓰던 수신 객체 람다를 유지한다. 로그인 코드의 변경이 줄어든다. 람다는 경합 시 다시 실행될 수 있으므로 상태 계산만 한다.
- **마커 인터페이스 없음:** `UiState`와 `UiSideEffect`는 제약을 더하지 않아 없앤다.
- **채널 용량:** `sendEvent`는 일시 중단하지 않는다. 화면이 가려진 동안 이벤트가 쌓여도 버려지지 않도록 용량을 제한하지 않는다. `suspend` 함수로 만드는 방안은 이벤트마다 코루틴을 띄워야 하고 순서도 보장하기 어려워 택하지 않았다.

### 2. 액션이나 이벤트가 없으면 `Nothing`을 넣는다

이벤트가 있는 버전과 없는 버전으로 기반 클래스를 나누는 방안도 있지만, 타입이 두 배로 늘고 나중에 이벤트가 생기면 상속을 바꿔야 한다. `Nothing`을 넣으면 `sendEvent`와 `onAction`을 호출할 수 없어, 필요 없는 타입을 정의하지 않는다는 규칙을 컴파일러가 지켜 준다.

액션이 없는 ViewModel은 `override fun onAction(action: Nothing) = Unit`을 한 줄 둔다.

### 3. 이벤트는 화면이 보일 때 수집한다

`:core:presentation`에 다음 함수를 둔다.

```kotlin
@Composable
fun <E> ObserveAsEvents(events: Flow<E>, onEvent: (E) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(events, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            withContext(Dispatchers.Main.immediate) {
                events.collect { currentOnEvent(it) }
            }
        }
    }
}
```

- `STARTED`보다 낮은 상태에서는 수집을 멈추고, 그동안의 이벤트는 채널에 남는다.
- `Main.immediate`를 쓰지 않으면 이벤트를 꺼낸 직후 수집이 취소될 때 그 이벤트가 사라질 수 있다.
- 콜백이 바뀌어도 수집을 다시 시작하지 않고 최신 콜백을 부른다.

이벤트를 상태에 담아 화면이 소비했다고 알리는 방안도 있지만, 모든 화면에 소비 액션이 필요하고 스킬의 기준과도 달라 택하지 않았다.

### 4. 이름을 통일한다

ViewModel은 `<화면>State`, `<화면>Action`, `<화면>Event`를 쓰고 `state`, `events`, `onAction`만 공개한다. 이름만으로 의미가 바뀌거나 충돌하는 타입은 다음과 같이 정한다.

| 현재 | 변경 | 이유 |
| --- | --- | --- |
| `EmailUiEvent` | `EmailAuthAction` | 이름은 Event지만 사용자 입력이다 |
| `EmailUiEffect` | `EmailAuthEvent` | 일회성 이벤트다 |
| `LoginState` | `LoginStatus` | 요청 진행 상태다. 화면 상태의 이름과 겹치지 않게 한다 |
| `LoginUiState` | `LoginState` | 화면 상태다 |
| `SignUpState` | `SignUpStatus` | 요청 진행 상태다 |
| `SignUpUiState` | `SignUpState` | 화면 상태다 |
| `AlarmSettingUiState` | `NotificationState` | ViewModel 이름에 맞춘다 |

`LoginState`와 `SignUpState`는 이름의 의미가 바뀐다. 요청 진행 상태의 이름을 먼저 바꾼 뒤 화면 상태의 이름을 바꾼다.

이벤트의 하위 타입 이름(`NavigateToHome`, `ShowToast` 등)은 그대로 둔다.

### 5. 단순 이동은 화면에서 바로 요청한다

| ViewModel | 화면 콜백으로 바꾸는 이동 | 남는 이벤트 |
| --- | --- | --- |
| `Curation` | 월간 큐레이션, 키워드, 미열람 링크, 연도 기록 | 없음 |
| `CurationHistory` | 월간 큐레이션 상세 | `ShowToast` |
| `CurationKeywordLinks`, `CurationRemind` | 링크 상세 | `ShowToast` |
| `CurationKeyword` | 없음 | `ShowToast` |
| `CurationDetail` | 없음 | `NavigateToLinkDetail`, `OpenBrowser` |
| `SignUp` | 닉네임, 성별, 직업, 목적, 관심사 단계 | `NavigateToHome`, `ShowToast` |

- `CurationDetail`의 링크 선택은 ViewModel이 링크 종류를 보고 앱 안의 상세와 브라우저를 구분하며 주소도 보정하므로 이벤트로 남긴다.
- 연도 기록으로 이동할 때 `yyyy-MM`에서 연도를 꺼내는 처리는 클릭 콜백으로 옮긴다.
- 소셜 가입의 성별, 직업, 목적 화면은 이미 콜백으로 이동한다. 이 화면들이 수집하던 `NavigateToAdditionalInfo`는 로그인 화면의 별도 인스턴스에서만 보내므로 수집 코드를 지운다.
- 보내는 곳이 없는 이벤트(`Curation`과 `CurationDetail`의 `ShowToast`, `CurationKeyword`의 `NavigateToCurationKeywordLinks`)와 쓰지 않는 `CurationKeyWordIntent`는 옮기지 않고 지운다.

### 6. ViewModel별로 달리 처리하는 부분

- **`Notification`, `MarketingAgree`:** 내부 채널과 순차 처리를 유지한다. `onAction`은 채널에 넣는 일만 한다. 액션마다 코루틴을 띄우면 연타한 요청이 겹쳐 화면과 서버의 값이 어긋날 수 있다.
- **`SignUp`:** `signUpState`를 `SignUpState.signUpStatus`로 합친다. 중복 요청을 막는 `isSignUpInProgress`와 닉네임 검사용 Flow는 화면이 읽지 않으므로 내부에 남긴다. 외부에서 부르던 `updateForm`은 인증된 이메일을 전달하는 액션으로 바꾼다.
- **`CurationDetail`:** 공개 프로퍼티 `month`를 상태로 옮긴다. 화면이 로딩 중에도 제목에 쓰므로 초기 상태부터 값을 넣는다.
- **`Login`:** `AndroidViewModel`과 `Application` 주입을 없앤다. 비밀번호가 상태에 있으므로 `BaseViewModel`에는 상태나 액션을 남기는 로그를 넣지 않는다.
- **부르는 곳이 없는 공개 함수:** 액션을 만들지 않고 지운다. 내부에서만 부르는 함수는 `private`으로 바꾼다.

### 7. 공개 ViewModel의 타입은 공개로 바꾼다

공개 클래스는 `internal` 타입을 인자로 넣은 기반 클래스를 상속할 수 없다. `LoginViewModel`은 `:app`의 `AppViewModels`가 참조하므로 이번에 `internal`로 바꿀 수 없다. `ResetPasswordViewModel`과 `SocialAuthViewModel`은 바꿀 수 있지만 이들을 인자로 받는 공개 화면까지 함께 바꿔야 한다.

그래서 세 ViewModel의 상태, 액션, 이벤트와 그 안에 드러나는 타입을 공개로 둔다. `AppViewModels`를 해체할 때 세 ViewModel과 함께 좁힌다. `EmailAuth`와 `SignUp`은 지금처럼 `internal`을 유지한다.

### 8. 파일 배치

- 큐레이션은 `viewModel/intent`를 `viewModel/action`으로, `viewModel/sideeffect`를 `viewModel/event`로 바꾼다.
- 마이페이지의 `intent` 폴더에는 이번에 전환하지 않는 `EditUserInfoIntent`가 있으므로, 전환하는 두 타입만 `action` 폴더로 옮긴다.
- 로그인과 홈은 지금 폴더를 유지하고 파일 이름만 타입에 맞춘다.

### 9. 빌드 설정

`:core:presentation`에 `linku.android.compose` 플러그인과 `lifecycle-viewmodel-ktx`, `lifecycle-runtime-compose`를 추가한다. 단위 테스트에는 `junit`과 `kotlinx-coroutines-test`를 쓴다. 기능 모듈은 `linku.android.feature`가 `:core:presentation`과 ViewModel 의존성을 이미 제공하므로 바꾸지 않는다.

## Risks / Trade-offs

- [테스트가 없는 로그인과 회원가입의 동작이 바뀔 수 있음] → 상태 계산과 요청 코드는 옮기기만 하고, 기능별로 커밋을 나눈다. 순차 처리와 중복 요청 방지는 단위 테스트로, 이동 콜백은 계측 테스트로 확인한다.
- [회원가입 요청 중 이전 단계로 돌아가면 결과 처리 시점이 달라짐] 지금은 다른 단계의 화면이 결과 이벤트를 받아 버린다. 변경 후에는 관심사 화면만 수집하므로, 그 화면이 다시 보일 때 홈으로 이동하거나 오류를 알린다. → 결과를 잃지 않는 쪽이 맞다고 보고 받아들인다. 소셜 가입도 같다.
- [백그라운드에서 생긴 토스트가 앱으로 돌아온 뒤 보임] → 의도한 변경이다. 지금은 사용자가 놓칠 수 있다.
- [마이페이지 진입 때 생긴 마케팅 조회 실패 토스트가 마케팅 화면에서 늦게 보임] → 지금도 같은 동작이라 바꾸지 않는다.
- [당분간 두 방식이 함께 존재함] → 아직 전환하지 않은 ViewModel을 `docs/architecture.md`에 적고 이어지는 변경에서 줄인다.
- [로그인 타입의 공개 범위가 넓어짐] → 기능끼리는 의존하지 않으므로 실제로 볼 수 있는 모듈은 `:app`뿐이다.

## Migration Plan

1. `:core:presentation`에 기반 코드를 추가한다. 이때는 기존 화면에 영향이 없다.
2. 로그인, 큐레이션, 마이페이지, 홈 순서로 전환하며 기능마다 커밋을 나눈다. `MviContainer`는 로그인 전환이 끝난 뒤 지운다.
3. 문서를 갱신하고 검증한다.

저장 데이터와 서버 계약이 바뀌지 않으므로, 문제가 생기면 해당 기능의 커밋만 되돌린다.
