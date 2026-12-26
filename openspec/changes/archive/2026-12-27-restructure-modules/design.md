# Design

## Context

배경은 proposal.md의 Why를 참고한다. 접근 방식에 영향을 주는 현재 상태는 다음과 같다.

- `:core`가 `:core:navigation`을, `:design`과 `:feature` 본체가 `:core`를 `api`로 공개한다. 기능 모듈은 `:feature` 하나만 선언하고 나머지 타입을 전이 의존으로 쓴다.
- 저장소 11개 중 Curation, Folder, Invitation, RecentSearch만 한 기능에서 쓴다.
- `ServerApi`가 API 인터페이스 7개를 상속하고, 저장소 6개가 이 타입을 주입받는다.
- 여러 기능이 쓰는 `UserRepositoryImpl`이 큐레이션 캐시 DAO를 직접 주입받는다.
- `:core`에는 `Log`, `Context`, `PatternsCompat`, 문자열 리소스처럼 순수 Kotlin 모듈에 둘 수 없는 코드가 있다.
- 배포 설정(서명, 버전, 서버 주소 검증)은 루트 `build.gradle.kts`가 `rootProject.extra`로 각 모듈에 제공한다.

## Goals / Non-Goals

**Goals:**

- 의존 방향을 모듈 경계로 강제한다.
- 이동, 이름 변경, 로그 교체를 따로 리뷰할 수 있게 한다.
- 이어질 MVI와 Navigation 3 작업이 새 구조 위에서 바로 시작할 수 있게 한다.

**Non-Goals:**

- ViewModel과 화면의 내부 구조를 개선하지 않는다. 옮기는 데 필요한 만큼만 고친다.
- 의존 규칙을 검사하는 전용 Gradle 작업이나 린트 규칙을 만들지 않는다.

## Decisions

### 1. 모듈 구성

```text
:app
  +--> :feature:<기능>:presentation --> :feature:<기능>:domain --> :core:domain
  |        +--> :core:presentation, :core:design-system, :core:navigation
  +--> :feature:<기능>:data --------> :feature:<기능>:domain
           +--> :core:data, :core:database
```

| 기능 | presentation | domain | data |
|---|:---:|:---:|:---:|
| login, mypage, link, splash | O | O | |
| file, curation, search | O | O | O |
| home | O | | |

기능마다 세 모듈을 모두 만드는 방안은 빈 모듈 6개가 생겨 택하지 않았다. 컨벤션 플러그인이 있으면 나중에 추가하는 비용이 작다.

`:core:navigation`은 스킬의 기본 구조에 없지만 Navigation 3 작업에서 다시 설계할 대상이라 그대로 둔다. 전이 의존이 사라지므로 `presentation` 모듈이 직접 선언한다.

### 2. 코드 배치

| 옮길 곳 | 코드 |
|---|---|
| `:core:domain` | Auth, User, Alarm, Linku, Category, AIArticle 저장소 인터페이스, `AuthPreference`, `NotificationPreference`, 공유 모델, 공통 오류 타입, 분석 계약, `FirstPushAlarmAllowedUseCase`, `ReRegisterFcmTokenUseCase` |
| `:core:data` | 위 인터페이스의 구현체, 네트워크 구성, `TokenAuthenticator`, `safeApiCall`, 공유 API와 DTO, 직렬화 변환기, 분석 로거 구현 |
| `:core:database` | `LinkuDatabase`, 엔티티, DAO, DB 제공 모듈, 스키마 파일 |
| `:core:presentation` | URL 검사, 이미지 주소 보정, 마케팅 약관 문자열 |
| `:core:design-system` | 기존 `:design` 전체와 `:feature` 본체의 공통 UI 14개, 관련 문자열과 테스트 |
| `:feature:login:domain` | 로그인, 회원가입, 인증, 계정 복구 UseCase 12개 |
| `:feature:curation:*` | 큐레이션 저장소와 모델, UseCase 5개, `CurationApi`와 DTO, 저장소 구현, 시계 제공 |
| `:feature:file:*` | Folder와 Invitation 저장소, UseCase 2개, `FolderApi`, `InvitationApi`, 폴더 페이징, `FolderSortPreference` |
| `:feature:search:*` | RecentSearch 저장소와 모델, `SearchHistoryApi`와 구현 |
| `:feature:mypage:domain` | `LogoutUseCase`, `GetAiArticleLinksUseCase` |
| `:feature:link:domain` | `CheckLinkUseCase` |
| `:feature:splash:domain` | `AutoLoginUseCase`, `AutoLoginState` |
| `:feature:mypage:presentation` | `PermissionChecker`와 제공 함수 |
| `:app` | 기존 `:shell`, `ApplicationScope`와 제공 함수 |

- 표에 없는 모델은 사용처로 정한다. 한 기능의 화면에서만 쓰는 상태 타입(`SearchBarUiState`, `AIArticleUiState`, `SignUpState` 등)은 그 기능의 `presentation`에 둔다. `:core:domain`에 남는 타입이 참조하는 모델은 `:core:domain`에 둔다.
- `AuthApi`는 토큰 재발급에, `AuthRepository`는 마이페이지의 닉네임 확인에도 쓰이므로 `:core`에 둔다. 토큰 재발급 API를 분리하면 로그인 기능으로 옮길 수 있지만, 이번에는 이동만 한다.
- `UserRepositoryImpl`과 `CurationRepositoryImpl`은 둘 다 `:core:database`에 의존한다. 이로써 `:core:data`가 큐레이션 기능에 의존하지 않는다.
- 디자인 시스템의 도메인 매핑(감정, 관심사, 목적, 알림, 카테고리, 로그인 수단)은 `:core:domain` 모델을 공개 시그니처에 쓰므로 `api` 의존을 유지한다.

### 3. 공통 UI를 디자인 시스템에 모은다

`LinkCardItem`처럼 제품 의미가 있는 컴포넌트를 `:core:presentation`에 나누는 방안도 있었지만, 공통 컴포넌트를 찾을 곳을 하나로 두기로 했다. 그 결과 `:core:design-system`이 Coil 2와 링크 카드 문구를 갖는다. `docs/`의 "디자인 모듈은 Coil을 직접 선언하지 않는다"와 문구 소유 규칙을 함께 고친다.

### 4. 순수 Kotlin 도메인

- `domain` 모듈은 Kotlin JVM 플러그인을 쓴다. 의존성은 코루틴, `javax.inject`, 필요한 모듈의 `paging-common`으로 제한한다.
- 저장소 계약의 `Flow<PagingData<T>>`는 유지한다. 페이징 타입을 도메인에서 없애면 동작과 ViewModel까지 바뀌므로 범위를 벗어난다.
- `UseCaseModule`은 지운다. 제공하던 UseCase 6개에 이미 `@Inject` 생성자가 있어 Hilt가 직접 만들 수 있다.
- UseCase의 로그 4개 중 3개를 지운다. 자동 로그인 실패는 `AutoLoginState.Failed`가 원인을 담도록 바꾸고 `SplashViewModel`에서 기록한다. 로그 4개를 위해 도메인에 로거 인터페이스를 두지 않는다.
- 도메인을 Android 라이브러리로 두는 방안은 UI나 플랫폼 코드가 다시 섞여도 막을 수 없어 택하지 않았다.

### 5. `ServerApi`를 없앤다

각 API 인터페이스를 인증 Retrofit으로 따로 만들고 저장소에는 필요한 것만 주입한다. `FolderRepositoryImpl`은 링크 삭제와 폴더 변경에 `LinkuApi`도 쓰므로 `FolderApi`와 `LinkuApi`를 함께 받는다. `ServerApi`를 수신자로 쓰는 `ServerApiExt.kt`의 확장 함수는 쓰는 곳이 없어 함께 지운다.

### 6. `:shell`을 `:app`에 합친다

`:shell`을 쓰는 모듈은 `:app`뿐이고, 분리 때문에 `AppConfig`로 빌드 설정을 넘겨야 했다. 합치면 `:app`의 화면 조립 코드가 데이터 구현체를 참조해도 컴파일러가 막지 못한다. 기능 모듈에서는 차단이 유지되므로 영향이 앱 조립 코드에 한정된다고 보고 받아들인다.

### 7. 컨벤션 플러그인

`:build-logic` 포함 빌드에 다음 플러그인을 둔다.

| 플러그인 | 맡는 설정 |
|---|---|
| `linku.android.application` | 앱 공통 SDK, Java, Kotlin 설정, Timber |
| `linku.android.library` | 라이브러리 공통 SDK, Java, Kotlin 설정, Timber |
| `linku.android.compose` | Compose 컴파일러와 공통 의존성 |
| `linku.android.hilt` | Hilt와 KSP |
| `linku.android.feature` | 위 라이브러리, Compose, Hilt 설정과 `presentation` 공통 의존성 |
| `linku.jvm.domain` | Kotlin JVM, 코루틴, `javax.inject`, 단위 테스트 |

Room처럼 한 모듈만 쓰는 설정은 해당 빌드 파일에 둔다. 서명, 버전, 서버 주소 검증은 배포에 직접 영향을 주므로 루트 스크립트에 그대로 두고, 이를 쓰는 모듈만 바꾼다. AGP의 내장 Kotlin을 쓰므로 Android 모듈에 Kotlin Android 플러그인을 따로 적용하지 않는다.

### 8. Timber

- `MainApplication`에서 디버그 빌드일 때만 `DebugTree`를 등록한다. 릴리스에는 등록된 대상이 없어 출력되지 않는다.
- 기존 태그는 `Timber.tag()`로 유지한다. 예외는 메시지에 합치지 않고 첫 인자로 넘긴다.
- 토큰, 이메일, 인증 코드, 닉네임을 출력하는 로그는 옮기지 않고 지운다. 비밀번호와 요청 본문을 출력하는 로그가 있으면 같은 기준으로 처리한다.
- OkHttp 로깅 인터셉터는 이미 디버그에서만 본문을 출력하므로 출력 수단만 Timber로 바꾼다.
- `LinkuLog`만 바꾸는 방안은 직접 호출한 약 440곳이 릴리스에 계속 출력되어 택하지 않았다.

### 9. 패키지 이름

| 모듈 | 패키지와 네임스페이스 |
|---|---|
| `:app` | `com.linku` |
| `:core:design-system` | `com.linku.core.designsystem` |
| 그 밖의 `:core:<이름>` | `com.linku.core.<이름>` |
| `:feature:<기능>:<레이어>` | `com.linku.<기능>.<레이어>` |

네임스페이스는 모듈마다 달라야 하므로 이동 커밋에서 최종 값으로 정하고, 그에 따른 `R`과 `BuildConfig` import만 함께 고친다. Kotlin 패키지 선언과 나머지 import는 이름 변경 커밋에서 바꾼다.

### 10. 테스트

- 기존 테스트는 대상 코드가 있는 모듈로 옮긴다. 여러 UseCase를 한 파일에서 검사하는 테스트는 대상 모듈별로 나눈다.
- `AuthFakes`의 대역은 로그인과 큐레이션 등 여러 도메인 테스트가 함께 쓰므로 `:core:domain`의 테스트 픽스처로 둔다.
- 삭제하는 `FileDrawableTest`는 `:test:file`이 스스로 바꾼 아이콘 별칭만 검사하므로, 본 앱의 검증 범위는 줄지 않는다.

## Risks / Trade-offs

- [이동과 이름 변경이 거의 모든 파일에 걸쳐 회귀 원인을 찾기 어렵다] → 빌드 설정, 로그 교체, 이동, 이름 변경을 다른 커밋으로 나누고, 각 커밋이 하나의 이유로만 파일을 바꾸게 한다. 코드를 바꾸는 단계가 끝날 때마다 컴파일을 확인해 깨진 단계를 바로 찾는다.
- [`paging-common`의 순수 Kotlin 버전이 해석되지 않을 수 있다] → 다른 코드를 옮기기 전에 `:core:domain`에 의존성을 먼저 추가한다. 해석되지 않으면 구현을 멈추고 도메인의 페이징 계약을 다시 정한다.
- [`FileViewModel`이 Retrofit의 `HttpException`을 직접 쓴다] → 오류 처리를 바꾸지 않도록 `:feature:file:presentation`에만 Retrofit 의존을 남긴다. MVI 전환에서 없앤다.
- [전이 의존이 사라져 실행 시점에만 필요한 의존성이 빠질 수 있다] → SVG 디코더와 Coil 3 네트워크 로더, XML 부모 테마를 제공하는 Material 의존을 기존 선언과 대조해 옮긴다.
- [나뉜 데이터 모듈에서 Moshi 어댑터 생성이 빠질 수 있다] → DTO가 있는 모든 모듈에 기존 `:data`와 같은 Moshi 처리기 설정을 적용한다.
- [Room 클래스 이름이 바뀌어 스키마 이력이 끊길 수 있다] → 스키마 폴더 이름을 새 클래스 이름에 맞춰 옮기고 DB 버전은 올리지 않는다.
- [릴리스에서 코드 축소로 문제가 생길 수 있다] → 디버그 빌드와 별도로 릴리스 코드 축소 작업까지 통과시킨다.
- [릴리스에서 Logcat으로 문제를 확인할 수 없다] → 받아들인다. 필요하면 별도 change에서 오류 수집 도구를 도입한다.
- [병합되지 않은 팀원 브랜치와 충돌한다] → 시작 전에 팀에 일정을 알리고, 필요한 브랜치는 먼저 병합한다.
- [민감 정보 로그를 먼저 고치는 별도 작업과 같은 줄에서 충돌할 수 있다] → 그 작업이 먼저 병합되면 `develop`을 반영한 뒤 로그 교체를 시작한다.

## Migration Plan

다음 순서로 진행하며 각 단계의 경계를 커밋 경계로 삼는다. 1~8단계는 컴파일이 통과해야 다음 단계로 넘어가며, 테스트와 나머지 검증은 모든 단계가 끝난 뒤에 한다.

1. 컨벤션 플러그인을 만들고 기존 모듈에 적용한다.
2. 테스트 앱과 템플릿 테스트를 지운다.
3. 기존 위치에서 로그를 Timber로 바꾸고 `LinkuLog`를 지운다.
4. `ServerApi`를 나누고 `:core`의 Android 의존을 걷어 낸다.
5. `:core` 하위 모듈로 이동한다.
6. 기능 모듈을 레이어별로 나눈다.
7. `:shell`을 `:app`에 합친다.
8. 패키지 이름을 바꾼다.
9. 문서를 고친다.

서버나 저장 데이터 이전은 필요 없다. 문제가 생기면 해당 단계의 커밋을 되돌린다.
