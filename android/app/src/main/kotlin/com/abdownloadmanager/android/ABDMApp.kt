package com.abdownloadmanager.android

import android.app.Application
import co.touchlab.kermit.Severity
import com.abdownloadmanager.android.di.Di
import com.abdownloadmanager.android.util.ABDMAppManager
import com.abdownloadmanager.android.util.AndroidGlobalExceptionHandler
import com.abdownloadmanager.android.util.AppInfo
import com.abdownloadmanager.shared.ApplicationBackgroundTracker
import com.abdownloadmanager.shared.repository.BaseAppRepository
import com.abdownloadmanager.shared.util.appinfo.PreviousVersion
import com.abdownloadmanager.shared.util.schemakt.initializeForABDM
import io.github.amir1376.schemakt.Schema
import ir.amirab.util.logger.AppLogger
import kotlinx.coroutines.CoroutineScope
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class ABDMApp : Application(), KoinComponent {
    val appManager: ABDMAppManager by inject()
    val appRepository: BaseAppRepository by inject()
    val previousVersion: PreviousVersion by inject()
    val scope: CoroutineScope by inject()
    override fun onCreate() {
        super.onCreate()
        AppInfo.init(this)
        AppLogger.init(
            writeToConsole = true,
            logFilePath = null,
            minSeverity = Severity.Verbose,
        )
        Di.boot(this)
        // the temporary stream diagnostics of 1.12.0+009/+010 are gone: remove what they left
        Thread { runCatching { getExternalFilesDir(null)?.resolve("diag/stream")?.deleteRecursively() } }.start()
        Schema.initializeForABDM()
        ApplicationBackgroundTracker.boot(this)
        appRepository.boot()
        previousVersion.boot()
        Thread.setDefaultUncaughtExceptionHandler(
            AndroidGlobalExceptionHandler(
                this,
                Thread.getDefaultUncaughtExceptionHandler(),
            )
        )
        appManager.boot()
    }
}
