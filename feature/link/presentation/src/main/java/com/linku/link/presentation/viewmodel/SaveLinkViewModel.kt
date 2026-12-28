package com.linku.link.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.core.domain.error.AppError
import com.linku.core.domain.model.CategoryType
import com.linku.core.domain.model.LinkSimpleInfo
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.util.UrlValidationResult
import com.linku.core.presentation.util.validateUrlInput
import com.linku.link.domain.usecase.CheckLinkUseCase
import com.linku.link.presentation.util.toToastMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * 링크 저장 화면의 입력을 보관하고 링크를 저장하는 ViewModel입니다.
 *
 * 저장 화면의 백스택 항목에 묶이므로 화면을 닫으면 작성하던 내용과 진행 중인 저장 요청이 함께 사라집니다.
 *
 * @param linkuRepository 링크를 저장
 * @param userRepository 상황 목록을 정할 사용자의 직업을 제공
 * @param authPreference 직업을 조회할 사용자 ID를 제공하고, 마지막으로 저장한 URL을 보관
 * @param checkLinkUseCase 저장하기 전에 링크를 확인
 * @param analyticsLogger 링크 저장을 기록
 */
@HiltViewModel
internal class SaveLinkViewModel @Inject constructor(
    private val linkuRepository: LinkuRepository,
    private val userRepository: UserRepository,
    private val authPreference: AuthPreference,
    private val checkLinkUseCase: CheckLinkUseCase,
    private val analyticsLogger: AnalyticsLogger,
) : BaseViewModel<SaveLinkState, SaveLinkAction, SaveLinkEvent>(
    // 상황 목록이 기본 직업에서 실제 직업으로 바뀌며 깜빡이지 않도록 보관된 직업으로 시작
    SaveLinkState(jobId = userRepository.cachedUserInfo.value?.jobId),
) {

    /** 마지막으로 전달받은 URL. 화면이 다시 만들어져 같은 URL이 또 와도 작성하던 내용을 지키는 데 사용 */
    private var receivedUrl = ""

    private var saveJob: Job? = null

    init {
        loadUserJob()
    }

    override fun onAction(action: SaveLinkAction) {
        when (action) {
            is SaveLinkAction.OnUrlReceive -> receiveUrl(action.url)
            is SaveLinkAction.OnImageSelect -> updateState { copy(image = action.image) }
            SaveLinkAction.OnImageDelete -> updateState { copy(image = null) }
            is SaveLinkAction.OnUrlChange -> updateState { copy(url = action.url) }
            is SaveLinkAction.OnTitleChange -> updateState { copy(title = action.title) }
            is SaveLinkAction.OnMemoChange -> updateState { copy(memo = action.memo) }
            is SaveLinkAction.OnEmotionSelect -> updateState { copy(selectedEmotionId = action.emotionId) }
            is SaveLinkAction.OnSituationClick -> updateState {
                copy(selectedSituationId = action.situationId.takeUnless { selectedSituationId == it })
            }

            SaveLinkAction.OnSaveClick -> save()
        }
    }

    /** 사용자의 최신 직업을 조회합니다. 실패하면 보관된 직업을 그대로 사용합니다. */
    private fun loadUserJob() {
        viewModelScope.launch {
            try {
                val userId = authPreference.getUserId()?.takeIf { it > 0L } ?: return@launch
                val userInfo = userRepository.getUserInfo(userId).getOrThrow()
                updateState { copy(jobId = userInfo.jobId) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("SaveLinkViewModel").e(error, "loadUserJob failed")
            }
        }
    }

    /**
     * 화면이 열린 채 다른 URL을 받으면 작성하던 내용을 새 URL만 채운 내용으로 바꿉니다.
     *
     * @param url 이동 인자로 받은 URL. 마지막으로 받은 URL과 같으면 무시함
     */
    private fun receiveUrl(url: String) {
        if (url == receivedUrl) return
        receivedUrl = url

        // 지운 내용의 저장이 끝나 새로 채운 화면을 떠나지 않도록 진행 중인 요청도 취소
        saveJob?.cancel()
        updateState { SaveLinkState(url = url, jobId = jobId) }
    }

    /**
     * 작성한 링크를 확인한 뒤 저장합니다. 실패하면 작성한 내용을 유지해 다시 저장할 수 있게 합니다.
     */
    private fun save() {
        val currentState = state.value

        if (currentState.isSaving) {
            sendToast("링크를 저장하고 있어요.")
            return
        }

        // 형식이 잘못된 URL은 요청을 보내지 않고 안내
        val currentUrl = currentState.url.trim()
        val validationResult = validateUrlInput(currentUrl)
        if (validationResult != UrlValidationResult.Valid) {
            sendToast(validationResult.toToastMessage())
            return
        }

        updateState { copy(isSaving = true) }

        saveJob = viewModelScope.launch {
            try {
                // 저장하는 동안 사용자가 바뀌어도 요청한 사용자로 기록하도록 먼저 읽음
                val savingUserId = readUserId()

                try {
                    checkLinkUseCase(currentUrl)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: AppError) {
                    sendToast(error.displayMessage)
                    return@launch
                }

                val saved = saveLink(state = currentState, url = currentUrl)
                rememberSavedUrl(url = currentUrl, userId = savingUserId)

                sendToast("링크가 저장되었어요.")
                sendEvent(SaveLinkEvent.NavigateToLinkDetail(saved.userLinkuId))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("SaveLinkViewModel").e(error, "save link failed")
                sendToast("링크 저장에 실패했어요. 다시 시도해 주세요.")
            } finally {
                updateState { copy(isSaving = false) }
            }
        }
    }

    /** 저장을 요청한 사용자 ID를 읽습니다. 읽지 못해도 저장은 계속하도록 `null`을 돌려줍니다. */
    private suspend fun readUserId(): Long? =
        try {
            authPreference.getUserId()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Timber.tag("SaveLinkViewModel").e(error, "failed to read user before saving link")
            null
        }

    /**
     * 링크를 서버에 저장하고 분석 이벤트를 남깁니다.
     *
     * @param state 저장 버튼을 누른 시점의 입력
     * @param url 형식 검사를 통과한 URL
     * @return 저장된 링크
     */
    private suspend fun saveLink(state: SaveLinkState, url: String): LinkSimpleInfo {
        val saved = linkuRepository.saveNewLink(
            image = state.image,
            url = url,
            title = state.title.ifBlank { null },
            memo = state.memo.ifBlank { null },
            emotionId = state.selectedEmotionId,
            situationId = state.selectedSituationId,
        )

        // 서버가 카테고리를 내려주지 않은 경우에도 저장 이벤트는 누락하지 않도록 '기타'로 기록
        analyticsLogger.log(AnalyticsEvent.LinkSaved(saved.categoryType ?: CategoryType.ETC))

        return saved
    }

    /**
     * 저장한 URL을 클립보드 안내로 다시 권하지 않도록 기록합니다.
     *
     * 기록하지 못해도 서버 저장은 이미 끝났으므로 성공으로 다룹니다.
     *
     * @param url 저장한 URL
     * @param userId 저장을 요청한 사용자 ID. 읽지 못했으면 `null`이고 기록하지 않음
     */
    private suspend fun rememberSavedUrl(url: String, userId: Long?) {
        if (userId == null) return

        try {
            authPreference.saveLastSavedLinkUrl(
                url = url,
                savedAtMillis = System.currentTimeMillis(),
                userId = userId,
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Timber.tag("SaveLinkViewModel").e(error, "failed to persist saved link URL")
        }
    }

    private fun sendToast(message: String) {
        sendEvent(SaveLinkEvent.ShowToast(message))
    }
}
