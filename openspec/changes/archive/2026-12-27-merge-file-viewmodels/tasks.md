# Tasks

섹션마다 커밋을 나눈다. 섹션 1~5는 3.3의 링크 분류를 빼고 동작을 바꾸지 않으며, 버그 수정은 섹션 6에만 넣는다. 지우거나 옮긴 클래스의 기존 테스트는 8.2에서 옮기고 해당 섹션의 커밋에 함께 넣는다. 상태의 구조와 이름은 design.md의 2번 결정을 따른다.

## 1. 쓰지 않는 코드 삭제

- [x] 1.1 `FileViewModel`에서 호출되지 않는 함수 11개(`loadAiArticle`, `cancelAiArticleJob`, `updateLink`, `setLinkDetail`, `getParentfolders`, `getSubfolders`, `fetchSubfolders`, `makeInvitationLink`, `deactivateInvitationLink`, `getInvitationInfo`, `folderToShare`)를 지운다
- [x] 1.2 화면이 읽지 않는 Flow 12개와 여기에만 쓰이던 작업, 필드를 지운다. 하위 폴더 요청에 쓰는 커서 값은 6.3까지 내부에 남긴다
- [x] 1.3 쓰지 않게 된 `LinkuRepository`, `AIArticleRepository`, `InvitationRepository` 주입을 지운다
- [x] 1.4 자기 프리뷰에서만 쓰는 `EditButton`을 지운다
- [x] 1.5 저장하는 코드가 없는 `pendingShareFolderId`와 관련 함수, `receiveSharedFolder`, `LoginSuccessNavigation`의 해당 분기를 지운다

## 2. 초대 수락 이동

- [x] 2.1 `DeepLinkHandlerViewModel`에 `AcceptSharedFolderInvitationUseCase`와 `AuthPreference`를 주입하고 초대 수락을 옮긴다. 이전 요청의 취소와 로그인 정보 확인을 유지한다
- [x] 2.2 로그아웃 정리 함수가 진행 중인 초대 수락도 취소하게 한다
- [x] 2.3 `OpenDeepLinkGraph`와 `LoginSuccessNavigation`이 `DeepLinkHandlerViewModel`의 초대 수락을 쓰게 하고 `FileViewModel`의 관련 코드를 지운다

## 3. 하위 컴포넌트에 상태와 콜백만 전달

- [x] 3.1 `FileTopBar`, `MyListLayout`, `MyListMenu`, `FolderScopeListMenu`가 필요한 값과 콜백만 받게 하고, 쓰는 곳이 없어진 `FolderState` 열거형을 지운다
- [x] 3.2 `CategoryEditBottomSheet`, `NewMyFolderBottomSheet`, `MyFolderEditBottomSheet`가 표시 여부, 대상 폴더, 콜백만 받게 한다
- [x] 3.3 `LinkCategorizationBottomSheet`가 링크 목록과 콜백만 받게 하고, 고른 링크를 순서대로 분류하는 처리를 `FileViewModel`로 옮겨 화면을 떠나도 끝까지 처리하게 한다
- [x] 3.4 3.1~3.3에서 바꾼 컴포넌트에 상태별 프리뷰를 작성한다. 메뉴의 펼침과 접힘, 시트의 입력 전과 입력 후, 분류할 링크의 선택 전과 선택 후를 다룬다

## 4. 상태와 ViewModel 통합

- [x] 4.1 `FileState`와 영역별 상태, `FolderMode`, `FileSheet`, `FileAction`, `FileEvent`를 추가한다. `:app`에 드러나는 타입은 공개로 둔다
- [x] 4.2 위치 이동, 위치에 맞는 모드, 뒤로 가기, 탭 재선택을 `FileState`의 순수 함수로 작성한다
- [x] 4.3 정렬 저장의 순서 규칙을 `ParentFolderSortSaver`로, 공유 링크 문자열 만들기를 `buildInvitationLink`로 분리한다
- [x] 4.4 `FileViewModel`이 `BaseViewModel`을 상속하게 하고 상태와 입력을 `FileState`와 `onAction`으로 합친다. `links`는 별도로 공개한다
- [x] 4.5 하위 폴더 추가와 이름 변경의 `Deferred` 반환, 색상 변경·비공개 전환·삭제의 `onFinished` 콜백을 상태 변경으로 바꾼다
- [x] 4.6 위치별 조회와 모드 정리, 나가기 결과 처리, 나간 직후의 재조회 생략을 `FileScreen`에서 `FileViewModel`로 옮긴다
- [x] 4.7 `FileScreen`을 상태와 이벤트를 수집하는 부분과 상태와 콜백만 받는 내용 컴포저블로 나눈다. 플로팅 메뉴와 상세 메뉴의 펼침은 화면에 남기고 뒤로 가기 순서를 유지한다
- [x] 4.8 내용 컴포저블에 상태별 프리뷰를 작성한다. 나의 폴더 세 위치와 공유폴더 세 위치의 로딩, 내용, 빈 상태, 오류와 수정, 삭제, 나가기 모드를 다룬다
- [x] 4.9 `AppViewModels`, `MainApp`, `AppShell`, `AppNavHost`, `LoginSuccessNavigation`, `LogoutNavigation`, `fileGraph`, `OpenDeepLinkGraph`를 `FileViewModel` 하나로 연결한다. `AppShell`은 딤 여부만 파생해 읽고, 공유 링크 상세는 현재 상태 값을 바로 읽는다
- [x] 4.10 `FolderStateViewModel`, `EditStateViewModel`, `DeleteStateViewModel`, `LeaveStateViewModel`을 지운다

## 5. 공유 시트 상태

- [x] 5.1 폴더 트리 조회와 링크 생성 상태를 `ShareSheetState`로 옮긴다. 선택한 폴더가 바뀌면 링크 생성을, 시트를 닫으면 시트의 요청을 모두 취소한다
- [x] 5.2 `ShareBottomSheet`가 `ShareSheetState`와 콜백만 받게 하고 성공·실패 콜백, 요청 번호, 세션 번호를 지운다. 폴더 선택 단계와 복사 완료 안내, 시스템 공유 열기는 시트에 남긴다
- [x] 5.3 공유 시트에 상태별 프리뷰를 작성한다. 폴더 목록의 로딩, 공유할 폴더 없음, 조회 실패와 링크의 생성 전, 생성 중, 완료, 실패를 다룬다

## 6. 버그 수정

- [x] 6.1 폴더와 링크 요청이 실패하면 `FileEvent`로 알리고 화면이 공통 문구의 토스트를 띄운다. 닉네임과 색상 조회는 제외하고, 링크 분류는 모두 처리한 뒤 한 번만 알린다
- [x] 6.2 하위 폴더 추가와 이름 변경에서 `ApiError.Folder.NameConflict`를 이름 중복 안내로 처리한다. `HttpException` 분기와 쓰지 않게 된 예외 타입, `:feature:file:presentation`의 Retrofit 의존을 지운다
- [x] 6.3 상위 폴더를 열 때 이전 요청을 취소하고 다른 폴더의 목록을 비운 뒤 커서 없이 조회한다. 저장하던 커서를 지운다
- [x] 6.4 로그아웃하면 진행 중인 요청을 취소하고 상태 전체를 초기값으로 바꾼다. 정렬 저장은 취소하지 않는다. 로딩은 요청 식별자로 센다

## 7. 문서

- [x] 7.1 `docs/architecture.md`의 예외 표에서 `HttpException` 행을 지우고, `BaseViewModel`을 쓰지 않는 파일 기능의 ViewModel을 `DeepLinkHandlerViewModel`만 남긴다. `CategoryColorStyle` 노출 설명을 `FileState`에 맞게 고친다
- [x] 7.2 같은 표에 파일 화면의 상태, 액션, 이벤트 타입을 공개로 둔 이유와 다시 좁힐 시점을 적는다
- [x] 7.3 `docs/design-system.md`의 파일 색상 변경 설명과 링크가 바뀐 코드와 맞도록 고친다

## 8. 검증

- [x] 8.1 `:feature:file:domain`에 testFixtures를 켜 `FolderRepository`의 가짜 구현을, `:core:domain`의 testFixtures에 `CategoryRepository`의 가짜 구현을 추가하고 `:feature:file:presentation`의 단위 테스트와 계측 테스트에 연결한다
- [x] 8.2 `FolderStateViewModelTest`, `LeaveStateViewModelTest`, `AcceptedSharedFolderNavigationTest`를 `FileState`와 `FileViewModel` 기준으로 옮기고, 지운 경로를 다루던 `DeepLinkHandlerViewModelTest`의 테스트를 지운다
- [x] 8.3 상태 전환 함수의 단위 테스트를 작성한다. 위치 이동, 위치별 모드 규칙, 뒤로 가기의 순서, 탭 재선택을 다룬다
- [x] 8.4 `FileViewModel`의 나의 폴더 단위 테스트를 작성한다. 조회의 성공과 실패, 연달아 연 폴더의 늦은 응답, 추가와 이름 변경의 중복, 요청 후 모드 종료, 링크 분류의 일부 실패를 다룬다
- [x] 8.5 `FileViewModel`의 공유폴더 단위 테스트를 작성한다. 세 위치의 상태, 나가기의 성공·실패·갱신 실패, 나가기 중복 요청, 상세에서 나간 뒤의 재조회 생략을 다룬다
- [x] 8.6 공유 시트의 단위 테스트를 작성한다. 폴더 목록 조회 실패, 링크 생성 실패, 생성 중 폴더 변경과 시트 닫기를 다룬다
- [x] 8.7 로그아웃의 단위 테스트를 작성한다. 상태 전체의 초기화, 요청 중 로그아웃, 로그아웃 직후 새 요청의 로딩 유지, 정렬 저장의 완료를 다룬다
- [x] 8.8 `ParentFolderSortSaver`의 단위 테스트를 작성한다. 연달아 바꾼 정렬의 저장 순서와 저장 중 읽기를 다룬다
- [x] 8.9 `DeepLinkHandlerViewModel`의 초대 수락 단위 테스트를 작성한다. 로그인 정보 없음, 연달아 연 초대, 로그아웃 정리를 다룬다
- [x] 8.10 `buildInvitationLink`의 계측 테스트를 작성한다. 토큰, 전체 링크, 빈 토큰, 인코딩이 필요한 문자를 다룬다
- [x] 8.11 파일 화면의 계측 테스트를 작성한다. 뒤로 가기의 순서, 모드별 폴더 누르기와 길게 누르기, 다시 시도 버튼, 이름 중복 안내창, 요청 실패 이벤트의 처리를 다룬다
- [x] 8.12 공유 시트의 계측 테스트를 실제 `FileViewModel`과 가짜 저장소로 작성한다. 폴더 선택부터 링크 생성 성공까지와 생성 실패 후 다시 만들기를 다룬다
- [ ] 8.13 3.4, 4.8, 5.3의 프리뷰를 렌더링해 바꾸기 전의 화면과 색, 간격, 정렬, 문구가 같은지 대조하고, 글자 200%에서 내용이 잘리지 않는지 확인한다
- [x] 8.14 `:app:assembleDebug`를 통과시킨다
- [x] 8.15 모든 모듈의 단위 테스트를 통과시킨다
- [x] 8.16 `:feature:file:presentation`의 계측 테스트를 통과시킨다
- [x] 8.17 `:app:minifyReleaseWithR8`을 통과시킨다
- [x] 8.18 코드 검색으로 지운 ViewModel 4개의 참조가 남지 않았고, `:feature:file:presentation`에 `retrofit2` 참조가 없고, 하위 컴포넌트가 ViewModel을 받지 않으며, `FileState`와 `FileAction`을 로그에 남기지 않는지 확인한다
