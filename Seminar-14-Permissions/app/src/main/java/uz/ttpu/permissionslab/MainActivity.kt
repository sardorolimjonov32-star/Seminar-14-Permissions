package uz.ttpu.permissionslab

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel(this)
        setContent { MaterialTheme { PermissionsHome() } }
    }
}

@Composable
private fun PermissionsHome() {
    var selected by remember { mutableStateOf("Network") }
    val pages = listOf("Network", "Camera", "Overlay", "Location", "Notifications")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("PermissionsLab", style = MaterialTheme.typography.headlineMedium)
        Text("Seminar 14 — Permissions")
        Spacer(Modifier.height(12.dp))
        pages.forEach { page ->
            OutlinedButton(
                onClick = { selected = page },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (selected == page) "• $page" else page) }
        }
        Spacer(Modifier.height(16.dp))
        when (selected) {
            "Network" -> NetworkScreen()
            "Camera" -> CameraScreen()
            "Overlay" -> OverlayScreen()
            "Location" -> LocationScreen()
            "Notifications" -> NotificationScreen()
        }
    }
}

@Suppress("MissingPermission")
@Composable
private fun NetworkScreen() {
    val context = LocalContext.current
    var online by remember { mutableStateOf(isOnline(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { online = isOnline(context) }
    Column {
        Text("Task 2 — Normal permissions", style = MaterialTheme.typography.titleLarge)
        Text(if (online) "Network state: Online" else "Network state: Offline")
        Text("INTERNET and ACCESS_NETWORK_STATE are normal permissions. They are declared in the manifest and do not need a runtime dialog.")
        Button(onClick = { online = isOnline(context) }) { Text("Refresh network state") }
    }
}

private fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork ?: return false
    val capabilities = cm.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

@Composable
private fun CameraScreen() {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    var granted by remember { mutableStateOf(hasPermission(context, Manifest.permission.CAMERA)) }
    var deniedCount by remember { mutableIntStateOf(0) }
    var rationale by remember {
        mutableStateOf(ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA))
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        granted = allowed
        if (!allowed) deniedCount++
        rationale = ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = hasPermission(context, Manifest.permission.CAMERA)
        rationale = ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    }

    Column {
        Text("Task 3 — Camera permission", style = MaterialTheme.typography.titleLarge)
        when {
            granted -> Text("Camera permission is granted.")
            rationale -> {
                Text("Camera access was denied. The app uses it for the camera feature. You can try again.")
                Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Request again") }
            }
            deniedCount >= 2 -> {
                Text("Permission is still denied. Open app Settings to enable it.")
                Button(onClick = { openAppSettings(context) }) { Text("Open Settings") }
            }
            else -> {
                Text("Camera permission has not been granted.")
                Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Request camera permission") }
            }
        }
    }
}

@Composable
private fun OverlayScreen() {
    val context = LocalContext.current
    var canDraw by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canDraw = Settings.canDrawOverlays(context)
    }
    Column {
        Text("Task 4 — Special permission: overlay", style = MaterialTheme.typography.titleLarge)
        Text(if (canDraw) "Overlay access is enabled." else "Overlay access is disabled.")
        Switch(
            checked = canDraw,
            onCheckedChange = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            }
        )
        Text("The Switch is refreshed when the app returns from the Settings screen.")
    }
}

@Composable
private fun LocationScreen() {
    val context = LocalContext.current
    var precise by remember { mutableStateOf(hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)) }
    var approximate by remember { mutableStateOf(hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result: Map<String, Boolean> ->
        precise = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        approximate = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    fun refresh() {
        precise = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        approximate = hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }

    Column {
        Text("Task 5 — One-time location", style = MaterialTheme.typography.titleLarge)
        Text(
            when {
                precise -> "Location state: precise"
                approximate -> "Location state: approximate"
                else -> "Location state: none"
            }
        )
        Button(onClick = {
            launcher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
        }) { Text("Request location") }
        Text("The screen checks permissions again whenever it resumes, so a one-time grant can disappear from the UI after it is revoked.")
    }
}

@Composable
private fun NotificationScreen() {
    val context = LocalContext.current
    var status by remember { mutableStateOf(notificationPermissionText(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "Notification permission granted." else "Notification permission denied."
        if (granted) showTestNotification(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { status = notificationPermissionText(context) }

    Column {
        Text("Task 6 — Notifications", style = MaterialTheme.typography.titleLarge)
        Text(status)
        Button(onClick = {
            if (Build.VERSION.SDK_INT >= 33) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                status = "No runtime notification request is needed below API 33."
                showTestNotification(context)
            }
        }) { Text("Request / send test notification") }
    }
}

private fun notificationPermissionText(context: Context): String =
    if (Build.VERSION.SDK_INT < 33) "API below 33: runtime notification permission is not required."
    else if (hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)) "Notification permission granted."
    else "Notification permission not granted."

private fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= 26) {
        val channel = NotificationChannel("seminar_test", "Seminar test", NotificationManager.IMPORTANCE_DEFAULT)
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}

private fun showTestNotification(context: Context) {
    if (Build.VERSION.SDK_INT >= 33 &&
        !hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
    ) return

    val notification = NotificationCompat.Builder(context, "seminar_test")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("PermissionsLab")
        .setContentText("Test notification from Seminar 14.")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(14, notification)
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}")
    )
    context.startActivity(intent)
}
