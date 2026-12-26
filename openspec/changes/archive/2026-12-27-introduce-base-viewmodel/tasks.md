# Tasks

섹션마다 커밋을 나눈다. 파일 기능과 `:app` 모듈의 코드는 고치지 않는다. 타입 이름과 ViewModel별 예외는 design.md의 4~7번 결정을 따른다.

## 1. 공통 기반

- [x] 1.1 `:core:presentation`에 Compose 플러그인과 Lifecycle 의존성, 단위 테스트 의존성을 추가한다
- [x] 1.2 `com.linku.core.presentation.mvi`에 `BaseViewModel`을 추가한다
- [x] 1.3 같은 패키지에 화면이 보일 때만 이벤트를 수집하는 `ObserveAsEvents`를 추가한다

## 2. 로그인

- [x] 2.1 요청 진행 상태인 `LoginState`와 `SignUpState`를 `LoginStatus`와 `SignUpStatus`로 바꾼다
- [x] 2.2 `LoginViewModel`을 전환하고 `AndroidViewModel`과 `Application` 주입을 없앤다. `LoginApp`과 `EmailLoginScreen`을 `onAction`과 `ObserveAsEvents`로 연결한다
- [x] 2.3 `EmailAuthViewModel`을 전환하고 입력은 `EmailAuthAction`, 일회성 이벤트는 `EmailAuthEvent`로 바꾼다
- [x] 2.4 `ResetPasswordViewModel`과 비밀번호 재설정 화면을 전환한다
- [x] 2.5 `SignUpViewModel`을 전환하고 `signUpState`를 화면 상태로 합친다. `updateForm` 호출은 인증된 이메일을 전달하는 액션으로 바꾼다
- [x] 2.6 회원가입의 단계 이동 이벤트 5개를 없애고 각 화면의 "다음"에서 이동 콜백을 바로 부른다. 이벤트는 관심사 화면에서만 수집한다
- [x] 2.7 `SocialAuthViewModel`과 소셜 로그인, 소셜 가입 화면을 전환한다. 성별, 직업, 목적 화면의 쓰이지 않는 이벤트 수집은 지운다
- [x] 2.8 공개 ViewModel 3개가 쓰는 상태, 액션, 이벤트와 그 안에 드러나는 타입을 공개로 바꾼다
- [x] 2.9 로그인의 `mvi` 패키지를 삭제한다

## 3. 큐레이션

- [x] 3.1 `intent`와 `sideeffect` 패키지를 `action`과 `event`로 바꾸고 타입 이름을 맞춘다. 쓰지 않는 `CurationKeyWordIntent`와 보내는 곳이 없는 이벤트는 지운다
- [x] 3.2 `CurationViewModel`을 전환하고 카드와 연도 기록 이동을 화면 콜백으로 바꾼다
- [x] 3.3 `CurationDetailViewModel`을 전환하고 `month`를 화면 상태로 옮긴다. 링크 선택은 이벤트로 유지한다
- [x] 3.4 `CurationHistoryViewModel`을 전환하고 월 선택 이동을 화면 콜백으로 바꾼다
- [x] 3.5 `CurationKeywordViewModel`을 전환한다
- [x] 3.6 `CurationKeywordLinksViewModel`과 `CurationRemindViewModel`을 전환하고 링크 이동을 화면 콜백으로 바꾼다

## 4. 마이페이지와 홈

- [x] 4.1 `MarketingAgreeViewModel`을 전환한다. 내부 채널의 순차 처리는 유지하고 `onAction`은 채널에 넣는 일만 하게 한다
- [x] 4.2 `NotificationViewModel`을 같은 방식으로 전환하고, 이를 쓰는 `MyPageApp`과 알림 설정 화면을 맞춘다
- [x] 4.3 `NoticeViewModel`과 공지 화면을 전환한다

## 5. 문서

- [x] 5.1 `docs/architecture.md`에 화면 상태, 입력, 이벤트의 규칙과 `BaseViewModel`의 위치를 적는다
- [x] 5.2 `docs/architecture.md`의 예외 표에 전환하지 않은 ViewModel 16개와 미룬 이유, 로그인 타입을 공개로 둔 이유를 적는다

## 6. 검증

- [x] 6.1 `BaseViewModel` 단위 테스트를 작성한다. 상태 갱신, 이벤트의 순서와 한 번만 전달되는지, 수집자가 없을 때 이벤트가 보관되는지를 다룬다
- [x] 6.2 `MarketingAgreeViewModel` 단위 테스트를 작성한다. 연달아 누른 요청이 하나씩 처리되는지, 실패하면 이전 값으로 돌아가는지를 다룬다
- [x] 6.3 `NotificationViewModel` 단위 테스트를 작성한다. 연달아 바꾼 설정이 순서대로 처리되는지, 실패하면 이전 값으로 돌아가는지를 다룬다
- [x] 6.4 `SignUpViewModel` 단위 테스트를 작성한다. 요청 중 다시 눌러도 요청이 한 번만 가는지, 진행 상태와 성공 이벤트가 전달되는지를 다룬다
- [x] 6.5 `ObserveAsEvents` 계측 테스트를 작성한다. 화면이 보이지 않을 때 생긴 이벤트가 다시 보일 때 한 번만 처리되는지를 다룬다
- [x] 6.6 큐레이션 홈의 카드와 연도 기록, 회원가입 "다음"의 이동 콜백을 확인하는 계측 테스트를 작성한다
- [x] 6.7 `:app:assembleDebug`를 통과시킨다
- [x] 6.8 모든 모듈의 단위 테스트를 통과시킨다
- [x] 6.9 변경한 모듈의 계측 테스트를 모듈별로 실행해 통과시킨다
- [x] 6.10 `:app:minifyReleaseWithR8`을 통과시킨다
- [x] 6.11 코드 검색으로 `MviContainer`가 남지 않았고, 전환한 14개가 모두 `BaseViewModel`을 상속하며, 파일 기능과 `:app`에 변경이 없는지 확인한다
