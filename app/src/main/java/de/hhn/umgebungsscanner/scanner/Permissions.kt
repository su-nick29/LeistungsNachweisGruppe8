package de.hhn.umgebungsscanner.scanner

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import android.provider.Settings

/** Ist das Recht aktuell erteilt? */
fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Wurde das Recht dauerhaft verweigert? Erst im Callback NACH dem Dialog aufrufen.
 */
fun Activity?.isPermanentlyDenied(vararg permissions: String): Boolean {

    if (this == null) return false

    for (permission in permissions){
        if (ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) return false
    }
    return true
}

/** Öffnet die Einstellungsseite dieser App (dort kann der Nutzer Rechte selbst erteilen). */
fun Context.openAppSettings() {

    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    )
    try {
        startActivity(intent)
    }catch (e: ActivityNotFoundException){
        // keine Einstellungsseite vorhanden: nichts tun statt Absturz
    }
}

/** Öffnet die Standort-Einstellungen des Systems (für den Fall "GPS aus"). */
fun Context.openLocationSettings() {

    val intent = Intent(
        Settings.ACTION_LOCATION_SOURCE_SETTINGS
    )
    try {
        startActivity(intent)
    }catch (e: ActivityNotFoundException){
        // keine Einstellungsseite vorhanden: nichts tun statt Absturz
    }
}

fun Context.hasCameraHardware(): Boolean =
    packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
