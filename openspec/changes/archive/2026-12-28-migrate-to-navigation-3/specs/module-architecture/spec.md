# Spec Delta

## ADDED Requirements

### Requirement: 화면 키와 이동 규칙의 위치
모든 화면의 키와 화면 기록을 바꾸는 규칙은 `:core:navigation`에 있어야 한다(MUST). 기능 모듈과 `:app`은 화면 기록을 직접 고치지 않고 공통 이동 클래스를 거쳐야 한다(MUST). 화면을 문자열 경로로 구분하지 않아야 한다(MUST NOT).

#### Scenario: 새 화면 추가
- **WHEN** 기능에 새 화면을 추가한다
- **THEN** 키는 `:core:navigation`에, 키와 화면을 잇는 코드는 그 기능의 `presentation`에 있다

#### Scenario: 이동 규칙 변경
- **WHEN** 알림을 눌렀을 때 닫을 화면의 규칙을 바꾼다
- **THEN** `:core:navigation`의 코드만 바뀌고 기능 모듈은 바뀌지 않는다

#### Scenario: 이동 규칙의 단위 테스트
- **WHEN** 화면 기록을 바꾸는 규칙의 단위 테스트를 실행한다
- **THEN** 기기 없이 JVM에서 실행된다

#### Scenario: 민감한 값이 든 키
- **WHEN** 초대 토큰이나 소셜 로그인 토큰이 든 키를 문자열로 바꾼다
- **THEN** 결과에 토큰 값이 들어 있지 않다

### Requirement: 단일 Activity
앱이 직접 선언하는 Activity는 `MainActivity` 하나여야 한다(MUST). 새 화면은 Activity가 아니라 화면 키로 추가해야 한다(MUST). 외부 SDK가 요구하는 Activity는 매니페스트에만 선언할 수 있다.

#### Scenario: 앱이 선언한 Activity 확인
- **WHEN** 앱의 매니페스트와 소스에서 Activity를 찾는다
- **THEN** 직접 작성한 Activity는 `MainActivity`뿐이고, 나머지는 외부 SDK가 제공하는 Activity다

#### Scenario: 로그인 화면
- **WHEN** 로그인하지 않은 상태로 앱을 연다
- **THEN** 새 Activity를 띄우지 않고 `MainActivity` 안에서 로그인 화면이 보인다

## MODIFIED Requirements

### Requirement: 기능 간 독립
기능 모듈은 다른 기능의 어떤 모듈에도 의존하지 않아야 한다(MUST NOT).

#### Scenario: 기능 모듈의 의존성 확인
- **WHEN** 기능 모듈이 선언한 프로젝트 의존성을 확인한다
- **THEN** 자기 기능의 모듈과 `:core` 하위 모듈만 있다

#### Scenario: 다른 기능의 화면으로 이동
- **WHEN** 기능 화면에서 다른 기능의 화면으로 이동해야 한다
- **THEN** 기능은 `:core:navigation`의 키와 공통 이동 클래스만 쓰고, 다른 기능의 화면이나 ViewModel을 참조하지 않는다

### Requirement: 앱 모듈의 조립 책임
`:app`은 기능별 화면 연결의 조립, 의존성 주입 조립, 앱 진입점, 앱 수준의 빌드 설정을 맡아야 한다(MUST). 다른 모듈은 `:app`에 의존하지 않아야 한다(MUST NOT).

#### Scenario: 새 기능 연결
- **WHEN** 새 기능 모듈을 앱에 추가한다
- **THEN** `:app`이 그 기능의 모듈에 의존하고 기능이 공개한 화면 연결 함수를 부르며, 기존 기능 모듈은 바뀌지 않는다
