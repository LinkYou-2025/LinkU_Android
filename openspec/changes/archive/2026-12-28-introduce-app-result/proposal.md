# Proposal

## Why

오류 타입이 5단계, 90종에 이르지만 앱이 실제로 구분하는 것은 27종이다. 실패를 알리는 방식도 저장소마다 달라 다섯은 `Result<T>`를 반환하고 다섯은 예외를 던진다. 오류 타입이 `Throwable`이라 화면마다 다시 변환하거나 강제로 캐스팅하고, 그 과정에서 실패가 성공으로 보이거나 서버의 원문이 사용자에게 드러난다. 실패의 종류를 반환 타입에 드러내고, 앱이 정한 문구로 안내한다.

## What Changes

**결과와 오류의 타입**

- 성공과 실패를 담는 `AppResult<D, E>`와 모든 오류의 공통 타입 `AppError`를 추가한다.
- 여러 기능이 함께 쓰는 오류는 `DataError` 하나로 줄인다. 네트워크 오류 7종과 기기 저장소 오류 1종만 둔다.
- 화면이 구분해야 하는 실패만 기능별 오류 타입으로 둔다. 닉네임, 이메일 인증, 비밀번호 재설정, 로그인, 가입, 링크 저장, AI 요약, 폴더 이름, 초대가 해당한다.
- `BaseError`, `AppError`, `NetworkError`, `ApiError`와 하위 타입을 모두 지운다.

**저장소와 UseCase**

- 저장소 10개와 이를 쓰는 UseCase가 예상된 실패를 던지지 않고 `AppResult`로 반환한다. Kotlin의 `Result`는 더 쓰지 않는다.
- 서버 호출을 감싸는 함수 셋을 하나로 합치고, 실패의 원인은 이 함수가 기록한다.

**화면 문구**

- 문자열 리소스와 실행 중에 받은 문자열을 담는 `UiText`를 추가하고, ViewModel과 상태, 이벤트에 직접 적힌 문구를 문자열 리소스로 옮긴다.
- `SocialAuthViewModel`은 문구를 읽으려고 갖고 있던 `Context`를 더 쓰지 않는다.

**사용자에게 보이는 변화**

- 실패를 알릴 때 서버의 문구나 예외 메시지를 보여 주지 않는다. 지금 서버 문구를 보여 주던 소셜 로그인, 회원가입, 비밀번호 재설정, 프로필과 맞춤 정보, 알림, 링크 저장, AI 요약, 검색 기록의 일부 안내가 앱이 정한 문구로 바뀐다.
- 저장할 수 없는 링크, 가입하는 사이 중복된 이메일과 닉네임, 프로필 저장 시 중복된 닉네임은 원인을 알 수 있는 문구로 안내한다.
- 폴더 색상을 바꾸지 못하면 실패를 알리고 이전 색상을 유지한다. 지금은 실패해도 새 색상으로 보인다.
- 토큰이 잘못되었다고 서버가 답한 상태에서 로그아웃하면 실패로 알리지 않고 로그인 화면으로 이동한다.
- 예상하지 못한 응답을 받아도 앱이 종료되지 않는다.

### 이번에 하지 않을 범위

- 저장소 구현체의 `Impl` 이름 변경과 `DataSource` 분리
- 기기 저장소 계약인 `AuthPreference`와 `NotificationPreference`의 반환 타입 변경
- 컴포저블에 직접 적힌 문구와 FAQ, 카테고리처럼 모델에 담긴 이름의 이동
- 이벤트 종류로 문구를 고르는 파일, 초대, 세션 종료 안내를 `UiText`로 바꾸는 작업
- 주석 처리된 코드의 정리와 오류 화면의 모양 변경
- 자동 재시도와 오프라인 우선 구조의 도입

## Capabilities

### New Capabilities

- `error-handling`: 요청이 실패했을 때 원인을 구분하고 안내하는 규칙. 서버 원문의 노출 금지, 실패를 성공으로 보여 주지 않는 기준, 예상하지 못한 응답과 취소의 처리를 포함한다.

### Modified Capabilities

- `link-save`: 저장할 수 없는 링크를 원인에 맞게 안내하는 요구사항을 더한다.
- `login-flow`: 가입하는 사이 이메일이나 닉네임이 중복되었을 때의 안내를 더한다.

## Impact

- **`:core:domain`:** `error` 패키지 삭제, `result` 패키지 추가, 저장소 계약 6개, `NicknameCheckState`, FCM UseCase 2개, 테스트용 Fake
- **`:core:data`:** `ApiExt`, `mapToApiError`, `TokenAuthenticator`, 저장소 구현 6개, `PagingSource` 3개
- **`:core:presentation`:** `UiText`와 공통 오류 문구. `:core:domain` 의존을 새로 추가한다.
- **`:feature:{curation,file,search}:data`, `:feature:{curation,file,link,login,mypage}:domain`:** 저장소와 UseCase의 반환 타입
- **`:feature:{curation,file,home,link,login,mypage,search}:presentation`:** ViewModel, 상태, 이벤트, 오류 화면, 문자열 리소스
- **`:app`:** `MainViewModel`과 `MainEvent`의 안내
- **문서:** `docs/architecture.md`
- **의존성과 서버:** 새 라이브러리, 서버 API, 저장 데이터 형식의 변경은 없다.
- **협업:** 저장소를 쓰는 브랜치는 `Result`나 `try`/`catch`를 `AppResult`에 맞게 바꿔야 한다.
