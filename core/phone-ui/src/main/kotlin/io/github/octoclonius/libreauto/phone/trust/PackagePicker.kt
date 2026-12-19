package io.github.octoclonius.libreauto.phone.trust

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import io.github.octoclonius.libreauto.projection.trust.PackageOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val WARNING_SPACING = 16.dp

sealed interface PackagePicker {
    data object Loading : PackagePicker

    data class Success(val options: List<PackageOption>) : PackagePicker
}

fun CoroutineScope.loadPackagePicker(
    options: suspend () -> List<PackageOption>,
    show: (PackagePicker) -> Unit,
): Job {
    show(PackagePicker.Loading)
    return launch { show(PackagePicker.Success(options())) }
}

@Composable
fun PackagePickerDialog(
    title: String,
    picker: PackagePicker,
    onChoose: (PackageChoice) -> Unit,
    onDismiss: () -> Unit,
    onChooseNone: (() -> Unit)? = null,
    isNoneSelected: Boolean = false,
    warning: String? = null,
) {
    var picked by remember { mutableStateOf(false) }
    fun pick(choose: () -> Unit) {
        if (picked) return
        picked = true
        choose()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                warning?.let { Text(it, Modifier.padding(bottom = WARNING_SPACING)) }
                when (picker) {
                    PackagePicker.Loading ->
                        Box(Modifier.fillMaxWidth(), Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    is PackagePicker.Success ->
                        if (onChooseNone == null && picker.options.isEmpty()) {
                            Text(stringResource(R.string.package_picker_empty))
                        } else {
                            Column(Modifier.selectableGroup()) {
                                if (onChooseNone != null) {
                                    PickerOption(
                                        stringResource(R.string.package_picker_none),
                                        selected = isNoneSelected,
                                        enabled = !picked,
                                        onClick = { pick(onChooseNone) },
                                    )
                                }
                                for (option in picker.options) {
                                    PickerOption(
                                        option.name,
                                        selected = option.isSelected,
                                        enabled = !picked,
                                        onClick = { pick { onChoose(option.choice) } },
                                    )
                                }
                            }
                        }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun PickerOption(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier =
            Modifier.selectable(
                selected = selected,
                enabled = enabled,
                onClick = onClick,
                role = Role.RadioButton,
            ),
        leadingContent = { RadioButton(selected = selected, onClick = null, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) {
        Text(label)
    }
}
