# Design

## Context

동기와 화면에 보이는 변화는 proposal.md를 따른다. 설계에 영향을 주는 현재 구조는 다음과 같다.

- 최상위 `NavHost`가 스플래시, 네 탭과 하위 화면, 초대 화면을 가진다. 탭 이동은 `saveState`와 `restoreState`로 떠난 탭을 보관한다.
- 로그인은 `AuthActivity`가 자기 `NavHost`로 화면 22개를 띄우고, 로그인 자리에는 빈 그라데이션이 놓인다.
- 화면끼리 함께 쓰는 ViewModel은 `getBackStackEntry`로 부모 항목을 찾아 얻는다.
- 초대 링크는 `NavHost`의 딥링크로 처리한다. 앱이 켜져 있을 때 온 링크는 `HandleNewIntentDeepLinks`가 넘긴다.
- 검색 시트와 폴더 메뉴의 어두운 배경은 하단 바까지 덮어야 해서 앱의 틀에서 그린다.

제약은 다음과 같다.

- 기능 모듈끼리 의존할 수 없고, `:core:navigation`도 기능 모듈에 의존할 수 없다.
- 세션이 끝나면 이전 사용자의 화면과 ViewModel이 남지 않아야 한다(`session-lifecycle`).
- 카카오와 구글 로그인은 Activity Context가 필요하다.

라이브러리의 내부 동작은 내려받아 둔 navigation3 1.0.0과 lifecycle 2.10.0의 소스로 확인했다. 쓸 버전은 navigation3 1.2.2와 lifecycle 2.11.x라서, 그 동작에 기댄 결정은 테스트로 다시 확인한다.

## Goals / Non-Goals

**Goals**

- 백스택이 바뀌는 규칙을 한 클래스에 모으고 JVM 단위 테스트로 확인할 수 있게 한다.
- 탭마다 백스택과 화면 상태를 따로 보존하고, 프로세스가 종료되어도 복원한다.
- 우리 코드의 Activity를 `MainActivity` 하나로 줄인다.
- 문자열 라우트와 Nav2에서만 필요하던 우회 코드를 모두 없앤다.

**Non-Goals**

- 이동 규칙을 위한 범용 프레임워크. 이 앱의 탭 네 개와 흐름만 다룬다.
- proposal.md의 "이번에 하지 않을 범위"에 있는 항목

## Decisions

### 1. 키와 규칙은 `:core:navigation`, 화면 연결은 기능 모듈

```
:core:navigation    키, NavigationState, AppNavigator,
                    ViewModel 공유 데코레이터, 초대 링크 해석
        ^
        |
:feature:*          EntryProviderScope<NavKey>.homeEntries(...) 같은 확장 함수
        ^
        |
:app                rememberNavigationState, NavDisplay, 기능별 함수 호출
```

- 키는 기능별 파일로 나눈다. `HomeKeys.kt`, `FileKeys.kt`, `CurationKeys.kt`, `LinkKeys.kt`, `MyPageKeys.kt`, `LoginKeys.kt`, `AppKeys.kt`(스플래시, 초대)다.
- 기능 모듈은 키를 화면에 잇는 확장 함수만 공개하고 화면과 ViewModel은 `internal`로 둔다.
- `:app`이 기능별 함수를 직접 부른다. 세션, 검색, 클립보드처럼 앱만 아는 값을 콜백으로 넘겨야 하기 때문이다.

대안:
- **화면 연결까지 `:core:navigation`에 둔다.** 기능 모듈에 의존해야 해서 순환이 생기고, `internal` 화면을 모두 공개해야 한다.
- **Hilt 멀티바인딩으로 연결 함수를 모은다.** 콜백을 넘길 방법을 따로 만들어야 하고, 기능 수가 적어 얻는 것이 없다.

### 2. 탭별 스택 네 개와 진입 스택 하나

```
NavigationState
  currentTab : Home | File | Curation | MyPage
  tabs       : Home     -> [Home, ...]
               File     -> [File, ...]
               Curation -> [Curation, ...]
               MyPage   -> [MyPage, ...]
  entry      : [Splash] | [Login, EmailLogin, ...] | [Invitation] | []

보이는 목록 = 탭 부분 + entry
  탭 부분: 스택이 비었으면         []
           currentTab이 Home이면   Home 스택
           다른 탭이면             Home 스택 + 그 탭의 스택
```

- `entry`에 스플래시나 로그인이 있으면 탭 스택은 모두 비어 있다. 그래서 로그인 화면에서 뒤로 가도 탭이 나오지 않는다.
- 앱을 쓰는 중에 초대 링크를 열면 `entry`가 `[Invitation]`이 되어 보던 화면을 덮는다. 뒤로 가면 `entry`만 비우므로 보던 화면이 그대로 나온다.
- 홈 스택은 다른 탭으로 넘어갈 때 `[Home]`만 남긴다. 다른 탭의 첫 화면에서 뒤로 가면 항상 홈이 나온다.
- 화면에 보이는 키는 `currentKey` 하나로 읽는다. 목록이 비는 순간이 없으므로 `null`을 다루지 않는다.

`AppNavigator`는 `NavigationState`만 바꾸는 일반 클래스로 둔다. 인터페이스는 라우트 문자열을 기능 모듈에 숨기려고 있었는데, 키가 공개되면 필요 없다. 구현도 하나뿐이다.

| 이동 | 스택의 변화 |
| --- | --- |
| `navigate(key)` | 보이는 스택에 쌓는다. 맨 위에 같은 키가 있으면 무시한다 |
| `goBack()` | `entry`나 현재 탭의 맨 위를 뺀다. 다른 탭의 첫 화면이면 홈으로 간다. 뺄 것이 없으면 `false`를 돌려준다 |
| `goBackTo(key)` | 보이는 스택에서 `key`가 보일 때까지 위의 화면을 닫는다. 없으면 아무것도 닫지 않는다. 로그인 첫 화면이나 계정 설정으로 한 번에 돌아갈 때 쓴다 |
| `selectTab(tab)` | 떠난 탭의 스택은 둔다. 홈을 떠날 때만 `[Home]`으로 줄인다 |
| `openFromNotification(key)` | `entry`를 비우고 홈 스택을 `[Home, key]`로 바꾸고 홈으로 간다. 다른 탭은 그대로 둔다 |
| `openSaveLink(url)` | 현재 탭에 저장 화면이 이미 있으면 위의 화면을 닫고 URL만 바꾼다. 없으면 현재 탭에 쌓는다. 다른 탭에서 작성하던 저장 화면은 그대로 둔다 |
| `finishSaveLink(id)` | 저장 화면을 빼고 홈 스택을 `[Home, LinkDetail]`로 바꾼 뒤 홈으로 간다 |
| `returnHome()` | 현재 탭과 홈을 첫 화면으로 되돌리고 홈으로 간다. 큐레이션 상세의 "홈으로"와 초대 실패에 쓴다 |
| `openInvitation(token)` | 로그인 흐름 중이면 그 위에 쌓고, 아니면 `entry`를 초대 화면만 남긴다. 이미 있던 초대 화면은 바꾼다 |
| `acceptInvitation()` | `entry`를 비우고 홈과 파일을 첫 화면으로 되돌린 뒤 파일로 간다 |
| `enterMain()` | `entry`를 비우고 비어 있는 탭 스택에 첫 화면을 채운 뒤 홈으로 간다 |
| `openLogin()` | 로그인 흐름이 이미 있으면 초대 화면만 뺀다. 없으면 탭을 비우고 `[Login]`을 연다 |
| `endSession()` | 탭 스택을 모두 비우고 `entry`를 `[Login]`으로 바꾼다 |

`acceptInvitation()`과 `returnHome()`도 비어 있는 탭 스택에 첫 화면을 채운다. 초대 링크로 앱을 처음 열면 탭이 아직 비어 있기 때문이다.

알림과 초대처럼 사용자의 흐름에 끼어든 이동은 떠난 탭을 보존하고, 저장 성공과 "홈으로"처럼 흐름을 끝낸 이동은 자기 화면을 정리한다. 초대 수락만 예외로 파일 탭을 되돌린다. 공유받은 폴더를 파일 화면이 직접 보여 줘야 하기 때문이다.

대안:
- **스택 하나에 모든 탭을 넣는다.** 탭을 떠나면 하위 화면이 사라져 탭 보존을 구현할 수 없다.
- **진입 흐름마다 `NavDisplay`를 따로 둔다.** 상위에서 어느 것을 보일지 다시 조건문으로 나눠야 하고, 전환 순간에 상태가 두 곳으로 갈린다.
- **알림을 현재 탭 위에 쌓는다.** 뒤로 가면 홈이 아니라 보던 화면이 나와 `app-shell` 명세와 어긋난다.

### 3. 스택은 저장 가능한 상태로 만들고 컴포지션에서 기억한다

- 스택마다 `rememberNavBackStack`을 쓰고 현재 탭은 `rememberSerializable`로 저장한다. `AppNavigator`는 `MainApp`에서 `remember`로 만든다.
- 스택마다 `rememberDecoratedNavEntries`와 데코레이터를 따로 부르고, 보이는 목록만 합쳐 `NavDisplay`에 넘긴다. 보이지 않는 탭의 항목도 계속 살아 있어 화면 상태와 ViewModel이 유지된다.
- 앱이 새 프로세스로 복원되어도 저장된 스택을 그대로 쓰고 스플래시를 다시 열지 않는다. 탭 스택이 채워져 있으면 `MainViewModel`이 저장된 로그인 상태를 확인한 뒤 인증 상태를 다시 표시한다. 종료된 동안 세션이 끝났으면 표시하지 않는다.

대안: `AppNavigator`를 Hilt의 `ActivityRetainedScoped`로 두면 어디서든 주입받을 수 있지만, 프로세스가 종료되면 스택이 사라진다.

### 4. ViewModel은 스택과 항목으로 구분해 보관한다

기본 데코레이터는 ViewModel 보관소를 Activity 하나에 두고 `contentKey`로만 구분한다. 스택마다 데코레이터를 따로 만들어도 같은 보관소를 본다. 그래서 같은 링크 상세를 파일 탭과 큐레이션 탭에 열어 두면 ViewModel을 함께 쓰고, 한쪽을 닫으면 다른 쪽의 상태까지 지워진다.

- `navigation-3` 스킬의 `SharedViewModelStoreNavEntryDecorator` 예제를 바탕으로 데코레이터를 만들되, 보관소의 키를 `(스택 이름, contentKey)`로 둔다.
- 함께 쓰는 ViewModel은 자식 항목의 메타데이터에 부모의 `contentKey`를 적고 `LocalSharedViewModelStoreOwner`에서 얻는다. 부모는 항상 같은 스택에 있어야 한다.

| ViewModel | 부모 |
| --- | --- |
| `SharedMyPageViewModel`, `SharedNotificationViewModel`, `SharedMarketingAgreeViewModel` | 마이페이지 첫 화면 |
| `SharedCustomInfoViewModel` | 목적 선택 |
| `SignUpViewModel`, `EmailAuthViewModel` | 이메일 로그인 |
| 소셜 가입의 `SocialAuthViewModel` | 소셜 약관 동의 |

- 로그인 첫 화면의 `SocialAuthViewModel`, `LoginViewModel`, `ResetPasswordViewModel`은 자기 항목에 둔다. `SignUpViewModel`과 `EmailAuthViewModel`은 다른 공유 ViewModel과 같이 이름 앞에 `Shared`를 붙인다. `SocialAuthViewModel`은 로그인 첫 화면에서 혼자 쓰이기도 하므로 이름을 유지한다.
- 알림 목록에서 여는 알림 설정은 마이페이지 스택 밖이라 부모가 없다. 지금처럼 키를 따로 두고 자기 ViewModel을 쓴다.

대안: 함께 쓰는 ViewModel을 Activity 범위로 올리면 데코레이터가 필요 없지만, 흐름을 떠나도 비밀번호 같은 입력이 남는다.

### 5. 세션이 끝나면 탭 스택을 빈 목록으로 만든다

ViewModel은 `contentKey`가 스택에서 사라질 때 정리된다. 파일 탭을 `[File]`에서 `[File]`로 되돌리면 키가 사라진 적이 없어서 이전 사용자의 ViewModel이 그대로 남는다. 그래서 `endSession()`은 네 탭을 빈 목록으로 만들고, 다음 로그인 때 `enterMain()`이 첫 화면을 채운다. 로그인에 성공하면 `entry`가 비워져 로그인 화면의 ViewModel과 입력도 함께 정리된다.

초대를 수락할 때는 같은 이유로 `FileViewModel`이 살아남는다. 이때는 문제가 아니다. 파일 화면이 다시 보일 때 지금처럼 `consumeInitialLocation()`으로 공유받은 폴더로 이동한다.

### 6. 이동 인자는 키에서 ViewModel로 직접 넘긴다

- `SavedStateHandle`에서 인자를 꺼내던 `CurationDetailViewModel`, `CurationHistoryViewModel`, `CurationKeywordLinksViewModel`, `CurationKeywordViewModel`, `InvitationViewModel`, `NoticeViewModel`, `LinkDetailViewModel`을 Hilt assisted injection으로 바꾼다. 필요한 값만 받고 키 타입은 받지 않는다.
- `MainViewModel`의 `SavedStateHandle`은 로그인 상태와 보류한 초대를 저장하는 용도라 그대로 둔다.
- 화면은 이미 `hilt-lifecycle-viewmodel-compose`의 `hiltViewModel`을 쓴다. 이 의존성을 직접 선언하고, `hilt-navigation-compose`는 Nav2를 끌고 들어오므로 뺀다.
- 연결 함수는 스택이 바뀔 때만 다시 실행된다. 닉네임과 클립보드 후보처럼 바뀌는 값은 지금처럼 람다로 넘긴다.

### 7. 링크 저장과 초대의 `contentKey`를 따로 정한다

기본 `contentKey`는 키의 `toString()`이다. 두 화면은 기본값이 맞지 않는다.

- **링크 저장:** URL이 바뀌어도 같은 화면으로 남아야 하므로 고정된 값을 쓴다. 새 URL은 화면이 `LaunchedEffect`로 ViewModel에 전하고, ViewModel은 마지막에 받은 URL과 같으면 무시한다.
- **초대:** 초대마다 ViewModel이 달라야 하지만 토큰이 드러나면 안 된다. 키에 열 때마다 새로 만드는 `id`를 두고 `contentKey`로 쓴다.

토큰과 URL이 든 키는 로그에 남기지 않는다. 초대와 소셜 가입의 키는 `toString()`에서도 토큰을 뺀다.

### 8. 초대 링크는 앱이 직접 해석한다

- 두 주소(`https://<서버>/open`, `linku://open`)를 `UriDeepLinkMatcher`로 해석해 초대 키를 만든다. 해석은 `:core:navigation`의 함수 하나가 맡고 서버 주소는 `:app`이 넘긴다. `token`이 없으면 빈 문자열이 되어 지금처럼 유효하지 않은 초대로 처리한다.
- 앱을 처음 열 때는 `savedInstanceState`가 없고 최근 앱 목록에서 다시 연 것이 아닐 때만 해석한다. 초대로 열렸으면 `entry`를 `[Splash]` 대신 `[Invitation]`으로 시작한다.
- 켜져 있을 때 온 링크는 `onNewIntent`에서 해석한다. 처리한 인텐트는 공유와 알림처럼 비워, 화면이 다시 만들어져도 초대를 두 번 처리하지 않는다.
- 보고 있던 초대 화면에서 세션이 만료되면 `currentKey`의 토큰을 보관한 뒤 `endSession()`을 부른다.

### 9. 로그인 흐름을 같은 스택에 넣는다

```
Login -> EmailLogin -> EmailVerification -> 비밀번호 -> ... -> 관심사
      |             -> 약관 상세 3종
      |             -> ResetPassword
      -> SocialTerms(토큰, 로그인 수단) -> 닉네임 -> ... -> 관심사
                                        -> 약관 상세 3종
```

- 화면끼리 `savedStateHandle`로 주고받던 약관 시트의 열림 상태는 이메일 로그인 화면의 `rememberSaveable`로 옮긴다. 상세를 열어도 시트를 닫지 않으므로 돌아오면 그대로 열려 있다. 소셜 약관 화면의 시트는 항상 열려 있고, 시트를 닫으면 화면도 함께 닫는다.
- 로고 애니메이션을 건너뛰라는 신호는 지운다. 로그인 첫 화면의 항목이 스택에 남아 있어 `rememberSaveable`만으로 다시 재생되지 않는다.
- 비밀번호 재설정은 새 이메일 로그인을 쌓지 않고 뒤로 간다.
- 가입 단계 화면은 필수 약관에 동의한 기록이 부모 ViewModel에 없으면 로그인 첫 화면으로 돌아간다. 프로세스가 다시 만들어져 입력이 사라진 경우다. 비밀번호를 저장해 두는 방식은 쓰지 않는다.
- 로그인 첫 화면에서 뒤로 가면 `goBack()`이 `false`를 돌려주고 앱을 나간다. `finishAffinity()`를 직접 부르지 않는다.
- 구글과 카카오 로그인은 `LocalContext`에서 찾은 `MainActivity`를 쓴다.

### 10. 앱의 틀은 유지하고 판단 기준만 키로 바꾼다

- 하단 바와 시스템 바 아이콘은 `RouteUiPolicy`를 `NavKey`를 받는 순수 함수로 바꿔 정한다. `LoginApp`이 따로 정하던 아이콘 색도 여기로 합친다. 색은 지금과 같다.
- 검색 시트는 지금처럼 틀에서 그린다. `NavDisplay` 밖에서는 홈과 파일 항목의 ViewModel을 얻을 수 없으므로, `:app`이 두 항목 안에 작은 컴포저블을 넣어 그 범위의 `SearchViewModel`을 틀에 알린다. `SearchBackHandler`는 `NavDisplay` 뒤에 등록해 먼저 닫힌다.
- 라우트가 정해지기를 기다리던 `currentRoute == null` 확인과, 이동을 다음 컴포지션으로 미루던 `requestSaveLink`를 지운다.
- 공유받은 URL은 인증되었고 `entry`가 비어 있을 때 저장 화면을 연다.
- `NavDisplay`의 전환 효과는 모두 끈다.

대안: 하단 바를 장면 데코레이터로, 검색을 오버레이 장면으로 옮길 수 있다. 라이브러리의 방식에 더 가깝지만 최근에 정리한 앱 틀을 다시 바꿔야 하므로 이번에는 하지 않는다.

### 11. 릴리스 빌드에서 키의 이름을 유지한다

저장된 스택은 키의 클래스 이름으로 복원된다. R8이 바꾼 이름은 버전마다 달라질 수 있고, 이름이 달라진 업데이트 뒤에는 저장된 스택을 복원하지 못한다. `app/proguard-rules.pro`에 `NavKey` 구현 클래스의 이름을 유지하는 규칙을 넣는다.

## Risks / Trade-offs

- **[이동 전체를 한 번에 바꿔 회귀 범위가 넓다]** → 스택 규칙을 화면보다 먼저 만들고 단위 테스트로 표의 모든 이동을 확인한다. 기존 이동 테스트의 시나리오는 하나도 빼지 않고 옮긴다.
- **[소스를 확인한 버전과 쓸 버전이 다르다]** → 탭별 ViewModel 분리, 세션 종료 뒤의 정리, 빈 스택, 항목 재사용을 계측 테스트로 확인한다.
- **[프로세스 복원 뒤 인증 상태가 스택과 어긋난다]** → 저장된 상태에서 다시 만든 화면으로 탭 스택과 로그인 상태를 함께 확인하는 테스트를 둔다.
- **[보존한 탭의 화면이 메모리에 더 오래 남는다]** → 탭은 네 개이고 보이지 않는 화면은 그리지 않는다. 세션이 끝나면 모두 비운다.
- **[키에 담긴 토큰이 저장된 상태에 남는다]** → 지금도 초대 토큰과 소셜 토큰은 저장된 상태에 있다. 범위를 넓히지 않고 로그와 `contentKey`에서는 뺀다.
- **[구현 중간에는 앱이 빌드되지 않는다]** → Nav2와 섞어 쓰지 않기로 해서 생기는 비용이다. 스택과 키를 넣는 첫 단계는 혼자서도 빌드되고, 기능 전환부터 앱 조립까지는 한 묶음으로 본다.

## Migration Plan

1. 라이브러리와 플러그인을 추가하고 `:core:navigation`에 키, 스택, `AppNavigator`, 데코레이터, 링크 해석을 만든다.
2. 기능별로 화면 연결과 ViewModel의 인자를 바꾼다.
3. 로그인 흐름을 옮긴다.
4. `:app`에서 `NavDisplay`로 조립한다.
5. `AuthActivity`, 문자열 라우트, Nav2 의존성을 지우고 문서를 고친다.

서버와 저장 데이터는 바뀌지 않으므로 문제가 생기면 커밋을 되돌리면 된다. 업데이트 전에 Nav2가 저장한 화면 기록은 읽지 않는다. 그 경우 스플래시부터 시작한다.
