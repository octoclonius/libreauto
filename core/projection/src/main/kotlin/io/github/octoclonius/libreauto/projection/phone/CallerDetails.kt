package io.github.octoclonius.libreauto.projection.phone

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.PhoneLookup
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import android.util.Log
import io.github.octoclonius.libreauto.projection.R
import io.github.octoclonius.libreauto.projection.calls.PhoneCall
import io.github.octoclonius.libreauto.projection.permissions.isGranted
import java.util.Locale

internal class CallerDetails(private val context: Context) {

    private companion object {
        const val TAG = "CallerDetails"
    }

    private val resolver = context.contentResolver
    private val telephony = context.getSystemService(TelephonyManager::class.java)
    private val formattedNumbers = HashMap<String, String>()
    private val callerTexts = HashMap<String, String>()
    private val numberTypes = HashMap<String, String>()
    private val contactPhotos = HashMap<String, PhotoSource?>()
    private var voicemailNumber: String? = null

    fun caller(call: PhoneCall): Caller {
        val formattedNumber = formattedNumber(call.number)
        val callerId = callerId(call)
        return Caller(
            formattedNumber,
            callerId,
            numberType(call.number),
            photoSource(formattedNumber, callerId, context.getString(R.string.caller_unknown)) {
                contactPhoto(it)
            },
        )
    }

    private fun formattedNumber(number: String?): String {
        if (number.isNullOrEmpty()) return ""
        return formattedNumbers.getOrPut(number) {
            val country = formattingCountryIso(telephony.simCountryIso, Locale.getDefault().country)
            PhoneNumberUtils.formatNumber(
                    number,
                    PhoneNumberUtils.formatNumberToE164(number, country),
                    country,
                )
                .orEmpty()
                .ifEmpty { number }
        }
    }

    private fun callerId(call: PhoneCall): String =
        callerId(call, context.getString(R.string.caller_conference)) { callerText(call) }

    private fun numberType(number: String?): String {
        if (number.isNullOrEmpty()) return ""
        if (!context.isGranted(Manifest.permission.READ_CONTACTS)) return ""
        return numberTypes.getOrPut(number) {
            lookUp(PhoneLookup.CONTENT_FILTER_URI, number, PhoneLookup.TYPE, PhoneLookup.LABEL) {
                    Phone.getTypeLabel(context.resources, it.getInt(0), it.getString(1)).toString()
                }
                .orEmpty()
        }
    }

    private fun callerText(call: PhoneCall): String {
        val number = call.number
        if (number.isNullOrEmpty()) return context.getString(R.string.caller_unknown)
        return callerTexts.getOrPut(number) {
            callerText(
                call.networkName,
                number,
                context.getString(R.string.caller_voicemail),
                ::isVoicemail,
                ::contactName,
                ::formattedNumber,
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun isVoicemail(number: String): Boolean {
        val voicemail = voicemailNumber()
        return !voicemail.isNullOrEmpty() && PhoneNumberUtils.compare(number, voicemail)
    }

    @SuppressLint("MissingPermission")
    private fun voicemailNumber(): String? {
        voicemailNumber?.let {
            return it
        }
        if (!context.isGranted(Manifest.permission.READ_PHONE_STATE)) return null
        return telephony.voiceMailNumber.also { voicemailNumber = it }
    }

    private fun contactName(number: String): String? {
        if (!context.isGranted(Manifest.permission.READ_CONTACTS)) return null
        if (PhoneNumberUtils.formatNumber(number, Locale.getDefault().country) == null) return null
        return lookUp(PhoneLookup.ENTERPRISE_CONTENT_FILTER_URI, number, PhoneLookup.DISPLAY_NAME) {
            it.getString(0)
        }
    }

    private fun contactPhoto(number: String): PhotoSource? {
        if (!context.isGranted(Manifest.permission.READ_CONTACTS)) return null
        if (number in contactPhotos) return contactPhotos[number]
        return lookUpContactPhoto(number).also { contactPhotos[number] = it }
    }

    private fun lookUpContactPhoto(number: String): PhotoSource? =
        lookUp(
            PhoneLookup.CONTENT_FILTER_URI,
            number,
            PhoneLookup.DISPLAY_NAME,
            PhoneLookup.PHOTO_URI,
        ) {
            val name = it.getString(0)
            val photoUri = it.getString(1)
            when {
                photoUri != null -> PhotoSource.Contact(photoUri)
                !name.isNullOrEmpty() -> PhotoSource.LetterTile(name, name)
                else -> null
            }
        }

    private fun <T> lookUp(
        filterUri: Uri,
        number: String,
        vararg columns: String,
        read: (Cursor) -> T?,
    ): T? =
        try {
            resolver
                .query(
                    Uri.withAppendedPath(filterUri, Uri.encode(number)),
                    columns,
                    null,
                    null,
                    null,
                )
                ?.use { if (it.moveToFirst()) read(it) else null }
        } catch (e: RuntimeException) {
            Log.w(TAG, "Left out what the contacts couldn't give for a caller", e)
            null
        }
}
