# Proposal

## Why

지금은 `:core`와 `:data`가 모든 기능의 도메인과 데이터 코드를 한곳에 모아 두고 있어, 어떤 코드가 어느 기능의 것인지 모듈로 드러나지 않고 레이어 경계도 컴파일러가 지켜 주지 못한다. Phase 2 협업과 이어질 MVI, Navigation 3 전환(#348)에 앞서 기능과 레이어를 기준으로 모듈을 다시 나눈다.

## What Changes

- 기능 모듈 8개를 레이어별로 나눈다. 코드가 있는 레이어만 만들어 기능 모듈은 18개가 된다.
  - `presentation`: login, home, file, curation, link, search, mypage, splash
  - `domain`: login, file, curation, link, search, mypage, splash
  - `data`: file, curation, search
- `:core`, `:data`, `:design`, `:feature` 본체를 `:core:domain`, `:core:data`, `:core:database`, `:core:design-system`, `:core:presentation`으로 재편한다.
- 모든 `domain` 모듈을 Android 의존이 없는 순수 Kotlin 모듈로 만든다.
- `:feature` 본체의 공통 UI 14개를 문구, 이미지 로딩 의존과 함께 `:core:design-system`으로 모은다.
- `:shell`을 `:app`에 합치고 `AppConfig`와 `AppConfigModule`을 없앤다.
- 반복되는 Gradle 설정을 `:build-logic` 컨벤션 플러그인으로 옮긴다.
- 여러 기능의 API를 한 번에 상속하는 `ServerApi`를 없애고, 저장소마다 필요한 API만 주입한다.
- `LinkuLog`와 직접 호출하던 `android.util.Log`를 Timber로 바꾸고 디버그 빌드에서만 출력한다. 토큰, 이메일, 인증 코드, 닉네임을 출력하던 로그는 지운다.
- **BREAKING** 패키지와 네임스페이스를 새 모듈에 맞춰 바꾼다. 기존 코드를 기준으로 작업하던 브랜치는 import를 고쳐야 한다. 애플리케이션 ID와 `com.linku.MainActivity`는 바꾸지 않는다.
- `:test:*` 앱 5개와 남는 모듈의 템플릿 예제 테스트 20개를 삭제한다.
- `README.md`, `CLAUDE.md`, `docs/architecture.md`, `docs/design-system.md`를 새 구조에 맞춘다.

사용자에게 보이는 화면과 동작은 바꾸지 않는다.

### 이번에 하지 않을 범위

- `BaseViewModel`과 MVI 전환, ViewModel 분리와 셸의 공유 ViewModel 정리
- Navigation 3 전환. `:core:navigation`은 그 작업까지 그대로 둔다.
- Koin, Ktor 도입. Hilt와 Retrofit을 유지한다.
- `Result<T, E>`, `UiText` 도입과 오류 처리 방식 변경
- 화면 디자인 변경, Coil 2와 Coil 3 통합, 의존성 버전 상향
- 쓰는 곳이 없는 기존 코드의 일괄 정리. 이동으로 필요 없어지는 코드만 지운다.

## Capabilities

### New Capabilities

- `module-architecture`: 모듈의 역할과 의존 방향, 코드를 둘 위치를 정하는 기준, 모든 모듈이 지킬 로그 규칙

### Modified Capabilities

없음

## Impact

- **모듈:** 20개에서 25개로 바뀐다. `:build-logic`은 포함 빌드로 따로 추가된다.
- **코드:** Kotlin 파일 787개 중 477개가 `core`, `data`, `design`, `feature` 패키지를 import하므로 대부분의 파일에서 import가 바뀐다.
- **의존성:** Timber 5.0.1, `paging-common`, `javax.inject`를 추가한다.
- **저장 데이터:** DataStore 이름과 Room 파일 이름을 유지하므로 로그인 정보와 설정, 캐시가 그대로 남는다.
- **서버 API:** 요청 주소, 본문, 인증 방식은 바뀌지 않는다.
- **배포:** 릴리스 빌드의 Logcat에 앱 로그가 나오지 않는다. 서명과 버전 설정, 배포 워크플로는 바뀌지 않는다.
- **협업:** 병합되지 않은 원격 브랜치가 남아 있어 시작 전에 팀에 알려야 한다.
