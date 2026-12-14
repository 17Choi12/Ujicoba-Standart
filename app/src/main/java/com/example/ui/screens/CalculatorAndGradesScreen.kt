package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.StandardizationEngine
import com.example.model.GradeRecord
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import com.example.ui.components.AccreditationBadge
import com.example.ui.components.DeltaBadge
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.MonoMetricStyle
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalculatorAndGradesScreen(
    schoolsState: UiState<List<SchoolProfile>>,
    subjectsState: UiState<List<SubjectConfig>>,
    gradesState: UiState<List<GradeRecord>>,
    selectedSchoolId: String?,
    selectedSubjectId: String?,
    isBusy: Boolean,
    onSelectSchool: (String?) -> Unit,
    onSelectSubject: (String?) -> Unit,
    onGoToSchools: () -> Unit,
    onSaveGrade: (
        school: SchoolProfile,
        subject: SubjectConfig,
        studentName: String,
        nisn: String,
        className: String,
        rawScore: Double,
        notes: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onOpenGradeDetail: (GradeRecord) -> Unit,
) {
    val schools = (schoolsState as? UiState.Success)?.data.orEmpty()
    val allSubjects = (subjectsState as? UiState.Success)?.data.orEmpty()
    val allGrades = (gradesState as? UiState.Success)?.data.orEmpty()

    val activeSchool = schools.firstOrNull { it.id == selectedSchoolId } ?: schools.firstOrNull()
    val schoolSubjects = remember(allSubjects, activeSchool) {
        if (activeSchool == null) emptyList()
        else allSubjects.filter { it.schoolId == activeSchool.id }
    }
    val activeSubject = schoolSubjects.firstOrNull { it.id == selectedSubjectId }
        ?: schoolSubjects.firstOrNull()

    var calculatorExpanded by rememberSaveable { mutableStateOf(true) }
    var schoolExpanded by remember { mutableStateOf(false) }
    var subjectExpanded by remember { mutableStateOf(false) }

    var studentName by rememberSaveable { mutableStateOf("") }
    var nisn by rememberSaveable { mutableStateOf("") }
    var className by rememberSaveable { mutableStateOf("XII IPA 1") }
    var rawScore by rememberSaveable { mutableDoubleStateOf(86.0) }
    var rawScoreText by rememberSaveable { mutableStateOf("86.0") }
    var notes by rememberSaveable { mutableStateOf("") }
    var studentError by remember { mutableStateOf<String?>(null) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterSchoolId by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredGrades = remember(allGrades, searchQuery, filterSchoolId) {
        allGrades.filter { item ->
            val matchesSchool = filterSchoolId == null || item.schoolId == filterSchoolId
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.studentName.contains(q, ignoreCase = true) ||
                item.subjectName.contains(q, ignoreCase = true) ||
                item.nisn.contains(q, ignoreCase = true)
            matchesSchool && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { calculatorExpanded = !calculatorExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kalkulator & Input Standarisasi",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Simulasi dan simpan nilai raport terstandarisasi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (calculatorExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Buka/tutup kalkulator"
                        )
                    }

                    AnimatedVisibility(visible = calculatorExpanded) {
                        if (activeSchool == null || activeSubject == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (activeSchool == null) {
                                        "Belum ada profil sekolah. Tambahkan profil sekolah & Rapor Pendidikan terlebih dahulu."
                                    } else {
                                        "Sekolah ${activeSchool.schoolName} belum memiliki parameter mata pelajaran (Intake, Daya Dukung, Kompleksitas)."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onGoToSchools,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lengkapi Data Sekolah & Mapel")
                                }
                            }
                        } else {
                            val breakdown = StandardizationEngine.calculateStandardization(
                                rawScore = rawScore,
                                school = activeSchool,
                                subject = activeSubject
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ExposedDropdownMenuBox(
                                    expanded = schoolExpanded,
                                    onExpandedChange = { schoolExpanded = !schoolExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = "${activeSchool.schoolName} (Akr ${activeSchool.accreditation})",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Sekolah Asal") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = schoolExpanded)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = schoolExpanded,
                                        onDismissRequest = { schoolExpanded = false }
                                    ) {
                                        schools.forEach { school ->
                                            DropdownMenuItem(
                                                text = { Text("${school.schoolName} (${school.accreditation})") },
                                                onClick = {
                                                    onSelectSchool(school.id)
                                                    schoolExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                ExposedDropdownMenuBox(
                                    expanded = subjectExpanded,
                                    onExpandedChange = { subjectExpanded = !subjectExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = "${activeSubject.subjectName} (KKM ${activeSubject.kkmCalculated})",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Mata Pelajaran") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectExpanded)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = subjectExpanded,
                                        onDismissRequest = { subjectExpanded = false }
                                    ) {
                                        schoolSubjects.forEach { subj ->
                                            DropdownMenuItem(
                                                text = { Text("${subj.subjectName} • ${subj.gradeLevel} (KKM ${subj.kkmCalculated})") },
                                                onClick = {
                                                    onSelectSubject(subj.id)
                                                    subjectExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = studentName,
                                    onValueChange = {
                                        studentName = it
                                        studentError = null
                                    },
                                    label = { Text("Nama Lengkap Siswa") },
                                    placeholder = { Text("Contoh: Ahmad Fauzan") },
                                    isError = studentError != null,
                                    supportingText = studentError?.let { msg -> { Text(msg) } },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_name_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = nisn,
                                        onValueChange = { nisn = it.filter { ch -> ch.isDigit() }.take(20) },
                                        label = { Text("NISN") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = className,
                                        onValueChange = { className = it.take(40) },
                                        label = { Text("Kelas") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Nilai Raport Mentah",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Slider(
                                            value = rawScore.toFloat(),
                                            onValueChange = {
                                                val rounded = StandardizationEngine.round1(it.toDouble())
                                                rawScore = rounded
                                                rawScoreText = rounded.toString()
                                            },
                                            valueRange = 0f..100f
                                        )
                                    }
                                    OutlinedTextField(
                                        value = rawScoreText,
                                        onValueChange = { txt ->
                                            rawScoreText = txt
                                            txt.toDoubleOrNull()?.let { parsed ->
                                                rawScore = StandardizationEngine.round1(parsed.coerceIn(0.0, 100.0))
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .width(88.dp)
                                            .testTag("raw_score_input")
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Hasil Nilai Terstandarisasi",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = "${breakdown.standardizedScore}",
                                                    style = MonoMetricStyle,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                DeltaBadge(breakdown.deltaScore)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = breakdown.predicate,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                                        )

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            MiniFormulaTag("Indeks: ${breakdown.compositeIndex}x")
                                            MiniFormulaTag("Akr: ${breakdown.accreditationFactor}x")
                                            MiniFormulaTag("RP: ${breakdown.raporPendidikanFactor}x")
                                            MiniFormulaTag("Mapel: ${breakdown.subjectFactor}x")
                                            MiniFormulaTag("KKM Adj: ${if (breakdown.kkmAdjustment >= 0) "+" else ""}${breakdown.kkmAdjustment}")
                                        }

                                        Text(
                                            text = breakdown.explanation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it.take(300) },
                                    label = { Text("Catatan Kalibrasi (Opsional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = {
                                        if (studentName.trim().length < 2) {
                                            studentError = "Nama siswa minimal 2 karakter"
                                            return@Button
                                        }
                                        onSaveGrade(
                                            activeSchool,
                                            activeSubject,
                                            studentName,
                                            nisn,
                                            className.ifBlank { "Umum" },
                                            rawScore,
                                            notes
                                        ) {
                                            studentName = ""
                                            nisn = ""
                                            notes = ""
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("save_grade_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Filled.Save, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Simpan Hasil Standarisasi")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Daftar Nilai Terstandarisasi (${filteredGrades.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Cari nama siswa, NISN, atau mapel...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (schools.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filterSchoolId == null,
                            onClick = { filterSchoolId = null },
                            label = { Text("Semua Sekolah") }
                        )
                        schools.forEach { school ->
                            FilterChip(
                                selected = filterSchoolId == school.id,
                                onClick = { filterSchoolId = school.id },
                                label = { Text(school.schoolName, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }

        if (filteredGrades.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada rekam nilai raport sesuai filter. Gunakan kalkulator di atas untuk menyimpan data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(filteredGrades, key = { it.id }) { record ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGradeDetail(record) },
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = record.studentName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${record.subjectName} • ${record.className} • ${record.schoolName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AccreditationBadge(record.accreditationSnapshot)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "KKM ${record.kkmSnapshot}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${record.standardizedScore}",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Mentah: ${record.rawScore}",
                                style = MonoLabelStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            DeltaBadge(record.deltaScore)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MiniFormulaTag(text: String) {
    Text(
        text = text,
        style = MonoLabelStyle,
        color = MaterialTheme.colorScheme.onPrimaryContainer
    )
}
