package de.hhn.umgebungsscanner.data

import android.Manifest
import android.content.Context
import android.location.LocationManager
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import de.hhn.umgebungsscanner.scanner.isGranted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/** Jede Antwort des Systems kann "nein" oder "nichts" sein. Deshalb ein Ergebnis pro Fall. */
sealed interface LocationResult {
    data class Success(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Float?,
        val approximate: Boolean,
    ) : LocationResult

    /** Kein Standortrecht. */
    data object NoPermission : LocationResult

    /** Recht da, aber die Standortdienste (GPS) sind ausgeschaltet. */
    data object ServicesDisabled : LocationResult

    /** Innerhalb des Timeouts kam keine Position (z. B. Emulator ohne gesetzte Position). */
    data object NoFix : LocationResult

    data class Failure(val reason: String) : LocationResult
}

private const val TIMEOUT = 5_000L
class LocationRepository(context: Context) {

    private val appContext = context.applicationContext
    private val fused = LocationServices.getFusedLocationProviderClient(appContext)

    /**
     * Fragt eine aktuelle Position ab.
     *
     * Darf in keinem Fall abstürzen und nie endlos laden.
     */
    suspend fun currentLocation(): LocationResult {

        val hasFine = appContext.isGranted(Manifest.permission.ACCESS_FINE_LOCATION)
        val hasCoarse = appContext.isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!hasFine && !hasCoarse) return LocationResult.NoPermission

        val locationManager = appContext.getSystemService(LocationManager::class.java) ?: return LocationResult.Failure("Systemdienst nicht verfügbar")

        if (!LocationManagerCompat.isLocationEnabled(locationManager)) return LocationResult.ServicesDisabled

        val location = try {
            withTimeoutOrNull(TIMEOUT){
                fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
            }
        }catch (e: SecurityException){
            return LocationResult.NoPermission
        }catch (e: CancellationException){
            throw e
        }catch (e: Exception){
            return LocationResult.Failure("Standort konnte nicht ermittelt werden")
        }
        return location?.let { LocationResult.Success(latitude = it.latitude, longitude = it.longitude, accuracyMeters = it.accuracy, approximate = !hasFine) } ?: LocationResult.NoFix

    }
}
