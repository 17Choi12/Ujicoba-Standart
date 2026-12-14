package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.StandardizationEngine
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import com.example.ui.components.AccreditationBadge
import com.example.ui.theme.MonoLabelStyle
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SchoolsAndSubjectsScreen(
    schoolsState: UiState<List<SchoolProfile>>,
    subjectsState: UiState<List<SubjectConfig>>,
    onAddSchool: () -> Unit,
    onEditSchool: (SchoolProfile) -> Unit,
    onDeleteSchool: (String) -> Unit,
    onAddSubject: (String?) -> Unit,
    onEditSubject: (SubjectConfig) -> Unit,
    onDeleteSubject: (String) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingDeleteSchool by remember { mutableStateOf<SchoolProfile?>(null) }
    var pendingDeleteSubject by remember { mutableStateOf<SubjectConfig?>(null) }

    val schools = (schoolsState as? UiState.Success)?.data.orEmpty()
    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val schoolNameMap = remember(schools) { schools.associate { it.id to it.schoolName } }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Sekolah (${schools.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Mapel & KKM (${subjects.size})") }
            )
        }

        if (selectedTab == 0) {
            when (schoolsState) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> ErrorBanner(schoolsState.message)
                is UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Button(
                                onClick = onAddSchool,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_school_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tambah Profil Sekolah & Rapor Pendidikan")
                            }
                        }

                        if (schools.isEmpty()) {
                            item {
                                EmptyPlaceholder(
                                    icon = Icons.Outlined.School,
                                    title = "Belum Ada Sekolah",
                                    description = "Tambahkan data akreditasi sekolah dan 6 indikator Rapor Pendidikan untuk memulai."
                                )
                            }
                        } else {
                            items(schools, key = { it.id }) { school ->
                                SchoolCard(
                                    school = school,
                                    subjectCount = subjects.count { it.schoolId == school.id },
                                    onEdit = { onEditSchool(school) },
                                    onDelete = { pendingDeleteSchool = school },
                                    onAddSubject = {
                                        selectedTab = 1
                                        onAddSubject(school.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            when (subjectsState) {
                UiState.Loading -> LoadingBox()
                is UiState.Error -> ErrorBanner(subjectsState.message)
                is UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Button(
                                onClick = { onAddSubject(schools.firstOrNull()?.id) },
                                enabled = schools.isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_subject_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (schools.isEmpty()) "Tambahkan Sekolah Terlebih Dahulu"
                                    else "Tambah Parameter Mapel (Intake, Daya Dukung, Kompleksitas)"
                                )
                            }
                        }

                        if (subjects.isEmpty()) {
                            item {
                                EmptyPlaceholder(
                                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                                    title = "Belum Ada Parameter Mata Pelajaran",
                                    description = "Atur Intake Siswa, Daya Dukung, dan Kompleksitas Materi agar KKM & kalibrasi terhitung otomatis."
                                )
                            }
                        } else {
                            items(subjects, key = { it.id }) { subject ->
                                SubjectCard(
                                    subject = subject,
                                    schoolName = schoolNameMap[subject.schoolId] ?: "Sekolah",
                                    onEdit = { onEditSubject(subject) },
                                    onDelete = { pendingDeleteSubject = subject }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteSchool?.let { school ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSchool = null },
            title = { Text("Hapus Profil Sekolah?") },
            text = {
                Text("Menghapus ${school.schoolName} juga akan menghapus seluruh mata pelajaran dan rekam nilai siswa yang terkait.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSchool(school.id)
                        pendingDeleteSchool = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSchool = null }) {
                    Text("Batal")
                }
            }
        )
    }

    pendingDeleteSubject?.let { subject ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSubject = null },
            title = { Text("Hapus Mata Pelajaran?") },
            text = {
                Text("Menghapus ${subject.subjectName} juga akan menghapus rekam nilai siswa pada mata pelajaran ini.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSubject(subject.id)
                        pendingDeleteSubject = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSubject = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SchoolCard(
    school: SchoolProfile,
    subjectCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddSubject: () -> Unit,
) {
    val irp = StandardizationEngine.calculateRaporPendidikanIndex(school)
    val akrFactor = StandardizationEngine.calculateAccreditationFactor(school.accreditation)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = school.schoolName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${school.educationLevel} • NPSN ${school.npsn.ifBlank { "-" }} • $subjectCount Mapel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Ubah sekolah")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Hapus sekolah",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AccreditationBadge(school.accreditation)
                MetricChip("Faktor Akr: ${akrFactor}x")
                MetricChip("IRP Rapor Pendidikan: $irp")
                MetricChip("Literasi: ${school.literacyScore}")
                MetricChip("Numerasi: ${school.numeracyScore}")
            }

            FilledTonalButton(
                onClick = onAddSubject,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tambah Mapel untuk Sekolah Ini")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectCard(
    subject: SubjectConfig,
    schoolName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val factor = StandardizationEngine.calculateSubjectFactor(
        subject.intakeScore,
        subject.supportCapacity,
        subject.materialComplexity
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subject.subjectName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$schoolName • ${subject.gradeLevel} • ${subject.semester}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Ubah mapel")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Hapus mapel",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "KKM ${subject.kkmCalculated}",
                        style = MonoLabelStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                MetricChip("Intake ${subject.intakeScore}")
                MetricChip("Daya Dukung ${subject.supportCapacity}")
                MetricChip("Kompleksitas ${subject.materialComplexity}")
                MetricChip("Faktor ${factor}x")
            }
        }
    }
}

@Composable
private fun MetricChip(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun LoadingBox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun EmptyPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
