# LinkU Android 모듈과 화면 조립

새 화면은 해당 하위 기능에서 시작한다. 다른 기능으로 이동하거나 여러 화면 위에 UI를 띄워야 하면 `:shell`에서 연결한다. 화면을 구성하는 규격과 자산의 위치는 [디자인 시스템](design-system.md)에서 찾을 수 있다.

## Gradle 의존 방향

[모듈 목록](../settings.gradle.kts)과 빌드 파일에 **직접 선언한 프로젝트 의존**을 표시했다. 화살표는 사용하는 쪽에서 제공하는 쪽으로 향한다. 표시가 없는 선은 `implementation`이다. 하위 기능 8개는 한 노드로 묶었다.

```mermaid
flowchart TD
    app[":app"] --> shell[":shell"]
    app --> data[":data"]
    app --> core[":core"]
    data --> core
    shell --> screens[":feature:* 하위 기능 8개"]
    shell --> shared[":feature"]
    shell --> design[":design"]
    shell --> core
    screens --> shared
    shared -->|api| design
    shared -->|api| core
    design -->|api| core
    core -->|api| nav[":core:navigation"]
```

독립 실행 앱은 그림에서 생략했다. `:test:login`, `:test:home`, `:test:file`, `:test:curation`, `:test:mypage`는 [파일 앱](../test/file/build.gradle.kts)처럼 각각 대응하는 하위 기능과 `:core`, `:design`, `:data`를 직접 사용한다. 통합 앱과 호스트가 달라 창 설정과 리소스 병합 결과도 따로 확인한다.

| 변경할 내용 | 소유 모듈과 진입점 |
| --- | --- |
| 앱 패키징, Hilt 조립, 푸시 수신 | [`:app`](../app/build.gradle.kts)에 [MainApplication](../app/src/main/java/com/linku/MainApplication.kt)과 메시지 수신 서비스가 있다. |
| 메인 창, 탭과 화면 전환, 오버레이 | [`:shell`](../shell/build.gradle.kts)의 [MainActivity](../shell/src/main/java/com/linku/MainActivity.kt)가 테마를 공급한다. [MainApp](../shell/src/main/java/com/linku/MainApp.kt)이 전역 상태, 화면 틀, 그래프와 효과를 연결한다. |
| 화면, 기능 상태, 사용자 동작 | `:feature:login`, `:feature:home`, `:feature:file`, `:feature:curation`, `:feature:link`, `:feature:search`, `:feature:mypage`, `:feature:splash`. 해당 기능에 전용 UI와 이벤트를 둔다. |
| 공통 UI | [`:feature` 본체](../feature/build.gradle.kts)는 자체 `src/main`을 가진 Android Library다. [기본 버튼](../feature/src/main/java/com/linku/feature/component/GradientButtonCore.kt)과 [링크 카드](../feature/src/main/java/com/linku/feature/card/LinkCardItem.kt)처럼 일반 UI와 제품 공통 UI를 모두 제공한다. |
| 표현 규격과 매핑 | [`:design`](../design/build.gradle.kts)이 현재 테마, 스타일, 자산, 그리기 도구 및 이미 정해진 입력에 대응하는 표현을 제공한다. |
| 데이터와 전달 계약 | [`:core`](../core/build.gradle.kts)가 도메인 모델, 저장소 인터페이스, 구성 요소 사이의 전달 모델을 소유한다. `:core:navigation`의 [AppNavigator](../core/navigation/src/main/java/com/linku/core/navigation/AppNavigator.kt)는 이동 요청을 정의하고 셸의 [AppNavigatorImpl](../shell/src/main/java/com/linku/navigation/AppNavigatorImpl.kt)이 실행한다. |
| 저장소 구현 | [`:data`](../data/build.gradle.kts)가 `:core`의 저장소 계약을 구현하고 [Hilt 바인딩](../data/src/main/java/com/linku/data/di/repository/LinkuRepositoryModule.kt)을 제공한다. |

### 공개 범위를 이렇게 나눈 이유

하위 기능의 내부 프로젝트 의존은 [검색 모듈](../feature/search/build.gradle.kts)처럼 `implementation(project(":feature"))` 하나다. 본체가 `:core`와 `:design`을 각각 `api`로 공개하므로 하위 기능에서 두 모듈의 공개 타입을 바로 쓸 수 있다. Android 네임스페이스는 본체가 `com.linku.feature`, 검색이 `com.linku.search`다. 하위 기능끼리 참조하거나 본체에서 하위 기능을 가져오지 않는다.

예전 `:core:ui`는 모델과 디자인 자산을 연결했다. [Interest.iconPainter](../design/src/main/java/com/linku/design/icon/InterestIcon.kt), [Purpose.iconPainter](../design/src/main/java/com/linku/design/icon/PurposeIcon.kt), [toCategoryColorStyleMap](../design/src/main/java/com/linku/design/category/toCategoryColorStyleMap.kt)을 자산과 같은 `:design`으로 옮겨 매핑을 찾을 곳을 하나로 만들고 중간 모듈을 제거했다.

이 확장 API의 수신자에 `Interest`, `Purpose`, `List<CategoryColorList>`가 드러나므로 `:design`도 `:core`를 `api`로 공개한다. `:core:navigation`까지 전이되어도 디자인 코드는 표현에 필요한 모델만 읽는다. Repository·UseCase 호출, 유효성 판단, 제품 상태 관리와 이동은 기능과 호스트에서 처리한다. `:core`에서 `:design`이나 `:feature`를 참조하거나, `:design`에서 기능이나 셸을 참조하면 이 방향이 깨진다.

### 호스트를 조립할 때 확인할 의존성

Kotlin의 import 외에 XML의 부모 테마와 실행 시 불러오는 이미지 로더도 확인한다.

- **창 테마** — [셸](../shell/src/main/res/values/themes.xml)과 [로그인](../feature/login/src/main/res/values/themes_auth.xml)의 XML 테마가 `Theme.Material3.Light.NoActionBar`를 상속한다. 두 모듈은 Compose Material 3과 별도로 이 부모 테마를 제공하는 `implementation(libs.material)`을 선언한다.
- **공통 카드와 검색** — `LinkCardItem`과 `SearchBarTopSheet`는 Coil 2의 `coil.compose.AsyncImage`를 쓴다. `:feature`와 `:feature:search`가 각각 `implementation(libs.coil.compose)`을 선언한다.
- **Coil 3 이미지** — [파일](../feature/file/build.gradle.kts)·[큐레이션](../feature/curation/build.gradle.kts)·[링크](../feature/link/build.gradle.kts)는 Coil 3의 Compose API를 사용하고 SVG 디코더를 `runtimeOnly(libs.coil.svg)`로 공급한다. 링크와 [셸](../shell/build.gradle.kts)은 각각 `runtimeOnly(libs.coil.network.okhttp)`를 선언한다. 셸이 직접 선언한 이유는 파일과 큐레이션의 네트워크 이미지 요청이 링크 기능에 의존하지 않게 하기 위해서다. `:test:file`과 [`:test:curation`](../test/curation/build.gradle.kts)은 셸과 링크를 포함하지 않으므로 네트워크 이미지 로딩과 실패 시 표시를 각 호스트에서 따로 확인한다.
- **Paging** — 검색에서는 `:core`가 `Flow<PagingData<LinkuSearchInfo>>` 반환 계약을 정의하고 [`:data`의 저장소](../data/src/main/java/com/linku/data/implementation/repository/LinkuRepositoryImpl.kt)가 `Pager`를 만든다. `collectAsLazyPagingItems()`로 결과를 수집하는 [검색 기능](../feature/search/build.gradle.kts)이 Paging Runtime과 Paging Compose를 직접 선언한다. `:design`은 Paging과 Coil을 직접 선언하지 않는다.

## 검색으로 보는 화면 조립과 상태 소유권

홈과 파일은 검색 모듈에 직접 의존하지 않고 같은 검색 시트를 연다. 실행 시 셸이 [공유 ViewModel](../shell/src/main/java/com/linku/AppViewModels.kt)을 준비하고 [AppNavHost](../shell/src/main/java/com/linku/navigation/AppNavHost.kt)가 두 그래프에 `onSearchOpen = searchViewModel::openSearch`를 넘긴다. [AppShell](../shell/src/main/java/com/linku/navigation/AppShell.kt)은 같은 ViewModel로 하단 바까지 덮는 오버레이를 한 곳에서 조립한다.

```kotlin
SearchOverlay(
    viewModel = searchViewModel,
    onLinkClick = appState::navigateToLinkDetail,
)
```

1. **열기와 입력** — [SearchViewModel](../feature/search/src/main/java/com/linku/search/SearchViewModel.kt)이 시트를 열고 질의를 비운 뒤 이력을 조회한다. [SearchBarTopSheet](../feature/search/src/main/java/com/linku/search/SearchBarTopSheet.kt)는 편집 모드와 공백 포함 최대 20자의 원문을 갖는다. 양끝 공백을 제거한 질의는 800ms 디바운스를 거친다. 키보드 완료를 누르면 두 글자 이상인 질의를 즉시 전달한다. [SearchOverlay](../feature/search/src/main/java/com/linku/search/SearchOverlay.kt)는 `onQuerySave`를 기본값인 빈 콜백으로 둔다.
2. **결과 표시** — ViewModel은 `flatMapLatest`로 최신 질의에 맞춰 [LinkuRepository](../core/src/main/java/com/linku/core/repository/LinkuRepository.kt)의 결과로 전환한다. 두 글자 미만이면 빈 결과를 보낸다. 양수 `userLinkuId`와 null이 아닌 제목이 있는 항목만 남기고 `cachedIn(viewModelScope)`으로 공유한다. 시트가 페이징 결과를 수집한다.
3. **닫기와 이동** — 결과를 누르면 오버레이가 먼저 `dismissSearch()`를 호출하고 실제 `userLinkuId`를 셸에 넘긴다. 뒤로가기로 아래 화면까지 빠져나가지 않도록 `MainApp`은 같은 Scaffold 콘텐츠 안에서 `AppNavHost` 뒤에 `SearchBackHandler`를 등록한다. 시트는 닫힐 때 입력과 편집 모드를 비우고 키보드를 숨긴다. 닫기 콜백은 반복 호출될 수 있다.
4. **이력과 세션** — 단순 닫기는 진행 중인 이력 작업을 유지한다. 조회는 최신 응답만 반영하고 연속 삭제는 서로 취소하지 않는다. ViewModel은 이력 처리 중 발생한 `CancellationException`을 다시 던진다. [로그아웃·탈퇴 처리](../shell/src/main/java/com/linku/navigation/LogoutNavigation.kt)에서 호출하는 `searchViewModel.reset()`은 세대를 바꾼 뒤 작업을 취소해 이전 응답과 종료 처리가 새 상태를 덮지 않게 한다. [세션 만료에 따른 이동](../shell/src/main/java/com/linku/navigation/AppEffects.kt)은 별도 경로다.

**타입을 선언하는 곳과 값을 갱신하는 곳을 구분한다.** 한 기능에서만 쓰더라도 구성 요소 사이의 데이터와 상태 전달 타입은 `:core`에 둔다. [검색 모델](../core/src/main/java/com/linku/core/model/search)에서 `LinkuSearchInfo`와 `RecentQuery`는 저장소의 도메인 계약이다. 검색 ViewModel이 이를 `ui` 패키지의 `SearchResultItem`과 `RecentSearchItem`으로 바꾸고 `ui.state`의 `SearchBarUiState`로 이력 상태를 관리한다. 스타일 객체는 `:design`에, 화면 안에서만 쓰는 임시 조합은 해당 UI에 둔다.

## 공통화할 때 지킬 경계

- 한 곳에서 쓰더라도 다른 화면이 같은 모양과 상호작용을 그대로 쓸 구체적인 이유가 있으면 본체에 둔다. 기능별 조건은 호출부가 상태와 콜백으로 넘긴다. 예를 들어 `LinkCardItem`의 본문은 `onCardClick = null`일 때만 클릭 영역이 사라진다. [AILinkuItem](../feature/mypage/src/main/java/com/linku/mypage/component/AILinkuItem.kt)이 상호작용 허용 여부와 사용자 링크 ID를 확인해 본문·더보기·삭제를 연결한다.
- 공통 UI의 종료 요청과 호출부의 상태 변경을 구분한다. [ModalWindow](../feature/src/main/java/com/linku/feature/component/ModalWindow.kt)는 버튼 동작이 정상 반환한 뒤 닫기를 요청한다. [TimedCustomToastMessage](../feature/src/main/java/com/linku/feature/component/CustomToastMessage.kt)는 3초 뒤 닫기를 요청한다. 두 경우 모두 호출부가 표시 상태를 갱신한다.
- 특정 화면의 조합과 생명주기는 해당 기능에 둔다. 예를 들어 [홈 마크다운](../feature/home/src/main/java/com/linku/home/component/markdown/LinkUMarkdownText.kt)과 [마이페이지 재개 처리](../feature/mypage/src/main/java/com/linku/mypage/util/OnResumeEffect.kt)는 각 기능에서 관리한다. 기능 간 공통화 과정에서 형제 모듈의 ViewModel을 끌어오지 않는다.

## 현재 예외와 재검토 시점

| 현재 구조 | 유지 이유와 다음 판단 |
| --- | --- |
| [LinkCategoryOption](../feature/link/src/main/java/com/linku/link/component/LinkDetailCategoryDropdown.kt)은 `:feature:link`에서 서버 ID·이름과 `CategoryColorStyle`을 묶는다. | 이 객체를 그대로 옮기면 `:core → :design → :core` 순환이 생긴다. 도메인 분리 시 데이터와 표현의 분리를 검토한다. 신규 전달 모델에 디자인 타입을 넣는 선례로 삼지 않는다. |
| [HomeViewModel](../feature/home/src/main/java/com/linku/home/HomeViewModel.kt)과 [FileViewModel](../feature/file/src/main/java/com/linku/file/FileViewModel.kt)은 `StateFlow<Map<String, CategoryColorStyle>>`을 노출한다. | 화면이 관찰하는 목록 순서와 갱신 시점을 유지한다. 도메인 분리 시 원본을 보관하고 표시 단계에서 변환할지 재검토한다. |
| [MainScreen](../shell/src/main/java/com/linku/MainScreen.kt), [LinkuNavigationBar](../shell/src/main/java/com/linku/component/LinkuNavigationBar.kt)와 [가운데 버튼](../shell/src/main/java/com/linku/component/LinkuNavigationBarFAB.kt)은 셸에 남아 있다. | [탭 항목](../shell/src/main/java/com/linku/navigation/LinkuNavigationItem.kt)이 제목과 아이콘 규격을 함께 전달한다. 이 입력과 이동·복원 동작을 유지하고 독립 규격만 `:design`으로 분리했다. 탭 입력을 재설계할 때 시각 UI를 기능 계층으로 옮기고 셸은 창, Scaffold·NavHost, 조립과 정책을 맡는 것이 목표다. |

장기적으로 도메인 모델을 별도 모듈로 분리하면 `:design → :domain`을 목표로 한다. 현재 `:domain` 모듈은 없다. 모델 분리나 공개 시그니처 변경 시 소비자의 컴파일에 필요한 타입과 재컴파일 범위를 확인해 `api` 유지 여부를 다시 판단한다.

## 변경 후 확인

새 화면을 연결하면 하위 기능의 직접 의존, 셸의 그래프·콜백과 앱의 Hilt 조립을 함께 점검한다. [검색 상태 테스트](../feature/search/src/test/java/com/linku/search/SearchViewModelTest.kt)는 요청 전환과 늦은 응답을, [시트 계측 테스트](../feature/search/src/androidTest/java/com/linku/search/SearchBarTopSheetTest.kt)는 입력과 상태 바 복원을 다룬다. [공통 카드](../feature/src/androidTest/java/com/linku/feature/card/LinkCardItemTest.kt)와 [마이페이지 카드](../feature/mypage/src/androidTest/java/com/linku/mypage/component/AILinkuItemTest.kt)의 테스트는 클릭 영역과 ID 전달을 나눠 확인한다. 화면 스택, 탭 복귀, 키보드와 창 포커스는 실제 호스트에서도 확인한다.
