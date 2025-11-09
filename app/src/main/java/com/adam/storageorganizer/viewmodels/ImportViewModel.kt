package com.adam.storageorganizer.viewmodels


import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.adam.storageorganizer.utils.importer.ImportWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ImportViewModel(app: Application) : AndroidViewModel(app) {

    private val wm = WorkManager.getInstance(app)

    val progress: StateFlow<ImportProgress> =
        wm.getWorkInfosByTagLiveData(TAG).asFlow()
            .map { infos ->
                val info = infos.firstOrNull()
                when {
                    info == null -> ImportProgress.Idle
                    info.state == WorkInfo.State.RUNNING ->
                        ImportProgress.Running(info.progress.getInt(ImportWorker.KEY_IMPORTED, 0))
                    info.state.isFinished ->
                        ImportProgress.Finished(
                            info.outputData.getInt(ImportWorker.KEY_IMPORTED, 0),
                            info.state == WorkInfo.State.SUCCEEDED
                        )
                    else -> ImportProgress.Idle
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, ImportProgress.Idle)

    fun enqueue(uri: Uri) {
        val req = OneTimeWorkRequestBuilder<ImportWorker>()
            .setInputData(workDataOf(ImportWorker.KEY_URI to uri.toString()))
            .addTag(TAG)
            .build()
        wm.enqueueUniqueWork(UNIQUE, ExistingWorkPolicy.REPLACE, req)
    }

    companion object {
        private const val UNIQUE = "bulk_import"
        private const val TAG = "bulk_import_tag"
    }
}

sealed interface ImportProgress {
    data object Idle : ImportProgress
    data class Running(val processed: Int) : ImportProgress
    data class Finished(val imported: Int, val success: Boolean) : ImportProgress
}