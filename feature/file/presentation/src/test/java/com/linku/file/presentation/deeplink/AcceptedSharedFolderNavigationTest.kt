package com.linku.file.presentation.deeplink

import com.linku.file.domain.model.AcceptedInvitation
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.presentation.navigation.FileInitialLocation
import org.junit.Assert.assertEquals
import org.junit.Test

/** 초대 수락 결과를 파일 화면이 처음 열 위치로 변환하는 규칙을 검증합니다. */
class AcceptedSharedFolderNavigationTest {

    /** 수락된 최상위 공유 폴더가 소유자 정보와 함께 파일 화면의 처음 위치로 변환되는지 검증합니다. */
    @Test
    fun `accepted root folder resolves detail destination`() {
        val result = acceptedResult(
            acceptedFolderId = 591L,
            sharedFolders = listOf(
                sharedOwner(
                    userId = 10L,
                    nickname = "공유자",
                    folders = listOf(folder(folderId = 591L, folderName = "공유 폴더")),
                ),
            ),
        )

        assertEquals(
            FileInitialLocation.SharedFolder(
                ownerUserId = 10L,
                ownerNickname = "공유자",
                folderId = 591L,
                folderName = "공유 폴더",
            ),
            result.toFileInitialLocation(),
        )
    }

    /** 공유 폴더 트리의 하위 폴더도 식별자로 탐색되는지 검증합니다. */
    @Test
    fun `accepted nested folder resolves detail destination`() {
        val nestedFolder = folder(folderId = 592L, folderName = "하위 공유 폴더")
        val result = acceptedResult(
            acceptedFolderId = nestedFolder.folderId,
            sharedFolders = listOf(
                sharedOwner(
                    userId = 11L,
                    nickname = "다른 공유자",
                    folders = listOf(
                        folder(
                            folderId = 591L,
                            folderName = "상위 공유 폴더",
                            children = listOf(nestedFolder),
                        ),
                    ),
                ),
            ),
        )

        assertEquals(
            FileInitialLocation.SharedFolder(
                ownerUserId = 11L,
                ownerNickname = "다른 공유자",
                folderId = 592L,
                folderName = "하위 공유 폴더",
            ),
            result.toFileInitialLocation(),
        )
    }

    /** 갱신 목록에 수락된 폴더가 없으면 공유폴더 그룹을 여는지 검증합니다. */
    @Test
    fun `missing accepted folder resolves shared folder groups`() {
        val result = acceptedResult(
            acceptedFolderId = 999L,
            sharedFolders = listOf(
                sharedOwner(
                    userId = 10L,
                    nickname = "공유자",
                    folders = listOf(folder(folderId = 591L, folderName = "공유 폴더")),
                ),
            ),
        )

        assertEquals(FileInitialLocation.SharedFolderGroups, result.toFileInitialLocation())
    }

    /** 수락한 뒤 목록을 불러오지 못했으면 공유폴더 그룹을 여는지 검증합니다. */
    @Test
    fun `missing shared folders resolves shared folder groups`() {
        val result = acceptedResult(acceptedFolderId = 591L, sharedFolders = null)

        assertEquals(FileInitialLocation.SharedFolderGroups, result.toFileInitialLocation())
    }

    /** 테스트에 사용할 초대 수락 성공 결과를 생성합니다. */
    private fun acceptedResult(
        acceptedFolderId: Long,
        sharedFolders: List<SharedFolderInfo>?,
    ) = AcceptedInvitation(
        folderId = acceptedFolderId,
        sharedFolders = sharedFolders,
    )

    /** 테스트에 사용할 공유 폴더 소유자 그룹을 생성합니다. */
    private fun sharedOwner(
        userId: Long,
        nickname: String,
        folders: List<FolderSimpleInfo>,
    ) = SharedFolderInfo(
        userId = userId,
        nickname = nickname,
        folders = folders,
    )

    /** 테스트에 사용할 폴더 트리 항목을 생성합니다. */
    private fun folder(
        folderId: Long,
        folderName: String,
        children: List<FolderSimpleInfo> = emptyList(),
    ) = FolderSimpleInfo(
        folderId = folderId,
        folderName = folderName,
        parentFolderId = 0L,
        isBookmarked = false,
        children = children,
    )
}
