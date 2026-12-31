package io.github.octoclonius.libreauto.certificateprovider

internal class RefusedFile(val name: String, val reason: Reason) {
    enum class Reason {
        Unreadable,
        TooLarge,
        NotACertificate,
        NotAPrivateKey,
        KeyMismatch,
    }
}
