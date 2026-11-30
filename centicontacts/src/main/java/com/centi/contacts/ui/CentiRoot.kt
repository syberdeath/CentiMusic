package com.centi.contacts.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.centi.contacts.data.Contact
import com.centi.contacts.ui.components.Label
import com.centi.contacts.ui.components.RoundButton
import com.centi.contacts.ui.components.SegmentedSwitch
import com.centi.contacts.ui.theme.C
import com.centi.contacts.ui.theme.CIcons
import kotlinx.coroutines.launch

@Composable
fun CentiRoot() {
    val context = LocalContext.current
    val vm: ContactsViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }

    fun hasRead() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.READ_CONTACTS] == true || hasRead()
        vm.setPermission(granted)
        val activity = context as? Activity
        permanentlyDenied = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_CONTACTS)
    }
    val request = { launcher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)) }

    // Re-check on every resume: access may have been granted from system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val granted = hasRead()
        vm.setPermission(granted)
        if (granted) permanentlyDenied = false
    }
    LaunchedEffect(Unit) { if (!hasRead()) request() }

    val nav = rememberNavController()
    NavHost(nav, startDestination = "main", modifier = Modifier.fillMaxSize().background(C.colors.bg)) {
        composable("main") {
            MainScreen(
                state = state,
                onOpen = { nav.navigate("contact/${it.id}") },
                gate = { ContactsGate(state, permanentlyDenied, request) },
            )
        }
        composable("contact/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("id") ?: return@composable
            DetailScreen(id, vm, onBack = { nav.popBackStack() })
        }
    }
}

private val Pages = listOf("People", "Starred", "Keypad")

/** Wordmark header, a sliding three-way switch, and the pages beneath it (swipeable). */
@Composable
private fun MainScreen(state: ContactsUiState, onOpen: (Contact) -> Unit, gate: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = C.colors
    val pager = rememberPagerState { Pages.size }
    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = C.gutter + 4.dp, end = C.gutter, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("CENTI", style = C.type.display.copy(fontSize = C.type.display.fontSize * 0.85f), color = colors.text)
                    Spacer(Modifier.width(6.dp))
                    androidx.compose.foundation.layout.Box(Modifier.size(9.dp).clip(CircleShape).background(colors.red))
                }
                Spacer(Modifier.height(2.dp))
                Label(
                    if (state.granted && !state.loading) "Contacts / ${state.contacts.size.toString().padStart(3, '0')}" else "Contacts",
                    color = colors.textDim,
                )
            }
            RoundButton(CIcons.Plus, "New contact", { ContactActions.add(context) }, size = 48.dp)
        }

        SegmentedSwitch(
            labels = Pages,
            position = pager.currentPage + pager.currentPageOffsetFraction,
            onSelect = { scope.launch { pager.animateScrollToPage(it) } },
            modifier = Modifier.padding(horizontal = C.gutter),
        )
        Spacer(Modifier.height(16.dp))

        HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f), beyondViewportPageCount = 1) { page ->
            when (page) {
                0 -> PeoplePage(state, onOpen, gate)
                1 -> StarredPage(state, onOpen, gate)
                else -> KeypadPage(state, onOpen)
            }
        }
    }
}
