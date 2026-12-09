package com.skywhisper.weather.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.Operation
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import com.skywhisper.weather.MainActivity
import com.skywhisper.weather.SkyWhisperApp
import com.skywhisper.weather.data.local.AppDatabase
import com.skywhisper.weather.data.local.entity.SavedCityEntity
import com.skywhisper.weather.data.remote.WeatherApiFactory
import com.skywhisper.weather.data.remote.toQWeatherCoordinate
import com.skywhisper.weather.data.remote.dto.weather.toDomain
import com.skywhisper.weather.model.WeatherAlert
import java.io.EOFException
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import retrofit2.HttpException

/**
 * 定期查询默认关注城市的天气预警，并通过应用已创建的渠道发送通知。
 *
 * @param context WorkManager 提供的应用级上下文。
 * @param workerParams WorkManager 为本次任务提供的执行参数。
 */
class WeatherAlertWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    /**
     * 从 Room 获取一次城市快照，查询预警，并在具备通知权限时发布第一条预警。
     *
     * @return 已处理或无需通知时返回成功，临时网络异常在次数上限内重试，其他执行异常返回失败。
     * @throws CancellationException WorkManager 停止本次任务时向上游传播取消。
     */
    override suspend fun doWork(): Result {
        return try {
            // Room 已按关注顺序排序。没有默认标记时，使用列表中的第一个城市。
            val cities = AppDatabase.getInstance(applicationContext).cityDao().observeAll().first()
            val city = (cities.firstOrNull { it.isDefault } ?: cities.firstOrNull())
                ?: return Result.success()
            val alert = try {
                fetchFirstAlert(city)
            } catch (_: IOException) {
                currentCoroutineContext().ensureActive()
                // 短时断网可重试，持续不可达时等下一个周期，避免反复唤醒设备。
                return if (runAttemptCount < MAX_NETWORK_RETRIES) Result.retry() else Result.success()
            } ?: return Result.success()

            currentCoroutineContext().ensureActive()
            postNotification(city.cityId, alert)
            Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            Result.failure()
        }
    }

    /**
     * 使用已保存城市的坐标查询预警，并复用新版 DTO 映射。
     *
     * @param city 包含经纬度的已保存城市。
     * @return 映射后的第一条有效预警，接口不可用或列表为空时返回 null。
     * @throws IOException 请求遇到可能恢复的网络传输异常。
     * @throws CancellationException 查询协程被取消。
     */
    private suspend fun fetchFirstAlert(city: SavedCityEntity): WeatherAlert? {
        val weatherApi = WeatherApiFactory.create()
        val response = try {
            weatherApi.getWarnings(city.lat.toQWeatherCoordinate(), city.lon.toQWeatherCoordinate())
        } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            // HTTP 错误、空响应或解析异常时跳过本次通知。
            // Retrofit 在非空响应类型收到空响应体时会抛出 KotlinNullPointerException。
            return when (exception) {
                is HttpException, is JsonParseException, is MalformedJsonException,
                is EOFException, is KotlinNullPointerException -> null
                else -> throw exception
            }
        }
        return response.toDomain().firstOrNull()
    }

    /**
     * 通过高重要性预警渠道发布可展开的通知，点击时打开应用的天气首页。
     *
     * @param cityId 预警对应的城市 ID，随通知点击 Intent 传给 [MainActivity]。
     * @param alert 提供通知标题和正文的预警。
     * @return 发布或因缺少通知权限跳过后返回 Unit。
     */
    private fun postNotification(cityId: String, alert: WeatherAlert) {
        // Android 13 及以上需要运行时通知权限，后台任务在未授权时直接跳过。
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openWeather = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CITY_ID, cityId)
        }
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            openWeather,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, SkyWhisperApp.CHANNEL_WEATHER_ALERT)
            // 联调后可将系统告警图标替换为应用通知图标。
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(alert.title)
            .setContentText(alert.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.text))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        // 任务只跟踪一个城市，复用固定通知 ID 以覆盖上一条预警。
        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    /** 提供成员 A 联调用的预警任务调度入口与通知参数。 */
    companion object {
        /** 通知点击 Intent 中的和风城市 ID 参数键，供成员 A 在首页联调时读取。 */
        const val EXTRA_CITY_ID = "com.skywhisper.weather.extra.ALERT_CITY_ID"

        private const val WORK_NAME = "skywhisper_weather_alert_periodic"
        private const val NOTIFICATION_ID = 1001
        private const val REPEAT_INTERVAL_HOURS = 3L
        private const val MAX_NETWORK_RETRIES = 2

        /**
         * 注册联网时可运行的唯一预警任务，周期为 3 小时，重复调用保留已入队的任务。
         * 成员 A 联调时可在 [SkyWhisperApp.onCreate] 创建通知渠道后调用 `WeatherAlertWorker.schedule(this)`。
         *
         * @param context 用于获取 WorkManager 实例的 Android 上下文。
         * @return 用于观察入队结果的 WorkManager 操作。
         */
        fun schedule(context: Context): Operation {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<WeatherAlertWorker>(REPEAT_INTERVAL_HOURS, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            return WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /**
         * 取消已注册的唯一预警任务。成员 A 联调时可调用 `WeatherAlertWorker.cancel(context)`。
         *
         * @param context 用于获取 WorkManager 实例的 Android 上下文。
         * @return 用于观察取消结果的 WorkManager 操作。
         */
        fun cancel(context: Context): Operation =
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
