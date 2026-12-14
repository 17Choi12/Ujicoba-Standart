package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.StandardizationEngine
import com.example.model.GradeRecord
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import com.example.ui.components.AccreditationBadge
import com.example.ui.components.DeltaBadge
import com.example.ui.components.RaporPendidikanCard
import com.example.ui.components.RawVsStandardizedChart
import com.example.ui.theme.MonoMetricStyle
import com.example.viewmodel.UiState

@Composable
fun DashboardScreen(
    schoolsState: UiState<List<SchoolProfile>>,
    subjectsState: UiState<List<SubjectConfig>>,
    gradesState: UiState<List<GradeRecord>>,
    selectedSchoolId: String?,
    isBusy: Boolean,
    onCreateQuickTemplate: () -> Unit,
    onAddSchoolClick: () -> Unit,
    onGoToCalibrate: () -> Unit,
    onGoToSchools: () -> Unit,
    onSelectGrade: (GradeRecord) -> Unit,
) {
    val schools = (schoolsState as? UiState.Success)?.data.orEmpty()
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val grades = (gradesState as? UiState.Success)?.data.orEmpty()

    val isLoading = schoolsState is UiState.Loading ||
        subjectsState is UiState.Loading ||
        gradesState is UiState.Loading

    val errorState = listOf(schoolsState, subjectsState, gradesState)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()

    val activeSchool = schools.firstOrNull { it.id == selectedSchoolId } ?: schools.firstOrNull()

    val avgRaw = if (grades.isNotEmpty()) {
        StandardizationEngine.round1(grades.map { it.rawScore }.average())
    } else 0.0
    val avgStd = if (grades.isNotEmpty()) {
        StandardizationEngine.round1(grades.map { it.standardizedScore }.average())
    } else 0.0
    val avgDelta = StandardizationEngine.round1(avgStd - avgRaw)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HeroBannerCard(
                schoolCount = schools.size,
                subjectCount = subjects.size,
                gradeCount = grades.size,
                onCalibrateClick = onGoToCalibrate,
                onManageSchoolsClick = onGoToSchools
            )
        }

        if (errorState != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (schools.isEmpty()) {
            item {
                EmptyOnboardingCard(
                    isBusy = isBusy,
                    onCreateQuickTemplate = onCreateQuickTemplate,
                    onAddSchoolClick = onAddSchoolClick
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricStatCard(
                        title = "Rata-rata Mentah",
                        value = if (grades.isEmpty()) "—" else "$avgRaw",
                        subtitle = "${grades.size} nilai tercatat",
                        icon = Icons.AutoMirrored.Outlined.FactCheck,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = "Terstandarisasi",
                        value = if (grades.isEmpty()) "—" else "$avgStd",
                        subtitle = if (grades.isEmpty()) "Siap kalibrasi"
                        else "Delta ${if (avgDelta >= 0) "+" else ""}$avgDelta",
                        icon = Icons.Outlined.School,
                        highlighted = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                RawVsStandardizedChart(grades = grades)
            }

            if (activeSchool != null) {
                item {
                    RaporPendidikanCard(school = activeSchool)
                }
            }

            if (grades.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rekam Nilai Terbaru",
                            style = MaterialTheme.typography.titleMedium
                        )
                        FilledTonalButton(onClick = onGoToCalibrate) {
                            Text("Lihat Semua")
                        }
                    }
                }

                items(grades.take(4).size) { index ->
                    val record = grades[index]
                    RecentGradeRowCard(
                        record = record,
                        onClick = { onSelectGrade(record) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HeroBannerCard(
    schoolCount: Int,
    subjectCount: Int,
    gradeCount: Int,
    onCalibrateClick: () -> Unit,
    onManageSchoolsClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Standarisasi Nilai Raport",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Integrasi Akreditasi, Intake, Daya Dukung, Kompleksitas & Rapor Pendidikan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_education),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniCountPill("$schoolCount Sekolah", Modifier.weight(1f))
                    MiniCountPill("$subjectCount Mapel", Modifier.weight(1f))
                    MiniCountPill("$gradeCount Nilai", Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCalibrateClick,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_calibrate_button")
                    ) {
                        Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kalibrasi Nilai")
                    }
                    OutlinedButton(
                        onClick = onManageSchoolsClick,
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Atur Sekolah")
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCountPill(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyOnboardingCard(
    isBusy: Boolean,
    onCreateQuickTemplate: () -> Unit,
    onAddSchoolClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "Mulai dengan Profil Sekolah",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Tambahkan akreditasi sekolah, indikator Rapor Pendidikan, serta parameter Intake, Daya Dukung, dan Kompleksitas mata pelajaran untuk menstandarisasi nilai raport.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAddSchoolClick,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_add_school_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tambah Sekolah Manual")
            }
            FilledTonalButton(
                onClick = onCreateQuickTemplate,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_template_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gunakan Contoh SMA Negeri 1 + 2 Mapel")
            }
        }
    }
}

@Composable
private fun RecentGradeRowCard(
    record: GradeRecord,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.studentName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${record.subjectName} • ${record.className}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                AccreditationBadge(record.accreditationSnapshot)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${record.rawScore} → ${record.standardizedScore}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                DeltaBadge(record.deltaScore)
            }
        }
    }
}
