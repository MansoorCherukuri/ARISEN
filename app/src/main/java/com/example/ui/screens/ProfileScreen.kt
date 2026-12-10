package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.AvatarImageStore
import com.example.core.signOut
import com.example.data.AcademicCatalogs
import com.example.data.MentorConfig
import com.example.data.StudentProfile
import com.example.ui.components.ActiveMentorBanner
import com.example.ui.components.AsyncAvatarImage
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    profile: StudentProfile?,
    currentUserId: String,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSaveProfile: (StudentProfile) -> Unit,
    mentorConfig: MentorConfig = com.example.core.LocalMentorConfig.current,
    onOpenMentorStudio: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val studentPhotoKey = remember(currentUserId) { AvatarImageStore.studentPhotoKey(currentUserId) }
    val hasStudentPhoto = AvatarImageStore.rememberHasPhoto(studentPhotoKey)
    var photoMessage by remember { mutableStateOf<String?>(null) }

    val studentPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = AvatarImageStore.savePickedPhoto(context, studentPhotoKey, uri)
                photoMessage = if (ok) {
                    "Your profile picture is updated."
                } else {
                    "Unable to read selected picture."
                }
            }
        }
    }

    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var ageOrDob by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var educationalLevel by remember { mutableStateOf(AcademicCatalogs.educationalLevels[3]) }
    var boardOrUniversity by remember { mutableStateOf(AcademicCatalogs.boardsAndUniversities[0]) }
    var classOrCourse by remember { mutableStateOf("") }
    var subjectCombination by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }
    var stateName by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var preferredLanguage by remember { mutableStateOf("English") }
    var learningPreference by remember { mutableStateOf("Step-by-step & Visual") }
    var academicInterests by remember { mutableStateOf("") }
    var careerInterests by remember { mutableStateOf("") }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayName = profile.displayName
            email = profile.email
            mobileNumber = profile.mobileNumber.orEmpty()
            ageOrDob = profile.ageOrDob.orEmpty()
            gender = profile.gender.orEmpty()
            educationalLevel = profile.educationalLevel
            boardOrUniversity = profile.boardOrUniversity
            classOrCourse = profile.classOrCourse
            subjectCombination = profile.subjectCombination.orEmpty()
            institution = profile.institution.orEmpty()
            stateName = profile.stateName.orEmpty()
            district = profile.district.orEmpty()
            city = profile.city.orEmpty()
            preferredLanguage = profile.preferredLanguage
            learningPreference = profile.learningPreference ?: "Step-by-step & Visual"
            academicInterests = profile.academicInterests.orEmpty()
            careerInterests = profile.careerInterests.orEmpty()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Student Profile & Account Security",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Personalizes AI Mentor explanations, syllabus mapping, and career guidance across devices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), MaterialTheme.shapes.medium),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncAvatarImage(
                        customPhotoKey = studentPhotoKey,
                        fallbackResId = R.drawable.img_mentor_classic_strategist_1796550121320,
                        contentDescription = displayName.ifBlank { "My Profile Picture" },
                        contentScale = ContentScale.Crop,
                        classicIntenseVignette = true,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("My Picture (Device Photo Picker)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (hasStudentPhoto) "Shown on your Home welcome badge." else "Add your own real-life photo privately on device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!photoMessage.isNullOrBlank()) {
                            Text(
                                photoMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    studentPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("profile_upload_photo_button"),
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (hasStudentPhoto) "Change Photo" else "Choose My Photo")
                            }
                            if (hasStudentPhoto) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            AvatarImageStore.clearPhoto(context, studentPhotoKey)
                                            photoMessage = "Profile photo removed."
                                        }
                                    },
                                    modifier = Modifier.testTag("profile_clear_photo_button"),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove my photo")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            ActiveMentorBanner(
                mentorConfig = mentorConfig,
                contextLabel = "Synced Global AI Mentor",
                onOpenMentorStudio = onOpenMentorStudio,
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Identity & Contact", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Student Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { mobileNumber = it },
                            label = { Text("Mobile (Optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = ageOrDob,
                            onValueChange = { ageOrDob = it },
                            label = { Text("Age / DOB") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = gender,
                        onValueChange = { gender = it },
                        label = { Text("Gender (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Academic Qualification & Location", style = MaterialTheme.typography.titleMedium)

                    Text("Educational Level", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AcademicCatalogs.educationalLevels) { lvl ->
                            FilterChip(
                                selected = educationalLevel == lvl,
                                onClick = { educationalLevel = lvl },
                                label = { Text(lvl) },
                            )
                        }
                    }

                    Text("Board or University", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AcademicCatalogs.boardsAndUniversities) { board ->
                            FilterChip(
                                selected = boardOrUniversity == board,
                                onClick = { boardOrUniversity = board },
                                label = { Text(board) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = classOrCourse,
                        onValueChange = { classOrCourse = it },
                        label = { Text("Class / Academic Year / Degree Course") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_course_input"),
                    )
                    OutlinedTextField(
                        value = subjectCombination,
                        onValueChange = { subjectCombination = it },
                        label = { Text("Subject Combination (e.g., MPC, BiPC, CSE)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = institution,
                        onValueChange = { institution = it },
                        label = { Text("School or College Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stateName,
                            onValueChange = { stateName = it },
                            label = { Text("State") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = { Text("District") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Learning Preferences & Interests", style = MaterialTheme.typography.titleMedium)

                    Text("Preferred Language", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AcademicCatalogs.indianLanguages) { (lang, _) ->
                            FilterChip(
                                selected = preferredLanguage == lang,
                                onClick = { preferredLanguage = lang },
                                label = { Text(lang) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = learningPreference,
                        onValueChange = { learningPreference = it },
                        label = { Text("Learning Preference (Visual / Exam / Practical)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = academicInterests,
                        onValueChange = { academicInterests = it },
                        label = { Text("Academic Interests") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = careerInterests,
                        onValueChange = { careerInterests = it },
                        label = { Text("Career & Exam Goals") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Button(
                        onClick = {
                            onSaveProfile(
                                (profile ?: StudentProfile(userId = currentUserId)).copy(
                                    userId = currentUserId,
                                    displayName = displayName.ifBlank { "Student" },
                                    email = email,
                                    mobileNumber = mobileNumber,
                                    ageOrDob = ageOrDob,
                                    gender = gender,
                                    educationalLevel = educationalLevel,
                                    boardOrUniversity = boardOrUniversity,
                                    classOrCourse = classOrCourse.ifBlank { "Class 12" },
                                    subjectCombination = subjectCombination,
                                    institution = institution,
                                    stateName = stateName,
                                    district = district,
                                    city = city,
                                    preferredLanguage = preferredLanguage,
                                    learningPreference = learningPreference,
                                    academicInterests = academicInterests,
                                    careerInterests = careerInterests,
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button"),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save & Sync Profile")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Appearance, Session & Data Privacy", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DarkMode, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Futuristic Dark Mode", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme,
                            modifier = Modifier.testTag("theme_toggle_switch"),
                        )
                    }
                    Text(
                        text = "Signed in via Google Credential Manager (UID: ${currentUserId.take(10)}...). Multi-device sync is isolated strictly to your authenticated Google account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { signOut(CredentialManager.create(context), scope) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out Safely")
                    }
                }
            }
        }
    }
}
