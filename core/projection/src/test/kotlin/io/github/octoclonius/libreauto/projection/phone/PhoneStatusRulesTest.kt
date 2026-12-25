package io.github.octoclonius.libreauto.projection.phone

import io.github.octoclonius.libreauto.projection.calls.PhoneCall
import io.github.octoclonius.libreauto.telecom.TestCallState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PhoneStatusRulesTest {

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
            TestCallState.ACTIVE,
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
        assertEquals(incoming, state(TestCallState.RINGING))
    }

    @Test
    fun heldCallsAreOnHold() {
        assertEquals(onHold, state(TestCallState.HOLDING))
    }

    @Test
    fun callsBeingSetUpOrTalkingAreInACall() {
        for (state in
            listOf(
                TestCallState.NEW,
                TestCallState.DIALING,
                TestCallState.ACTIVE,
                TestCallState.SELECT_PHONE_ACCOUNT,
                TestCallState.CONNECTING,
            )) {
            assertEquals(inCall, state(state))
        }
    }

    @Test
    fun endingCallsAreInactive() {
        assertEquals(inactive, state(TestCallState.DISCONNECTING))
        assertEquals(inactive, state(TestCallState.DISCONNECTED))
    }

    @Test
    fun pullingAudioProcessingAndSimulatedRingingAreUnknown() {
        assertEquals(unknown, state(TestCallState.PULLING_CALL))
        assertEquals(unknown, state(TestCallState.AUDIO_PROCESSING))
        assertEquals(unknown, state(TestCallState.SIMULATED_RINGING))
    }

    @Test
    fun aConferencesChildIsConferenced() {
        assertEquals(conferenced, state(TestCallState.ACTIVE, isConferenced = true))
        assertEquals(conferenced, state(TestCallState.HOLDING, isConferenced = true))
    }

    @Test
    fun muteShowsOnlyOnACallThatWouldBeInACall() {
        assertEquals(muted, state(TestCallState.ACTIVE, isMuted = true))
        assertEquals(incoming, state(TestCallState.RINGING, isMuted = true))
        assertEquals(onHold, state(TestCallState.HOLDING, isMuted = true))
        assertEquals(inactive, state(TestCallState.DISCONNECTED, isMuted = true))
        assertEquals(conferenced, state(TestCallState.ACTIVE, isConferenced = true, isMuted = true))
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
