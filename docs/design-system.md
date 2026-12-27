# LinkU 디자인 시스템 사용법

화면에서 떼어 내도 의미가 남는 색, 글꼴, 형상, 효과, 프리셋과 표현 매핑은 한 기능에서만 써도 `:core:design-system`에 둔다. 여러 기능이 함께 쓰는 UI 컴포넌트도 이 모듈에 둔다. 한 기능에서만 쓰는 UI는 [기능 모듈](architecture.md)에서 구성한다. `@Composable` 여부나 사용처 수보다 **무엇이 바뀔 때 함께 바뀌어야 하는가**가 기준이다.

## 버튼 하나를 추가할 때

| 결정 | 실제 구현 |
| --- | --- |
| 언제 다음 단계로 갈 수 있는가 | [TermsAgreementContent](../feature/login/presentation/src/main/java/com/linku/login/presentation/ui/content/TermsAgreementContent.kt)가 `state.agreeTerms && state.agreePrivacy`로 `enabled`를 정하고 `event.onNext`를 연결한다. 화면 좌우 여백도 여기서 정한다. |
| 무엇을 그리고 어떤 동작을 허용하는가 | [GradientButtonCore](../core/design-system/src/main/java/com/linku/core/designsystem/component/GradientButtonCore.kt)가 텍스트를 배치하고 같은 `enabled`를 배경 선택과 클릭 허용에 쓴다. 키보드·내비게이션 바에 따른 하단 여백까지 필요하면 [BottomGradientButton](../core/design-system/src/main/java/com/linku/core/designsystem/component/BottomGradientButton.kt)을 검토한다. |
| 정해진 상태를 어떻게 표현하는가 | [GradientButtonStyle](../core/design-system/src/main/java/com/linku/core/designsystem/component/GradientButtonStyle.kt)의 `brush(enabled, colors)`가 현재 테마의 브러시를 고른다. 모서리는 고정 `18.dp`, 세로 여백은 화면 배율을 적용한 `19.scaler`다. |

같은 기준으로 [Modifier.skeleton](../core/design-system/src/main/java/com/linku/core/designsystem/modifier/Skeleton.kt)은 그리기 도구, [SkeletonBox](../core/design-system/src/main/java/com/linku/core/designsystem/component/SkeletonBox.kt)는 공통 UI다. 어느 시점에 어떤 콘텐츠를 로딩 표시로 바꿀지는 화면이 정한다.

## 현재 테마 읽기

[ThemeProvider](../core/design-system/src/main/java/com/linku/core/designsystem/theme/ThemeProvider.kt)가 공급한 값은 Material 3의 `MaterialTheme` 확장으로 읽는다. `com.linku.core.designsystem.theme.linkuColors`와 `com.linku.core.designsystem.theme.linkuFont`를 import한다. 다음은 [하단 탭](../app/src/main/java/com/linku/component/LinkuNavigationBar.kt)에서 선택 상태, 색과 글꼴을 `NavigationBarStyle`에 넘기는 부분이다.

```kotlin
val colors = MaterialTheme.linkuColors
Text(
    text = item.title,
    style = NavigationBarStyle.label(selected, colors, MaterialTheme.linkuFont.font),
    modifier = Modifier.padding(top = 6.dp)
)
```

| 상황 | 사용할 경로 |
| --- | --- |
| 일반 Compose UI | 색과 그라데이션은 `MaterialTheme.linkuColors`, 글꼴은 `MaterialTheme.linkuFont.font`, Material 텍스트 스타일은 `MaterialTheme.typography`에서 읽는다. 별도 규격은 해당 프리셋 API를 쓴다. |
| 기존 Local 접근 | `LocalColorTheme.current`와 `LocalFontTheme.current`는 위 확장과 같은 가장 가까운 공급값을 읽는다. 정상적으로 공급받는 기존 코드는 유지할 수 있다. 접근 방식을 손볼 때 확장 API를 우선한다. |
| 기본값과 고정 규격 | `Basic`과 [Paperlogy](../core/design-system/src/main/java/com/linku/core/designsystem/theme/font/Paperlogy.kt)는 기본 공급, 명시적인 Preview·테스트, 고정할 이유가 확인된 규격에서 직접 쓴다. 일반 UI에서 직접 읽으면 상위 테마 교체를 놓친다. |
| 일반 Kotlin 함수 | 테마가 필요하면 호출부에서 색상이나 글꼴을 받는다. 환경과 무관한 매핑은 그대로 호출한다. |

중첩 `ThemeProvider`에서 생략한 인자는 기본값으로 돌아간다. 바깥 글꼴을 유지하려면 `fontScheme = MaterialTheme.linkuFont`를 넘긴다. `LocalFontTheme`만 바꾸면 Material Typography는 그대로다. [테마 테스트](../core/design-system/src/androidTest/java/com/linku/core/designsystem/theme/ThemeProviderTest.kt)에서 중첩 공급과 복원을 비교할 수 있다. 공급자는 상위 밀도를 따르고 내부 `fontScale`은 `1f`로 유지한다.

### 창과 상태 바

두 Activity는 `enableEdgeToEdge`로 상태 바와 시스템 내비게이션 바를 투명하게 두고 숨기지 않는다. 바와 키보드의 인셋은 앱의 틀이 아니라 화면이 직접 적용한다. [AppScaffold](../app/src/main/java/com/linku/AppScaffold.kt)는 하단 바의 높이만 본문에 주고 소비된 인셋으로 알리므로, 하단 바가 있는 화면에서는 하단 인셋이 0이 된다.

- **배경** — 화면의 가장 바깥에 칠해 두 바의 뒤까지 잇는다. 인셋은 배경보다 안쪽에 적용한다.
- **상단** — 상단 바나 첫 내용에 `statusBarsPadding()`과 디자인 간격을 적용한다. 간격은 시안의 위치에서 시안의 상태 바 높이 38을 뺀 값이다.
- **하단 고정 요소** — 배경 안쪽에서 `safeDrawing`의 하단 인셋을 한 번 적용한다. 키보드와 시스템 내비게이션 바 가운데 큰 값만 들어간다.
- **스크롤 목록** — `contentPadding`이나 스크롤 내용의 끝에 하단 인셋을 더해, 내용이 바 뒤로 지나가고 끝까지 스크롤하면 가려지지 않게 한다.
- **공통 컴포넌트** — 인셋을 적용하지 않는다. 버튼이나 토스트를 배치하는 화면이 적용한다.

Preview에는 시스템 바 인셋이 없으므로 시안과 비교할 때 상태 바 38dp와 시스템 내비게이션 바 60dp를 뺀 위치를 기준으로 한다.

아이콘의 밝기는 현재 경로로 정한다. 메인 화면은 [RouteUiPolicy](../app/src/main/java/com/linku/navigation/RouteUiPolicy.kt), 로그인은 [LoginApp](../feature/login/presentation/src/main/java/com/linku/login/presentation/navigation/LoginApp.kt)에서 계산하고, 창마다 한 곳에서만 [SystemBarIcons](../core/design-system/src/main/java/com/linku/core/designsystem/util/SystemBarIcons.kt)를 호출해 반영한다. 검색 시트와 비밀번호 재설정의 딤처럼 화면 안에서 잠깐 달라지는 경우에만 [LocalStatusBarDarkIcons](../core/design-system/src/main/java/com/linku/core/designsystem/util/StatusBarIconStyle.kt)를 바꾸고, 끝나면 되돌린다. 이 값은 기본값이 없어 읽기 전에 반드시 제공해야 한다. [LinkuPreview](../core/design-system/src/main/java/com/linku/core/designsystem/theme/LinkuPreview.kt)는 테마만 공급하므로 [검색 시트](../feature/search/presentation/src/main/java/com/linku/search/presentation/SearchBarTopSheet.kt)의 Preview는 이 상태를 별도로 공급한다.

## 규격으로 묶을 값과 계산 시점

같은 역할의 기존 규격을 먼저 찾는다. [폴더 메뉴](../core/design-system/src/main/java/com/linku/core/designsystem/preset/FileSheetStyle.kt)의 `FolderMenuStyle.shape`와 `popupShadow`는 폴더 선택과 [정렬 팝업](../feature/file/presentation/src/main/java/com/linku/file/presentation/ui/top/bar/component/ParentFolderSortMenu.kt)이 함께 쓴다. 메뉴 위치, 행 간격, 스크롤 보정처럼 배치에 종속된 값은 화면에 둘 수 있다. 프리셋 내부의 숫자마다 토큰을 만들 필요는 없다.

- **색과 효과** — [기본 팔레트](../core/design-system/src/main/java/com/linku/core/designsystem/theme/color/DefaultPalette.kt)의 `blue[20]`과 `blue[50]`은 지금 값이 같아도 역할이 다르다. [과거 Purple50](../core/design-system/src/main/java/com/linku/core/designsystem/Color.kt)의 `#FBEEFF`와 현재 `purple[50]`의 `#FBEFFF`도 구별한다. 색 리터럴은 테마 우회부터 확인한다. 그라데이션은 방향·좌표·색 순서·정지점·알파, 그림자는 모양·반경·이동과 합성 범위까지 비교한다.
- **글자** — 글꼴, 굵기, 크기, 줄높이, 자간과 상속을 함께 본다. `dp`, `sp`, `scaler`의 숫자가 같아도 변환 기준이 다르다. 현재 테마나 상위 스타일에 의존하는 값은 구성 중에 읽고, 캐시한다면 결과를 바꾸는 입력을 키에 포함한다.

| 기준 | 계산하는 곳과 갱신 조건 |
| --- | --- |
| 화면 전체 | [rememberFigmaDimens](../core/design-system/src/main/java/com/linku/core/designsystem/util/rememberFigmaDimens.kt)는 화면 크기(dp)가 바뀌면 `min(짧은 변 / 412, 긴 변 / 917)`을 다시 구한다. `ThemeProvider`가 이 함수를 `scaler`에 공급한다. 공급이 없으면 입력을 그대로 dp로 쓴다. `rememberFigmaDimensSeparate()`는 가로 모드에서도 실제 너비/412, 높이/917을 각 축에 적용한다. |
| 부모가 허용한 영역 | [PixelScaler](../core/design-system/src/main/java/com/linku/core/designsystem/util/PixelScaler.kt)는 `min(maxWidth / baseWidth, maxHeight / baseHeight)`를 생성할 때 계산한다. 부모 제약이나 기준 크기가 바뀌면 다시 만든다. |
| 하단 탭 아이콘 | [NavigationBarStyle.displaySize](../core/design-system/src/main/java/com/linku/core/designsystem/preset/NavigationBarStyle.kt)는 높이 `24.dp`에 원본 가로세로 비율을 곱해 너비를 구하고 양쪽에 개별 배율을 적용한다. 큐레이션은 상단 여백과 Y 위치도 보정한다. |

### 강조 단계와 실제 배치

[CurationKeywordCloud](../feature/curation/presentation/src/main/java/com/linku/curation/presentation/ui/chip/CurationKeywordCloud.kt)가 순위에 따른 단계, 슬롯과 클릭을 정한다. [KeywordChipLevel.toKeywordChipStyle()](../core/design-system/src/main/java/com/linku/core/designsystem/preset/KeywordChipStyle.kt)은 현재 색과 배율을 읽고 `LocalTextStyle.current.copy(...)`로 글꼴·자간을 상속한다. `HIGH`의 가로 여백·최소 높이·모서리는 각각 `24.scaler`, `54.scaler`, `20.scaler`다.

[KeywordChip](../feature/curation/presentation/src/main/java/com/linku/curation/presentation/ui/chip/KeywordChip.kt)은 `then(extraModifier) → background → heightIn → padding` 순으로 적용한다. 그림자 또는 투명도가 배경과 본문을 함께 감싸고, 긴 키워드는 최소 높이보다 커질 수 있다. [단계별 스타일 테스트](../core/design-system/src/androidTest/java/com/linku/core/designsystem/preset/KeywordChipStyleTest.kt)와 함께 실제 줄바꿈을 확인한다.

### 폴더 마스크와 그리기 영역

[FolderCardStyle과 FolderMaskShape](../core/design-system/src/main/java/com/linku/core/designsystem/preset/FolderCardStyle.kt)는 카드와 스켈레톤의 기준 크기를 구분한다. 마스크 윤곽은 그릴 때 실제 너비/174, 높이/116으로 두 축을 **독립적으로** 변환한다. [FolderMask](../feature/file/presentation/src/main/java/com/linku/file/presentation/ui/item/FolderMask.kt)는 그림자를 클립 밖에 두고, 안쪽에 불투명 바탕 → 뒤쪽 종이와 블러 → 전면 브러시 순으로 합성한다. 블러와 오프셋의 픽셀 값은 그리기 캐시에서 현재 밀도로 구한다. [윤곽 테스트](../core/design-system/src/androidTest/java/com/linku/core/designsystem/preset/FolderCardStyleTest.kt)는 넓고 긴 영역을 다룬다. 클리핑과 레이어 결과는 화면에서도 비교한다.

## 입력을 표현으로 매핑하기

고정 아이콘은 `com.linku.core.designsystem.R`에서 바로 참조한다. 종류나 상태에 따라 표현이 달라지면 `:core:design-system`에서 필요한 모델이나 선택 조건만 받는다. 예를 들어 [홈 감정 선택기](../feature/home/presentation/src/main/java/com/linku/home/presentation/ui/home/bar/component/EmotionIconSelector.kt)가 흐리게 보일 항목을 정하고 `if (isDimmed) emotion.grayIconPainter else emotion.iconPainter`로 그린다. [감정 아이콘](../core/design-system/src/main/java/com/linku/core/designsystem/icon/EmotionIcon.kt)은 테두리가 없는 `borderlessIconPainter`도 제공한다. [알림](../core/design-system/src/main/java/com/linku/core/designsystem/icon/AlarmIcon.kt)은 전용 이미지가 없는 `AlarmType.ALL`에 현재 테마의 흰색을 쓴다.

### 로고를 못 찾아도 호스트를 보여줄 수 있다

[도메인 매핑](../core/design-system/src/main/java/com/linku/core/designsystem/theme/domain/Domain.kt)의 두 API는 로고 표를 공유한다. 둘 다 정확한 키를 먼저 찾고, 이후에는 등록 순서대로 하위 도메인을 비교한다. 예를 들어 `m.blog.naver.com`은 먼저 등록된 `naver.com`에 대응한다. 이 규칙은 로고 선택에만 쓰고 URL 검증과 이동 정책은 기능에 둔다.

| 입력 | 기본 `domainLogoPainterOrNull` | 파일용 `fileDomainDisplayOrNull` |
| --- | --- | --- |
| `github.com/user` | 스킴이 없으면 경로까지 비교하므로 `null` | 스킴을 보완해 `github.com`과 로고를 반환 |
| `//WWW.GITHUB.COM/path` | `null` | `www.github.com`과 로고를 반환 |
| `test.tistory.com` | 등록 키 `www.tistory.com`과 맞지 않아 `null` | 로고 비교 때만 키의 `www.`를 제외하고, 표시는 `test.tistory.com` 유지 |
| `blog.naver.com` | `ic_domain_blog_naver_logo` | 해상도와 투명도가 다른 `domain_blog_naver_logo` 사용 |

기본 API는 스킴이 없는 입력만 앞뒤 공백을 제거한다. 파일 화면용 API는 먼저 앞뒤 공백을 제거하고 호스트를 소문자로 바꾼다. 파싱에 성공하면 `logoResId`가 `null`이어도 `FileDomainDisplay.host`를 표시한다. 파싱 실패 시 [링크 카드](../feature/file/presentation/src/main/java/com/linku/file/presentation/ui/item/LinkItemLayout.kt)와 [분류 시트](../feature/file/presentation/src/main/java/com/linku/file/presentation/ui/bottom/sheet/LinkCategorizationBottomSheet.kt)가 각각 자리표시자를 정한다. [기본 로고 테스트](../core/design-system/src/test/java/com/linku/core/designsystem/theme/domain/DomainLogoTest.kt)와 [파일 표시 테스트](../feature/file/presentation/src/test/java/com/linku/file/presentation/ui/theme/DomainTest.kt)를 함께 확인한다.

### 카테고리 이름, 색상 순서와 ID

- [toCategoryColorStyleMap()](../core/design-system/src/main/java/com/linku/core/designsystem/category/toCategoryColorStyleMap.kt)은 `categoryName`을 그대로 키로 쓰고 서버의 `colorCode4`부터 `colorCode1`까지를 역순으로 읽어 `color1`부터 `color4`까지 채운다. 중복 이름은 첫 위치에 마지막 값이 남는다. [변환 테스트](../core/design-system/src/androidTest/java/com/linku/core/designsystem/category/CategoryColorStyleMapTest.kt)처럼 잘못된 색은 뒤에 같은 이름이 와도 예외를 전파한다. [linkGraph](../feature/link/presentation/src/main/java/com/linku/link/presentation/navigation/LinkGraph.kt)는 변환 실패 시 빈 맵과 `CategoryColorStyle.DEFAULT`를 사용하고 원래 카테고리 ID를 유지한다.
- [CategoryType.fixedColorStyle](../core/design-system/src/main/java/com/linku/core/designsystem/category/CategoryStyle.kt)은 `ordinal`로 [고정 스타일 목록](../core/design-system/src/main/java/com/linku/core/designsystem/theme/color/CategoryColorStyle.kt)을 찾는다. [16개 대표색 테스트](../core/design-system/src/test/java/com/linku/core/designsystem/category/CategoryStyleTest.kt)는 `color4`와 `CategoryType.colorCode`의 순서와 값을 비교한다. 매칭이 없으면 공유 링크는 기본 스타일, [AI 링크 메뉴](../feature/mypage/presentation/src/main/java/com/linku/mypage/presentation/screen/AILinkuListScreen.kt)는 회색 점을 쓴다.
- [파일 색상 변경](../feature/file/presentation/src/main/java/com/linku/file/presentation/FileViewModel.kt)의 카테고리 ID는 [FileState](../feature/file/presentation/src/main/java/com/linku/file/presentation/viewmodel/state/FileState.kt)의 `personal.categoryColorMap`에서 이름 키의 위치에 1을 더한 값이다. [색상 선택기](../feature/file/presentation/src/main/java/com/linku/file/presentation/ui/bottom/sheet/CategoryEditBottomSheet.kt)는 선택 인덱스에 1을 더해 **색상 ID**를 넘긴다. 맵을 정렬하거나 두 ID와 `ordinal`을 서로 바꾸면 저장 대상이 달라질 수 있다.

## 자산을 추가하거나 통합할 때

일반 UI의 아이콘·이미지·폰트·디자인 색상은 [디자인 시스템 리소스](../core/design-system/src/main/res)에 둔다. 문구와 접근성 설명은 의미를 정하는 쪽에 둔다. 공통 컴포넌트가 고정으로 쓰는 문구는 컴포넌트와 함께 두고, 화면마다 달라지는 문구는 기능에서 넘긴다. `LinkCardItem`이 Coil 2의 `AsyncImage`를 쓰므로 이 모듈이 Coil 2를 직접 선언한다. Coil 3은 이를 사용하는 기능에서 선언한다. 예를 들어 [카드의 더보기·삭제](../core/design-system/src/main/res/values/strings.xml)는 카드 컴포넌트와 함께 디자인 시스템, [검색 결과와 재시도](../feature/search/presentation/src/main/res/values/strings.xml)는 검색 기능이 소유한다.

앱 이름과 런처, [Manifest의 알림 아이콘](../app/src/main/AndroidManifest.xml), [FCM 서비스](../app/src/main/java/com/linku/LinkUFireBaseMessageService.kt)의 `img_noti_ex_2`·`ic_logo`, 백업·네트워크 설정은 앱에 둔다. Window 테마와 변형 전용 자산은 해당 앱·기능 모듈이나 소스 세트에서 관리한다. 일반 UI와 시스템 양쪽에서 쓰려면 고정 이름, 변경 주기와 의존 비용부터 확인한다.

### 기존 자산의 대표 이름과 충돌

다음 순서는 **통합과 충돌 해결**에 적용한다. 새 파일마다 모듈 접미사를 붙이는 규칙은 없다.

1. 타입·한정자·변형·외부 계약을 먼저 구분한다. 밀도별 대체 파일처럼 이름을 공유해야 하는 구성을 유지한다. 내용, 의미, 변경 목적이 같고 기존 출력을 보존할 수 있을 때만 합친다. 예를 들어 `ic_interest_career`와 `ic_purpose_work`는 같은 그림이어도 관심사와 저장 목적이 따로 바뀔 수 있다.
2. 같은 자산의 이름이 여럿이고 기존 디자인 시스템 이름이 하나면 그 이름을 우선한다. 예를 들어 `domain_google_logo`는 `ic_domain_google_logo`로 합쳤다. 후보가 없거나 여럿이면 시스템·외부 고정 이름, 정확한 의미, 실제 참조 변경 범위, 기존 자산군 형식 순으로 고른다. 대표 이름은 파일 내용이나 병합 우선순위를 결정하지 않는다.
3. 통합 후 충돌이 없으면 `ic_joy`처럼 이름을 유지한다. 독립 자산 사이에 충돌이 남으면 **모든 대상**에 `{기존명 또는 대표명}_{원본1}_{원본2}_…_{사용처명}`을 적용한다. 기존 접두어를 살려 영문 소문자와 밑줄을 쓴다. 별칭까지 거슬러 올라가 통합 직전 파일을 직접 보유한 모든 모듈을 중복 없이 영문 오름차순으로 잇는다. 원본이 하나면 해당 모듈명만 쓴다. 기존 보유자였던 `design`은 포함하고 단순 이동 목적지와 소비자는 제외한다. 이후 사용처가 늘어도 출처는 고정한다.
4. 목적은 실제 화면·동작을 쓰고 여러 곳이 공유하면 공통 목적을 쓴다. 출처·목적이 불명확하거나 외부 고정 이름과 충돌하면 근거를 확보할 때까지 보존한다. 일부 원본을 생략하거나 임의 번호를 붙이지 않는다.

### 더보기 아이콘으로 병합 확인하기

기존 `ic_more`는 [흰색 3×18dp](../core/design-system/src/main/res/drawable/ic_more_app_home_link_common_menu.xml)를 보유한 `app_home_link`와 [회색 3×17dp](../core/design-system/src/main/res/drawable/ic_more_design_mypage_common_menu.xml)를 보유한 `design_mypage`로 나뉜다. 두 이름에 공통 목적 `common_menu`를 붙였다.

[LinkCardItem](../core/design-system/src/main/java/com/linku/core/designsystem/card/LinkCardItem.kt)은 흰색 아이콘인 `ic_more_app_home_link_common_menu`를 요청한다.

1. **소스** — 이전 이름과 별칭을 Kotlin, XML, Manifest, 테스트에서 추적한다. `android.nonTransitiveRClass=true`에서 어떤 모듈의 `R`을 import했는지만으로 최종 그림을 알 수 없다.
2. **패키지** — 앱의 변형별 병합 Manifest, AAPT2 리소스 표와 최종 참조 파일을 대조한다. [앱](../app/src/main/res/values/themes.xml)과 [파일](../feature/file/presentation/src/main/res/values/themes.xml)의 `Theme.LinkU_Android`는 부모가 다르므로 병합 결과가 앱의 테마인지 확인한다. [release 축소](../app/build.gradle.kts) 후 필요한 자산이 남는지도 별도로 본다.
3. **실제 화면** — 같은 상태와 창 크기·밀도·테마에서 크기, tint, 투명도, 글자 폭과 줄바꿈, 이미지 실패 시 기본 표현을 비교한다. 파일 해시나 XML 구조가 일치해도 호출부에서 달라질 수 있다.

과거 구현은 사용처가 적거나 Preview 전용이라는 이유만으로 삭제하지 않는다. [글꼴 테스트](../core/design-system/src/androidTest/java/com/linku/core/designsystem/theme/font/FontSchemeTest.kt)가 다루는 Paperlogy의 숫자 이름 파일(1.000)과 기본 굵기 이름 파일(1.001)은 지원 문자와 글자 폭이 달라 함께 보존한다. [기존 TopBar](../core/design-system/src/main/java/com/linku/core/designsystem/top/bar/TopBar.kt)는 고정 서체가 있는 과거 시안이다. 새 화면에서는 기능별 상단 바를 사용한다. 소스 보존과 모든 자산을 배포본에 강제 포함하는 결정은 별개다.
