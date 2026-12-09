package com.skywhisper.weather.ui.settings

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.skywhisper.weather.BuildConfig
import com.skywhisper.weather.MainActivity
import com.skywhisper.weather.SkyWhisperApp
import com.skywhisper.weather.ui.components.GlassCard
import com.skywhisper.weather.ui.components.GlassCircleButton
import com.skywhisper.weather.ui.components.GlassPill
import com.skywhisper.weather.ui.components.bouncyClickable
import kotlinx.coroutines.launch

/**
 * 设置页独立路由常量（定义在 ui/settings 内，严禁修改冻结的 Routes.kt）。
 */
const val SETTINGS_ROUTE = "settings"

/**
 * 晴语天气系统设置页（负责人：成员 A）。
 *
 * 100% 延续全应用沉浸大气玻璃态视觉语言，提供 4 项实用能力：
 * 1. 温度单位切换（℃ / ℉）与动态气象粒子省电开关
 * 2. 极端天气预警通知开关 + 一键模拟发送 Android 11 兼容预警通知（答辩演示利器）
 * 3. 后端服务器地址动态配置（答辩切换局域网 Wi-Fi 无需重新编译 APK）
 * 4. 关于晴语天气（版本、运行平台与小组模块说明）
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    currentCityName: String,
    onToggleFahrenheit: (Boolean) -> Unit,
    onToggleParticles: (Boolean) -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onSaveBackendUrl: (String) -> Unit,
    onResetBackendUrl: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var urlDraft by remember(settings.backendBaseUrl) { mutableStateOf(settings.backendBaseUrl) }

    fun sendDemoNotification() {
        val sent = triggerDemoWeatherAlertNotification(context, currentCityName)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (sent) "已向状态栏发送模拟预警通知" else "通知权限未授予，请在系统设置中开启"
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            sendDemoNotification()
        } else {
            scope.launch { snackbarHostState.showSnackbar("未授予通知权限，无法弹出状态栏预警") }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A).copy(alpha = 0.24f))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            // 全 App 像素级对齐顶部栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "系统设置",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 1. 显示与动效偏好
            SectionLabel("显示与动效")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SettingSwitchRow(
                    icon = Icons.Rounded.Thermostat,
                    title = "使用华氏度（°F）",
                    subtitle = if (settings.useFahrenheit) "当前全局显示华氏温标 (°F)" else "当前全局显示摄氏温标 (°C)",
                    checked = settings.useFahrenheit,
                    onCheckedChange = onToggleFahrenheit
                )
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "动态气象粒子动画",
                    subtitle = if (settings.enableParticles) "开启雨丝、雪花、流云与星点实时渲染" else "省电模式：仅保留静态大气渐变滤镜",
                    checked = settings.enableParticles,
                    onCheckedChange = onToggleParticles
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. 极端天气预警通知
            SectionLabel("气象预警通知")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SettingSwitchRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "接收极端天气预警推送",
                    subtitle = "后台定期检查大风、暴雨、寒潮等气象灾害预警",
                    checked = settings.enableAlertNotifications,
                    onCheckedChange = onToggleAlerts
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .bouncyClickable(pressedScale = 0.96f) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                sendDemoNotification()
                            }
                        },
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.42f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF38BDF8).copy(alpha = 0.78f),
                                        Color(0xFF2563EB).copy(alpha = 0.78f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "发送一条模拟预警通知（答辩测试）",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. 后端服务地址配置（答辩局域网换 IP 免重编）
            SectionLabel("联调与服务器配置")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Dns,
                        contentDescription = null,
                        tint = Color(0xFFBAE6FD),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "自建后端服务器地址（实景与 AI 接口）",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "模拟器默认 http://10.0.2.2:8000；真机联调可改为电脑局域网 IP",
                    color = Color.White.copy(alpha = 0.66f),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.14f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.10f),
                        focusedBorderColor = Color.White.copy(alpha = 0.76f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPill(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        onClick = {
                            onResetBackendUrl()
                            urlDraft = BuildConfig.BACKEND_BASE_URL
                            scope.launch { snackbarHostState.showSnackbar("已恢复默认后端地址") }
                        }
                    ) {
                        Text("恢复默认", color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp)
                    }
                    GlassPill(
                        modifier = Modifier.weight(1f),
                        backgroundColor = Color(0xFF38BDF8).copy(alpha = 0.36f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        onClick = {
                            onSaveBackendUrl(urlDraft)
                            scope.launch { snackbarHostState.showSnackbar("后端服务器地址已保存") }
                        }
                    ) {
                        Text("保存配置", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. 关于应用
            SectionLabel("关于应用")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = Color(0xFFBAE6FD),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "晴语天气 · SkyWhisper v${BuildConfig.VERSION_NAME}",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "《移动应用开发》课程设计作品 · Kotlin + Jetpack Compose (Material 3)\n目标测试环境：Android 11.0 (API 30)\n支持多城市离线缓存、城市实景共享社区与大模型智能生活建议。",
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.76f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFBAE6FD),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.66f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF38BDF8),
                uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.20f)
            )
        )
    }
}

/**
 * 通过 [SkyWhisperApp.CHANNEL_WEATHER_ALERT] 渠道触发一条 Android 11 兼容的模拟极端天气预警通知。
 */
private fun triggerDemoWeatherAlertNotification(context: Context, cityName: String): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }

    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        1001,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, SkyWhisperApp.CHANNEL_WEATHER_ALERT)
        .setSmallIcon(android.R.drawable.ic_dialog_alert)
        .setContentTitle("${cityName.ifBlank { "当前城市" }}发布大风蓝色预警")
        .setContentText("预计未来6小时阵风可达7级并伴随降温，外出请注意防风保暖。")
        .setStyle(
            NotificationCompat.BigTextStyle()
                .bigText("预计未来6小时${cityName.ifBlank { "当前城市" }}有4~5级偏北风，阵风可达7级并伴随明显降温，请注意防风保暖，点击查看详情与AI出行建议。")
        )
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(202612, notification)
    return true
}
