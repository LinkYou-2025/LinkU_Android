package com.linku.core.data.session

import com.linku.core.domain.model.user.UserInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 로그인한 사용자의 정보와 닉네임을 메모리에 보관합니다.
 *
 * 세션을 끝내는 쪽과 사용자 정보를 조회하는 쪽이 함께 사용합니다. 토큰 재발급에서도 세션을 끝내므로,
 * 순환 의존이 생기지 않도록 다른 저장소나 API에 의존하지 않습니다.
 *
 * 조회를 시작할 때의 [sessionNumber]를 결과와 함께 넘기면, 그사이 세션이 끝났을 때 결과를 버립니다.
 */
@Singleton
class UserSessionCache @Inject constructor() {

    private val lock = Any()

    private val _userInfo = MutableStateFlow<UserInfo?>(null)

    /** 마지막으로 조회한 사용자 정보. 조회한 적이 없거나 세션이 끝났으면 `null` */
    val userInfo: StateFlow<UserInfo?> = _userInfo.asStateFlow()

    private val _nickname = MutableStateFlow<String?>(null)

    /** 화면에 보일 닉네임. 아직 알 수 없으면 `null`, 조회에 실패해 알 수 없으면 빈 문자열 */
    val nickname: StateFlow<String?> = _nickname.asStateFlow()

    /** 진행 중인 조회가 유효한지 구분하는 번호. 세션이 끝나거나 프로필을 수정하면 바뀜 */
    @Volatile
    var sessionNumber: Int = 0
        private set

    /**
     * 조회한 사용자 정보와 닉네임을 보관합니다.
     *
     * @param info 서버에서 조회한 사용자 정보
     * @param requestedAt 조회를 시작할 때의 [sessionNumber]
     */
    fun saveUserInfo(info: UserInfo, requestedAt: Int) = saveIfCurrent(requestedAt) {
        _userInfo.value = info
        if (info.nickname.isNotBlank()) _nickname.value = info.nickname
    }

    /**
     * 조회한 닉네임을 보관합니다.
     *
     * @param nickname 서버에서 조회한 닉네임
     * @param requestedAt 조회를 시작할 때의 [sessionNumber]
     * @return 보관했으면 `true`. 그사이 세션이 끝났으면 `false`
     */
    fun saveNickname(nickname: String, requestedAt: Int): Boolean = saveIfCurrent(requestedAt) {
        _nickname.value = nickname
    }

    /**
     * 아직 닉네임을 모를 때만 대신 보일 값을 보관합니다. 이미 받은 닉네임은 덮지 않습니다.
     *
     * @param nickname 기기에 저장된 닉네임. 알 수 없으면 빈 문자열
     * @param requestedAt 값을 읽기 시작할 때의 [sessionNumber]
     */
    fun saveFallbackNickname(nickname: String, requestedAt: Int) = saveIfCurrent(requestedAt) {
        if (_nickname.value.isNullOrBlank()) _nickname.value = nickname
    }

    /**
     * 수정한 닉네임을 바로 반영하고, 수정하기 전에 시작한 조회의 결과를 버리게 합니다.
     *
     * @param nickname 서버에 저장한 닉네임
     * @param requestedAt 수정을 시작할 때의 [sessionNumber]
     * @return 반영했으면 `true`. 그사이 세션이 끝났으면 `false`
     */
    fun applyEditedNickname(nickname: String, requestedAt: Int): Boolean =
        saveIfCurrent(requestedAt) {
            sessionNumber++
            _nickname.value = nickname
            _userInfo.value = _userInfo.value?.copy(nickname = nickname)
        }

    /** 보관한 정보를 모두 지우고, 진행 중이던 조회의 결과를 버리게 합니다. */
    fun clear() {
        synchronized(lock) {
            sessionNumber++
            _userInfo.value = null
            _nickname.value = null
        }
    }

    /** 확인과 저장 사이에 세션이 끝나지 않도록 [clear]와 같은 잠금 안에서 저장합니다. */
    private fun saveIfCurrent(requestedAt: Int, save: () -> Unit): Boolean = synchronized(lock) {
        if (requestedAt != sessionNumber) return@synchronized false
        save()
        true
    }
}
