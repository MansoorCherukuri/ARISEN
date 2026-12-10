package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.core.AvatarImageStore
import com.example.core.GlobalMentorStore
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.data.AcademicCatalogs
import com.example.data.EmploymentCatalog
import com.example.data.SpecializedDepartmentsCatalog
import com.example.data.UniversalLabCatalog
import com.example.ui.components.preloadDrawableBitmap
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainShellScreen
import com.example.ui.theme.AiBlockTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialIntent = intent
        setContent {
            var darkThemeEnabled by remember { mutableStateOf(true) }
            var startupReady by remember { mutableStateOf(false) }
            var initializedAuth by remember { mutableStateOf<FirebaseAuth?>(null) }
            val fontFamilyResolver = LocalFontFamilyResolver.current

            LaunchedEffect(Unit) {
                // Commit static edge-to-edge frame with WindowInsets settled so wmsSync SurfaceSyncGroup completes in <5ms.
                withFrameNanos { }
                withFrameNanos { }
                val authInstance = withContext(Dispatchers.IO) {
                    // Configure App Check strictly before any Firebase Auth, Firestore, or AI calls.
                    configureAppCheck(applicationContext, initialIntent)
                    // Pre-warm heavy static catalogs off the UI thread.
                    AcademicCatalogs.mentorAvatars.size
                    UniversalLabCatalog.labDisciplines.size
                    SpecializedDepartmentsCatalog.departments.size
                    EmploymentCatalog.allSections.size
                    runCatching {
                        preloadDrawableBitmap(
                            applicationContext,
                            R.drawable.app_icon_emblem_1796368142572,
                        )
                    }
                    val auth = runCatching { Firebase.auth }.getOrNull()
                    val uid = auth?.currentUser?.uid
                    if (!uid.isNullOrBlank()) {
                        runCatching {
                            FirebaseFirestore.getInstance(
                                applicationContext.getString(R.string.firestore_database_id)
                            )
                        }
                        val cachedMentor = runCatching {
                            GlobalMentorStore.loadCached(applicationContext, uid)
                        }.getOrNull()
                        val avatarId = cachedMentor?.avatarId ?: "classic_strategist"
                        val customMentorKey = AvatarImageStore.mentorSlotPhotoKey(uid, avatarId)
                        runCatching {
                            AvatarImageStore.refreshPhotoExists(applicationContext, customMentorKey)
                            AvatarImageStore.refreshPhotoExists(
                                applicationContext,
                                AvatarImageStore.studentPhotoKey(uid),
                            )
                        }
                        val presetDrawable = AcademicCatalogs.mentorAvatars
                            .find { it.id == avatarId }?.drawableRes
                            ?: R.drawable.img_mentor_classic_strategist_1796550121320
                        runCatching {
                            preloadDrawableBitmap(
                                applicationContext,
                                presetDrawable,
                                customMentorKey,
                            )
                        }
                    }
                    auth
                }
                // Preload font families on the Compose coroutine context (internally async IO).
                runCatching { fontFamilyResolver.preload(SpaceGroteskFontFamily) }
                runCatching { fontFamilyResolver.preload(PlusJakartaSansFontFamily) }
                runCatching { fontFamilyResolver.preload(JetBrainsMonoFontFamily) }
                initializedAuth = authInstance
                withFrameNanos { }
                startupReady = true
            }

            AiBlockTheme(darkTheme = darkThemeEnabled) {
                if (!startupReady) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .safeDrawingPadding(),
                    )
                } else {
                    AppNavigation(
                        darkThemeEnabled = darkThemeEnabled,
                        onToggleDarkTheme = { darkThemeEnabled = it },
                        auth = initializedAuth,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        lifecycleScope.launch(Dispatchers.IO) {
            configureAppCheck(applicationContext, intent)
        }
    }
}

@Composable
fun AppNavigation(
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    auth: FirebaseAuth? = null,
) {
    val firebaseAuth = remember(auth) { auth ?: Firebase.auth }
    val currentUser by remember(firebaseAuth) { firebaseAuth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            MainShellScreen(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Student",
                userEmail = user.email ?: "",
                darkThemeEnabled = darkThemeEnabled,
                onToggleDarkTheme = onToggleDarkTheme,
            )
        }
    }
}
