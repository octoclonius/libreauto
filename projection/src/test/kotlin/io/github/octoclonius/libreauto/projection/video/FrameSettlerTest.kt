package io.github.octoclonius.libreauto.projection.video

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrameSettlerTest {

    private val settleFrames = 3
    private val frameMicros = 33_333L
    private var nextMicros = 0L

    private fun FrameSettler.frame(qp: Int?, isKeyFrame: Boolean = false) {
        val micros = nextMicros
        nextMicros += frameMicros
        onDrawn(micros)
        onEncoded(micros, qp, isKeyFrame)
    }

    private fun FrameSettler.picture(qp: Int) {
        onNewPicture()
        frame(qp)
    }

    private fun settler(decoderDepth: Int = 0) = FrameSettler(decoderDepth, settleFrames)

    @Test
    fun noFrameIsNeededBeforeAPicture() {
        assertFalse(settler(decoderDepth = 4).needsFrame)
    }

    @Test
    fun aNewPictureNeedsAFrame() {
        val settler = settler()
        settler.onNewPicture()
        assertTrue(settler.needsFrame)
    }

    @Test
    fun framesContinueWhileTheQpKeepsFalling() {
        val settler = settler()
        settler.picture(qp = 30)
        for (qp in 29 downTo 20) {
            settler.frame(qp)
            assertTrue(settler.needsFrame)
        }
    }

    @Test
    fun framesStopOnceTheQpSetsNoNewLowForTheSettleFrames() {
        val settler = settler()
        settler.picture(qp = 20)
        settler.frame(qp = 20)
        settler.frame(qp = 22)
        assertTrue(settler.needsFrame)
        settler.frame(qp = 21)
        assertFalse(settler.needsFrame)
    }

    @Test
    fun aLowerQpRestartsTheSettleFrames() {
        val settler = settler()
        settler.picture(qp = 20)
        settler.frame(qp = 20)
        settler.frame(qp = 20)
        settler.frame(qp = 19)
        settler.frame(qp = 19)
        settler.frame(qp = 19)
        assertTrue(settler.needsFrame)
        settler.frame(qp = 19)
        assertFalse(settler.needsFrame)
    }

    @Test
    fun aLowerQpArrivingAfterSettlingResumesIt() {
        val settler = settler()
        settler.picture(qp = 20)
        repeat(settleFrames) { settler.frame(qp = 20) }
        assertFalse(settler.needsFrame)
        settler.onEncoded(nextMicros, qp = 18, isKeyFrame = false)
        assertTrue(settler.needsFrame)
    }

    @Test
    fun anEncoderKeyFrameRestartsTheSettling() {
        val settler = settler()
        settler.picture(qp = 7)
        repeat(settleFrames - 1) { settler.frame(qp = 7) }
        settler.frame(qp = 13, isKeyFrame = true)
        repeat(settleFrames - 1) { settler.frame(qp = 13) }
        assertTrue(settler.needsFrame)
        settler.frame(qp = 13)
        assertFalse(settler.needsFrame)
    }

    @Test
    fun framesWithoutAQpCountAsNoNewLow() {
        val settler = settler()
        settler.picture(qp = 20)
        repeat(settleFrames) { settler.frame(qp = null) }
        assertFalse(settler.needsFrame)
    }

    @Test
    fun framesEncodedBeforeTheLatestPictureDontCount() {
        val settler = settler()
        settler.onNewPicture()
        settler.onDrawn(100 * frameMicros)
        settler.onEncoded(99 * frameMicros, qp = 5, isKeyFrame = false)
        settler.onEncoded(100 * frameMicros, qp = 20, isKeyFrame = false)
        nextMicros = 101 * frameMicros
        settler.frame(qp = 19)
        settler.frame(qp = 18)
        settler.frame(qp = 17)
        assertTrue(settler.needsFrame)
    }

    @Test
    fun aNewPictureRestartsTheSettling() {
        val settler = settler()
        settler.picture(qp = 20)
        repeat(settleFrames) { settler.frame(qp = 20) }
        settler.picture(qp = 30)
        repeat(settleFrames - 1) { settler.frame(qp = 30) }
        assertTrue(settler.needsFrame)
    }

    @Test
    fun theCarsDecoderGetsFramesAfterSettling() {
        val settler = settler(decoderDepth = 2)
        settler.picture(qp = 20)
        repeat(settleFrames) { settler.frame(qp = 20) }
        repeat(2) {
            assertTrue(settler.needsFrame)
            settler.frame(qp = 20)
        }
        assertFalse(settler.needsFrame)
    }

    @Test
    fun resettingForgetsEverything() {
        val settler = settler(decoderDepth = 4)
        settler.picture(qp = 20)
        settler.reset()
        assertFalse(settler.needsFrame)
    }
}
