package com.skywhisper.weather.ui.community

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skywhisper.weather.model.WeatherCondition
import com.skywhisper.weather.ui.components.GlassCard
import com.skywhisper.weather.ui.components.GlassCircleButton
import com.skywhisper.weather.ui.components.WeatherBackdrop
import com.skywhisper.weather.ui.components.bouncyClickable

/**
 * 轻量级用户登录 / 注册与账号状态页（负责人：成员 A）。
 *
 * 精修升级：
 * - 统一采用当前城市大气气象背景 + 毛玻璃卡片 + 通透输入框，与天气首页视觉一致
 * - 修复顶部返回按钮位置，与全 App 顶部栏像素级对齐
 */
@Composable
fun AuthScreen(
    weatherCondition: WeatherCondition,
    viewModel: CommunityViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isRegisterMode by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }

    val glassInputColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White.copy(alpha = 0.16f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.11f),
        focusedBorderColor = Color.White.copy(alpha = 0.78f),
        unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = Color(0xFFBAE6FD),
        unfocusedLabelColor = Color.White.copy(alpha = 0.75f),
        cursorColor = Color.White
    )

    Box(modifier = Modifier.fillMaxSize()) {
        WeatherBackdrop(condition = weatherCondition, enableParticles = true)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A).copy(alpha = 0.24f))
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Top
            ) {
                // 统一对齐顶部栏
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
                        text = if (uiState.currentUser != null) "账号中心" else if (isRegisterMode) "注册账号" else "登录账号",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                val currentUser = uiState.currentUser
                if (currentUser != null) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.size(52.dp),
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = currentUser.nickname,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "用户名：${currentUser.username}",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .bouncyClickable { viewModel.logout() },
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.22f),
                        border = BorderStroke(0.9.dp, Color(0xFFFCA5A5).copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "退出登录",
                                color = Color(0xFFFECACA),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text(
                            text = if (isRegisterMode) "欢迎加入晴语实景社区" else "登录晴语实景社区",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "登录后即可上传城市天气实景照片并为他人点赞",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.76f)
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("用户名") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = glassInputColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = nickname,
                                onValueChange = { nickname = it },
                                label = { Text("社区昵称") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = glassInputColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("密码") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(14.dp),
                            colors = glassInputColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        uiState.message?.let { msg ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = msg, color = Color(0xFFFCA5A5), fontSize = 13.sp)
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .bouncyClickable {
                                    if (!uiState.isLoading) {
                                        if (isRegisterMode) {
                                            viewModel.register(username, password, nickname, onSuccess = onBack)
                                        } else {
                                            viewModel.login(username, password, onSuccess = onBack)
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.45f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB)))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isRegisterMode) "注册并登录" else "立即登录",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { isRegisterMode = !isRegisterMode },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = if (isRegisterMode) "已有账号？切换登录" else "还没有账号？立即注册",
                                color = Color(0xFFBAE6FD)
                            )
                        }
                    }
                }
            }
        }
    }
}
