package io.github.octoclonius.libreauto.phone

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.octoclonius.libreauto.phone.certificate.CertificateState
import io.github.octoclonius.libreauto.phone.certificate.CertificateUiState
import io.github.octoclonius.libreauto.phone.connection.CarUiState
import io.github.octoclonius.libreauto.phone.trust.PackagePicker
import io.github.octoclonius.libreauto.phone.trust.PackagePickerState
import io.github.octoclonius.libreauto.projection.CarConnectionState
import io.github.octoclonius.libreauto.projection.certificate.CertificateProvider
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceState
import io.github.octoclonius.libreauto.projection.projectionContainer
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class MainUiState(
    val car: CarUiState = CarUiState(),
    val privilegedService: PrivilegedServiceState = PrivilegedServiceState.Stopped,
    val certificate: CertificateUiState = CertificateUiState(),
    val certificatePicker: PackagePicker? = null,
    val isRefreshing: Boolean = false,
)

internal class MainViewModel(
    private val certificates: CertificateRepository,
    launchers: CarLauncherRepository,
    systemUis: CarSystemUiRepository,
    carConnectionState: StateFlow<CarConnectionState>,
    private val privilegedService: PrivilegedServiceConnection,
) : ViewModel() {

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = checkNotNull(this[APPLICATION_KEY]).projectionContainer
                MainViewModel(
                    container.certificateRepository,
                    container.carLauncherRepository,
                    container.carSystemUiRepository,
                    container.carConnection.state,
                    container.privilegedServiceConnection,
                )
            }
        }
    }

    private val certificate = MutableStateFlow<CertificateState>(CertificateState.Loading)
    private var checkedChoice: PackageChoice? = null
    private var checkJob: Job? = null
    private val certificatePicker =
        PackagePickerState(viewModelScope, certificates::options) {
            certificates.select(it)
            checkCertificate()
        }
    private val isRefreshing = MutableStateFlow(false)
    private val components =
        combine(launchers.holder, systemUis.holder) { launcher, systemUi ->
                listOfNotNull(launcher, systemUi)
            }
            .onStart { emit(emptyList()) }

    val uiState: StateFlow<MainUiState> =
        combine(
                combine(carConnectionState, components, ::CarUiState),
                privilegedService.state,
                combine(certificate, certificates.holder.onStart { emit(null) }) { state, provider
                    ->
                    CertificateUiState(state, provider?.settings)
                },
                certificatePicker.picker,
                isRefreshing,
                ::MainUiState,
            )
            .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState())

    fun refresh() {
        privilegedService.retry()
        checkCertificate()
    }

    fun pullToRefresh() {
        isRefreshing.value = true
        refresh()
    }

    fun requestPorterPermission() {
        privilegedService.requestPermission()
    }

    fun openCertificatePicker() {
        certificatePicker.open()
    }

    fun closeCertificatePicker() {
        certificatePicker.close()
    }

    fun chooseCertificateProvider(choice: PackageChoice) {
        certificatePicker.choose(choice)
    }

    private fun checkCertificate() {
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            val provider = certificates.holder.first()
            if (provider == null) {
                certificate.value = CertificateState.NotSelected
            } else {
                if (provider.choice != checkedChoice) certificate.value = CertificateState.Pending
                certificate.value = certificateState(provider)
            }
            checkedChoice = provider?.choice
            isRefreshing.value = false
        }
    }

    private suspend fun certificateState(provider: CertificateProvider): CertificateState =
        when (val result = certificates.fetch(provider)) {
            is CertificateRepository.FetchResult.Success ->
                CertificateState.Success(
                    result.certificate.notBefore.toInstant(),
                    result.certificate.notAfter.toInstant(),
                )
            is CertificateRepository.FetchResult.Error -> CertificateState.Error(result.error)
        }
}
