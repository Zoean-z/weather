package com.skywhisper.weather.ui.city

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skywhisper.weather.model.City

private val HotCities = listOf(
    City("101010100", "北京", "北京市", "北京", 39.90499, 116.40529),
    City("101020100", "上海", "上海市", "上海", 31.23037, 121.47370),
    City("101280101", "广州", "广东省", "广州", 23.12911, 113.26438),
    City("101280601", "深圳", "广东省", "深圳", 22.54309, 114.05786),
    City("101210101", "杭州", "浙江省", "杭州", 30.27408, 120.15507),
    City("101270101", "成都", "四川省", "成都", 30.57226, 104.06654),
    City("101250101", "长沙", "湖南省", "长沙", 28.22821, 112.93881),
    City("101230201", "厦门", "福建省", "厦门", 24.47983, 118.08942),
    City("101110101", "西安", "陕西省", "西安", 34.34157, 108.93977),
    City("101050101", "哈尔滨", "黑龙江省", "哈尔滨", 45.80377, 126.53497)
)

/**
 * 城市搜索添加页（负责人：成员 A）。
 * 统一采用柔和冷雾灰白底色与像素级对齐的顶部返回栏。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CitySearchScreen(
    viewModel: CityViewModel,
    onBack: () -> Unit,
    onCityAdded: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedIds = uiState.savedCities.map { it.cityId }.toSet()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE5EAF1), Color(0xFFDCE3EC), Color(0xFFD6DEE9))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.9f))
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = Color(0xFF1E293B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("输入城市中文名或拼音", fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.80f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.68f),
                        focusedBorderColor = Color(0xFF2563EB),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.85f)
                    )
                )
            }

            if (uiState.searchQuery.isBlank()) {
                Text(
                    text = "热门城市",
                    color = Color(0xFF475569),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HotCities.forEach { city ->
                        val added = city.cityId in savedIds
                        SuggestionChip(
                            onClick = {
                                if (!added) {
                                    viewModel.addCity(city)
                                    onCityAdded()
                                }
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = Color.White.copy(alpha = 0.72f)
                            ),
                            label = {
                                Text(
                                    text = if (added) "${city.name} ✓" else city.name,
                                    color = if (added) Color(0xFF94A3B8) else Color(0xFF1E293B)
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (uiState.searchQuery.isNotBlank()) {
                Text(
                    text = "搜索结果",
                    color = Color(0xFF475569),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                if (uiState.isSearching) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                } else if (uiState.searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("未找到匹配城市，请尝试输入完整城市名或拼音", color = Color(0xFF64748B), fontSize = 13.sp)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.74f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.9f)),
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 16.dp)
                    ) {
                        LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                            items(uiState.searchResults, key = { it.cityId }) { city ->
                                val added = city.cityId in savedIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !added) {
                                            viewModel.addCity(city)
                                            onCityAdded()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = city.name,
                                            color = Color(0xFF0F172A),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${city.adm1} · ${city.adm2}",
                                            color = Color(0xFF64748B),
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (added) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "已添加",
                                                tint = Color(0xFF94A3B8),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("已添加", color = Color(0xFF94A3B8), fontSize = 12.sp)
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "添加",
                                            tint = Color(0xFF2563EB)
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color(0xFFE2E8F0).copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}
