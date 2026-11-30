package com.centimusic.contacts.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.centimusic.contacts.data.Contact

private const val CONTACT_ROUTE = "contact/{id}"

@Composable
fun ContactsRoot() {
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

    // Re-check on every resume: the user may have granted access from system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.setPermission(hasRead())
        if (hasRead()) permanentlyDenied = false
    }
    // First launch: ask straight away, like the system Contacts app.
    LaunchedEffect(Unit) { if (!hasRead()) request() }

    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val tab = Tab.entries.firstOrNull { it.route == route }
    val open: (Contact) -> Unit = { nav.navigate("contact/${it.id}") }
    fun go(t: Tab) {
        nav.navigate(t.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(NmTheme.colors.background),
    ) {
        NavHost(nav, startDestination = Tab.HOME.route, modifier = Modifier.fillMaxSize()) {
            composable(Tab.HOME.route) {
                HomeScreen(
                    state = state,
                    onOpen = open,
                    onFavourites = { go(Tab.FAVOURITES) },
                    onRequestPermission = request,
                    permanentlyDenied = permanentlyDenied,
                )
            }
            composable(Tab.SEARCH.route) { SearchScreen(state, open) }
            composable(Tab.FAVOURITES.route) { FavouritesScreen(state, open) }
            composable(CONTACT_ROUTE, arguments = listOf(navArgument("id") { type = NavType.LongType })) { backStack ->
                val id = backStack.arguments?.getLong("id") ?: return@composable
                DetailScreen(id, vm, onBack = { nav.popBackStack() })
            }
        }
        AnimatedVisibility(
            visible = tab != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            BottomDock(selected = tab, onSelect = ::go)
        }
    }
}
