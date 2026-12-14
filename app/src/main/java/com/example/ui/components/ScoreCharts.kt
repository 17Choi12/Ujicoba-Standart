package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.StandardizationEngine
import com.example.model.GradeRecord
import com.example.model.SchoolProfile
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.NeutralSlate
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.WarningAmber

@Composable
fun AccreditationBadge(
    accreditation: String,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, label) = when (accreditation.uppercase()) {
        "A" -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Akreditasi A"
        )
        "B" -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "Akreditasi B"
        )
        "C" -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "Akreditasi C"
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Belum Terakreditasi"
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun DeltaBadge(
    delta: Double,
    modifier: Modifier = Modifier,
) {
    val color = when {
        delta > 0.2 -> PositiveGreen
        delta < -0.2 -> WarningAmber
        else -> NeutralSlate
    }
    val prefix = if (delta >= 0) "+" else ""
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = "$prefix${StandardizationEngine.round1(delta)}",
            color = color,
            style = MonoLabelStyle,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RawVsStandardizedChart(
    grades: List<GradeRecord>,
    modifier: Modifier = Modifier,
) {
    val recent = grades.take(6).reversed()
    val rawColor = MaterialTheme.colorScheme.outline
    val stdColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nilai Mentah vs Terstandarisasi",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Perbandingan 6 rekam nilai terbaru",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = rawColor, label = "Mentah")
                    LegendDot(color = stdColor, label = "Standar")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (recent.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada data nilai untuk divisualisasikan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    val chartHeight = size.height
                    val chartWidth = size.width

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { level ->
                        val y = chartHeight * (1f - level)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(chartWidth, y),
                            strokeWidth = 1.5f,
                            pathEffect = dashEffect
                        )
                    }

                    val groupCount = recent.size
                    val slotWidth = chartWidth / groupCount
                    val barWidth = (slotWidth * 0.28f).coerceIn(10f, 32f)
                    val gap = barWidth * 0.25f

                    recent.forEachIndexed { idx, item ->
                        val centerX = slotWidth * idx + slotWidth / 2f
                        val rawRatio = (item.rawScore / 100.0).toFloat().coerceIn(0f, 1f)
                        val stdRatio = (item.standardizedScore / 100.0).toFloat().coerceIn(0f, 1f)

                        val rawH = chartHeight * rawRatio
                        val stdH = chartHeight * stdRatio

                        drawRoundRect(
                            color = rawColor,
                            topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - rawH),
                            size = Size(barWidth, rawH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = stdColor,
                            topLeft = Offset(centerX + gap / 2f, chartHeight - stdH),
                            size = Size(barWidth, stdH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    recent.forEach { item ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = item.studentName.split(" ").firstOrNull().orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.rawScore.toInt()}→${item.standardizedScore}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun RaporPendidikanCard(
    school: SchoolProfile,
    modifier: Modifier = Modifier,
) {
    val irp = StandardizationEngine.calculateRaporPendidikanIndex(school)
    val indicators = listOf(
        "A.1 Literasi" to school.literacyScore,
        "A.2 Numerasi" to school.numeracyScore,
        "A.3 Karakter" to school.characterIndex,
        "D.1 Kualitas Belajar" to school.learningQuality,
        "D.4 Iklim Keamanan" to school.safetyClimate,
        "D.8 Iklim Kebinekaan" to school.diversityClimate,
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rapor Pendidikan Sekolah",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = school.schoolName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "IRP $irp",
                        style = MonoLabelStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            indicators.forEach { (label, score) ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = label, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${StandardizationEngine.round1(score)}",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (score / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = when {
                            score >= 80.0 -> MaterialTheme.colorScheme.tertiary
                            score >= 65.0 -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.secondary
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}
