# Design

## Context

배경은 proposal.md의 Why를, 지켜야 할 동작은 `specs/`의 세 명세를 참고한다. 접근 방식에 영향을 주는 현재 상태는 다음과 같다.

- 파일 탭은 내비게이션 목적지 하나이고, 폴더 단계는 `FileNavigationState` 값으로 바뀐다.
- `FileViewModel`과 `FolderStateViewModel`은 Activity 범위다. `:app`이 하단 메뉴의 딤 처리, 탭 재선택, 공유 링크 상세, 로그인 후 이동, 로그아웃에서 직접 쓴다. 모드 ViewModel 3개는 파일 탭 범위다.
- `FileScreen`은 위치가 바뀌거나 화면에 다시 들어올 때 `LaunchedEffect`로 데이터를 불러오고 모드를 정리한다.
- 폴더 생성과 이름 변경은 `Deferred`를, 공유 시트의 요청은 성공·실패 콜백을 돌려준다. 링크 분류의 반복은 시트의 코루틴에서 돈다.
- 저장소는 서버 오류를 `ApiError`로 바꿔 던지므로 `HttpException` 분기는 실행되지 않는다. 폴더 이름 중복은 `ApiError.Folder.NameConflict`로 온다.
- `FileViewModel`에는 단위 테스트가 없다.

## Goals / Non-Goals

**Goals:**

- 파일 화면의 상태를 바꾸는 곳을 `FileViewModel` 하나로 줄인다.
- 위치, 모드, 뒤로 가기 규칙을 Android 없이 테스트할 수 있게 한다.
- 섹션마다 앱이 빌드되고 되돌릴 수 있게 나눈다.
- 다음 변경에서 생명주기를 파일 탭 범위로 줄일 때 `FileViewModel` 내부를 다시 고치지 않게 한다.

**Non-Goals:**

- ViewModel을 줄 수 기준으로 나누지 않는다. 따로 테스트할 가치가 있는 로직만 분리한다.
- 저장소와 유스케이스의 인터페이스는 바꾸지 않는다.

## Decisions

### 1. 화면 하나에 ViewModel 하나를 둔다

파일 탭은 화면이 하나이고, 위치·모드·데이터가 서로를 바꾼다. 상세에서 나가면 위치가 바뀌고, 삭제가 끝나면 모드가 끝나는 식이다. 개인 폴더, 공유 폴더, 공유 시트로 ViewModel을 나누면 이 연결을 화면이 다시 조립해야 하므로 택하지 않았다. 폴더 단계를 목적지로 나누는 Navigation 3 전환 때 단계별 ViewModel을 다시 검토한다.

### 2. 상태는 영역별로 묶는다

```kotlin
data class FileState(
    val location: FileNavigationState = FileNavigationState.PersonalTop,
    val mode: FolderMode = FolderMode.None,          // None, Edit, Delete, Leave
    val nickname: String? = null,
    val personal: PersonalFolderState = PersonalFolderState(),
    val shared: SharedFolderState = SharedFolderState(),
    val overlay: FileOverlayState = FileOverlayState(),
    val shareSheet: ShareSheetState? = null,         // null이면 닫힘
)
```

| 영역 | 담는 값 |
| --- | --- |
| `PersonalFolderState` | 상위 폴더, 정렬, 색상, 하위 폴더, 미분류 링크, 링크 요청, 방금 분류한 링크, 로딩 여부 |
| `SharedFolderState` | 그룹·목록·상세의 `SharedFolderLoadState`, 나가기 대상과 진행 여부, 선택한 공유 링크 |
| `FileOverlayState` | 상단 메뉴 2개, 열린 편집 시트, 수정할 폴더, 이름 중복 안내 |
| `ShareSheetState` | 폴더 트리와 조회 상태, 링크 생성 상태 |

- **모드:** Boolean 3개를 `FolderMode`로 바꿔 둘 이상 켜지는 상태를 만들 수 없게 한다.
- **편집 시트:** 동시에 하나만 열리므로 `openSheet: FileSheet?`로 나타낸다. 닫히는 애니메이션 동안에도 내용이 필요하므로 수정할 폴더는 따로 보관한다.
- **공유 시트:** 닫으면 곧바로 사라지므로 nullable로 둔다. 다시 열면 새 값에서 시작해 세션 번호가 필요 없다. 다시 불러오기에 실패했을 때 쓸 직전 폴더 트리는 `PersonalFolderState`에 둔다.
- **상위 폴더 순서:** 서버에서 받은 순서를 저장하고, 즐겨찾기를 앞에 둔 순서는 상태의 계산 프로퍼티로 제공한다. 즐겨찾기를 풀면 원래 자리로 돌아가야 한다.
- **페이징:** 링크 목록은 `presentation-mvi` 명세에 따라 상태와 별도로 `links`로 공개한다.
- **화면에 남기는 값:** 플로팅 메뉴와 상세 메뉴의 펼침, 공유 시트의 폴더 선택 단계와 복사 완료 안내처럼 화면을 떠나면 사라져도 되는 값은 지금처럼 `remember`로 둔다.

기존 이름과 겹치는 `FolderState` 열거형은 쓰는 곳이 `MyListLayout`뿐이므로 필요한 값만 넘기고 지운다.

### 3. 상태 전환은 순수 함수로 둔다

위치 이동, 모드 변경, 뒤로 가기, 탭 재선택은 `FileState`의 확장 함수로 만들고 ViewModel은 `updateState`에서 부른다. `updateState`의 람다는 다시 실행될 수 있으므로 요청을 시작하는 일은 람다 밖에 둔다.

뒤로 가기는 화면의 지역 상태와 `FileState`에 걸쳐 있다. 화면이 `BackHandler` 하나에서 명세의 순서를 지키고, 지역 메뉴를 닫을 차례가 아니면 `FileAction.OnBack`을 보낸다. 화면이 처리할 것이 없는지는 `FileState.canHandleBack`으로 판단한다.

### 4. 위치별 조회는 화면이 보일 때 시작한다

`FileScreen`은 `LaunchedEffect(location)`에서 `OnLocationShown`을 보내고, ViewModel이 위치에 맞게 모드를 정리하고 데이터를 불러온다. 위치가 바뀔 때 ViewModel이 바로 불러오는 방안은 초대 후 이동처럼 화면이 보이기 전에 위치가 바뀌는 경우 두 번 요청하게 되어 택하지 않았다.

- 상위 폴더, 닉네임, 색상은 화면에 처음 들어올 때 `OnScreenShown`으로 불러온다.
- 하위 폴더는 지금처럼 상위 폴더를 누를 때 불러온다. 링크 목록에서 돌아올 때 다시 조회하지 않는다.
- 나가기 직후의 재조회 생략은 ViewModel 내부의 표시로 옮긴다.

### 5. 콜백과 `Deferred`를 상태와 이벤트로 바꾼다

- **이벤트:** 요청 실패, 나가기 실패, 나간 뒤 갱신 실패만 `FileEvent`로 보낸다. 화면이 문자열 리소스로 바꿔 토스트를 띄운다. 이벤트에는 서버 메시지를 담지 않는다.
- **상태:** 이름 중복은 확인을 누를 때까지 남아야 하므로 이벤트가 아니라 상태로 둔다.
- **화면이 직접 처리:** 링크 상세 이동, 검색 열기, 삭제·나가기 모드의 사용법 안내는 요청 결과가 필요 없으므로 이벤트를 거치지 않는다.
- **링크 분류:** 고른 링크를 액션 하나로 넘기고 ViewModel이 순서대로 처리한 뒤 목록을 한 번 갱신한다. 실패 안내도 끝난 뒤 한 번만 보낸다.
- **공유 시트:** 폴더 선택이 바뀌면 진행 중인 링크 생성을 취소하고 처음 상태로 되돌린다. 시트를 닫으면 시트의 요청을 모두 취소한다. 화면의 요청 번호 비교는 필요 없어진다.

### 6. 로그아웃은 요청을 취소한 뒤 상태를 초기값으로 바꾼다

요청은 `viewModelScope`의 하위 스코프에서 실행한다. 로그아웃하면 이 스코프의 작업을 모두 취소하고 상태를 `FileState()`로 바꾼다. 필드별로 지우는 지금 방식은 필드가 늘 때 빠뜨리기 쉽다.

- `links`는 `viewModelScope`에서 캐시하므로 `viewModelScope` 전체를 취소하지 않는다. 링크 요청이 초기화되면 목록은 빈 페이지로 바뀐다.
- 정렬 저장은 기기 설정이므로 `viewModelScope`에서 실행해 로그아웃에도 끝까지 저장한다.
- 로딩은 개수가 아니라 진행 중인 요청의 식별자 집합으로 센다. 취소된 요청이 늦게 정리되어도 새 요청의 로딩을 끄지 않는다.
- 탭 재선택은 위치와 메뉴, 시트만 초기화하는 별도 액션으로 둔다. 데이터는 유지하고 모드는 상위 폴더 목록의 규칙을 따른다.

### 7. 두 가지 로직만 분리한다

- **`ParentFolderSortSaver`:** 앞선 저장이 끝난 뒤 다음 저장과 읽기를 실행하는 순서 규칙을 맡는다.
- **`buildInvitationLink`:** 토큰이나 전체 링크를 공유 링크로 바꾸는 함수다. `Uri`를 쓰므로 계측 테스트로 확인한다.

나머지 요청은 `FileViewModel`에 둔다. 삭제하고 합친 뒤에도 파일이 크면 상태 전환 함수와 상태 타입이 별도 파일로 빠져 있으므로 요청 처리만 남는다.

### 8. 초대 수락은 `DeepLinkHandlerViewModel`이 맡는다

초대 수락은 파일 화면이 열리기 전에 일어나고, 보류된 초대도 이미 이 ViewModel이 보관한다. `AcceptSharedFolderInvitationUseCase`와 `AuthPreference`를 주입하고 지금의 규칙을 그대로 옮긴다.

- 새 초대가 오면 이전 요청을 취소한다. 로그인 정보가 없으면 `AuthenticationRequired`를 돌려준다.
- 로그아웃 정리에서 진행 중인 수락도 취소한다.
- 호출한 쪽이 결과를 기다려 이동하므로 `suspend` 함수로 유지한다. 화면 상태가 없어 `BaseViewModel`로 전환하지 않고 예외 표에 남긴다.
- 수락한 폴더로의 이동은 `FileAction.OpenAcceptedSharedFolder`로 전달한다.
- `setPendingShare`를 부르는 코드가 없으므로 `pendingShareFolderId`와 `receiveSharedFolder`를 지운다.

### 9. 화면을 연결부와 내용으로 나눈다

`FileScreen`은 상태와 이벤트를 수집하고, 내용 컴포저블은 `FileState`, `links`, `onAction`과 이동 콜백만 받는다. 하위 컴포넌트에는 `FileState` 전체가 아니라 필요한 값과 콜백만 넘긴다. 어떤 값에 의존하는지 드러나고, 관계없는 상태가 바뀔 때 다시 그리지 않는다.

`:app`에서는 다음과 같이 읽는다.

- **`AppShell`:** 딤 여부만 `derivedStateOf`로 계산한다. `FileState`가 바뀔 때마다 하단 바까지 다시 그리지 않는다.
- **공유 링크 상세:** `{ fileViewModel.state.value.shared.selectedLink }`로 현재 값을 바로 읽는다. 수집한 값을 쓰면 한 프레임 늦은 `null`을 읽고 화면이 닫힐 수 있다.

### 10. 구조 변경과 버그 수정을 나눈다

섹션 1~5는 지금의 동작을 유지하고, 버그 4개는 섹션 6에서 고친다. 링크 분류만 예외로, 반복 처리를 ViewModel로 옮기는 섹션 3에서 화면을 떠나도 끝까지 처리하게 된다. 합치는 동안 실패는 지금처럼 화면에 드러내지 않는다. 문제가 생겼을 때 구조 변경 때문인지 의도한 동작 변경인지 구분할 수 있다.

버그 수정에서 정한 내용은 다음과 같다.

- **요청 실패:** 공통 문구 하나를 쓴다. 닉네임과 색상 조회는 기본값으로 대신할 수 있어 알리지 않는다.
- **이름 중복:** 생성과 이름 변경 모두 `ApiError.Folder.NameConflict`를 앱에서 찾은 중복과 같게 처리하고 Retrofit 의존을 지운다.
- **하위 폴더:** 상위 폴더를 열 때 이전 요청을 취소하고, 다른 폴더의 목록을 비운 뒤 커서 없이 요청한다. 커서는 쓰는 곳이 없어지므로 지운다.
- **로그아웃:** 6번 결정의 전체 초기화를 적용한다. 섹션 4에서는 지금 지우는 필드만 지운다.

## Risks / Trade-offs

- [테스트가 없던 화면을 한 번에 전환한다] → 쓰지 않는 코드 삭제, 초대 분리, 컴포넌트 분리를 먼저 커밋해 합칠 때의 변경을 줄인다. 상태 전환과 요청 처리는 단위 테스트로, 화면 동작은 계측 테스트로 확인한다.
- [상태 하나가 바뀌면 화면 전체가 다시 그려질 수 있다] → 하위 컴포넌트에 필요한 값만 넘긴다. 바뀌지 않은 영역은 같은 객체를 유지한다.
- [모드가 파일 탭보다 오래 살아남는다] → 화면이 보일 때와 위치가 바뀔 때 같은 규칙으로 모드를 정리한다.
- [파일 화면이 가려진 동안 생긴 실패 안내가 나중에 보인다] → `presentation-mvi` 명세의 이벤트 규칙을 따른 결과다. 문구에 폴더 이름이나 사용자 정보를 넣지 않아 계정이 바뀐 뒤 보여도 정보가 드러나지 않는다.
- [상태에 닉네임과 폴더 이름이 함께 들어간다] → `FileState`와 `FileAction`을 통째로 로그에 남기지 않는다. 폴더 객체와 위치를 출력하던 기존 로그는 옮기지 않는다.
- [공개 타입이 늘어난다] → `docs/architecture.md`의 예외 표에 이유와 다시 좁힐 시점을 적는다.

## Migration Plan

섹션 순서대로 커밋한다. 섹션 1~3은 각각 되돌릴 수 있다. 섹션 5와 6은 섹션 4의 `FileState`에 의존하므로 되돌릴 때는 역순으로 한다. 저장 데이터와 서버 API의 형식이 바뀌지 않아 앱 데이터의 이전은 필요 없다.
