package io.github.octoclonius.libreauto.phone.certificate

import android.content.res.Resources
import android.icu.text.DateFormat
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import io.github.octoclonius.libreauto.phone.trust.PackagePicker
import io.github.octoclonius.libreauto.phone.trust.PackagePickerDialog
import io.github.octoclonius.libreauto.phone.trust.SettingsButton
import io.github.octoclonius.libreauto.projection.certificate.CertificateError
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

@Composable
internal fun CertificateProviderRow(
    certificate: CertificateUiState,
    picker: PackagePicker?,
    onClick: () -> Unit,
    onChoose: (PackageChoice?) -> Unit,
    onDismissPicker: () -> Unit,
) {
    val resources = LocalResources.current
    val is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    StatusRow(
        title = stringResource(R.string.certificate_provider_title),
        status =
            when (val state = certificate.state) {
                CertificateState.Loading -> stringResource(R.string.certificate_provider_loading)
                CertificateState.NotSelected ->
                    stringResource(R.string.certificate_provider_not_selected)
                CertificateState.Pending -> stringResource(R.string.certificate_pending)
                is CertificateState.Success -> validity(resources, state, Instant.now(), is24Hour)
                is CertificateState.Error ->
                    when (val error = state.error) {
                        CertificateError.NotAProvider ->
                            stringResource(R.string.certificate_error_not_a_provider)
                        CertificateError.SignedWithAnotherKey ->
                            stringResource(R.string.certificate_error_signed_with_another_key)
                        CertificateError.Unprotected ->
                            stringResource(R.string.certificate_error_unprotected)
                        CertificateError.Unreachable ->
                            stringResource(R.string.certificate_error_unreachable)
                        CertificateError.TimedOut ->
                            stringResource(R.string.certificate_error_timed_out)
                        CertificateError.NoAnswer ->
                            stringResource(R.string.certificate_error_no_answer)
                        CertificateError.NoCertificate ->
                            stringResource(R.string.certificate_error_no_certificate)
                        CertificateError.AnswerTooLarge ->
                            stringResource(R.string.certificate_error_answer_too_large)
                        CertificateError.KeyMismatch ->
                            stringResource(R.string.certificate_error_key_mismatch)
                        is CertificateError.Other ->
                            stringResource(R.string.certificate_error_other, error.message)
                    }
            },
        onClick = onClick,
        enabled = certificate.state != CertificateState.Loading && picker == null,
        trailingContent = certificate.settings?.let { settings -> { SettingsButton(settings) } },
    )

    picker?.let {
        PackagePickerDialog(
            title = stringResource(R.string.certificate_provider_title),
            picker = it,
            onChoose = onChoose,
            onDismiss = onDismissPicker,
            onChooseNone = { onChoose(null) },
            isNoneSelected = certificate.state == CertificateState.NotSelected,
        )
    }
}

private fun validity(
    resources: Resources,
    certificate: CertificateState.Success,
    now: Instant,
    is24Hour: Boolean,
): String {
    val (text, at) =
        when {
            now < certificate.notBefore ->
                R.string.certificate_invalid_until to certificate.notBefore
            now <= certificate.notAfter -> R.string.certificate_valid_until to certificate.notAfter
            else -> R.string.certificate_invalid_since to certificate.notAfter
        }
    val locale = Locale.getDefault()
    val zone = ZoneId.systemDefault()
    val date =
        DateFormat.getInstanceForSkeleton(
                if (is24Hour) "EEEMMMdyyyyHmmz" else "EEEMMMdyyyyhmmz",
                locale,
            )
            .format(Date.from(at))
    val days =
        ChronoUnit.DAYS.between(now.atZone(zone).toLocalDate(), at.atZone(zone).toLocalDate())
    val relative = RelativeDateTimeFormatter.getInstance(locale)
    val distance =
        when {
            days > 0 -> relative.format(days.toDouble(), Direction.NEXT, RelativeUnit.DAYS)
            days < 0 -> relative.format(-days.toDouble(), Direction.LAST, RelativeUnit.DAYS)
            else -> relative.format(Direction.THIS, AbsoluteUnit.DAY)
        }
    return resources.getString(text, date, distance)
}
