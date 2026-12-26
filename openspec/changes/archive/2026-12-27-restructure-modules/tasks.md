# Tasks

섹션마다 커밋을 나눈다. 특히 이동(5~7), 이름 변경(8), 로그 교체(3)는 서로 섞지 않는다.

이 change는 거의 모든 파일을 옮기므로, 구현 섹션에 빌드를 넣지 않는 프로젝트 규칙의 예외로 1~8번 섹션 끝에서 컴파일을 확인한다. 컴파일이 통과해야 다음 섹션으로 넘어간다. 테스트와 나머지 검증은 10번 섹션에서만 한다.

## 1. 빌드 설정 공통화

- [x] 1.1 버전 카탈로그에 Timber 5.0.1, `paging-common`, `javax.inject`, 컨벤션 플러그인에 필요한 Gradle 플러그인 의존성을 추가한다
- [x] 1.2 `:build-logic` 포함 빌드를 만들고 `settings.gradle.kts`에 연결한다
- [x] 1.3 `linku.android.application`, `linku.android.library`, `linku.android.compose`, `linku.android.hilt` 플러그인을 작성한다
- [x] 1.4 `linku.android.feature`와 `linku.jvm.domain` 플러그인을 작성한다
- [x] 1.5 기존 모듈의 반복 설정을 플러그인으로 바꾼다. 루트의 서명, 버전, 서버 주소 설정은 그대로 둔다
- [x] 1.6 `:app:hiltJavaCompileDebug`로 전체 모듈의 디버그 컴파일과 Hilt 조립이 통과하는지 확인한다

## 2. 테스트 앱과 템플릿 테스트 삭제

- [x] 2.1 `:test:login`, `:test:home`, `:test:file`, `:test:curation`, `:test:mypage`를 파일과 `settings.gradle.kts`에서 삭제한다
- [x] 2.2 남는 모듈의 `ExampleUnitTest`와 `ExampleInstrumentedTest` 20개를 삭제한다
- [x] 2.3 `:app:hiltJavaCompileDebug`로 전체 모듈의 디버그 컴파일과 Hilt 조립이 통과하는지 확인한다

## 3. Timber 전환

- [x] 3.1 `MainApplication`에서 디버그 빌드일 때만 `DebugTree`를 등록한다
- [x] 3.2 토큰, 이메일, 인증 코드, 닉네임, 비밀번호, 요청 본문을 출력하는 로그를 지운다
- [x] 3.3 `:data`의 `Log`와 `LinkuLog` 호출을 기존 태그를 유지해 Timber로 바꾸고, OkHttp 로깅 인터셉터의 출력 수단도 바꾼다
- [x] 3.4 `:app`, `:shell`, `:feature` 하위 모듈의 `Log`와 `LinkuLog` 호출을 기존 태그를 유지해 Timber로 바꾼다
- [x] 3.5 `AutoLoginState.Failed`가 실패 원인을 담게 하고, `SplashViewModel`에서 원인이 있을 때 기록한다
- [x] 3.6 `AutoLoginUseCase`, `LogoutUseCase`, `ReRegisterFcmTokenUseCase`의 로그를 지운다
- [x] 3.7 `LinkuLog` 관련 파일 7개와 `getCaller`를 삭제한다
- [x] 3.8 `:app:hiltJavaCompileDebug`로 전체 모듈의 디버그 컴파일과 Hilt 조립이 통과하는지 확인한다

## 4. 나누기 전 결합 제거

- [x] 4.1 `ServerApi`가 상속하던 API를 각각 Hilt로 제공하고, 저장소와 페이징 소스가 필요한 API만 주입받게 한다. `FolderRepositoryImpl`은 `FolderApi`와 `LinkuApi`를 받는다
- [x] 4.2 `ServerApi`와 `ServerApiExt.kt`를 삭제하고 관련 테스트 대역을 새 생성자에 맞춘다
- [x] 4.3 `UseCaseModule`을 삭제한다
- [x] 4.4 `PermissionChecker`와 제공 함수를 마이페이지로, `ApplicationScope`와 제공 함수를 `:app`으로 옮긴다
- [x] 4.5 `DatabaseModule`에서 시계 제공 함수를 큐레이션 저장소의 Hilt 모듈로 옮긴다
- [x] 4.6 `:app:hiltJavaCompileDebug`로 전체 모듈의 디버그 컴파일과 Hilt 조립이 통과하는지 확인한다

## 5. core 하위 모듈 구성

- [x] 5.1 `:core:domain`을 순수 Kotlin 모듈로 만들고 `paging-common`을 추가한다
- [x] 5.2 공유 저장소 인터페이스, 환경설정 인터페이스, 공유 모델, 오류 타입, 분석 계약, 공유 UseCase 2개를 `:core:domain`으로 옮긴다
- [x] 5.3 `AuthFakes`를 `:core:domain`의 테스트 픽스처로 옮긴다
- [x] 5.4 `:core:database`를 만들고 DB 클래스, 엔티티, DAO, 제공 모듈, 스키마 파일을 옮긴다
- [x] 5.5 `:core:data`를 만들고 네트워크 구성, 공유 API와 DTO, 공유 저장소 구현, 환경설정 구현, 분석 로거 구현을 관련 테스트와 함께 옮긴다
- [x] 5.6 `:design`을 `:core:design-system`으로 옮긴다
- [x] 5.7 `:feature` 본체의 공통 UI 14개와 문자열, 테스트를 `:core:design-system`으로 옮기고 Coil 2 의존을 추가한다
- [x] 5.8 `:core:presentation`을 만들고 URL 검사, 이미지 주소 보정, 마케팅 약관 문자열을 옮긴다
- [x] 5.9 `:app:hiltJavaCompileDebug`로 전체 모듈의 디버그 컴파일과 Hilt 조립이 통과하는지 확인한다

## 6. 기능 모듈 분리

- [x] 6.1 curation을 `presentation`, `domain`, `data`로 나누고 관련 테스트를 옮긴다
- [x] 6.2 search를 `presentation`, `domain`, `data`로 나누고 관련 테스트를 옮긴다
- [x] 6.3 file을 `presentation`, `domain`, `data`로 나누고 관련 테스트를 옮긴다. `FileViewModel`에 필요한 Retrofit 의존은 `presentation`에 남긴다
- [x] 6.4 login을 `presentation`과 `domain`으로 나누고 관련 테스트를 옮긴다
- [x] 6.5 mypage를 `presentation`과 `domain`으로 나누고 관련 테스트를 옮긴다
- [x] 6.6 link를 `presentation`과 `domain`으로 나누고 관련 테스트를 옮긴다
- [x] 6.7 splash를 `presentation`과 `domain`으로 나누고 관련 테스트를 옮긴다
- [x] 6.8 home을 `presentation`으로 옮기고 관련 테스트를 옮긴다
- [x] 6.9 한 기능의 화면에서만 쓰는 상태 타입을 해당 `presentation`으로 옮긴다
- [x] 6.10 비어 있는 `:core`, `:data`, `:feature` 본체 모듈을 제거한다. `:core:navigation`은 유지한다
- [x] 6.11 `:app:hiltJavaCompileDebug`로 전체 모듈의 디버그 컴파일과 Hilt 조립이 통과하는지 확인한다

## 7. 셸 통합

- [x] 7.1 `:shell`의 코드, 리소스, 매니페스트 선언, 테스트를 `:app`으로 옮긴다
- [x] 7.2 `AppConfig`와 `AppConfigModule`을 삭제하고 `BuildConfig`를 직접 사용한다
- [x] 7.3 `:app`이 모든 기능 모듈과 `:core` 하위 모듈을 직접 의존하게 하고 `:shell`을 제거한다
- [x] 7.4 Material 부모 테마, SVG 디코더, Coil 3 네트워크 로더의 의존성을 기존 선언과 대조해 빠진 것을 채운다
- [x] 7.5 `:app:hiltJavaCompileDebug`로 전체 모듈의 디버그 컴파일과 Hilt 조립이 통과하는지 확인한다

## 8. 패키지 이름 변경

- [x] 8.1 `:core` 하위 모듈의 패키지를 `com.linku.core.<이름>`으로 바꾼다. 디자인 시스템은 `com.linku.core.designsystem`을 쓴다
- [x] 8.2 기능 모듈의 패키지를 `com.linku.<기능>.<레이어>`로 바꾼다
- [x] 8.3 매니페스트의 `AuthActivity` 이름과 Room 스키마 폴더 이름을 새 패키지에 맞춘다
- [x] 8.4 `:app:hiltJavaCompileDebug`로 전체 모듈의 디버그 컴파일과 Hilt 조립이 통과하는지 확인한다

## 9. 문서 갱신

- [x] 9.1 `docs/architecture.md`의 모듈 그림, 역할, 의존 규칙, 예외를 새 구조로 고친다
- [x] 9.2 `docs/design-system.md`의 경로와 Coil, 문구 소유 규칙을 고치고 테스트 앱 설명을 지운다
- [x] 9.3 `README.md`와 `CLAUDE.md`의 구조 설명과 기술 스택을 고친다

## 10. 검증

- [x] 10.1 `AutoLoginUseCase`가 예외가 났을 때 원인을 담은 실패를 반환하는지 확인하는 단위 테스트를 작성한다
- [x] 10.2 `:app:assembleDebug`를 통과시킨다
- [x] 10.3 모든 모듈의 단위 테스트를 통과시키고, 템플릿과 `:test:*`를 뺀 기존 테스트가 빠짐없이 실행됐는지 이동 전 목록과 대조한다
- [x] 10.4 각 모듈의 프로젝트 의존성을 `module-architecture` 명세와 대조한다. 기능 간 의존, `presentation`과 `data` 사이의 의존, `domain`의 Android 의존이 없어야 한다
- [x] 10.5 `:app:minifyReleaseWithR8`을 통과시킨다
- [x] 10.6 이동 전후의 병합 매니페스트를 비교해 권한, 진입점, 딥링크 선언이 같고 의도한 `AuthActivity` 이름만 바뀌었는지 확인한다
- [x] 10.7 DataStore 이름 3개, Room 파일 이름과 버전, 스키마 내용, 애플리케이션 ID가 이동 전과 같은지 확인한다
- [x] 10.8 `android.util.Log`와 `LinkuLog`의 직접 호출이 남지 않았고, 토큰, 이메일, 인증 코드, 닉네임을 출력하는 Timber 호출이 없는지 코드 검색으로 확인한다
- [x] 10.9 `:core:design-system`과 공통 UI의 프리뷰를 이동 전 렌더링과 대조해 모양이 같은지 확인한다
- [x] 10.10 변경한 모듈의 기존 계측 테스트를 모듈별로 실행해 통과시킨다
