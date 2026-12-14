package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.StandardizationEngine
import com.example.model.AccreditationGrade
import com.example.model.EducationLevel
import com.example.model.GradeRecord
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.MonoMetricStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SchoolEditorSheet(
    initial: SchoolProfile?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (SchoolProfile) -> Unit,
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var schoolName by remember(initial) { mutableStateOf(initial?.schoolName ?: "") }
    var npsn by remember(initial) { mutableStateOf(initial?.npsn ?: "") }
    var level by remember(initial) { mutableStateOf(initial?.educationLevel ?: "SMA") }
    var accreditation by remember(initial) { mutableStateOf(initial?.accreditation ?: "A") }

    var literacy by remember(initial) { mutableDoubleStateOf(initial?.literacyScore ?: 82.0) }
    var numeracy by remember(initial) { mutableDoubleStateOf(initial?.numeracyScore ?: 78.0) }
    var character by remember(initial) { mutableDoubleStateOf(initial?.characterIndex ?: 80.0) }
    var learning by remember(initial) { mutableDoubleStateOf(initial?.learningQuality ?: 81.0) }
    var safety by remember(initial) { mutableDoubleStateOf(initial?.safetyClimate ?: 86.0) }
    var diversity by remember(initial) { mutableDoubleStateOf(initial?.diversityClimate ?: 82.0) }

    var wAkr by remember(initial) { mutableDoubleStateOf(initial?.weightAccreditation ?: 0.25) }
    var wRp by remember(initial) { mutableDoubleStateOf(initial?.weightRaporPendidikan ?: 0.25) }
    var wKkm by remember(initial) { mutableDoubleStateOf(initial?.weightKkmContext ?: 0.50) }

    var nameError by remember { mutableStateOf<String?>(null) }

    val previewSchool = SchoolProfile(
        id = initial?.id.orEmpty(),
        userId = initial?.userId.orEmpty(),
        schoolName = schoolName,
        npsn = npsn,
        educationLevel = level,
        accreditation = accreditation,
        literacyScore = literacy,
        numeracyScore = numeracy,
        characterIndex = character,
        learningQuality = learning,
        safetyClimate = safety,
        diversityClimate = diversity,
        weightAccreditation = wAkr,
        weightRaporPendidikan = wRp,
        weightKkmContext = wKkm,
    )
    val previewIrp = StandardizationEngine.calculateRaporPendidikanIndex(previewSchool)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Tambah Sekolah & Rapor Pendidikan" else "Ubah Profil Sekolah",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = schoolName,
                onValueChange = {
                    schoolName = it
                    nameError = null
                },
                label = { Text("Nama Satuan Pendidikan") },
                placeholder = { Text("Contoh: SMA Negeri 1 Nusantara") },
                isError = nameError != null,
                supportingText = nameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("school_name_input")
            )

            OutlinedTextField(
                value = npsn,
                onValueChange = { npsn = it.filter { ch -> ch.isDigit() || ch == '-' }.take(20) },
                label = { Text("NPSN (Opsional)") },
                placeholder = { Text("8 digit NPSN") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(text = "Jenjang Pendidikan", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EducationLevel.entries.forEach { item ->
                    FilterChip(
                        selected = level == item.code,
                        onClick = { level = item.code },
                        label = { Text(item.code) }
                    )
                }
            }

            Text(text = "Status Akreditasi (BAN-PDM)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccreditationGrade.entries.forEach { acc ->
                    FilterChip(
                        selected = accreditation == acc.code,
                        onClick = { accreditation = acc.code },
                        label = { Text("${acc.code} (${acc.factor}x)") }
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Indikator Rapor Pendidikan",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "IRP: $previewIrp",
                        style = MonoLabelStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            ScoreSliderRow("A.1 Kemampuan Literasi", literacy) { literacy = it }
            ScoreSliderRow("A.2 Kemampuan Numerasi", numeracy) { numeracy = it }
            ScoreSliderRow("A.3 Indeks Karakter", character) { character = it }
            ScoreSliderRow("D.1 Kualitas Pembelajaran", learning) { learning = it }
            ScoreSliderRow("D.4 Iklim Keamanan", safety) { safety = it }
            ScoreSliderRow("D.8 Iklim Kebinekaan", diversity) { diversity = it }

            HorizontalDivider()
            Text(text = "Proporsi Bobot Kalibrasi", style = MaterialTheme.typography.titleSmall)
            WeightSliderRow("Bobot Akreditasi", wAkr) { wAkr = it }
            WeightSliderRow("Bobot Rapor Pendidikan", wRp) { wRp = it }
            WeightSliderRow("Bobot Intake/Daya Dukung/Kompleksitas", wKkm) { wKkm = it }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        if (schoolName.trim().length < 2) {
                            nameError = "Masukkan minimal 2 karakter"
                            return@Button
                        }
                        onSave(previewSchool)
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_school_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp))
                    } else {
                        Text("Simpan Sekolah")
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectEditorSheet(
    schools: List<SchoolProfile>,
    initial: SubjectConfig?,
    defaultSchoolId: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (SubjectConfig) -> Unit,
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedSchoolId by remember(initial, schools) {
        mutableStateOf(
            initial?.schoolId
                ?: defaultSchoolId
                ?: schools.firstOrNull()?.id.orEmpty()
        )
    }
    var schoolMenuExpanded by remember { mutableStateOf(false) }

    var subjectName by remember(initial) { mutableStateOf(initial?.subjectName ?: "") }
    var gradeLevel by remember(initial) { mutableStateOf(initial?.gradeLevel ?: "Kelas XII") }
    var semester by remember(initial) { mutableStateOf(initial?.semester ?: "Ganjil 2025/2026") }

    var intake by remember(initial) { mutableDoubleStateOf(initial?.intakeScore ?: 76.0) }
    var support by remember(initial) { mutableDoubleStateOf(initial?.supportCapacity ?: 80.0) }
    var complexity by remember(initial) { mutableDoubleStateOf(initial?.materialComplexity ?: 65.0) }

    var nameError by remember { mutableStateOf<String?>(null) }

    val previewKkm = StandardizationEngine.calculateKkm(intake, support, complexity)
    val previewFactor = StandardizationEngine.calculateSubjectFactor(intake, support, complexity)
    val selectedSchoolName = schools.firstOrNull { it.id == selectedSchoolId }?.schoolName ?: "Pilih Sekolah"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Tambah Parameter Mapel & KKM" else "Ubah Parameter Mapel",
                style = MaterialTheme.typography.headlineSmall
            )

            ExposedDropdownMenuBox(
                expanded = schoolMenuExpanded && initial == null,
                onExpandedChange = { if (initial == null) schoolMenuExpanded = !schoolMenuExpanded }
            ) {
                OutlinedTextField(
                    value = selectedSchoolName,
                    onValueChange = {},
                    readOnly = true,
                    enabled = initial == null,
                    label = { Text("Sekolah") },
                    trailingIcon = {
                        if (initial == null) {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = schoolMenuExpanded)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = initial == null)
                )
                ExposedDropdownMenu(
                    expanded = schoolMenuExpanded && initial == null,
                    onDismissRequest = { schoolMenuExpanded = false }
                ) {
                    schools.forEach { school ->
                        DropdownMenuItem(
                            text = { Text("${school.schoolName} (${school.accreditation})") },
                            onClick = {
                                selectedSchoolId = school.id
                                schoolMenuExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = subjectName,
                onValueChange = {
                    subjectName = it
                    nameError = null
                },
                label = { Text("Nama Mata Pelajaran") },
                placeholder = { Text("Contoh: Matematika Wajib") },
                isError = nameError != null,
                supportingText = nameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subject_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = gradeLevel,
                    onValueChange = { gradeLevel = it.take(40) },
                    label = { Text("Tingkat Kelas") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = semester,
                    onValueChange = { semester = it.take(40) },
                    label = { Text("Semester") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider()

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "KKM / KKTP Ideal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "$previewKkm",
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Faktor Kalibrasi Mapel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${previewFactor}x",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            ScoreSliderRow("Intake Siswa (Kemampuan Awal)", intake) { intake = it }
            ScoreSliderRow("Daya Dukung (Sarana & SDM)", support) { support = it }
            ScoreSliderRow("Kompleksitas Materi (Kesulitan)", complexity) { complexity = it }

            Text(
                text = "Catatan: Kompleksitas lebih tinggi menurunkan KKM ideal namun meningkatkan faktor pengakuan bobot kesulitan materi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        if (selectedSchoolId.isBlank()) {
                            nameError = "Pilih sekolah terlebih dahulu"
                            return@Button
                        }
                        if (subjectName.trim().length < 2) {
                            nameError = "Masukkan minimal 2 karakter"
                            return@Button
                        }
                        onSave(
                            SubjectConfig(
                                id = initial?.id.orEmpty(),
                                userId = initial?.userId.orEmpty(),
                                schoolId = selectedSchoolId,
                                subjectName = subjectName,
                                gradeLevel = gradeLevel.ifBlank { "Kelas X" },
                                semester = semester.ifBlank { "Ganjil" },
                                intakeScore = intake,
                                supportCapacity = support,
                                materialComplexity = complexity,
                                kkmCalculated = previewKkm,
                            )
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_subject_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp))
                    } else {
                        Text("Simpan Mapel")
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeDetailSheet(
    grade: GradeRecord,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = grade.studentName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${grade.className} • NISN ${grade.nisn.ifBlank { "-" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AccreditationBadge(grade.accreditationSnapshot)
            }

            Text(
                text = "${grade.subjectName} — ${grade.schoolName}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Nilai Mentah", style = MaterialTheme.typography.labelMedium)
                        Text("${grade.rawScore}", style = MonoMetricStyle)
                    }
                    DeltaBadge(grade.deltaScore)
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Terstandarisasi", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "${grade.standardizedScore}",
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            DetailMetricRow("Predikat Akhir", grade.predicate)
            DetailMetricRow("Indeks Kalibrasi Gabungan", "${grade.compositeIndex}x")
            DetailMetricRow("Akreditasi Sekolah", "${grade.accreditationSnapshot} (${StandardizationEngine.calculateAccreditationFactor(grade.accreditationSnapshot)}x)")
            DetailMetricRow("Indeks Rapor Pendidikan", "${grade.raporPendidikanIndexSnapshot}")
            DetailMetricRow("KKM / KKTP Terhitung", "${grade.kkmSnapshot}")
            DetailMetricRow("Intake Siswa", "${grade.intakeSnapshot}")
            DetailMetricRow("Daya Dukung", "${grade.supportSnapshot}")
            DetailMetricRow("Kompleksitas Materi", "${grade.complexitySnapshot}")

            if (!grade.notes.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Catatan Kalibrasi",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = grade.notes, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hapus")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tutup")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ScoreSliderRow(
    label: String,
    value: Double,
    onValueChange: (Double) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${StandardizationEngine.round1(value)}",
                style = MonoLabelStyle,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(StandardizationEngine.round1(it.toDouble())) },
            valueRange = 0f..100f
        )
    }
}

@Composable
private fun WeightSliderRow(
    label: String,
    value: Double,
    onValueChange: (Double) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "${(value * 100).toInt()}%",
                style = MonoLabelStyle,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(((it * 20).toInt() / 20.0).coerceIn(0.05, 0.80)) },
            valueRange = 0.05f..0.80f
        )
    }
}

@Composable
private fun DetailMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoLabelStyle,
            fontWeight = FontWeight.SemiBold
        )
    }
}
