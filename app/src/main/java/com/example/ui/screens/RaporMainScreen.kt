package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.model.GradeRecord
import com.example.model.SchoolProfile
import com.example.model.SubjectConfig
import com.example.ui.components.GradeDetailSheet
import com.example.ui.components.SchoolEditorSheet
import com.example.ui.components.SubjectEditorSheet
import com.example.viewmodel.RaporViewModel
import com.example.viewmodel.UiState

private data class NavDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaporMainScreen(
    viewModel: RaporViewModel,
    userDisplayName: String?,
    userEmail: String?,
    onLockSystem: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val schoolsState by viewModel.schoolsState.collectAsStateWithLifecycle()
    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()
    val gradesState by viewModel.gradesState.collectAsStateWithLifecycle()
    val selectedSchoolId by viewModel.selectedSchoolId.collectAsStateWithLifecycle()
    val selectedSubjectId by viewModel.selectedSubjectId.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = currentTab != 0) {
        currentTab = 0
    }

    var showSchoolEditor by remember { mutableStateOf(false) }
    var editingSchool by remember { mutableStateOf<SchoolProfile?>(null) }

    var showSubjectEditor by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectConfig?>(null) }
    var defaultSubjectSchoolId by remember { mutableStateOf<String?>(null) }

    var detailGrade by remember { mutableStateOf<GradeRecord?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val navItems = listOf(
        NavDestination(
            label = stringResource(R.string.nav_dashboard),
            selectedIcon = Icons.Filled.Dashboard,
            unselectedIcon = Icons.Outlined.Dashboard,
            tag = "nav_dashboard"
        ),
        NavDestination(
            label = stringResource(R.string.nav_calibrate),
            selectedIcon = Icons.Filled.Calculate,
            unselectedIcon = Icons.Outlined.Calculate,
            tag = "nav_calibrate"
        ),
        NavDestination(
            label = stringResource(R.string.nav_schools),
            selectedIcon = Icons.Filled.School,
            unselectedIcon = Icons.Outlined.School,
            tag = "nav_schools"
        ),
    )

    val schoolsList = (schoolsState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    actions = {
                        if (!userDisplayName.isNullOrBlank()) {
                            Text(
                                text = userDisplayName.split(" ").firstOrNull().orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = { showSignOutDialog = true },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = stringResource(R.string.sign_out)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEachIndexed { index, item ->
                            NavigationBarItem(
                                selected = currentTab == index,
                                onClick = { currentTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == index) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEachIndexed { index, item ->
                            NavigationRailItem(
                                selected = currentTab == index,
                                onClick = { currentTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == index) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp)) {
                        when (currentTab) {
                            0 -> DashboardScreen(
                                schoolsState = schoolsState,
                                subjectsState = subjectsState,
                                gradesState = gradesState,
                                selectedSchoolId = selectedSchoolId,
                                isBusy = isBusy,
                                onCreateQuickTemplate = { viewModel.createQuickSetupTemplate() },
                                onAddSchoolClick = {
                                    editingSchool = null
                                    showSchoolEditor = true
                                },
                                onGoToCalibrate = { currentTab = 1 },
                                onGoToSchools = { currentTab = 2 },
                                onSelectGrade = { detailGrade = it }
                            )
                            1 -> CalculatorAndGradesScreen(
                                schoolsState = schoolsState,
                                subjectsState = subjectsState,
                                gradesState = gradesState,
                                selectedSchoolId = selectedSchoolId,
                                selectedSubjectId = selectedSubjectId,
                                isBusy = isBusy,
                                onSelectSchool = viewModel::selectSchool,
                                onSelectSubject = viewModel::selectSubject,
                                onGoToSchools = { currentTab = 2 },
                                onSaveGrade = { school, subject, name, nisn, cls, raw, notes, onDone ->
                                    val breakdown = viewModel.computeBreakdown(raw, school, subject)
                                    viewModel.saveStandardizedGrade(
                                        school = school,
                                        subject = subject,
                                        studentName = name,
                                        nisn = nisn,
                                        className = cls,
                                        rawScore = raw,
                                        notes = notes,
                                        breakdown = breakdown,
                                        onSuccess = onDone
                                    )
                                },
                                onOpenGradeDetail = { detailGrade = it }
                            )
                            2 -> SchoolsAndSubjectsScreen(
                                schoolsState = schoolsState,
                                subjectsState = subjectsState,
                                onAddSchool = {
                                    editingSchool = null
                                    showSchoolEditor = true
                                },
                                onEditSchool = { school ->
                                    editingSchool = school
                                    showSchoolEditor = true
                                },
                                onDeleteSchool = viewModel::deleteSchool,
                                onAddSubject = { schoolId ->
                                    editingSubject = null
                                    defaultSubjectSchoolId = schoolId
                                    showSubjectEditor = true
                                },
                                onEditSubject = { subject ->
                                    editingSubject = subject
                                    defaultSubjectSchoolId = subject.schoolId
                                    showSubjectEditor = true
                                },
                                onDeleteSubject = viewModel::deleteSubject
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSchoolEditor) {
        SchoolEditorSheet(
            initial = editingSchool,
            isBusy = isBusy,
            onDismiss = { showSchoolEditor = false },
            onSave = { school ->
                viewModel.saveSchool(school) {
                    showSchoolEditor = false
                }
            }
        )
    }

    if (showSubjectEditor) {
        SubjectEditorSheet(
            schools = schoolsList,
            initial = editingSubject,
            defaultSchoolId = defaultSubjectSchoolId,
            isBusy = isBusy,
            onDismiss = { showSubjectEditor = false },
            onSave = { subject ->
                viewModel.saveSubject(subject) {
                    showSubjectEditor = false
                }
            }
        )
    }

    detailGrade?.let { grade ->
        GradeDetailSheet(
            grade = grade,
            onDismiss = { detailGrade = null },
            onDelete = {
                viewModel.deleteGrade(grade.id)
                detailGrade = null
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Keluar Akun?") },
            text = {
                Text("Anda masuk sebagai ${userEmail ?: userDisplayName ?: "pengguna Google"}. Keluar dari akun?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onLockSystem()
                        signOutUser(credentialManager = credentialManager, scope = scope)
                    }
                ) {
                    Text("Keluar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
