package com.linku.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata

/**
 * 화면마다 ViewModel 보관소를 만들고, 화면이 스택에서 빠지면 정리하는 데코레이터입니다.
 *
 * 라이브러리의 기본 데코레이터는 보관소를 `contentKey`로만 구분해, 같은 링크 상세를 두 탭에 열면 ViewModel을
 * 함께 씁니다. 여기서는 스택 이름까지 더해 구분합니다. [sharedViewModelParent]로 부모를 지정한 화면은
 * [LocalSharedViewModelStoreOwner]로 부모의 ViewModel도 얻을 수 있습니다.
 *
 * @param stackName 화면이 쌓이는 스택의 이름
 * @param provider 모든 스택이 함께 쓰는 보관소
 */
internal class StackViewModelStoreNavEntryDecorator(
    stackName: String,
    provider: ViewModelStoreProvider,
) : NavEntryDecorator<NavKey>(
    onPop = { contentKey -> provider.clearKey(stackName to contentKey) },
    decorate = { entry -> ViewModelStoreEntry(stackName, provider, entry) },
)

/**
 * 화면에 자기 보관소와 부모의 보관소를 제공합니다.
 *
 * @param stackName 화면이 쌓이는 스택의 이름
 * @param provider 모든 스택이 함께 쓰는 보관소
 * @param entry 그릴 화면
 */
@Composable
private fun ViewModelStoreEntry(
    stackName: String,
    provider: ViewModelStoreProvider,
    entry: NavEntry<NavKey>,
) {
    val owner = rememberViewModelStoreOwner(stackName to entry.contentKey, provider)
    val parentContentKey = entry.metadata[SharedViewModelParentKey]

    if (parentContentKey == null) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { entry.Content() }
    } else {
        CompositionLocalProvider(
            LocalViewModelStoreOwner provides owner,
            LocalSharedViewModelStoreOwner provides
                rememberViewModelStoreOwner(stackName to parentContentKey, provider),
        ) { entry.Content() }
    }
}

/** 부모 화면의 `contentKey`를 담는 메타데이터의 이름표입니다. */
private object SharedViewModelParentKey : NavMetadataKey<Any>

/**
 * ViewModel을 함께 쓸 부모 화면을 지정하는 메타데이터를 만듭니다.
 *
 * 부모는 항상 같은 스택의 아래에 있어야 합니다. 부모가 닫히면 함께 쓰던 ViewModel도 정리됩니다.
 *
 * @param contentKey 부모 화면을 등록할 때 정한 `contentKey`. [sharedContentKey]로 만듦
 * @return `entry`의 `metadata`에 넘길 값
 */
fun sharedViewModelParent(contentKey: Any): Map<String, Any> = metadata {
    put(SharedViewModelParentKey, contentKey)
}

/**
 * ViewModel을 함께 쓰는 부모 화면의 `contentKey`입니다.
 *
 * 부모를 등록할 때와 [sharedViewModelParent]로 가리킬 때 같은 값을 쓰도록 키의 타입 이름으로 만듭니다.
 * 부모 화면은 한 스택에 하나만 쌓여야 합니다.
 *
 * @param K 부모 화면의 키
 */
inline fun <reified K : NavKey> sharedContentKey(): Any = K::class.java.name

/** [sharedViewModelParent]로 지정한 부모 화면의 ViewModel을 얻을 때 쓰는 보관소입니다. */
val LocalSharedViewModelStoreOwner: ProvidableCompositionLocal<ViewModelStoreOwner> =
    staticCompositionLocalOf {
        error("부모 화면이 없음. entry의 metadata에 sharedViewModelParent를 지정해야 함")
    }
