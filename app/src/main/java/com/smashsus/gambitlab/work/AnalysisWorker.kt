package com.smashsus.gambitlab.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smashsus.gambitlab.R
import com.smashsus.gambitlab.core.AnalysisCancelledException
import com.smashsus.gambitlab.core.AnalysisEngine
import com.smashsus.gambitlab.core.Engine
import com.smashsus.gambitlab.core.QueueState
import com.smashsus.gambitlab.data.AppGraph
import java.util.concurrent.TimeUnit

/**
 * Background worker that drains the analysis queue, one game at a time.
 * Uses WorkManager so analysis keeps going when the app is in the background and survives
 * process death. Each run has an 8 minute budget; if the queue is not empty afterwards the
 * work is retried with backoff and picks up where it left off.
 */
class AnalysisWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        AppGraph.init(applicationContext)
        val store = AppGraph.store
        val startMs = System.currentTimeMillis()
        val budgetMs = 8 * 60 * 1000L
        var processed = 0
        var hadErrors = 0

        while (true) {
            if (isStopped) {
                store.saveProgress(QueueState())
                return Result.retry()
            }
            val snapshot = store.state.value
            val nextId = snapshot.queue.firstOrNull() ?: break
            val game = snapshot.game(nextId)
            if (game == null) {
                store.dequeue(nextId)
                continue
            }
            val ms = snapshot.settings.analysisMs
            val base = QueueState(
                running = true,
                total = snapshot.queue.size,
                done = processed,
                currentGameId = nextId,
                currentPly = 0,
                currentTotalPlies = game.movesSan.size + 1,
                message = "Analyzing ${game.white} vs ${game.black}"
            )
            store.saveProgress(base)
            val report = try {
                AnalysisEngine.analyzeGame(
                    game = game,
                    settings = AnalysisEngine.Settings(moveTimeMs = ms, maxDepth = AnalysisEngine.depthForTime(ms)),
                    engine = Engine(),
                    onProgress = { ply, total ->
                        store.saveProgress(base.copy(currentPly = ply, currentTotalPlies = total))
                    },
                    shouldCancel = { isStopped || System.currentTimeMillis() - startMs > budgetMs }
                )
            } catch (e: AnalysisCancelledException) {
                store.saveProgress(QueueState())
                return Result.retry()
            } catch (e: Exception) {
                // Skip a broken game so it can't block the rest of the queue.
                hadErrors++
                store.dequeue(nextId)
                continue
            }
            store.saveReport(report)
            processed++
        }

        val remaining = store.state.value.queue
        if (remaining.isNotEmpty()) {
            store.saveProgress(QueueState())
            return Result.retry()
        }
        store.saveProgress(
            QueueState(
                running = false,
                total = processed,
                done = processed,
                message = when {
                    processed > 0 -> "Analysis complete — $processed game(s) analyzed"
                    hadErrors > 0 -> "Some games could not be analyzed"
                    else -> "Queue empty"
                }
            )
        )
        if (processed > 0) notifyComplete(processed)
        return Result.success()
    }

    private fun notifyComplete(count: Int) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "gambitlab_analysis"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(channelId, "Game analysis", NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "Background game analysis updates"
                    }
                )
            }
            val notification = NotificationCompat.Builder(applicationContext, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("GambitLab analysis ready")
                .setContentText("$count game${if (count == 1) "" else "s"} analyzed in the background")
                .setAutoCancel(true)
                .build()
            nm.notify(1001, notification)
        } catch (_: Exception) {
        }
    }
}

object AnalysisScheduler {
    const val WORK_NAME = "gambitlab_analysis_queue"

    fun enqueue(context: Context) {
        try {
            val request = OneTimeWorkRequestBuilder<AnalysisWorker>()
                .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
                .addTag("analysis")
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        } catch (_: Exception) {
        }
    }

    fun cancel(context: Context) {
        try {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        } catch (_: Exception) {
        }
    }
}
