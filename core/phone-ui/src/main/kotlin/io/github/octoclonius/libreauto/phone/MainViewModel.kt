package io.github.octoclonius.libreauto.phone

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.octoclonius.libreauto.phone.certificate.CertificateState
import io.github.octoclonius.libreauto.phone.trust.PackageSelector
import io.github.octoclonius.libreauto.phone.trust.PackageSelectorUiState
import io.github.octoclonius.libreauto.projection.CarConnectionState
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceState
import io.github.octoclonius.libreauto.projection.projectionContainer
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

internal data class MainUiState(
    val car: CarConnectionState = CarConnectionState.Disconnected,
    val privilegedService: PrivilegedServiceState = PrivilegedServiceState.Stopped,
    val certificateProvider: PackageSelectorUiState<CertificateState> = PackageSelectorUiState(),
    val isRefreshing: Boolean = false,
)

internal class MainViewModel(
    private val certificates: CertificateRepository,
    carConnectionState: StateFlow<CarConnectionState>,
    private val privilegedService: PrivilegedServiceConnection,
) : ViewModel() {

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                MainViewModel(
                    application.projectionContainer.certificateRepository,
                    application.projectionContainer.carSessionHolder.state,
                    application.projectionContainer.privilegedServiceConnection,
                )
            }
        }
    }

    private val certificateProvider =
        PackageSelector(
            viewModelScope,
            certificates.choice,
            certificates::options,
            {
                certificates.select(it)
                checkCertificate()
            },
            CertificateState.Loading,
            ::certificateState,
        )
    private val isRefreshing = MutableStateFlow(false)

    val uiState: StateFlow<MainUiState> =
        combine(
                carConnectionState,
                privilegedService.state,
                certificateProvider.uiState,
                isRefreshing,
                ::MainUiState,
            )
            .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState())

    private val foreground =
        object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                checkCertificate()
            }
        }

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(foreground)
    }

    override fun onCleared() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(foreground)
    }

    fun refresh() {
        isRefreshing.value = true
        privilegedService.retry()
        checkCertificate()
    }

    fun requestPorterPermission() {
        privilegedService.requestPermission()
    }

    fun openCertificatePicker() {
        certificateProvider.openPicker()
    }

    fun closeCertificatePicker() {
        certificateProvider.closePicker()
    }

    fun chooseCertificateProvider(choice: PackageChoice?) {
        certificateProvider.choose(choice)
    }

    private fun checkCertificate() {
        certificateProvider.refresh { isRefreshing.value = false }
    }

    private suspend fun certificateState(choice: PackageChoice): CertificateState =
        when (val result = certificates.fetch(choice)) {
            is CertificateRepository.FetchResult.Success ->
                CertificateState.Success(
                    result.certificate.notBefore.toInstant(),
                    result.certificate.notAfter.toInstant(),
                )
            is CertificateRepository.FetchResult.Error -> CertificateState.Error(result.message)
        }
}
