package io.github.octoclonius.libreauto.projection.calls

internal data class PhoneCall(
    val state: Int,
    val isConferenced: Boolean,
    val isConference: Boolean,
    val isSelfManaged: Boolean,
    val connectTimeMillis: Long,
    val number: String?,
    val networkName: String?,
)

internal data class PhoneCallsSnapshot(
    val calls: List<PhoneCall>,
    val isMuted: Boolean,
    val timeMillis: Long,
)
