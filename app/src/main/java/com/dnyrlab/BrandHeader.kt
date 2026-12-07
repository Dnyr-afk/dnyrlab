package com.dnyrlab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DnyrLabBrandHeader(onRefresh: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF10182B))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(154.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF10182B), Color(0xFF17264A), Color(0xFF24123F))
                    )
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text("Dnyr", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text("Lab", color = Color(0xFFB78BFF), fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("PHONE • TOOLS • DIAGNOSTICS", color = Color(0xFF9CCBFF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier.size(126.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Gear",
                        tint = Color(0xFF8798B8),
                        modifier = Modifier.size(118.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(77.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0A1325)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PhoneAndroid,
                            contentDescription = "Phone",
                            tint = Color(0xFF4CE6C2),
                            modifier = Modifier.size(58.dp)
                        )
                    }
                    Icon(
                        Icons.Default.Build,
                        contentDescription = "Tools",
                        tint = Color(0xFFB78BFF),
                        modifier = Modifier.align(Alignment.BottomEnd).size(34.dp)
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.align(Alignment.TopEnd).size(34.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
            }
        }
    }
}
