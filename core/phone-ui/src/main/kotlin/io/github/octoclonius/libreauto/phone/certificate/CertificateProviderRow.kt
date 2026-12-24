package io.github.octoclonius.libreauto.phone.certificate

import android.content.res.Resources
import android.icu.text.DateFormat
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import io.github.octoclonius.libreauto.phone.trust.PackagePickerDialog
import io.github.octoclonius.libreauto.phone.trust.PackageSelection
import io.github.octoclonius.libreauto.phone.trust.PackageSelectorUiState
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

@Composable
fun CertificateProviderRow(
    state: PackageSelectorUiState<CertificateState>,
    onClick: () -> Unit,
    onChoose: (PackageChoice?) -> Unit,
    onDismissPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    val selection = state.selection
    StatusRow(
        title = stringResource(R.string.certificate_provider_title),
        status =
            when (selection) {
                PackageSelection.Loading -> stringResource(R.string.certificate_provider_loading)
                PackageSelection.None -> stringResource(R.string.certificate_provider_not_selected)
                is PackageSelection.Selected ->
                    when (val certificate = selection.state) {
                        CertificateState.Loading -> stringResource(R.string.certificate_pending)
                        is CertificateState.Success ->
                            validity(resources, certificate, Instant.now(), is24Hour)
                        is CertificateState.Error ->
                            stringResource(R.string.certificate_error, certificate.message)
                    }
            },
        onClick = onClick,
        modifier = modifier,
        enabled = selection != PackageSelection.Loading && state.picker == null,
    )

    state.picker?.let { picker ->
        PackagePickerDialog(
            title = stringResource(R.string.certificate_provider_title),
            picker = picker,
            onChoose = onChoose,
            onDismiss = onDismissPicker,
            onChooseNone = { onChoose(null) },
            isNoneSelected = selection == PackageSelection.None,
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
