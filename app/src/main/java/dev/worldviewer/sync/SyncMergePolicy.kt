package dev.worldviewer.sync

import dev.worldviewer.reader.ReadingPosition
import dev.worldviewer.reader.SavedChapterTranslation

enum class SyncAction { NONE, UPLOAD, DOWNLOAD }

object SyncMergePolicy {
    fun position(local: ReadingPosition?, remote: ReadingPosition?,
        localModifiedAt: Long, remoteModifiedAt: Long): SyncAction = when {
        local == remote -> SyncAction.NONE
        local == null -> SyncAction.DOWNLOAD
        remote == null -> SyncAction.UPLOAD
        localModifiedAt > remoteModifiedAt -> SyncAction.UPLOAD
        else -> SyncAction.DOWNLOAD
    }

    fun translation(local: SavedChapterTranslation?, remote: SavedChapterTranslation?): SyncAction = when {
        local == null && remote == null -> SyncAction.NONE
        local == null -> SyncAction.DOWNLOAD
        remote == null -> SyncAction.UPLOAD
        local.createdAtEpochMillis > remote.createdAtEpochMillis -> SyncAction.UPLOAD
        remote.createdAtEpochMillis > local.createdAtEpochMillis -> SyncAction.DOWNLOAD
        else -> SyncAction.NONE
    }
}
