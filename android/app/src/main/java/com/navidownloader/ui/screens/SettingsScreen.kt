package com.navidownloader.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navidownloader.ui.components.GlassCard
import com.navidownloader.ui.theme.*

@Composable
fun SettingsScreen(
    concurrentDownloads: Int,
    onConcurrentChange: (Int) -> Unit,
    amoledBlack: Boolean,
    onAmoledChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(GradientStart, GradientMid, GradientEnd)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AccentCyan.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Settings, null, tint = AccentCyan, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("설정", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("다운로드 및 앱 설정", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }

            item {
                GlassCard {
                    Text("다운로드 설정", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(16.dp))

                    SettingItem(
                        icon = Icons.Default.Speed,
                        title = "동시 다운로드 수",
                        subtitle = "${concurrentDownloads}개 파일 동시 다운로드"
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { onConcurrentChange((concurrentDownloads - 1).coerceAtLeast(1)) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CardGlass)
                            ) {
                                Icon(Icons.Default.Remove, null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                "$concurrentDownloads",
                                color = AccentCyan,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(32.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            IconButton(
                                onClick = { onConcurrentChange((concurrentDownloads + 1).coerceAtMost(64)) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CardGlass)
                            ) {
                                Icon(Icons.Default.Add, null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Slider(
                        value = concurrentDownloads.toFloat(),
                        onValueChange = { onConcurrentChange(it.toInt()) },
                        valueRange = 1f..64f,
                        steps = 62,
                        colors = SliderDefaults.colors(
                            thumbColor = AccentCyan,
                            activeTrackColor = AccentCyan,
                            inactiveTrackColor = CardGlass
                        )
                    )
                }
            }

            item {
                GlassCard {
                    Text("테마 설정", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(16.dp))

                    SettingItem(
                        icon = Icons.Default.DarkMode,
                        title = "AMOLED 블랙",
                        subtitle = "순수 블랙 배경으로 배터리 절약"
                    ) {
                        Switch(
                            checked = amoledBlack,
                            onCheckedChange = onAmoledChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AccentCyan,
                                checkedTrackColor = AccentCyan.copy(alpha = 0.3f),
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = CardGlass
                            )
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Text("앱 정보", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(16.dp))

                    InfoRow("앱 이름", "네비 다운로더")
                    InfoRow("버전", "1.0.0")
                    InfoRow("지원", "아이나비 + 아틀란")

                    Spacer(Modifier.height(12.dp))
                    Text(
                        "아이나비와 아틀란 내비게이션 맵을 하나의 앱에서 편리하게 다운로드하고 설치할 수 있습니다.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun SettingItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CardGlass),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = AccentCyan, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextMuted, fontSize = 12.sp)
        }
        trailing()
    }
}
