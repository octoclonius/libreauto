package io.github.octoclonius.libreauto.projection.phone

import io.github.octoclonius.libreauto.projection.calls.PhoneCall
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PhoneStatusRulesTest {

    private val stateNew = 0
    private val stateDialing = 1
    private val stateRinging = 2
    private val stateHolding = 3
    private val stateActive = 4
    private val stateDisconnected = 7
    private val stateSelectPhoneAccount = 8
    private val stateConnecting = 9
    private val stateDisconnecting = 10
    private val statePulling = 11
    private val stateAudioProcessing = 12
    private val stateSimulatedRinging = 13

    private val unknown = 0
    private val inCall = 1
    private val onHold = 2
    private val inactive = 3
    private val incoming = 4
    private val conferenced = 5
    private val muted = 6

    private val colors = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13)
    private val defaultColor = -1

    private fun state(state: Int, isConferenced: Boolean = false, isMuted: Boolean = false) =
        phoneState(state, isConferenced, isMuted)

    private fun call(
        isConference: Boolean = false,
        isSelfManaged: Boolean = false,
        networkName: String? = null,
    ) =
        PhoneCall(
            stateActive,
            isConferenced = false,
            isConference,
            isSelfManaged,
            connectTimeMillis = 0,
            number = "5550100101",
            networkName,
        )

    private fun text(
        networkName: String? = null,
        voicemailNumber: String? = null,
        contactName: String? = null,
        contactLookups: MutableList<String> = mutableListOf(),
    ) =
        callerText(
            networkName,
            "5550100101",
            "Voicemail",
            isVoicemail = { it == voicemailNumber },
            contactName = {
                contactLookups += it
                contactName
            },
            formatted = { "(555) 010-0101" },
        )

    @Test
    fun ringingCallsAreIncoming() {
        assertEquals(incoming, state(stateRinging))
    }

    @Test
    fun heldCallsAreOnHold() {
        assertEquals(onHold, state(stateHolding))
    }

    @Test
    fun callsBeingSetUpOrTalkingAreInACall() {
        for (state in
            listOf(stateNew, stateDialing, stateActive, stateSelectPhoneAccount, stateConnecting)) {
            assertEquals(inCall, state(state))
        }
    }

    @Test
    fun endingCallsAreInactive() {
        assertEquals(inactive, state(stateDisconnecting))
        assertEquals(inactive, state(stateDisconnected))
    }

    @Test
    fun pullingAudioProcessingAndSimulatedRingingAreUnknown() {
        assertEquals(unknown, state(statePulling))
        assertEquals(unknown, state(stateAudioProcessing))
        assertEquals(unknown, state(stateSimulatedRinging))
    }

    @Test
    fun aConferencesChildIsConferenced() {
        assertEquals(conferenced, state(stateActive, isConferenced = true))
        assertEquals(conferenced, state(stateHolding, isConferenced = true))
    }

    @Test
    fun muteShowsOnlyOnACallThatWouldBeInACall() {
        assertEquals(muted, state(stateActive, isMuted = true))
        assertEquals(incoming, state(stateRinging, isMuted = true))
        assertEquals(onHold, state(stateHolding, isMuted = true))
        assertEquals(inactive, state(stateDisconnected, isMuted = true))
        assertEquals(conferenced, state(stateActive, isConferenced = true, isMuted = true))
    }

    @Test
    fun aConferenceIsAConferenceCall() {
        assertEquals(
            "Conference call",
            callerId(call(isConference = true, networkName = "Work"), "Conference call") { "A" },
        )
    }

    @Test
    fun anAppsCallShowsTheNameTheAppGave() {
        assertEquals(
            "Alex",
            callerId(call(isSelfManaged = true, networkName = "Alex"), "Conference call") { "A" },
        )
        assertEquals(
            "A",
            callerId(call(isSelfManaged = true, networkName = ""), "Conference call") { "A" },
        )
    }

    @Test
    fun aCarriersCallShowsItsCallerText() {
        assertEquals(
            "A",
            callerId(call(networkName = "MOBILE CALLER"), "Conference call") { "A" },
        )
    }

    @Test
    fun voicemailIsNamedFirstWithoutAContactLookup() {
        val lookups = mutableListOf<String>()
        assertEquals(
            "Voicemail",
            text(
                networkName = "MOBILE CALLER",
                voicemailNumber = "5550100101",
                contactName = "Mom",
                contactLookups = lookups,
            ),
        )
        assertEquals(emptyList<String>(), lookups)
    }

    @Test
    fun theContactsNameComesBeforeTheNetworksName() {
        assertEquals("Mom", text(networkName = "MOBILE CALLER", contactName = "Mom"))
    }

    @Test
    fun theNetworksNameStandsInForAMissingContact() {
        assertEquals("MOBILE CALLER", text(networkName = "MOBILE CALLER"))
        assertEquals("MOBILE CALLER", text(networkName = "MOBILE CALLER", contactName = ""))
    }

    @Test
    fun theFormattedNumberStandsInForAMissingName() {
        assertEquals("(555) 010-0101", text())
    }

    @Test
    fun numbersAreFormattedForTheSimsCountry() {
        assertEquals("CA", formattingCountryIso("ca", "DE"))
    }

    @Test
    fun theLocalesCountryStandsInForAMissingSimCountry() {
        assertEquals("DE", formattingCountryIso("", "DE"))
        assertEquals("DE", formattingCountryIso(null, "de"))
        assertEquals("DE", formattingCountryIso("usa", "DE"))
    }

    @Test
    fun theUnitedStatesIsTheLastResort() {
        assertEquals("US", formattingCountryIso(null, ""))
        assertEquals("US", formattingCountryIso("", "419"))
    }

    @Test
    fun aContactsPhotoIsUsedWhenThereIsOne() {
        val photo = PhotoSource.Contact("content://photo")
        assertEquals(photo, photoSource("(555) 010-0101", "Mom", "Unknown") { photo })
    }

    @Test
    fun withoutAContactsPhotoTheCallerGetsALetterTile() {
        assertEquals(
            PhotoSource.LetterTile("MOBILE CALLER", "(555) 010-0101"),
            photoSource("(555) 010-0101", "MOBILE CALLER", "Unknown") { null },
        )
    }

    @Test
    fun aCallWithoutANumberGetsTheUnknownLetterTileWithoutAContactLookup() {
        val lookups = mutableListOf<String>()
        assertEquals(
            PhotoSource.LetterTile("Conference call", "Unknown"),
            photoSource("", "Conference call", "Unknown") {
                lookups += it
                null
            },
        )
        assertEquals(emptyList<String>(), lookups)
    }

    @Test
    fun theTilesColorComesFromTheKeysHash() {
        assertEquals(13, letterTileColor("a", colors, defaultColor))
        assertEquals(8, letterTileColor("(555) 010-0101", colors, defaultColor))
    }

    @Test
    fun aTileWithTheSmallestHashTakesTheDefaultColor() {
        assertEquals(defaultColor, letterTileColor("polygenelubricants", colors, defaultColor))
    }

    @Test
    fun theTileShowsTheNamesFirstLetterUppercased() {
        assertEquals('M', letterTileLetter("mom"))
        assertEquals('A', letterTileLetter("Alex"))
    }

    @Test
    fun aNameWithoutALatinLetterFirstGetsNoLetter() {
        assertNull(letterTileLetter("(555) 010-0101"))
        assertNull(letterTileLetter("Émile"))
        assertNull(letterTileLetter(""))
    }
}
