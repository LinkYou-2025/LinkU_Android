# module-architecture Specification

## Purpose

모듈마다 맡는 역할과 의존할 수 있는 방향, 새 코드를 둘 위치를 정하는 기준을 정의한다. 기능을 서로 독립적으로 개발하고 레이어 경계를 빌드로 지키기 위한 규칙이며, 모든 모듈이 함께 지킬 로그 규칙을 포함한다.

## Requirements

### Requirement: 기능과 레이어별 모듈
기능 코드는 `:feature:<기능>:presentation`, `:feature:<기능>:domain`, `:feature:<기능>:data` 가운데 역할에 맞는 모듈에 있어야 한다(MUST). 넣을 코드가 없는 레이어의 모듈은 만들지 않아야 한다(MUST NOT).

#### Scenario: 화면만 있는 기능
- **WHEN** 기능에 전용 도메인 코드와 데이터 코드가 없다
- **THEN** 그 기능에는 `presentation` 모듈만 있다

#### Scenario: 전용 저장소가 있는 기능
- **WHEN** 한 기능에서만 쓰는 저장소가 있다
- **THEN** 저장소 인터페이스는 그 기능의 `domain`에, 구현체는 그 기능의 `data`에 있다

### Requirement: 기능 간 독립
기능 모듈은 다른 기능의 어떤 모듈에도 의존하지 않아야 한다(MUST NOT).

#### Scenario: 기능 모듈의 의존성 확인
- **WHEN** 기능 모듈이 선언한 프로젝트 의존성을 확인한다
- **THEN** 자기 기능의 모듈과 `:core` 하위 모듈만 있다

#### Scenario: 다른 기능의 화면으로 이동
- **WHEN** 기능 화면에서 다른 기능의 화면으로 이동해야 한다
- **THEN** 기능은 공통 이동 계약이나 콜백만 호출하고, 실제 연결은 `:app`이 한다

### Requirement: 레이어 의존 방향
`presentation`과 `data`는 자기 기능의 `domain`과 `:core:domain`에 의존할 수 있지만 서로 의존하지 않아야 한다(MUST NOT). `presentation`은 `:core:data`와 `:core:database`에도 의존하지 않아야 하고(MUST NOT), `data`는 `:core:presentation`과 `:core:design-system`에 의존하지 않아야 한다(MUST NOT).

#### Scenario: 화면에서 저장소 사용
- **WHEN** `presentation`의 코드가 저장소를 사용한다
- **THEN** `domain`에 선언된 인터페이스만 참조하며, 구현체를 참조하면 컴파일되지 않는다

#### Scenario: 데이터 모듈의 의존성 확인
- **WHEN** 기능의 `data` 모듈이 선언한 프로젝트 의존성을 확인한다
- **THEN** 자기 기능의 `domain`, `:core:domain`, `:core:data`, `:core:database`만 있다

### Requirement: 순수 Kotlin 도메인
`:core:domain`과 모든 기능의 `domain`은 Android 프레임워크와 Android 전용 라이브러리에 의존하지 않아야 한다(MUST NOT). 기능의 `domain`이 의존하는 프로젝트 모듈은 `:core:domain`뿐이어야 한다(MUST).

#### Scenario: 도메인에서 Android API 사용
- **WHEN** `domain` 모듈의 코드가 Android 프레임워크 API를 참조한다
- **THEN** 컴파일이 실패한다

#### Scenario: 도메인 단위 테스트 실행
- **WHEN** `domain` 모듈의 단위 테스트를 실행한다
- **THEN** 기기나 Android 대체 구현 없이 JVM에서 실행된다

### Requirement: 공유 코드의 위치
한 기능에서만 쓰는 코드는 그 기능의 모듈에 있어야 한다(MUST). 둘 이상의 기능이나 `:app`이 함께 쓰는 코드는 역할에 맞는 `:core` 하위 모듈에 있어야 한다(MUST).

#### Scenario: 다른 기능에서도 필요해진 코드
- **WHEN** 한 기능의 코드를 다른 기능에서도 써야 한다
- **THEN** 그 코드를 `:core` 하위 모듈로 옮기고, 기능 사이의 의존은 만들지 않는다

#### Scenario: 공통 UI 컴포넌트
- **WHEN** 여러 기능이 함께 쓰는 UI 컴포넌트를 추가한다
- **THEN** 컴포넌트와 그 문구는 `:core:design-system`에 있다

### Requirement: 앱 모듈의 조립 책임
`:app`은 화면 이동 연결, 의존성 주입 조립, 앱 진입점, 앱 수준의 빌드 설정을 맡아야 한다(MUST). 다른 모듈은 `:app`에 의존하지 않아야 한다(MUST NOT).

#### Scenario: 새 기능 연결
- **WHEN** 새 기능 모듈을 앱에 추가한다
- **THEN** `:app`이 그 기능의 모듈에 의존하고 화면을 연결하며, 기존 기능 모듈은 바뀌지 않는다

### Requirement: 구조 변경 시 사용자 데이터 유지
모듈이나 패키지 구조를 바꾸더라도 이미 설치된 앱의 로그인 상태와 설정을 유지해야 한다(MUST). 애플리케이션 ID와 앱 진입점의 이름도 바꾸지 않아야 한다(MUST NOT).

#### Scenario: 로그인한 사용자의 앱 업데이트
- **WHEN** 로그인한 사용자가 구조가 바뀐 버전으로 업데이트한다
- **THEN** 다시 로그인하지 않고 기존 알림 설정과 폴더 정렬 설정을 그대로 쓴다

### Requirement: 디버그 전용 로그
앱이 남기는 로그는 디버그 빌드에서만 출력되어야 한다(MUST). 로그 규칙은 모든 모듈에 똑같이 적용해야 한다(MUST).

#### Scenario: 릴리스 빌드의 로그
- **WHEN** 릴리스 빌드에서 로그를 남기는 코드가 실행된다
- **THEN** 앱이 남긴 로그가 Logcat에 출력되지 않는다

#### Scenario: 디버그 빌드의 로그
- **WHEN** 디버그 빌드에서 로그를 남기는 코드가 실행된다
- **THEN** Logcat에 태그와 메시지가 출력된다

### Requirement: 민감 정보 로그 금지
직접 작성한 앱 로그에는 빌드 종류와 관계없이 인증 토큰, 비밀번호, 이메일, 인증 코드, 닉네임을 남기지 않아야 한다(MUST NOT).

#### Scenario: 소셜 로그인 성공
- **WHEN** 소셜 로그인에 성공해 액세스 토큰을 받는다
- **THEN** 성공 사실은 기록할 수 있지만 토큰 값은 기록하지 않는다

#### Scenario: 이메일 인증 요청
- **WHEN** 사용자가 이메일 인증 코드를 요청하거나 확인한다
- **THEN** 로그에 이메일 주소와 인증 코드가 남지 않는다
