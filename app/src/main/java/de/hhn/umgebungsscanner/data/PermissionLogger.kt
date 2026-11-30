package de.hhn.umgebungsscanner.data

import android.content.Context
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Protokolliert jede Interaktion mit einer Permission in die Datei permissions.log
 * im internen Speicher der App. Format und Ereignisse: siehe README, Abschnitt "Permission-Protokoll".
 */

enum class PermissionEvent {
    ANGEFRAGT,
    ERTEILT,
    VERWEIGERT,
    DAUERHAFT_VERWEIGERT,
    EINSTELLUNGEN_GEOEFFNET
}

class PermissionLogger(context: Context) {

    private val appContext = context.applicationContext

    fun log(permission: String, event: PermissionEvent){

        val logFile = File(appContext.filesDir, "permissions.log")
        val timeStamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        val text = "${timeStamp} | ${permission.removePrefix("android.permission.")} | ${event.name}\n"

        try {
            logFile.appendText(text)
        }catch (e: IOException){
            // Log nicht schreibbar: App läuft trotzdem weiter
        }
    }
}
