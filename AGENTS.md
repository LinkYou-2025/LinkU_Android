# 프로젝트 개요

LinkU(링큐)는 링크를 저장하고 폴더로 정리하며, 저장한 링크를 바탕으로 큐레이션을 제공하는 안드로이드 앱입니다. 멀티 모듈 구조와 MVI의 단방향 데이터 흐름을 적용한 MVVM 패턴으로 구성합니다.

# 모듈 구조

- `:app`: 앱 진입점, 화면 이동 연결, Hilt 조립
- `:core:{domain,data,database,design-system,presentation,navigation}`: 둘 이상의 기능이 함께 쓰는 코드
- `:feature:<기능>:{presentation,domain,data}`: 한 기능의 코드. 필요한 레이어만 만듭니다.

기능끼리, `presentation`과 `data`끼리는 의존하지 않습니다. `domain`은 순수 Kotlin이며 `:core:domain`에만 의존합니다. 패키지는 `com.linku.core.<이름>`, `com.linku.<기능>.<레이어>`를 씁니다. 자세한 기준은 `docs/architecture.md`를 따릅니다.

# 기술 스택

정확한 버전은 `gradle/libs.versions.toml`을 기준으로 합니다.

- 언어: Kotlin
- UI: Jetpack Compose (Material 3), Navigation 3
- 비동기 처리: Kotlin Coroutines & Flow
- 의존성 주입: Dagger Hilt (KSP)
- 네트워크: Retrofit2 + OkHttp
- 로컬 저장소: Room, DataStore
- 페이징: Paging 3
- 이미지 로딩: Coil
- 소셜 로그인: Kakao SDK, Google Credential Manager
- 로깅: Timber. 토큰, 비밀번호, 이메일, 인증 코드, 닉네임은 남기지 않습니다.
- 푸시 알림 및 분석: Firebase Cloud Messaging, Firebase Analytics

# 커밋 메시지 컨벤션

커밋 메시지는 [Gitmoji](https://gitmoji.dev/)와 타입을 함께 사용하여 다음 형식으로 작성합니다. 제목과 본문 사이에는 빈 줄을 추가합니다.

```text
[깃모지] [타입]([범위]): [제목] (#[이슈 번호])

[본문(선택)]
```

- `범위`: 변경한 모듈이나 기능의 이름입니다. ex) `design`, `curation`. 특정하기 어려우면 괄호까지 생략합니다.
- `이슈 번호`: 관련 이슈가 있을 때 작성합니다.
- `본문`: 제목만으로 설명이 부족할 때 변경 내용과 이유를 목록으로 작성합니다.

타입과 깃모지는 다음 표에 맞춰 사용합니다.

| 깃모지 | 타입 | 사용하는 경우 |
| :---: | --- | --- |
| ✨ | `feat` | 새로운 기능 추가 |
| 🐛 | `fix` | 버그 수정 |
| 🚑️ | `hotfix` | 배포된 버전의 긴급 버그 수정 |
| ♻️ | `refactor` | 동작 변경 없는 코드 구조 개선, 파일 및 패키지 이동 |
| 💄 | `design` | UI 및 화면 스타일 변경 |
| 🎨 | `style` | 코드 포맷팅 및 정리 |
| ⚡️ | `perf` | 성능 개선 |
| ✅ | `test` | 테스트 추가 및 수정 |
| 📝 | `docs` | 문서, 주석 및 KDoc 추가, 수정 |
| ⬆️ | `build` | 의존성 버전 상향 |
| 👷 | `ci` | CI 워크플로 추가 및 수정 |
| 🔧 | `chore` | 설정 변경, 미사용 코드 삭제, 릴리즈 버전 변경 등 기타 작업 |
| ⏪️ | `revert` | 이전 커밋 되돌리기 |

예시)

```text
🐛 fix(login): 키보드 콜백이 호출되지 않는 버그 수정 (#123)

- 입력란의 포커스가 해제될 때 콜백이 누락되던 문제 수정
- 키보드 완료 버튼 동작을 확인하는 테스트 추가
```

# Coding Guidelines

Behavioral guidelines to reduce common LLM coding mistakes. Merge with project-specific instructions as needed.

**Tradeoff:** These guidelines bias toward caution over speed. For trivial tasks, use judgment.

## 1. Think Before Coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

Before implementing:
- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them - don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

## 2. Simplicity First

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it.

Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

## 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken.
- Match existing style, even if you'd do it differently.
- If you notice unrelated dead code, mention it - don't delete it.

When your changes create orphans:
- Remove imports/variables/functions that YOUR changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: Every changed line should trace directly to the user's request.

## 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:
- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"
- "Refactor X" → "Ensure tests pass before and after"

For multi-step tasks, state a brief plan:
```
1. [Step] → verify: [check]
2. [Step] → verify: [check]
3. [Step] → verify: [check]
```

Strong success criteria let you loop independently. Weak criteria ("make it work") require constant clarification.

---

**These guidelines are working if:** fewer unnecessary changes in diffs, fewer rewrites due to overcomplication, and clarifying questions come before implementation rather than after mistakes.
