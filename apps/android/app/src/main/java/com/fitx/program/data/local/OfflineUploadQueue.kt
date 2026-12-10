package com.fitx.program.data.local

import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SyncStatus {
    PENDING_SYNC,
    SYNCED,
    FAILED
}

sealed interface QueuedUpload {
    val queueId: String
    val queuedAtMillis: Long
    val syncStatus: SyncStatus
    val retryCount: Int
    val lastError: String?

    data class GymUploadItem(
        override val queueId: String,
        override val queuedAtMillis: Long,
        override val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC,
        override val retryCount: Int = 0,
        override val lastError: String? = null,
        val payload: DailyGymUpload
    ) : QueuedUpload

    data class FoodUploadItem(
        override val queueId: String,
        override val queuedAtMillis: Long,
        override val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC,
        override val retryCount: Int = 0,
        override val lastError: String? = null,
        val payload: DailyFoodUpload
    ) : QueuedUpload
}

data class SyncBatchResult(
    val syncedCount: Int,
    val failedCount: Int
)

/**
 * Offline-first upload queue for gym sessions and daily food logs recorded without signal.
 * Phase 4 persists these items via Room and triggers [flush] from WorkManager on reconnect.
 */
class OfflineUploadQueue {

    private val _items = MutableStateFlow<List<QueuedUpload>>(emptyList())
    val items: StateFlow<List<QueuedUpload>> = _items.asStateFlow()

    fun enqueueGymUpload(upload: DailyGymUpload, nowMillis: Long = System.currentTimeMillis()) {
        val item = QueuedUpload.GymUploadItem(
            queueId = "q-gym-${upload.id}",
            queuedAtMillis = nowMillis,
            payload = upload
        )
        _items.value = _items.value + item
    }

    fun enqueueFoodUpload(upload: DailyFoodUpload, nowMillis: Long = System.currentTimeMillis()) {
        val item = QueuedUpload.FoodUploadItem(
            queueId = "q-food-${upload.id}",
            queuedAtMillis = nowMillis,
            payload = upload
        )
        _items.value = _items.value + item
    }

    fun pendingItems(): List<QueuedUpload> =
        _items.value.filter { it.syncStatus != SyncStatus.SYNCED }

    fun flush(sender: (QueuedUpload) -> Result<Unit>): SyncBatchResult {
        var synced = 0
        var failed = 0

        _items.value = _items.value.map { item ->
            if (item.syncStatus == SyncStatus.SYNCED) {
                item
            } else {
                val result = sender(item)
                if (result.isSuccess) {
                    synced++
                    when (item) {
                        is QueuedUpload.GymUploadItem ->
                            item.copy(syncStatus = SyncStatus.SYNCED, lastError = null)
                        is QueuedUpload.FoodUploadItem ->
                            item.copy(syncStatus = SyncStatus.SYNCED, lastError = null)
                    }
                } else {
                    failed++
                    val err = result.exceptionOrNull()?.message ?: "Sync failed"
                    when (item) {
                        is QueuedUpload.GymUploadItem -> item.copy(
                            syncStatus = SyncStatus.FAILED,
                            retryCount = item.retryCount + 1,
                            lastError = err
                        )
                        is QueuedUpload.FoodUploadItem -> item.copy(
                            syncStatus = SyncStatus.FAILED,
                            retryCount = item.retryCount + 1,
                            lastError = err
                        )
                    }
                }
            }
        }

        return SyncBatchResult(syncedCount = synced, failedCount = failed)
    }
}
