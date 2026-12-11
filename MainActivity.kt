package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.data.repository.NagarPathauRepository
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.CustomerPortalScreen
import com.example.ui.screens.DriverPortalScreen
import com.example.ui.screens.FrontPageAuthScreen
import com.example.ui.theme.NagarPathauTheme
import com.example.ui.viewmodel.NagarPathauViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NagarPathauTheme {
                NagarPathauAppRoot()
            }
        }
    }
}

@Composable
fun NagarPathauAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var selectedRole by remember { mutableStateOf(UserRole.CUSTOMER) }
    var selectedVehicle by remember { mutableStateOf(VehicleType.BIKE) }

    // Silent auto sign-in attempt on launch for returning Google users
    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        FrontPageAuthScreen(
            selectedVehicle = selectedVehicle,
            onVehicleSelected = { selectedVehicle = it },
            onRoleSelectedAndSignedIn = { role, vehicle ->
                selectedRole = role
                selectedVehicle = vehicle
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: NagarPathauViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        NagarPathauViewModel(
                            repository = NagarPathauRepository(db, Firebase.auth),
                            currentUserId = uid,
                            currentUserEmail = user.email ?: "",
                            currentUserName = user.displayName ?: "Barbardiya Rider",
                            initialPortalRole = selectedRole,
                            initialPreferredVehicle = selectedVehicle
                        )
                    }
                }
            )

            val activePortal by viewModel.activePortal.collectAsStateWithLifecycle()

            BackHandler(enabled = activePortal != UserRole.CUSTOMER) {
                viewModel.switchPortal(UserRole.CUSTOMER)
            }

            val performSignOut: () -> Unit = {
                signOutUser(credentialManager, scope) {
                    selectedRole = UserRole.CUSTOMER
                }
            }

            when (activePortal) {
                UserRole.CUSTOMER -> CustomerPortalScreen(
                    viewModel = viewModel,
                    onSignOut = performSignOut
                )
                UserRole.DRIVER -> DriverPortalScreen(
                    viewModel = viewModel,
                    onSignOut = performSignOut
                )
                UserRole.ADMIN -> AdminPortalScreen(
                    viewModel = viewModel,
                    currentUserEmail = user.email ?: "",
                    onSignOut = performSignOut
                )
            }
        }
    }
}
