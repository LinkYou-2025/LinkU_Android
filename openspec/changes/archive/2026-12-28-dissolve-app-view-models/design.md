# Design

## Context

배경은 proposal.md의 Why를 본다. 지금 구조에서 설계를 제약하는 점은 다음과 같다.

- **ViewModel이 Activity에 묶인 이유는 전달이다.** 삭제 알림, 초대로 열 폴더, 공유폴더에서 고른 링크, 저장 화면에 채울 URL을 모두 "같은 인스턴스를 함께 본다"는 방식으로 주고받는다. 범위를 좁히려면 이 전달부터 바꿔야 한다.
- **세션이 끝나는 경로가 셋이고 지우는 범위가 다르다.** 로그아웃과 탈퇴는 `UserRepositoryImpl`과 `handleLogoutToLogin`이 나눠 지우고, 만료는 `TokenAuthenticator`가 `authPreference.clear()`만 부른다.

| 남는 정보 | 로그아웃 | 탈퇴 | 만료 |
| --- | --- | --- | --- |
| 홈, 파일, 검색, 닉네임 | 지움 | 지움 | 남음 |
| 저장된 탭 화면 | 지움 | 지움 | 남음 |
| 사용자 정보, Room 캐시 | 지움 | 지움 | 남음 |
| 마이페이지 상태 | 지움 | 남음 | 남음 |
| 링크 상세 캐시, 저장 입력 | 남음 | 남음 | 남음 |

- **`TokenAuthenticator`는 `UserRepository`를 쓸 수 없다.** `UserRepository`가 쓰는 네트워크 클라이언트에 `TokenAuthenticator`가 들어 있어 순환 의존이 생긴다.
- **화면 이동은 문자열 라우트를 쓰는 Navigation Compose 2.x다.** 탭을 옮기면 떠난 탭의 백스택과 ViewModel이 보관되고, `clearBackStack`으로 지우기 전까지 남는다.
- **Hilt 화면을 띄우는 계측 테스트 환경이 없다.** 이동은 화면과 분리해 확인해야 한다.

## Goals / Non-Goals

**Goals:**

- 화면이 사라지면 그 화면의 상태도 사라지게 해, 상태를 손으로 지우는 코드를 없앤다.
- 세션 종료의 시작점을 데이터 계층의 한 함수로, 화면 정리를 `:app`의 한 함수로 모은다.
- 화면 사이의 전달을 세 가지로 한정한다. 이동할 때 정해지는 값은 이동 인자, 데이터의 변화는 저장소의 `Flow`, 앱 틀과 화면 사이의 요청은 콜백과 신호로 전달한다.

**Non-Goals:**

- 화면의 모양은 초대 진행 표시 말고는 바꾸지 않는다.
- 범용 이벤트 버스나 화면 결과 전달 도구를 만들지 않는다.
- 저장 입력을 프로세스 종료 뒤까지 보존하지 않는다. 지금과 같다.

## Decisions

### 1. ViewModel은 백스택 항목에 묶고, 함께 쓰면 `Shared`를 붙인다

| ViewModel | 묶는 곳 | 쓰는 곳 |
| --- | --- | --- |
| `MainViewModel` | Activity | `MainApp`과 이동 연결 |
| `HomeViewModel` | 홈 | 홈 |
| `FileViewModel` | 파일 | 파일 |
| `SearchViewModel` | 현재 탭(홈 또는 파일) | 그 탭과 검색 시트 |
| `SaveLinkViewModel` | 링크 저장 | 링크 저장 |
| `LinkDetailViewModel` | 링크 상세 | 링크 상세 |
| `InvitationViewModel` | 초대 처리 | 초대 처리 |
| `SharedMyPageViewModel` | 마이페이지 첫 화면 | 첫 화면, 계정 설정, 프로필 수정, 비밀번호 변경, 맞춤 정보, 탈퇴 |
| `SharedNotificationViewModel` | 마이페이지 첫 화면 | 첫 화면, 알림 설정 |
| `SharedMarketingAgreeViewModel` | 마이페이지 첫 화면 | 첫 화면, 마케팅 수신 동의 |
| `SharedCustomInfoViewModel` | 목적 선택 | 목적 선택, 관심사 선택 |
| `EditProfileViewModel` | 프로필 수정 | 프로필 수정 |
| `AlarmViewModel`, `AILinkuListViewModel`, `SplashViewModel` | 각 화면 | 각 화면. 지금과 같다. |
| `AIArticleViewModel` | 링크 상세 | 링크 상세. 지금과 같다. |

- `Shared`는 둘 이상의 화면이 같은 인스턴스를 쓰는 ViewModel에만 붙인다. 상태, 액션, 이벤트 타입에는 붙이지 않는다. `MainViewModel`과 `SearchViewModel`은 화면끼리 상태를 나누는 용도가 아니므로 이름을 유지한다. 규칙은 `docs/architecture.md`에 적는다.
- 함께 쓰는 ViewModel은 지금 알림 설정이 쓰는 방식대로 `navigator.getBackStackEntry(...)`에서 얻는다. 하위 화면은 항상 기준 화면 위에 쌓인다. Navigation 3에서도 부모 항목에 묶는 방식으로 옮길 수 있다.
- 홈의 알림 목록에서 여는 알림 설정(`LinkuRoute.ALARM_SETTING`)은 지금처럼 자기 항목에 묶인 인스턴스를 쓴다.
- 대안: `navigation()` 중첩 그래프에 묶는다. 첫 화면의 라우트가 탭 라우트와 달라져 탭 판정과 하단 바 정책을 함께 고쳐야 한다.

### 2. 세션 종료는 `SessionRepository`가 맡고, 로그인 상태의 변화로 알린다

`:core:domain`에 `SessionRepository`와 `SessionEndReason(LOGOUT, WITHDRAWAL, EXPIRED)`을 두고 `:core:data`에서 구현한다. `endSession(reason)`은 다음 순서로 실행한다.

1. 메모리의 사용자 정보와 닉네임을 비우고, 진행 중이던 조회를 무효로 만든다.
2. `curationHistoryDao`와 `apiCacheDao`를 비운다. 실패해도 기록만 남기고 계속한다.
3. 로그인 상태였다면 끝난 이유를 보관한다. 이미 끝난 세션이면 먼저 보관한 이유를 바꾸지 않는다.
4. `authPreference.clear()`로 토큰과 로그인 상태를 지운다.

```
로그아웃  --+
탈퇴      --+--> endSession(이유) --> isLoggedIn: true -> false
만료      --+                               |
                                            v
                 MainViewModel --> SessionEnded(이유) --> 탭 스택 삭제, 로그인으로 이동
```

- **신호는 `isLoggedIn`의 변화 하나만 쓴다.** 값이 저장돼 있어 화면이 없을 때 끝난 세션도 놓치지 않고, 로그아웃과 만료가 겹쳐도 한 번만 바뀐다. `MainViewModel`은 직전 값을 `SavedStateHandle`에 두고 `true`에서 `false`로 바뀔 때 `SessionEnded` 이벤트를 보낸다. 보관한 이유가 없으면 만료로 다룬다.
- **`authPreference.clear()`를 마지막에 부른다.** 신호가 나갈 때 정리가 끝나 있어야 다음 로그인이 이전 정보를 읽지 않는다.
- **메모리 정보는 `UserSessionCache`로 뺀다.** `SessionRepositoryImpl`과 `UserRepositoryImpl`이 함께 쓰고 다른 저장소에 의존하지 않으므로 순환이 생기지 않는다. 세션 번호를 함께 두어, 이전 세션에서 시작한 조회의 결과는 저장하지 않는다.
- **정리는 화면이 사라져도 끝까지 실행한다.** 로그아웃과 탈퇴 요청은 앱 전역 스코프에서 실행하고 화면은 결과만 기다린다. 마이페이지를 벗어나 ViewModel이 사라져도 서버와 기기의 상태가 어긋나지 않는다.
- **완료 안내는 `:app`이 이유에 따라 띄운다.** 로그아웃과 탈퇴는 지금 문구를 그대로 쓰고, 만료는 지금처럼 안내하지 않는다. 실패는 마이페이지가 알린다.
- 로그인 도중 임시 토큰을 지우는 `ClearAuthSessionUseCase`와 `RecoverAccountUseCase`는 로그인 전이라 세션 종료가 아니다. `authPreference.clear()`를 그대로 쓴다.
- 대안: 이유를 담은 이벤트를 `SharedFlow`로 보낸다. 화면이 없을 때 끝난 세션을 놓치고, 로그아웃 중에 만료되면 두 번 알린다.

화면 쪽은 `handleLogoutToLogin`을 줄여, 저장된 세 탭의 백스택을 지우고 로그인 화면으로 이동하는 일만 남긴다. 화면의 상태는 백스택 항목과 함께 사라진다.

### 3. 앱 전역 스코프를 `:core`로 옮긴다

`ApplicationScope` 한정자를 `:core:domain`에, 제공하는 Hilt 모듈을 `:core:data`에 둔다. 로그아웃, 탈퇴와 상위 폴더 정렬 저장(`ParentFolderSortSaver`)이 쓴다. 정렬 저장은 파일 ViewModel의 스코프에서 실행하면 세션이 끝날 때 취소된다.

### 4. 링크 변경은 `LinkuRepository`가 알린다

`LinkuRepository`에 `linkChanges: Flow<LinkChange>`를 더한다. `LinkChange`는 `Deleted(userLinkuId)`와 `Updated(userLinkuId)`이며 서버 요청이 성공한 뒤에 보낸다. 되풀이해서 전달하지 않는 `SharedFlow`로 충분하다. 나중에 만들어진 ViewModel은 최신 목록을 새로 불러온다.

| 받는 곳 | 삭제 | 수정 |
| --- | --- | --- |
| 홈 | 최근 링크와 추천 링크에서 제거 | 최근 링크를 다시 조회 |
| 파일 | 보고 있는 링크 목록에서 제거 | 보고 있는 링크 목록을 다시 조회 |
| AI 요약 목록 | 목록에서 제거 | 목록을 새로 고침 |

- 삭제한 ID를 ViewModel이 기억해 늦게 도착한 조회 결과에서도 뺀다. 홈과 파일에 이미 있는 방식이다.
- `FolderRepository.deleteLink`를 지우고 파일도 `LinkuRepository.deleteLink`를 쓴다. 두 구현은 같은 API를 부른다. 삭제 경로가 둘이면 알림이 한쪽에서 빠진다.
- 홈과 AI 요약 목록은 `:app`이 넘기던 `onDeleteLink` 콜백 대신 저장소를 직접 부른다.
- 새로 저장한 링크는 알리지 않는다. 홈은 다시 보일 때 최근 링크를 조회한다.
- 대안: 삭제한 화면이 이동 결과로 알린다. 여러 탭의 보관된 화면에는 전달되지 않는다.

### 5. 저장과 공유 링크 상세는 이동 인자로 받는다

**공유 링크 상세.** `AppNavigator.navigateToSharedLinkDetail`이 제목, URL, 이미지 URL, 태그, 카테고리 ID를 받고, 링크 모듈의 `LinkRoute`가 각 값을 인코딩해 경로를 만든다. 태그는 쉼표로 이으면 값에 든 쉼표와 구분되지 않으므로 항목마다 인자를 반복한다. 없는 이미지와 카테고리는 인자를 생략한다. 이 화면은 요청과 입력이 없으므로 ViewModel을 만들지 않는다.

**링크 저장.** 라우트를 `savelink?url={url}`로 바꾼다.

- 저장 화면이 이미 열려 있으면 `launchSingleTop`이 같은 항목의 인자만 바꾸고 ViewModel은 유지한다. ViewModel의 `SavedStateHandle`이 새 인자로 바뀐다고 기대하지 않고, 화면이 항목의 인자를 액션으로 전달한다.
- ViewModel은 마지막으로 받은 URL을 기억해 같은 값이면 무시한다. 화면 회전으로 액션이 다시 와도 작성하던 내용이 지워지지 않는다. 그래서 같은 URL을 다시 공유하면 작성하던 내용이 유지된다.
- 뒤로 가면 항목이 사라지면서 `viewModelScope`의 저장 요청이 취소된다. 입력을 비우는 코드는 필요 없다.
- 처음 보일 직업은 `UserRepository`에 보관된 사용자 정보에서 읽고 최신 값을 조회한다. 상황 목록이 기본 직업에서 실제 직업으로 바뀌는 깜빡임을 막는다.

경로에 담기는 URL, 제목, 태그는 로그로 남기지 않는다.

### 6. 초대는 초대 화면 한 곳에서 처리한다

```
초대 링크 --> 초대 화면(진행 표시) --> 수락 --> 파일 화면
                    |  ^
        로그인 필요 |  | 로그인 성공(보관한 토큰으로 다시 엶)
                    v  |
                 로그인 화면
```

- `InvitationViewModel`이 만들어질 때 토큰을 한 번 처리하고 결과를 이벤트로 보낸다. 이동과 토스트는 이벤트를 받은 쪽이 맡는다. `invitationLinkRoute`와 `handleLoginSuccess`의 초대 분기를 지운다.
- `MainViewModel`은 두 가지를 보관한다. 로그인 뒤 처리할 토큰은 `SavedStateHandle`에 두어 프로세스가 종료돼도 남긴다. 파일 화면이 처음 열 위치는 메모리에 두고 파일 화면이 한 번 꺼낸다.
- 보관한 토큰은 로그아웃과 탈퇴에서 지우고 만료에서는 유지한다. 만료된 세션으로 초대를 열면 다시 로그인한 뒤 이어서 처리해야 한다.
- 로그인 뒤에는 보류한 초대, 보류한 알림, 홈 순서로 하나를 연다. 지금과 같다.
- **파일 화면은 홈 위에 연다.** 지금은 파일 화면을 백스택의 첫 화면으로 연다. ViewModel이 화면에 묶이면 다른 탭에 다녀올 때 파일 화면이 새로 만들어져 보던 위치를 잃는다. 탭 이동은 홈이 맨 아래에 있다고 전제하므로 홈, 파일 순서로 쌓는다. 열기 전에 보관된 파일 탭의 백스택을 지워 초대 이전의 위치가 복원되지 않게 한다.
- **초대로 앱을 시작해도 인증을 마친 것으로 표시한다.** 지금은 스플래시와 로그인에서만 `isAuthenticated`를 켠다. 초대로 바로 시작하면 꺼진 채로 남아 공유 URL과 클립보드 안내가 동작하지 않는다.
- 토큰이 없는 링크도 유효하지 않은 초대로 다뤄 홈이나 로그인으로 이동한다. 지금은 안내만 하고 그 자리에 머물러, 진행 표시를 넣으면 끝나지 않는다.
- 연달아 연 초대는 새 항목이 맨 위에 놓인다. 가려진 화면은 이벤트를 받지 않으므로 마지막 초대의 결과만 반영된다.

### 7. 앱 틀과 화면은 콜백과 신호로 연결한다

- **검색 시트:** `MainApp`이 현재 항목이 홈이나 파일일 때 그 항목에서 `SearchViewModel`을 얻어 `SearchOverlay`와 `SearchBackHandler`에 넘긴다. 시트가 하단 바까지 덮어야 하므로 위치는 그대로 둔다. 각 그래프의 `onSearchOpen`은 같은 항목의 ViewModel에 열기를 요청한다.
- **폴더 메뉴의 딤:** 파일 화면이 메뉴의 펼침 여부를 콜백으로 알리고, 화면을 떠날 때 접힌 것으로 알린다.
- **파일 탭 재선택:** `AppState`가 신호를 보내고 파일 화면이 액션으로 바꾼다.
- **클립보드 후보:** 인증과 공유 진입 조건은 지금처럼 `:app`에서 판단하고, 통과한 후보를 람다로 홈에 넘긴다.

`:app`이 `FileState`와 `FileAction`을 쓰지 않게 되므로 `FileViewModel`과 그 타입을 `internal`로 좁힌다. `HomeViewModel`, `SearchViewModel`과 링크, 마이페이지의 ViewModel도 모듈 밖에서 쓰지 않으면 `internal`로 둔다. `SearchViewModel`은 `:app`이 얻어야 하므로 공개한다.

### 8. 닉네임은 `UserRepository`가 제공한다

`UserRepository.nickname: StateFlow<String?>`을 두고 저장된 값, 조회 결과, 수정 결과를 여기에 반영한다. `MainViewModel`은 이 값을 상태에 담아 홈과 큐레이션에 넘기고 파일도 같은 값을 읽는다. 프로필을 수정하면 저장소가 닉네임을 바로 바꾸고 사용자 정보를 다시 조회하므로, 마이페이지에 갱신을 요청하는 콜백이 필요 없다.

네트워크 감지는 `:app`의 `NetworkMonitor`로 옮긴다. `MainViewModel`은 `AndroidViewModel`이 아니게 되어 `BaseViewModel`을 상속할 수 있다.

### 9. `BaseViewModel` 전환은 범위를 바꾼 뒤에 한다

한 화면의 상태를 `data class` 하나로 모으고 성공, 실패 콜백을 이벤트로 바꾼다. 페이징 목록은 상태와 따로 공개한다.

| ViewModel | 이벤트로 바꾸는 것 |
| --- | --- |
| `MainViewModel` | 세션 종료, 알림 이동, 푸시 안내창, 토스트 |
| `HomeViewModel` | 삭제 결과 |
| `SaveLinkViewModel` | 저장한 링크의 상세로 이동, 토스트 |
| `LinkDetailViewModel` | 수정과 삭제의 결과 |
| `SearchViewModel` | 없음. 이벤트 타입을 `Nothing`으로 둔다. |
| `SharedMyPageViewModel` | 로그아웃과 탈퇴의 실패 |
| `SharedCustomInfoViewModel` | 다음 단계로 이동, 저장 완료, 실패 |
| `EditProfileViewModel` | 저장 완료, 실패 |
| `AlarmViewModel` | 링크 상세, 큐레이션, 공지로 이동 |
| `AILinkuListViewModel` | 삭제 결과 |
| `AIArticleViewModel` | 없음. 이벤트 타입을 `Nothing`으로 둔다. |
| `SplashViewModel` | 알림 권한 요청, 홈이나 로그인으로 이동 |

여러 화면이 함께 쓰는 ViewModel의 이벤트는 각 화면이 `ObserveAsEvents`로 받는다. 이 도구는 화면이 `STARTED`일 때만 수집하고 가려진 화면은 그보다 낮은 상태이므로, 지금 보이는 화면만 받는다. 어느 화면이 받아도 되는 이벤트가 아니면 이벤트에 단계를 구분해 담는다.

- `SharedCustomInfoViewModel`은 단계마다 서버에 저장하는 지금 동작을 유지한다. 관심사 화면은 이미 조회한 정보를 쓰므로 다시 조회하거나 빈 화면을 보이지 않는다. 관심사 화면부터 복원되면 직접 조회한다.
- 닉네임 중복 확인은 `EditProfileViewModel`에만 둔다.
- `AlarmViewModel`은 종류별 페이징 목록을 상태와 따로 공개하고, 알림 허용 여부와 읽은 알림을 상태로 모은다. `AlarmIntent`와 `AlarmSideEffect`는 `AlarmAction`과 `AlarmEvent`로 바꾸고, 보내는 곳이 없는 이벤트는 옮기지 않는다.
- `AIArticleViewModel`은 `LinkDetailViewModel`에 합치지 않는다. AI 요약은 요청, 로딩, 오류가 상세 조회와 따로 움직인다.
- `SplashViewModel`은 값을 돌려주는 `consumeSystemPermissionRequest()`를 없앤다. 화면이 권한 확인을 액션으로 요청하면 ViewModel이 이벤트로 권한 창을 띄우게 하고, 확인이 끝났는지는 상태로 알린다. 권한 창이 열린 동안 다시 온 확인 요청은 무시한다.
- 스플래시의 첫 화면은 한 번만 정한다. 지금은 자동 로그인 중에 화면이 다시 만들어지면 두 번째 요청이 결과를 기다리지 않고 로그인 화면으로 보낸다. 진행 중이거나 이미 정했으면 무시한다.
- 대안: 범위 변경과 전환을 한 번에 한다. 고치는 파일은 줄지만 동작이 달라졌을 때 어느 쪽이 원인인지 알기 어렵다.

## Risks / Trade-offs

- **변경 범위가 넓고 홈, 링크, 마이페이지에는 ViewModel 테스트가 없다.** → 세션과 공통 신호, 범위, MVI 전환 순서로 나누고 단계마다 커밋한다. 검증에서 새 ViewModel의 단위 테스트를 작성한다.
- **Hilt 화면의 이동은 자동으로 확인할 수 없다.** → 탭 스택 삭제와 초대 이동은 `NavController`만 받는 함수로 떼고, `TestNavHostController`에 빈 화면을 등록한 계측 테스트로 현재 라우트와 백스택을 확인한다. `navigation-testing`은 버전 카탈로그의 `navigation` 버전을 함께 쓰고 `androidTestImplementation`으로만 추가한다.
- **저장을 취소해도 서버에는 저장될 수 있다.** → 홈이 다시 보일 때 최근 링크를 조회하므로 저장된 링크가 나타난다. 클립보드 안내가 같은 URL로 다시 나올 수 있지만 받아들인다.
- **링크 상세의 60초 캐시가 사라져 다시 열 때 스켈레톤이 보인다.** → 이전 사용자의 정보를 남기지 않고 항상 최신 내용을 보이는 쪽을 택한다.
- **세션이 끝나는 순간 진행 중이던 큐레이션 조회가 Room에 다시 쓸 수 있다.** → 사용자 ID로 구분해 저장하므로 다른 사용자에게는 보이지 않는다.
- **이동 인자가 길어질 수 있다.** 링크 제목과 URL에는 길이 제한이 없다. → 상태 저장 한도보다 훨씬 작다. 경로 생성과 해석을 특수 문자, 쉼표, 한글로 단위 테스트한다.
- **이벤트를 받을 화면이 닫히면 이벤트도 사라진다.** → 세션 종료처럼 화면과 무관하게 전달해야 하는 일은 `MainViewModel`이 맡는다.

## Migration Plan

저장 데이터의 형식은 바뀌지 않으므로 업데이트한 사용자의 로그인 상태와 설정은 그대로다. 구현은 다음 순서로 한다.

1. 세션 종료, 닉네임, 링크 변경 알림을 저장소에 만든다.
2. ViewModel의 범위를 화면으로 옮기고 `AppViewModels`를 지운다.
3. 초대 처리를 합친다.
4. 범위가 정해진 ViewModel을 MVI로 바꾼다.

문제가 생기면 단계별 커밋을 되돌린다.
