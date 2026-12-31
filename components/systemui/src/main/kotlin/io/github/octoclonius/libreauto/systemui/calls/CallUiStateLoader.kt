package io.github.octoclonius.libreauto.systemui.calls

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import io.github.octoclonius.libreauto.car.designsystem.icon.CarIcon
import io.github.octoclonius.libreauto.car.designsystem.icon.badgedCarIcon
import io.github.octoclonius.libreauto.car.designsystem.theme.roundToCarPx
import io.github.octoclonius.libreauto.images.decodeImage
import io.github.octoclonius.libreauto.images.resizedTo

internal class CallUiStateLoader(private val context: Context) {

    companion object {
        private const val TAG = "CallUiStateLoader"
        private const val CONTACT_PHOTO = "the caller's contact photo"
    }

    private data class AppKey(val app: CallingApp, val carDensity: Int)

    private class CallApp(val label: String, val icon: CarIcon)

    private data class PhotoKey(val uri: Uri, val carDensity: Int)

    private val packageManager = context.packageManager
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val callerLookup = CallerLookup(context)
    private val apps = HashMap<AppKey, CallApp?>()
    private val photos = HashMap<PhotoKey, Map<Dp, ImageBitmap>?>()

    fun uiStates(calls: List<PhoneCall>, carDensity: Int): List<CallUiState> {
        apps.keys.retainAll(calls.mapNotNullTo(HashSet()) { it.appKey(carDensity) })
        photos.keys.retainAll(calls.mapNotNullTo(HashSet()) { it.photoKey(carDensity) })
        return calls.map { uiState(it, carDensity) }
    }

    private fun PhoneCall.appKey(carDensity: Int): AppKey? = app?.let { AppKey(it, carDensity) }

    private fun PhoneCall.photoKey(carDensity: Int): PhotoKey? = photo?.let {
        PhotoKey(it, carDensity)
    }

    private fun uiState(call: PhoneCall, carDensity: Int): CallUiState {
        val app =
            call.appKey(carDensity)?.let { key ->
                apps.getOrPut(key) { loadApp(key.app, key.carDensity) }
            }
        val photo =
            call.photoKey(carDensity)?.let { key ->
                photos.getOrPut(key) { loadPhoto(key.uri, key.carDensity) }
            }
        return CallUiState(
            call,
            callSubtitle(
                call.status,
                call.connectTimeMillis,
                call.disconnectLabel,
                call.caller,
                call.app?.isSelfManaged == true,
                app?.label,
                callerLookup::numberLabel,
                callerLookup::location,
            ),
            app?.icon,
            photo,
        )
    }

    private fun loadApp(app: CallingApp, carDensity: Int): CallApp? {
        val info =
            try {
                launcherApps.getApplicationInfo(app.packageName, 0, app.user)
            } catch (e: PackageManager.NameNotFoundException) {
                Log.w(TAG, "The calling app ${app.packageName} isn't installed", e)
                return null
            }
        return CallApp(
            info.loadLabel(packageManager).toString(),
            badgedCarIcon(context, info, app.user).apply {
                load(carDensity, CALL_APP_ICON_SIZES)
            },
        )
    }

    private fun loadPhoto(uri: Uri, carDensity: Int): Map<Dp, ImageBitmap>? {
        val photo = decodeImage(context, uri, CONTACT_PHOTO) ?: return null
        val side = minOf(photo.width, photo.height)
        val square =
            Bitmap.createBitmap(
                photo,
                (photo.width - side) / 2,
                (photo.height - side) / 2,
                side,
                side,
            )
        return AVATAR_SIZES.associateWith {
            val size = it.roundToCarPx(carDensity)
            square.resizedTo(size, size).asImageBitmap()
        }
    }
}
