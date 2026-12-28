# Design

## Context

배경은 proposal.md의 Why를 본다. 지금 구조에서 설계를 제약하는 점은 다음과 같다.

- **실패를 전달하는 방식이 둘이다.** `Auth`, `User`, `Alarm`, `Curation`, `RecentSearch` 저장소는 `Result<T>`를 반환하고 `Linku`, `Folder`, `Invitation`, `Category`, `AIArticle` 저장소는 예외를 던진다. 던지는 쪽을 쓰는 ViewModel은 `catch (e: Exception)`으로 DTO 변환 중 생긴 예외까지 함께 막고 있다.
- **오류 타입이 예외이면서 화면 문구다.** `ApiError`가 `Exception`을 상속하고 서버 문구를 `displayMessage`로 갖는다. 서버 코드마다 클래스가 하나씩 있어 코드가 늘면 타입도 는다.
- **강제 로그아웃이 오류 분류에 달려 있다.** `TokenAuthenticator`는 재발급이 실패하면 오류의 종류로 세션을 끝낼지 정한다. 분류를 줄이다 이 판단이 바뀌면 사용자가 로그아웃되거나, 끝난 세션이 남는다.
- **페이징은 `Throwable`을 요구한다.** `LoadResult.Error`에는 `AppResult`나 `AppError`를 바로 넣을 수 없다.
- **`:core:presentation`은 아직 `:core:domain`에 의존하지 않는다.** 레이어 규칙은 이 방향의 의존을 허용한다.

확인하면서 찾은 지금의 결함은 이 변경에서 함께 고친다.

| 위치 | 결함 |
| --- | --- |
| `CategoryRepositoryImpl.updateCategoryColor` | 실패 결과를 버려 화면이 성공으로 처리한다. 테스트의 Fake는 예외를 던져 드러나지 않는다. |
| `CategoryRepositoryImpl.getCategoryColor` | 취소까지 잡아 빈 목록을 반환한다. |
| `mapToApiError`의 `AUTH4011` | `Auth.InvalidIdToken`이 되어 로그아웃과 초대의 인증 판정에서 빠진다. |
| `SharedNotificationViewModel`, `AlarmErrorLayout` | `as AppError` 캐스팅 때문에 다른 예외가 오면 앱이 종료된다. |
| 소셜 로그인과 가입 | 토큰을 기기에 저장하다 실패하면 예외가 `Result` 밖으로 나온다. |

## Goals / Non-Goals

**Goals:**

- 저장소와 UseCase의 시그니처만 보고 어떤 실패가 있는지 알 수 있게 한다.
- 예외는 데이터 계층의 두 함수에서만 오류로 바꾸고, 서버 코드 문자열은 데이터 계층 밖으로 내보내지 않는다.
- 이행의 단계가 끝날 때마다 앱이 빌드되도록 옮긴다.

**Non-Goals:**

- 오류마다 화면을 새로 만들지 않는다. 오류 화면의 모양은 그대로 두고 문구만 바꾼다.
- 여러 오류를 한 번에 담는 결과 타입을 만들지 않는다.
- 서버 코드 전체를 앱의 타입으로 옮기지 않는다.

## Decisions

### 1. `AppResult`와 `AppError`를 `:core:domain`의 `result` 패키지에 둔다

```kotlin
interface AppError

sealed interface AppResult<out D, out E : AppError> {
    data class Success<out D>(val data: D) : AppResult<D, Nothing>
    data class Failure<out E : AppError>(val error: E) : AppResult<Nothing, E>
}

typealias EmptyResult<E> = AppResult<Unit, E>
```

- 확장 함수는 `map`, `mapError`, `onSuccess`, `onFailure`, `getOrElse`만 둔다. 모두 `inline`이라 람다에서 suspend 함수를 부를 수 있다. 값을 던지며 꺼내는 `getOrThrow`는 만들지 않는다.
- 이어지는 요청은 `getOrElse { return AppResult.Failure(it) }`로 쓴다. 취소를 삼킬 수 있는 `runCatching`이 필요 없어진다.
- 이름은 Kotlin 표준 타입과 겹치지 않게 짓는다. 스킬의 `Result.Error`는 오류 자체와 구분되도록 `Failure`로 바꾼다.
- 기존 `AppError`와 이름이 같지만 패키지가 달라, 옮기는 동안 함께 둘 수 있다.
- 대안: 오류 타입을 고정한 Kotlin `Result<T>`를 계속 쓴다. 실패의 종류가 시그니처에 드러나지 않고 지금의 캐스팅이 남는다.

### 2. 공통 오류는 앱이 다르게 행동하는 경우만 나눈다

```kotlin
sealed interface DataError : AppError {
    enum class Network : DataError {
        NO_INTERNET, TIMEOUT, UNAUTHORIZED, TOO_MANY_REQUESTS, SERVER_ERROR, REJECTED, UNKNOWN
    }
    enum class Local : DataError { UNKNOWN }
}
```

| 값 | 되는 경우 |
| --- | --- |
| `NO_INTERNET` | 시간 초과를 뺀 `IOException` |
| `TIMEOUT` | `SocketTimeoutException`, HTTP 408 |
| `UNAUTHORIZED` | `COMMON401`, `AUTH4001`, `AUTH4002`, `AUTH4011`, 코드가 없는 HTTP 401 |
| `TOO_MANY_REQUESTS` | `COMMON429`, HTTP 429 |
| `SERVER_ERROR` | `COMMON500`, `OAUTH5001`, `USERS5001`, HTTP 5xx, 성공 응답에 `result`가 없음 |
| `REJECTED` | 그 밖의 `COMMON4xx`, `AUTH4xxx`, `OAUTH4xxx`, `USERS4xxx`, 코드가 없는 HTTP 400, 403, 404 |
| `UNKNOWN` | 표에 없는 코드, 해석할 수 없는 응답, 값이 빠진 응답, 그 밖의 예외 |

- 위에서부터 먼저 맞는 항목을 쓴다. 본문의 서버 코드가 표에 있으면 HTTP 상태보다 먼저 본다. 표에 없는 코드는 408, 429, 5xx만 상태로 나누고 나머지는 `UNKNOWN`이다.
- 스킬의 `CONFLICT`, `PAYLOAD_TOO_LARGE`, `SERIALIZATION`, `DISK_FULL`은 구분하는 화면이 없어 두지 않는다. 필요해지면 그때 더한다.
- 오류 본문에서는 `code`만 읽는다. `org.json` 대신 Moshi로 읽어 JVM 단위 테스트에서도 확인할 수 있게 한다.

### 3. 서버 호출은 `safeApiCall`, 기기 저장은 `safeLocalCall`로 감싼다

```kotlin
safeApiCall { linkuApi.recentLinks(limit).requireResult().map { it.toDomain() } }

safeApiCall(toError = { it.toNicknameError() }) { authApi.checkNickname(nickname).requireSuccess() }
```

- `:core:data`의 `network` 패키지에 둔다. 블록에서 생긴 모든 예외를 오류로 바꾸고 `CancellationException`만 다시 던진다.
- `requireResult()`와 `requireSuccess()`는 `isSuccess`가 거짓이면 데이터 계층 안에서만 쓰는 예외를 던진다. 이 예외는 `safeApiCall`을 벗어나지 않는다.
- **DTO 변환도 블록 안에서 한다.** 지금 ViewModel의 `catch`가 막던 변환 예외가 저장소에서 `UNKNOWN`으로 바뀌어야 앱이 종료되지 않는다.
- **기기 저장은 블록 밖에서 한다.** DataStore의 `IOException`이 네트워크 끊김으로 분류되는 것을 막는다.
- 기기 저장의 실패가 요청의 성패를 바꾸면(로그인 세션 저장, 로그아웃과 탈퇴의 정리) `DataError.Local`로 실패를 반환한다. 서버 결과의 보관일 뿐이면(알림 설정, 닉네임, 큐레이션 캐시) 기록만 하고 성공으로 둔다.
- `toError`는 `ApiFailure(reason, serverCode)`를 받는다. `serverCode`는 이 람다에서만 쓰고 저장소 밖으로 내보내지 않는다.
- FCM 토큰 조회도 `safeApiCall`로 감싼다.
- 대안: `BaseResponse`, 빈 응답, 204 응답마다 함수를 따로 둔다. 지금의 구조이며, 분류 코드가 세 번 반복된다. 204용 함수는 쓰는 곳도 없다.

### 4. 기능별 오류는 필요한 저장소 함수에만 둔다

함수의 오류 타입은 하나여야 하므로, 기능별 오류는 고유한 실패와 공통 오류를 담는 `Data(val error: DataError)`로 만든다.

```kotlin
sealed interface NicknameError : AppError {
    data object Duplicated : NicknameError
    data class Data(val error: DataError) : NicknameError
}
```

| 타입 | 위치 | 고유한 실패와 서버 코드 | 쓰는 함수 |
| --- | --- | --- | --- |
| `NicknameError` | `:core:domain` | `Duplicated` `USERS4091` | 닉네임 확인, 프로필 저장 |
| `EmailCodeError` | `:core:domain` | `AlreadyRegistered` `USERS4092`, `SocialAccount(providers)` `USERS4093`~`4095` | 인증 코드 전송 |
| `EmailVerifyError` | `:core:domain` | `Expired` `USERS4004`, `Mismatch` `USERS4011` | 인증 코드 확인 |
| `PasswordResetError` | `:core:domain` | `NotRegistered` `USERS4041`, `SocialAccount(providers)` `USERS4093`~`4095` | 재설정 메일 전송 |
| `LoginError` | `:core:domain` | `InvalidCredentials` `USERS4012`와 `UNAUTHORIZED`, `Inactive` `USERS4042` | 이메일 로그인 |
| `SignUpError` | `:core:domain` | `DuplicateEmail` `USERS4001`, `USERS4092`~`4095`, `DuplicateNickname` `USERS4091` | 이메일 가입, 소셜 가입 |
| `SaveLinkError` | `:core:domain` | `VideoNotAllowed` `LINKU4001`, `InvalidUrl` `LINKU4002` | 링크 확인, 링크 저장 |
| `AiArticleError` | `:core:domain` | `CrawlingProhibited` `CRAWLER5002`, `ContentExtractionFailed` `CRAWLER5001`, `TimedOut` `GEMINI5041`과 `TIMEOUT`, `GenerationFailed` `OPENAI5001`, `OPENAI5002`, `AIARTICLE500`, `GEMINI5021`, `GEMINI5022`와 `SERVER_ERROR` | AI 요약 조회 |
| `FolderNameError` | `:feature:file:domain` | `Duplicated` `FOLDER_NAME409` | 하위 폴더 생성, 이름 변경 |
| `InvitationError` | `:feature:file:domain` | `Invalid` `FOLDER_TOKEN404`, `FOLDER_TOKEN_INVALID404`, `FOLDER_LINK_INVALID404`, `FOLDER_CREATOR403` | 초대 조회와 수락 |

- 나머지 함수는 `DataError.Network`를, 기기 저장의 실패까지 반환하는 함수는 `DataError`를 쓴다.
- `:core:domain`의 타입은 계약이 그곳에 있는 `AuthRepository`, `UserRepository`, `LinkuRepository`, `AIArticleRepository`가 쓴다. 저장소의 위치는 바꾸지 않는다.
- UseCase의 결과 타입에서 실패를 뺀다. `RecoverAccountOutcome.Failed`를 지우고, `AcceptSharedFolderInvitationResult`는 `AppResult<AcceptedInvitation, InvitationError>`로 바꾼다. 수락한 뒤 목록을 불러오지 못한 경우는 성공이며 `sharedFolders`가 `null`이다.
- `NicknameCheckState.Error`는 문구 대신 `DataError`를 담는다. `domain`은 문자열 리소스를 알 수 없고, 화면이 문구로 바꾼다.
- `AuthRepository.login`이 받기만 하고 쓰지 않는 `deviceId`와 `deviceType`을 지운다. 이 값을 읽는 `LoginWithEmailUseCase`의 예외가 결과 밖으로 나가는 길도 함께 없어진다.
- 대안: 서버 코드를 `DataError`에 모두 넣는다. 공통 타입이 다시 커지고, 화면은 그 요청에서 어떤 실패가 나는지 알 수 없다.

### 5. 강제 로그아웃의 판단은 `DataError.Network`로 정한다

| 재발급의 실패 | 지금 | 바뀐 뒤 |
| --- | --- | --- |
| 네트워크 끊김, 시간 초과, 429, 5xx, 408 | 세션 유지 | 세션 유지 |
| 해석할 수 없는 응답, 표에 없는 코드 | 세션 유지 | 세션 유지 |
| `COMMON`, `AUTH`, `OAUTH`, `USERS`의 4xx 코드 | 세션 종료 | 세션 종료 |
| 코드가 없는 400, 401, 403, 404 | 세션 종료 | 세션 종료 |
| `OAUTH5001`, `USERS5001` | 세션 종료 | 세션 유지 |

- `UNAUTHORIZED`와 `REJECTED`만 세션을 끝낸다. 마지막 줄만 바뀌며, 서버의 일시적인 문제로 세션을 끝내지 않는다는 `session-lifecycle` 명세에 맞는다.
- 로그아웃은 `UNAUTHORIZED`를 이미 끝난 세션으로 본다. `AUTH4011`이 여기에 들어간다.

### 6. 페이징은 `AppErrorException`으로 감싼다

- `:core:domain`에 `class AppErrorException(val error: AppError) : Exception()`을 둔다. `PagingSource`만 만들고, 화면은 `LoadState.Error`에서 안전한 캐스팅으로 꺼낸다. 다른 예외이면 화면의 기본 문구를 쓴다.
- 커서가 없거나 반복되는 응답도 `AppErrorException(DataError.Network.UNKNOWN)`으로 바꾼다.
- `PagingSource`는 `AppResult`를 반환하는 저장소 함수나 `safeApiCall`의 결과만 다루므로 `try`/`catch`를 두지 않는다.

### 7. `UiText`는 문자열 리소스와 실행 중에 받은 문자열을 담는다

```kotlin
@Immutable
sealed interface UiText {
    data class DynamicString(val value: String) : UiText
    data class StringResource(
        @StringRes val id: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    fun asString(context: Context): String
    @Composable fun asString(): String
}
```

- `:core:presentation`에 둔다. 앱이 정한 문구는 모두 `StringResource`로 만들고, 바뀌는 값은 `args`로 넣는다.
- `DynamicString`은 서버가 화면에 보여 주려고 내려준 콘텐츠에만 쓴다. 서버의 오류 문구, 예외 메시지, 코드에 직접 적은 문구는 `DynamicString`과 `args`에 넣지 않는다. 이번에 옮기는 문구에는 해당하는 것이 없어 타입만 준비한다.
- 공통 오류의 문구는 `:core:presentation`의 `DataError.toUiText()`가 정한다. 리소스 이름은 다른 모듈과 겹치지 않게 `common_error_`로 시작한다.

| 오류 | 문구 |
| --- | --- |
| `NO_INTERNET` | 네트워크 연결을 확인해주세요. |
| `TIMEOUT` | 연결 시간이 초과되었습니다. |
| `UNAUTHORIZED` | 로그인 세션이 만료되었습니다. 다시 로그인해주세요. |
| `TOO_MANY_REQUESTS` | 요청이 많아 처리하지 못했습니다. 잠시 후 다시 시도해주세요. |
| `SERVER_ERROR` | 서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요. |
| `REJECTED`, `UNKNOWN`, `Local.UNKNOWN` | 알 수 없는 오류가 발생했습니다. 잠시 후 다시 시도해주세요. |

- 기능별 오류의 `toUiText()`는 그 기능의 `presentation`에 둔다. `else` 없는 `when`으로 써서 빠뜨린 항목이 컴파일 오류가 되게 한다. 닉네임 오류는 로그인과 마이페이지가 함께 쓰므로 `:core:presentation`에 둔다.
- 새로 쓰는 문구는 다음과 같다. 나머지는 지금 코드에 있는 문구를 그대로 리소스로 옮긴다.

| 경우 | 문구 |
| --- | --- |
| 영상 링크 | 영상 링크는 저장할 수 없어요. |
| 서버가 유효하지 않다고 답한 링크 | 유효하지 않은 링크입니다! (형식 검사와 같은 문구) |
| 프로필 저장과 가입의 닉네임 중복 | 이미 사용 중인 닉네임입니다. |
| 가입의 이메일 중복 | 이미 가입된 이메일입니다. (인증 코드 전송과 같은 문구) |
| 회원 탈퇴 실패 | 회원 탈퇴에 실패했습니다. 잠시 후 다시 시도해주세요. |

- ViewModel이 여러 문구 가운데 하나를 고르거나 값을 넣어야 하면 `UiText`를 쓴다. 이벤트의 종류가 곧 문구이면 지금 파일 화면처럼 화면이 `messageRes`로 정한다. 두 기준을 `docs/architecture.md`에 적는다.
- 아무 화면도 읽지 않는 `SocialAuthState.error`, `MyPageState.error`, `NoticeState.error`, `SharedFolderLoadState.Error.message`는 `UiText`로 바꾸지 않고 지운다. `ResetPasswordEvent.ShowError`도 보내는 곳이 없어 지운다.
- 대안: 문자열 리소스만 담는다. 타입은 단순하지만, 나중에 서버 콘텐츠를 담으려면 `UiText`를 만드는 곳을 모두 고쳐야 한다.
- 대안: 이벤트에 오류 타입을 담고 화면이 문구를 정한다. 성공 안내, 입력 오류, 요청 실패를 함께 보내는 로그인과 링크 저장에서는 이벤트의 종류가 크게 는다.

### 8. 원인은 데이터 계층에서 한 번 기록한다

- `AppError`에는 원인 예외가 없으므로 `safeApiCall`과 `safeLocalCall`이 Timber로 남긴다. 서버가 거절한 요청은 HTTP 상태와 코드만, 그 밖의 예외는 스택을 함께 남긴다.
- ViewModel은 필요하면 어떤 동작이 실패했는지와 오류 값만 남긴다.
- `domain`에서 로그를 남기지 않는 규칙은 유지한다. "결과에 원인을 담아 화면 쪽에서 기록한다"는 문서의 설명만 고친다.

## Risks / Trade-offs

- **[예외를 던지던 저장소의 `catch`를 지우면 변환 예외가 앱을 종료시킬 수 있다]** → DTO 변환을 `safeApiCall`의 블록 안으로 옮긴다. 필수 값이 빠진 응답이 실패로 반환되는지 저장소 테스트로 확인한다.
- **[강제 로그아웃의 기준이 의도치 않게 바뀔 수 있다]** → 5번 표의 모든 줄을 `TokenAuthenticatorTest`로 확인한다. 기존 테스트의 기대값은 바꾸지 않는다.
- **[`coroutineScope` 안에서 일찍 반환하면 남은 요청이 끝날 때까지 기다린다]** → 지금은 `getOrThrow()`가 던지는 예외가 나머지를 취소한다. 큐레이션과 공유폴더의 병렬 조회는 실패하면 `cancelChildren()`을 부른 뒤 반환한다.
- **[반환값을 쓰지 않아도 컴파일되므로 실패를 놓칠 수 있다]** → 예외와 달리 조용히 지나간다. 결과를 일부러 버리는 곳은 FCM 토큰 등록과 알림 거절처럼 이유를 주석으로 적는다.
- **[서버가 새 코드를 추가하면 일반 문구로만 안내한다]** → 의도한 선택이다. 안내가 필요한 코드는 4번 표의 타입에 항목을 더한다.
- **[`DynamicString`으로 서버의 오류 문구가 다시 화면에 나올 수 있다]** → 컴파일러가 막지 못한다. 데이터 계층이 오류 본문에서 `code`만 읽어 문구가 위로 올라오지 않게 하고, 쓰는 기준을 `docs/architecture.md`에 적으며, 검증에서 쓰인 곳을 검색한다.
- **[많은 파일이 바뀌어 다른 브랜치와 충돌하기 쉽다]** → 아래 순서대로 기능별로 커밋을 나눠 충돌 범위를 좁힌다.
- **[`Shared` ViewModel과 상태의 타입이 바뀌어 프리뷰가 깨질 수 있다]** → 오류 상태의 프리뷰를 함께 고치고 문구가 이전과 같은지 대조한다.

## Migration Plan

서버와 저장 데이터가 바뀌지 않으므로 배포 절차는 평소와 같고, 문제가 생기면 커밋을 되돌린다. 옮기는 동안에는 기존 `safeApiCall`과 `ApiError`를 남겨 단계마다 빌드되게 한다.

1. 새 타입과 함수를 추가한다. 쓰는 곳은 없다.
2. 검색 기록을 옮긴다. 다른 기능이 쓰지 않아 범위가 가장 좁다.
3. 사용자, 인증, 알림, 큐레이션 저장소와 이를 쓰는 로그인, 마이페이지, 큐레이션, 앱, 홈의 알림을 옮긴다. 큐레이션과 로그아웃의 UseCase가 여러 저장소의 결과를 함께 다루므로 한 단계로 묶는다. 홈과 링크에서 사용자 저장소를 부르는 부분도 함께 고친다.
4. 링크, 카테고리, AI 요약 저장소와 홈, 링크를 옮긴다. 파일과 마이페이지에서 이 저장소를 부르는 부분도 함께 고친다.
5. 폴더와 초대 저장소, 파일을 옮긴다.
6. 기존 오류 타입과 함수를 지우고 문서를 고친다.
