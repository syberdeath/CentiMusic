package com.centimusic.files.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.Dock
import com.centi.kit.components.DockItem
import com.centi.kit.components.PillButton
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.files.data.FileRepository
import com.centimusic.files.theme.FIcons
import kotlinx.coroutines.delay

@Composable
fun AppRoot(vm: AppViewModel, onExit: () -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(FileRepository.hasAllFilesAccess(context)) }
    // "All files access" is granted in system settings, and files change while the app is away.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val had = granted
        granted = FileRepository.hasAllFilesAccess(context)
        if (granted) vm.refresh(force = !had)
    }
    LaunchedEffect(granted) { if (granted) vm.tidyUp() }

    if (!granted) {
        PermissionScreen(onGranted = { granted = true; vm.refresh(force = true) })
        return
    }
    BackHandler { if (!vm.back()) onExit() }
    AppScreens(vm)
}

/** Every screen over the theme's scenery, with the dock, messages and progress on top. */
@Composable
fun AppScreens(vm: AppViewModel) {
    val stack by vm.stack.collectAsStateWithLifecycle()
    val selection by vm.selection.collectAsStateWithLifecycle()
    val operation by vm.operation.collectAsStateWithLifecycle()
    val top = stack.last()
    val previousDepth = remember { mutableIntStateOf(stack.size) }
    val forward = stack.size >= previousDepth.intValue
    SideEffect { previousDepth.intValue = stack.size }

    if (Screen.Private in stack) KeepOffScreenshots()
    var notice by remember { mutableStateOf<Notice?>(null) }
    LaunchedEffect(Unit) { vm.notices.collect { notice = it } }
    LaunchedEffect(notice) {
        val n = notice ?: return@LaunchedEffect
        delay(if (n.action != null) 6000 else 2600)
        notice = null
    }

    // The scenery steps back behind long lists so names stay easy to read.
    val scenery by animateFloatAsState(if (top is Screen.Root) 0.75f else 0.35f, tween(400), label = "scenery")
    Box(Modifier.fillMaxSize().background(NmTheme.colors.background)) {
        SuiteBackdrop(intensity = scenery)
        AnimatedContent(
            targetState = top,
            transitionSpec = {
                if (targetState is Screen.Root && initialState is Screen.Root) {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                } else if (forward) {
                    (slideInHorizontally(tween(240)) { it / 8 } + fadeIn(tween(200))) togetherWith fadeOut(tween(120))
                } else {
                    fadeIn(tween(200)) togetherWith (slideOutHorizontally(tween(220)) { it / 8 } + fadeOut(tween(140)))
                }
            },
            label = "screens",
        ) { screen ->
            when (screen) {
                is Screen.Root -> when (screen.tab) {
                    Tab.BROWSE -> BrowseScreen(vm)
                    Tab.STORAGE -> StorageScreen(vm)
                    Tab.CLEAN -> CleanScreen(vm)
                }
                is Screen.Folder -> FolderScreen(vm, screen.path)
                is Screen.CategoryList -> CategoryScreen(vm, screen.category)
                is Screen.KindList -> KindScreen(vm, screen.kind)
                Screen.Recent -> RecentScreen(vm)
                Screen.Favourites -> FavouritesScreen(vm)
                Screen.Bin -> BinScreen(vm)
                Screen.Private -> PrivateScreen(vm)
                Screen.Search -> SearchScreen(vm)
                Screen.Settings -> SettingsScreen(vm)
                is Screen.CleanDetail -> CleanDetailScreen(vm, screen.kind)
                is Screen.Pictures -> PicturesScreen(vm, screen.items, screen.start)
                is Screen.TextFile -> TextScreen(vm, screen.item)
            }
        }

        val tab = (top as? Screen.Root)?.tab
        AnimatedVisibility(
            visible = tab != null && selection.isEmpty(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            var last by remember { mutableStateOf(Tab.BROWSE) }
            if (tab != null) last = tab
            Dock {
                DockItem("Files", last == Tab.BROWSE, { vm.selectTab(Tab.BROWSE) }) { Icon(FIcons.Folder, null, tint = it, modifier = Modifier.size(22.dp)) }
                DockItem("Storage", last == Tab.STORAGE, { vm.selectTab(Tab.STORAGE) }) { Icon(FIcons.Usage, null, tint = it, modifier = Modifier.size(22.dp)) }
                DockItem("Clean", last == Tab.CLEAN, { vm.selectTab(Tab.CLEAN) }) { Icon(FIcons.Clean, null, tint = it, modifier = Modifier.size(22.dp)) }
            }
        }

        operation?.let { OperationCard(it, vm::cancelOperation, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(Spacing.m)) }
        NoticePill(notice, { notice = null }, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 104.dp))
    }
}

/** A running copy, move or zip, with a way to stop it. Quick tasks never show it. */
@Composable
private fun OperationCard(op: Operation, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    var waited by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(350); waited = true }
    if (!waited) return
    Panel(modifier.widthIn(max = 520.dp)) {
        Row(Modifier.padding(start = Spacing.xl, end = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            Text(op.label, style = NmTheme.type.title, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (op.fraction != null) Text("${(op.fraction * 100).toInt()}%", style = NmTheme.type.body, color = c.textSecondary)
            TextAction("Stop", onCancel)
        }
        Box(Modifier.padding(start = Spacing.xl, end = Spacing.xl, bottom = Spacing.l)) {
            if (op.fraction != null) ShareBar(listOf(c.accent to op.fraction), height = 6.dp) else DotLoader()
        }
    }
}

@Composable
fun PermissionScreen(onGranted: () -> Unit) {
    val c = NmTheme.colors
    val context = LocalContext.current
    val legacyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) onGranted()
    }
    Box(Modifier.fillMaxSize().background(c.background)) {
        SuiteBackdrop()
        Column(Modifier.align(Alignment.BottomCenter).statusBarsPadding().navigationBarsPadding().padding(Spacing.xxl).widthIn(max = 480.dp)) {
            IconTile(FIcons.Folder, c.accent, size = 72.dp)
            Spacer(Modifier.height(Spacing.xl))
            Text("Your files, all in one place", style = NmTheme.type.screenTitle.copy(fontSize = 32.sp, lineHeight = 38.sp), color = c.textPrimary)
            Spacer(Modifier.height(Spacing.m))
            Text(
                "To browse, move and clean up files, CentiFiles needs access to all files on your phone. Everything stays here: the app has no internet access.",
                style = NmTheme.type.body.copy(fontSize = 16.sp, lineHeight = 23.sp), color = c.textSecondary,
            )
            Spacer(Modifier.height(Spacing.xxl))
            PillButton(
                "Allow access",
                accent = true,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val perApp = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                        runCatching { context.startActivity(perApp) }.onFailure {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                        }
                    } else {
                        legacyLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
                    }
                },
            )
            Spacer(Modifier.height(Spacing.l))
        }
    }
}
