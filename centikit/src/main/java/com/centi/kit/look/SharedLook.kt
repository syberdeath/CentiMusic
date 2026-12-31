package com.centi.kit.look

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.centi.kit.theme.WallpaperColors
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

/** The shared look, refreshed from the other Centi apps whenever this screen comes to the front. */
@Composable
fun rememberSharedLook(): Look {
    val context = LocalContext.current
    val store = remember { LookStore.get(context) }
    val scope = rememberCoroutineScope()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        WallpaperColors.refresh(context)
        store.tick()
        store.wallpaperChanged()
        scope.launch { store.sync() }
    }
    val look by store.look.collectAsStateWithLifecycle()
    return look
}
