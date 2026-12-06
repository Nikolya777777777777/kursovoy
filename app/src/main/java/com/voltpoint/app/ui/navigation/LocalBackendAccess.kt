package com.voltpoint.app.ui.navigation

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.voltpoint.app.core.AppConfig
import com.voltpoint.app.ui.components.ErrorState
import com.voltpoint.app.ui.components.VpScreen

private const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

@Composable
fun LocalBackendAccess(content: @Composable () -> Unit) {
    val host = Uri.parse(AppConfig.apiBaseUrl).host.orEmpty().lowercase()
    val parts = host.split('.').map { it.toIntOrNull() }
    val privateIpv4 = parts.size == 4 && parts.all { it != null && it in 0..255 } &&
        (parts[0] == 10 || parts[0] == 127 ||
            (parts[0] == 192 && parts[1] == 168) ||
            (parts[0] == 172 && (parts[1] ?: -1) in 16..31) || (parts[0] == 169 && parts[1] == 254))
    val localHost = privateIpv4 || host == "localhost" || host.endsWith(".local") ||
        host == "::1" || host.startsWith("[::1]") || (host.startsWith("fc") && host.contains(':')) ||
        (host.startsWith("fd") && host.contains(':')) || host.startsWith("fe80:")
    if (!AppConfig.isDebug || Build.VERSION.SDK_INT < 37 || !localHost) {
        content()
        return
    }
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    fun granted() = ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) == PackageManager.PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(granted()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = granted()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) { if (!allowed) launcher.launch(LOCAL_NETWORK_PERMISSION) }
    if (allowed) content()
    else VpScreen("Підключення") { padding ->
        ErrorState(
            title = "Потрібен доступ до локальної мережі",
            message = "Дозвольте доступ до локального сервера в системному запиті Android. Після відмови дозвіл можна надати в налаштуваннях застосунку.",
            onRetry = { launcher.launch(LOCAL_NETWORK_PERMISSION) },
            modifier = Modifier.padding(padding),
            secondaryActionLabel = "Налаштування застосунку",
            onSecondaryAction = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) },
        )
    }
}
