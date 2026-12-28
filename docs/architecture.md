# LinkU Android 모듈과 화면 조립

새 화면은 해당 기능의 `presentation`에서 시작한다. 다른 기능으로 이동하거나 여러 화면 위에 UI를 띄워야 하면 `:app`에서 연결한다. 화면을 구성하는 규격과 자산의 위치는 [디자인 시스템](design-system.md)에서 찾을 수 있다.

## Gradle 의존 방향

모든 모듈은 `:app`, `:core:<이름>`, `:feature:<기능>:<레이어>` 가운데 하나다. [모듈 목록](../settings.gradle.kts)과 빌드 파일에 선언한 프로젝트 의존을 표시했다. 화살표는 사용하는 쪽에서 제공하는 쪽으로 향한다. 표시가 없는 선은 `implementation`이다. `:app`은 화면을 연결하고 Hilt 그래프를 만들기 위해 모든 모듈을 직접 의존하므로 `:core`로 향하는 선은 생략했다.

```mermaid
flowchart TD
    app[":app"] --> fp[":feature:기능:presentation"]
    app --> fd[":feature:기능:data"]
    fp --> dom[":feature:기능:domain"]
    fd --> dom
    fp --> ds[":core:design-system"]
    fp --> cp[":core:presentation"]
    fp --> nav[":core:navigation"]
    fd --> cdata[":core:data"]
    fd --> db[":core:database"]
    cdata --> db
    fp --> cdom[":core:domain"]
    fd --> cdom
    dom --> cdom
    cdata --> cdom
    ds -->|api| cdom
```

기능마다 필요한 레이어만 둔다. 넣을 코드가 없는 모듈은 만들지 않는다.

| 기능 | presentation | domain | data |
| --- | :---: | :---: | :---: |
| file, curation, search | O | O | O |
| login, mypage, link, splash | O | O | |
| home | O | | |

| 변경할 내용 | 소유 모듈과 진입점 |
| --- | --- |
| 앱 패키징, Hilt 조립, 푸시 수신 | [`:app`](../app/build.gradle.kts)에 [MainApplication](../app/src/main/java/com/linku/MainApplication.kt)과 메시지 수신 서비스가 있다. |
| 메인 창, 탭과 화면 전환, 오버레이 | `:app`의 [MainActivity](../app/src/main/java/com/linku/MainActivity.kt)가 테마를 공급한다. [MainApp](../app/src/main/java/com/linku/MainApp.kt)이 전역 상태, 화면 틀, 화면 연결과 효과를 조립한다. 직접 작성하는 Activity는 `MainActivity` 하나다. |
| 화면, ViewModel, 화면 상태 | `:feature:<기능>:presentation`. 해당 기능에서만 쓰는 UI와 화면 상태 타입을 둔다. |
| 한 기능의 모델, 저장소 계약, UseCase | `:feature:<기능>:domain`. 예를 들어 [CurationRepository](../feature/curation/domain/src/main/java/com/linku/curation/domain/repository/CurationRepository.kt)는 큐레이션만 쓴다. |
| 한 기능의 API, DTO, 저장소 구현 | `:feature:<기능>:data`. 구현체를 연결하는 [Hilt 모듈](../feature/curation/data/src/main/java/com/linku/curation/data/di/repository/CurationRepositoryModule.kt)도 함께 둔다. |
| 여러 기능이 쓰는 모델, 저장소 계약, UseCase, [결과와 오류](#결과와-오류), 분석 계약 | [`:core:domain`](../core/domain/build.gradle.kts)이 [LinkuRepository](../core/domain/src/main/java/com/linku/core/domain/repository/LinkuRepository.kt)처럼 함께 쓰는 계약을 제공한다. |
| 네트워크 구성, 공유 저장소와 환경설정 구현 | [`:core:data`](../core/data/build.gradle.kts)가 `:core:domain`의 계약을 구현한다. 인증이 필요한 Retrofit은 [ServerApiModule](../core/data/src/main/java/com/linku/core/data/di/api/ServerApiModule.kt)이 `@AuthClient`로 제공한다. |
| Room DB, 엔티티, DAO | [`:core:database`](../core/database/build.gradle.kts). 스키마 파일도 이 모듈에 둔다. |
| 테마, 스타일, 자산, 여러 기능이 쓰는 UI | [`:core:design-system`](../core/design-system/build.gradle.kts). [기본 버튼](../core/design-system/src/main/java/com/linku/core/designsystem/component/GradientButtonCore.kt)과 [링크 카드](../core/design-system/src/main/java/com/linku/core/designsystem/card/LinkCardItem.kt)도 여기에 있다. |
| ViewModel의 기반 클래스, 화면 코드가 함께 쓰는 도구와 약관 문구 | [`:core:presentation`](../core/presentation/build.gradle.kts). [화면 상태와 이벤트](#화면-상태와-이벤트)의 공통 코드, 문구를 담는 [`UiText`](#안내-문구), URL 검사, 이미지 주소 보정을 제공한다. |
| 화면의 키, 화면 기록, 이동 규칙 | [`:core:navigation`](../core/navigation/build.gradle.kts). [화면 이동](#화면-이동)의 `NavigationState`와 `AppNavigator`, 초대 링크의 해석을 제공한다. |

패키지와 네임스페이스는 모듈 경로를 따른다. `:app`은 `com.linku`, `:core:<이름>`은 `com.linku.core.<이름>`, `:feature:<기능>:<레이어>`는 `com.linku.<기능>.<레이어>`다. 디자인 시스템만 하이픈을 빼고 `com.linku.core.designsystem`을 쓴다.

### 지켜야 할 규칙

- **기능끼리 의존하지 않는다.** 둘 이상의 기능이나 `:app`이 함께 쓰는 코드는 역할에 맞는 `:core` 하위 모듈로 옮긴다. 다른 기능의 화면은 `:core:navigation`의 키로만 열고, 앱 전역 상태가 필요한 동작은 콜백으로 `:app`에 맡긴다.
- **`presentation`과 `data`는 서로 의존하지 않는다.** 화면은 `domain`의 인터페이스만 참조한다. `presentation`은 `:core:data`와 `:core:database`를, `data`는 `:core:presentation`과 `:core:design-system`을 쓰지 않는다.
- **`domain`은 순수 Kotlin이다.** Kotlin JVM 플러그인을 쓰므로 Android API를 참조하면 컴파일이 실패한다. 페이징 계약에는 `paging-common`을 쓴다.
- **아무 모듈도 `:app`에 의존하지 않는다.** `:app`은 데이터 구현체를 볼 수 있지만 Hilt 조립에만 쓰고 화면 코드에서 직접 참조하지 않는다.

디자인 시스템의 매핑 API는 `Interest`, `Purpose`, `List<CategoryColorList>` 같은 도메인 모델을 받는다. 공개 시그니처에 모델이 드러나므로 `:core:design-system`은 `:core:domain`을 `api`로 공개한다. 디자인 코드는 표현에 필요한 모델만 읽고, Repository·UseCase 호출, 유효성 판단, 제품 상태 관리와 이동은 기능과 `:app`에서 처리한다.

### 공통 빌드 설정

모듈의 SDK, Java, Kotlin, Compose, Hilt 설정은 [`build-logic`](../build-logic/convention/build.gradle.kts)의 컨벤션 플러그인이 맡는다.

| 플러그인 | 적용할 모듈 |
| --- | --- |
| `linku.android.application` | `:app` |
| `linku.android.library` | Android 라이브러리 모듈 |
| `linku.android.compose`, `linku.android.hilt` | 해당 기술을 쓰는 모듈에 추가로 적용 |
| `linku.android.feature` | `:feature:<기능>:presentation`. 위 설정과 화면 모듈의 공통 의존성을 포함한다. |
| `linku.jvm.domain` | `:core:domain`과 `:feature:<기능>:domain` |

한 모듈만 쓰는 설정과 의존성은 그 모듈의 빌드 파일에 둔다. DTO가 있는 모듈에는 `ksp(libs.moshi.kotlin.codegen)`이 필요하다.

### 로그

Android 모듈의 로그는 Timber로 남긴다. [MainApplication](../app/src/main/java/com/linku/MainApplication.kt)이 디버그 빌드에서만 `DebugTree`를 등록하므로 릴리스에는 출력되지 않는다. 예외는 메시지에 합치지 않고 첫 인자로 넘긴다. 빌드 종류와 관계없이 토큰, 비밀번호, 이메일, 인증 코드, 닉네임은 남기지 않는다.

실패의 원인은 저장소에서 [`safeApiCall`과 `safeLocalCall`](#저장소에서-실패를-바꾸는-방법)이 한 번만 기록한다. 서버가 거절한 요청은 HTTP 상태와 서버 코드만 남긴다. 서버의 문구는 개인 정보를 담을 수 있어 남기지 않는다. ViewModel은 같은 실패를 다시 기록하지 않고, `domain`에서는 로그를 남기지 않는다.

### 조립할 때 확인할 의존성

Kotlin의 import 외에 XML의 부모 테마와 실행 시 불러오는 이미지 로더도 확인한다.

- **창 테마** — [앱](../app/src/main/res/values/themes.xml)의 XML 테마가 `Theme.Material3.Light.NoActionBar`를 상속한다. `:app`은 Compose Material 3과 별도로 이 부모 테마를 제공하는 `implementation(libs.material)`을 선언한다.
- **공통 카드와 검색** — `LinkCardItem`과 `SearchBarTopSheet`는 Coil 2의 `coil.compose.AsyncImage`를 쓴다. `:core:design-system`과 `:feature:search:presentation`이 각각 `implementation(libs.coil.compose)`을 선언한다.
- **Coil 3 이미지** — [파일](../feature/file/presentation/build.gradle.kts)·[큐레이션](../feature/curation/presentation/build.gradle.kts)·[링크](../feature/link/presentation/build.gradle.kts)는 Coil 3의 Compose API를 사용하고 SVG 디코더를 `runtimeOnly(libs.coil.svg)`로 공급한다. 링크와 [앱](../app/build.gradle.kts)은 각각 `runtimeOnly(libs.coil.network.okhttp)`를 선언한다. 앱이 직접 선언한 이유는 파일과 큐레이션의 네트워크 이미지 요청이 링크 기능에 의존하지 않게 하기 위해서다.
- **Paging** — 검색에서는 `:core:domain`이 `Flow<PagingData<LinkuSearchInfo>>` 반환 계약을 정의하고 [`:core:data`의 저장소](../core/data/src/main/java/com/linku/core/data/implementation/repository/LinkuRepositoryImpl.kt)가 `Pager`를 만든다. `collectAsLazyPagingItems()`로 결과를 수집하는 [검색 화면](../feature/search/presentation/build.gradle.kts)이 Paging Runtime과 Paging Compose를 직접 선언한다. `:core:design-system`은 Paging을 직접 선언하지 않는다.

## 화면 상태와 이벤트

새 ViewModel은 [`BaseViewModel<S, A, E>`](../core/presentation/src/main/java/com/linku/core/presentation/mvi/BaseViewModel.kt)을 상속하고 `state`, `events`, `onAction`만 공개한다. 타입 이름은 `<화면>State`, `<화면>Action`, `<화면>Event`로 짓는다. [CurationDetailViewModel](../feature/curation/presentation/src/main/java/com/linku/curation/presentation/viewModel/CurationDetailViewModel.kt)이 셋을 모두 쓰는 예다.

| 구분 | 담는 내용 | 다루는 방법 |
| --- | --- | --- |
| 상태(`S`) | 로딩, 목록, 오류처럼 화면에 계속 보이는 정보 | 하나의 `data class`에 모으고 ViewModel 안에서 `updateState`로만 바꾼다. 페이징 목록은 따로 공개할 수 있다. |
| 액션(`A`) | 입력, 재시도처럼 ViewModel에 처리를 맡기는 사용자 입력 | 화면이 `onAction` 하나로 전달한다. |
| 이벤트(`E`) | 요청 결과에 따른 이동과 토스트처럼 한 번만 처리할 일 | ViewModel이 `sendEvent`로 보내고 화면이 [`ObserveAsEvents`](../core/presentation/src/main/java/com/linku/core/presentation/mvi/ObserveAsEvents.kt)로 받는다. |

- **필요 없는 타입은 만들지 않는다.** 맡길 입력이나 이벤트가 없으면 그 자리에 `Nothing`을 넣는다.
- **바로 정할 수 있는 이동은 화면이 콜백으로 요청한다.** 처리 결과를 기다리거나 ViewModel의 판단이 필요한 이동만 이벤트로 보낸다.
- **한 ViewModel의 이벤트는 한 번에 한 곳에서만 수집한다.** 이벤트마다 수집자 하나만 받으므로, 여러 화면이 동시에 수집하면 다른 화면이 결과를 가져간다. 화면이 보이지 않는 동안 생긴 이벤트는 보관했다가 다시 보일 때 처리한다.
- **여러 화면이 함께 쓰는 ViewModel의 이벤트는 화면마다 `ObserveAsEvents`로 받는다.** 보이는 화면만 수집하므로 결과가 나뉘지 않는다. 요청한 화면에서 할 일이 다르면 `PurposesSaved`와 `InterestsSaved`처럼 이벤트를 구분한다.
- **순서가 중요한 저장 요청은 하나씩 처리한다.** 알림 설정과 마케팅 동의는 `onAction`에서 내부 채널에 넣기만 하고, 앞선 요청이 끝난 뒤 다음 요청을 보낸다.

아직 이 규칙을 따르지 않는 ViewModel은 [예외 표](#현재-예외와-재검토-시점)에 있다.

### ViewModel의 범위

ViewModel은 스택에 쌓인 화면 항목에 묶는다. 화면이 스택에서 빠지면 상태도 함께 사라지므로 상태를 비우는 함수를 만들지 않는다. Activity에 묶는 것은 앱 전역의 인증 상태와 밖에서 들어온 요청을 다루는 [MainViewModel](../app/src/main/java/com/linku/MainViewModel.kt)뿐이다.

- **둘 이상의 화면이 같은 인스턴스를 쓰면 이름을 `Shared`로 시작한다.** 가장 먼저 열리는 화면을 부모로 삼는다. 부모의 `clazzContentKey`에 `sharedContentKey<키>()`를, 자식의 `metadata`에 `sharedViewModelParent(...)`를 적고 자식은 [`LocalSharedViewModelStoreOwner`](../core/navigation/src/main/java/com/linku/core/navigation/StackViewModelStoreNavEntryDecorator.kt)에서 얻는다. 부모는 항상 같은 스택에 있어야 한다. [myPageEntries](../feature/mypage/presentation/src/main/java/com/linku/mypage/presentation/navigation/MyPageEntries.kt)의 `SharedMyPageViewModel`이 그 예다. 상태, 액션, 이벤트 타입에는 `Shared`를 붙이지 않는다.
- **`MainViewModel`과 `SearchViewModel`에는 붙이지 않는다.** 앱의 틀과 화면을 잇는 ViewModel이며 화면끼리 상태를 나누는 용도가 아니다.
- **화면을 떠나도 끝내야 하는 요청은 [`@ApplicationScope`](../core/domain/src/main/java/com/linku/core/domain/coroutine/ApplicationScope.kt) 스코프에서 실행한다.** `viewModelScope`의 작업은 화면과 함께 취소된다.

### 화면 사이의 전달

전달할 값이 언제 정해지는지에 따라 셋 중 하나를 쓴다. 다른 화면의 ViewModel을 넘기거나 범용 이벤트 버스를 만들지 않는다.

| 전달할 것 | 방법 | 예 |
| --- | --- | --- |
| 이동할 때 정해지는 값 | 화면 키의 프로퍼티 | 저장 화면에 채울 URL, 공유폴더에서 고른 링크([LinkKeys](../core/navigation/src/main/java/com/linku/core/navigation/key/LinkKeys.kt)) |
| 데이터의 변화 | 저장소의 `Flow` | 링크의 삭제와 수정을 알리는 `LinkuRepository.linkChanges`, 닉네임을 담는 `UserRepository.nickname` |
| 앱 틀과 화면 사이의 요청 | 콜백과 신호 | 검색 열기, 파일 탭 재선택, 폴더 메뉴의 딤 |

키의 값을 ViewModel이 써야 하면 Hilt assisted injection으로 필요한 값만 받는다. [LinkDetailViewModel](../feature/link/presentation/src/main/java/com/linku/link/presentation/viewmodel/LinkDetailViewModel.kt)이 그 예다.

### 세션 종료

세션은 로그아웃, 탈퇴, 만료로 끝난다. 세 경로 모두 [SessionRepository](../core/domain/src/main/java/com/linku/core/domain/repository/SessionRepository.kt)를 거쳐 기기에 남은 사용자 정보를 지운다.

1. `SessionRepository`가 이유를 보관하고 사용자별 데이터를 지운 뒤 마지막으로 토큰과 로그인 상태를 지운다.
2. `MainViewModel`이 로그인 상태가 끝난 것을 보고 이유와 함께 `SessionEnded` 이벤트를 보낸다. 화면이 없을 때 끝난 세션도 다음에 앱을 열 때 처리한다.
3. [`AppNavigator.endSession()`](../core/navigation/src/main/java/com/linku/core/navigation/AppNavigator.kt)이 탭 스택을 모두 비우고 로그인 화면을 연다. 화면의 상태는 이때 함께 사라진다. 탭의 첫 화면은 다시 로그인할 때 채운다. 첫 화면을 남겨 두면 이전 사용자의 ViewModel이 정리되지 않는다.

기능은 로그아웃이나 탈퇴를 요청하고 실패만 화면에 알린다. 이동과 완료 안내는 `:app`이 맡는다. 새로 저장하는 사용자별 데이터가 있으면 `SessionRepository`의 구현에서 함께 지운다.

## 결과와 오류

실패할 수 있는 저장소와 UseCase의 함수는 예외를 던지지 않고 [`AppResult<D, E>`](../core/domain/src/main/java/com/linku/core/domain/result/AppResult.kt)를 반환한다. 돌려줄 값이 없으면 `EmptyResult<E>`를 쓴다. 호출한 쪽은 `onSuccess`와 `onFailure`로 처리하고 `try`/`catch`를 두지 않는다. 결과를 일부러 무시하면 이유를 주석으로 남긴다.

| 타입 | 위치 | 쓰는 경우 |
| --- | --- | --- |
| [`DataError`](../core/domain/src/main/java/com/linku/core/domain/result/DataError.kt) | `:core:domain` | 네트워크 끊김, 시간 초과, 인증 만료, 기기 저장 실패처럼 모든 요청에서 날 수 있는 실패 |
| 기능별 오류 | 계약이 있는 `domain` | 화면이 다르게 안내하거나 처리해야 하는 실패. 고유한 실패와 공통 오류를 담는 `Data(error: DataError)`로 만든다. [`SaveLinkError`](../core/domain/src/main/java/com/linku/core/domain/model/link/SaveLinkError.kt)와 [`FolderNameError`](../feature/file/domain/src/main/java/com/linku/file/domain/model/FolderNameError.kt)가 그 예다. |
| [`AppErrorException`](../core/domain/src/main/java/com/linku/core/domain/result/AppErrorException.kt) | `:core:domain` | `PagingSource`가 `LoadResult.Error`에 오류를 담을 때만 쓴다. 화면은 `as?`로 꺼내고, 다른 예외이면 기본 문구를 쓴다. |

화면이 구분하지 않는 실패를 위해 오류 타입이나 항목을 늘리지 않는다.

### 저장소에서 실패를 바꾸는 방법

서버 호출은 [`safeApiCall`](../core/data/src/main/java/com/linku/core/data/network/SafeCall.kt)로, 기기 저장은 `safeLocalCall`로 감싼다. 둘 다 코루틴의 취소만 다시 던지고 나머지 예외를 오류로 바꾼다.

```kotlin
override suspend fun checkLink(url: String): AppResult<LinkCheckResult, SaveLinkError> =
    safeApiCall(toError = { it.toSaveLinkError() }) {
        linkuApi.checkLink(url).requireResult().toDomain()
    }
```

- **DTO 변환은 `safeApiCall` 안에서 한다.** 필수 값이 빠진 응답도 그 요청의 실패가 되어 앱이 종료되지 않는다.
- **기기 저장은 `safeApiCall` 밖에서 한다.** 기기 저장의 실패가 네트워크 끊김으로 분류되지 않게 한다.
- **기기 저장의 실패는 요청의 성패를 바꿀 때만 반환한다.** 로그인 세션의 저장은 실패로 반환하고, 서버에서 받은 값을 보관하지 못한 것은 기록만 한다.
- **서버 코드는 `toError`에서만 쓴다.** 코드를 기능별 오류로 바꾸는 함수는 `data`의 `mapper` 패키지에 둔다.

### 안내 문구

서버의 오류 문구와 예외 메시지는 화면에 보여 주지 않는다. 앱이 정한 문구를 문자열 리소스에 두고, 문구를 정하는 곳에 따라 둘 중 하나를 쓴다.

| 경우 | 방법 |
| --- | --- |
| ViewModel이 여러 문구 가운데 하나를 고르거나 문구에 값을 넣는다. | 상태와 이벤트에 [`UiText`](../core/presentation/src/main/java/com/linku/core/presentation/text/UiText.kt)를 담고 화면이 `asString()`으로 바꾼다. |
| 이벤트의 종류가 곧 문구다. | 이벤트에 문구를 담지 않고 화면의 `messageRes`가 고른다. [FileScreen](../feature/file/presentation/src/main/java/com/linku/file/presentation/FileScreen.kt)이 그 예다. |

- 공통 오류의 문구는 `:core:presentation`의 `DataError.toUiText()`가 정한다. 기능별 오류의 `toUiText()`는 그 기능의 `presentation`에 두고 `else` 없는 `when`으로 쓴다.
- `UiText.DynamicString`은 서버가 화면에 보여 주려고 내려준 콘텐츠에만 쓴다. 코드에 직접 적은 문구를 넣지 않는다.

## 화면 이동

화면 이동은 Navigation 3를 쓴다. 화면은 문자열 경로가 아니라 `NavKey`를 구현한 키로 구분한다.

- **기록** — [NavigationState](../core/navigation/src/main/java/com/linku/core/navigation/NavigationState.kt)가 탭마다 스택 하나씩과, 스플래시·로그인·초대를 담는 진입 스택을 가진다. 진입 스택에 화면이 있으면 탭을 덮는다. 기록은 프로세스가 종료되어도 저장된 상태에서 복원된다.
- **규칙** — 기록은 [AppNavigator](../core/navigation/src/main/java/com/linku/core/navigation/AppNavigator.kt)만 바꾼다. 알림과 초대처럼 보던 흐름에 끼어든 이동은 떠난 탭을 남기고, 저장 성공처럼 흐름을 끝낸 이동은 자기 화면을 닫는다. 규칙은 기기 없이 [AppNavigatorTest](../core/navigation/src/test/java/com/linku/core/navigation/AppNavigatorTest.kt)로 확인한다.
- **연결** — 기능은 키와 화면을 잇는 `homeEntries` 같은 함수 하나만 공개하고 화면은 `internal`로 둔다. [AppNavHost](../app/src/main/java/com/linku/navigation/AppNavHost.kt)가 이 함수들을 불러 `NavDisplay`로 그린다. 연결 함수는 스택이 바뀔 때만 다시 실행되므로 닉네임처럼 변하는 값은 람다로 넘긴다.
- **토큰** — 초대와 소셜 가입의 키에는 토큰이 들어 있다. 키를 로그에 남기지 않고, 토큰이 든 키를 새로 만들면 `toString()`에서 뺀다.

새 화면은 다음 순서로 추가한다.

1. `:core:navigation`의 기능별 키 파일에 `@Serializable` 키를 추가한다. 인자가 있으면 `data class`, 없으면 `data object`로 만든다.
2. 기능의 `presentation`에 `internal` 화면과 ViewModel을 만든다.
3. 그 기능의 연결 함수에 `entry<키>`를 등록한다. 여는 쪽은 `navigator.navigate(키)`를 부른다.
4. 시스템 바 아이콘이 검은색이 아니면 [RouteUiPolicy](../app/src/main/java/com/linku/navigation/RouteUiPolicy.kt)에 색을 정한다.
5. 새 이동 규칙이 필요하면 `AppNavigator`에 함수를 추가하고 단위 테스트를 작성한다.

## 검색으로 보는 화면 조립과 상태 소유권

홈과 파일은 검색 기능에 의존하지 않고 같은 검색 시트를 연다. [AppNavHost](../app/src/main/java/com/linku/navigation/AppNavHost.kt)는 두 화면에 검색을 여는 `onSearchOpen` 콜백과 `SearchConnection`을 넘긴다. [SearchConnection](../app/src/main/java/com/linku/navigation/AppState.kt)은 화면 항목 안에서 `SearchViewModel`을 얻어 `AppState.searchHost`에 알린다. 같은 ViewModel로 만든 오버레이는 [AppScaffold](../app/src/main/java/com/linku/AppScaffold.kt)가 하단 바까지 덮어 그린다. 탭마다 ViewModel과 시트가 따로 있어 입력하던 검색어가 섞이지 않는다.

```kotlin
SearchOverlay(
    viewModel = searchHost.viewModel,
    onLinkClick = { userLinkuId -> appState.navigator.navigate(LinkDetailKey(userLinkuId)) },
)
```

1. **열기와 입력** — [SearchViewModel](../feature/search/presentation/src/main/java/com/linku/search/presentation/SearchViewModel.kt)이 시트를 열고 질의를 비운 뒤 이력을 조회한다. [SearchBarTopSheet](../feature/search/presentation/src/main/java/com/linku/search/presentation/SearchBarTopSheet.kt)는 편집 모드와 공백 포함 최대 20자의 원문을 갖는다. 양끝 공백을 제거한 질의는 800ms 디바운스를 거친다. 키보드 완료를 누르면 두 글자 이상인 질의를 즉시 전달한다. [SearchOverlay](../feature/search/presentation/src/main/java/com/linku/search/presentation/SearchOverlay.kt)는 `onQuerySave`를 기본값인 빈 콜백으로 둔다.
2. **결과 표시** — ViewModel은 `flatMapLatest`로 최신 질의에 맞춰 [LinkuRepository](../core/domain/src/main/java/com/linku/core/domain/repository/LinkuRepository.kt)의 결과로 전환한다. 두 글자 미만이면 빈 결과를 보낸다. 양수 `userLinkuId`와 null이 아닌 제목이 있는 항목만 남기고 `cachedIn(viewModelScope)`으로 공유한다. 시트가 페이징 결과를 수집한다.
3. **닫기와 이동** — 결과를 누르면 오버레이가 먼저 `SearchAction.OnDismiss`를 보내고 실제 `userLinkuId`를 `:app`에 넘긴다. 뒤로가기로 아래 화면까지 빠져나가지 않도록 `MainApp`은 같은 Scaffold 콘텐츠 안에서 `AppNavHost` 뒤에 `SearchBackHandler`를 등록한다. 시트는 닫힐 때 입력과 편집 모드를 비우고 키보드를 숨긴다. 닫기 콜백은 반복 호출될 수 있다.
4. **이력과 세션** — 단순 닫기는 진행 중인 이력 작업을 유지한다. 조회는 최신 응답만 반영하고 연속 삭제는 서로 취소하지 않는다. ViewModel은 이력 처리 중 발생한 `CancellationException`을 다시 던진다. [세션이 끝나면](#세션-종료) 탭의 화면 항목이 사라지면서 진행 중인 작업이 취소되고 이력도 지워진다.

**타입은 쓰는 범위에 맞춰 둔다.** 홈, 파일, 링크도 쓰는 `LinkuRepository`와 그 반환 타입인 `LinkuSearchInfo`는 `:core:domain`에 있다. 최근 검색어는 검색에서만 다루므로 [RecentSearchRepository](../feature/search/domain/src/main/java/com/linku/search/domain/repository/RecentSearchRepository.kt)와 `RecentQuery`는 `:feature:search:domain`에 있다. 검색 ViewModel이 이를 `SearchResultItem`과 `RecentSearchItem`으로 바꾸고 `SearchState`로 표시 여부와 이력 상태를 관리한다. 이 [화면 상태 타입](../feature/search/presentation/src/main/java/com/linku/search/presentation/model)은 `:feature:search:presentation`에 둔다. 스타일 객체는 `:core:design-system`에, 화면 안에서만 쓰는 임시 조합은 해당 UI에 둔다.

## 공통화할 때 지킬 경계

- 여러 기능이 같은 모양과 상호작용으로 쓰는 UI는 `:core:design-system`에 두고, 한 기능에서만 쓰면 그 기능에 둔다. 기능별 조건은 호출부가 상태와 콜백으로 넘긴다. 예를 들어 `LinkCardItem`의 본문은 `onCardClick = null`일 때만 클릭 영역이 사라진다. [AILinkuItem](../feature/mypage/presentation/src/main/java/com/linku/mypage/presentation/component/AILinkuItem.kt)이 상호작용 허용 여부와 사용자 링크 ID를 확인해 본문·더보기·삭제를 연결한다.
- 공통 UI의 종료 요청과 호출부의 상태 변경을 구분한다. [ModalWindow](../core/design-system/src/main/java/com/linku/core/designsystem/component/ModalWindow.kt)는 버튼 동작이 정상 반환한 뒤 닫기를 요청한다. [TimedCustomToastMessage](../core/design-system/src/main/java/com/linku/core/designsystem/component/CustomToastMessage.kt)는 3초 뒤 닫기를 요청한다. 두 경우 모두 호출부가 표시 상태를 갱신한다.
- 특정 화면의 조합과 생명주기는 해당 기능에 둔다. 예를 들어 [홈 마크다운](../feature/home/presentation/src/main/java/com/linku/home/presentation/component/markdown/LinkUMarkdownText.kt)과 [마이페이지 재개 처리](../feature/mypage/presentation/src/main/java/com/linku/mypage/presentation/util/OnResumeEffect.kt)는 각 기능에서 관리한다. 기능 간 공통화 과정에서 다른 기능의 ViewModel을 끌어오지 않는다.

## 현재 예외와 재검토 시점

| 현재 구조 | 유지 이유와 다음 판단 |
| --- | --- |
| [LinkCategoryOption](../feature/link/presentation/src/main/java/com/linku/link/presentation/component/LinkDetailCategoryDropdown.kt)은 `:feature:link:presentation`에서 서버 ID·이름과 `CategoryColorStyle`을 묶는다. | 이 객체를 그대로 `:core:domain`으로 옮기면 디자인 시스템과 순환이 생긴다. 데이터와 표현의 분리는 화면 상태를 다시 설계할 때 검토한다. 신규 전달 모델에 디자인 타입을 넣는 선례로 삼지 않는다. |
| 파일 화면은 카테고리별 색상을 [FileState](../feature/file/presentation/src/main/java/com/linku/file/presentation/viewmodel/state/FileState.kt)의 `personal.categoryColorMap`에 `CategoryColorStyle`로 담는다. | 화면이 관찰하는 목록 순서와 갱신 시점을 유지한다. 화면 상태를 다시 설계할 때 원본을 보관하고 표시 단계에서 변환할지 재검토한다. |
| [AppScaffold](../app/src/main/java/com/linku/AppScaffold.kt), [LinkuNavigationBar](../app/src/main/java/com/linku/component/LinkuNavigationBar.kt)와 [가운데 버튼](../app/src/main/java/com/linku/component/LinkuNavigationBarFAB.kt)은 `:app`에 있다. | [탭 항목](../app/src/main/java/com/linku/navigation/LinkuNavigationItem.kt)이 제목과 아이콘 규격을 함께 전달한다. 이 입력과 이동·복원 동작을 유지하고 독립 규격만 `:core:design-system`으로 분리했다. 탭 입력을 재설계할 때 시각 UI를 디자인 시스템으로 옮길지 재검토한다. |
| 로그인의 `LoginViewModel`, `ResetPasswordViewModel`, `SocialAuthViewModel`은 `internal`이지만 상태, 액션, 이벤트 타입은 공개되어 있다. | 모듈 밖에서 쓰지 않는다. 로그인 화면의 상태를 다시 정리할 때 함께 `internal`로 좁힌다. |
| 로그인의 `SocialAuthViewModel`은 소셜 가입 단계들이 함께 쓰지만 이름에 `Shared`가 없다. | 로그인 첫 화면은 같은 클래스의 다른 인스턴스를 혼자 쓴다. 소셜 로그인과 소셜 가입의 ViewModel을 나눌 때 가입 쪽의 이름을 바꾼다. |

## 변경 후 확인

새 화면을 연결하면 기능 모듈의 의존성과 `:app`의 화면 연결·콜백, Hilt 조립을 함께 점검한다. [검색 상태 테스트](../feature/search/presentation/src/test/java/com/linku/search/presentation/SearchViewModelTest.kt)는 요청 전환과 늦은 응답을, [시트 계측 테스트](../feature/search/presentation/src/androidTest/java/com/linku/search/presentation/SearchBarTopSheetTest.kt)는 입력과 상태 바 복원을 다룬다. [공통 카드](../core/design-system/src/androidTest/java/com/linku/core/designsystem/card/LinkCardItemTest.kt)와 [마이페이지 카드](../feature/mypage/presentation/src/androidTest/java/com/linku/mypage/presentation/component/AILinkuItemTest.kt)의 테스트는 클릭 영역과 ID 전달을 나눠 확인한다. 화면 스택, 탭 복귀, 키보드와 창 포커스는 실제 앱에서도 확인한다.
