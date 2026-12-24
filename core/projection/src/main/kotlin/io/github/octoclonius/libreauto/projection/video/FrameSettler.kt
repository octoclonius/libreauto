package io.github.octoclonius.libreauto.projection.video

internal class FrameSettler(private val decoderDepth: Int, private val settleFrames: Int) {

    private var hasNewPicture = false
    private var pictureTimeUs: Long? = null
    private var lowestQp: Int? = null
    private var framesSinceLowestQp = 0
    private var framesSinceSettled = 0

    private val isSettled: Boolean
        get() = framesSinceLowestQp >= settleFrames

    val needsFrame: Boolean
        get() =
            hasNewPicture ||
                pictureTimeUs != null && (!isSettled || framesSinceSettled < decoderDepth)

    fun onNewPicture() {
        hasNewPicture = true
    }

    fun onDrawn(presentationTimeUs: Long) {
        if (hasNewPicture) {
            pictureTimeUs = presentationTimeUs
            lowestQp = null
            framesSinceLowestQp = 0
            framesSinceSettled = 0
        } else if (isSettled) {
            framesSinceSettled++
        }
        hasNewPicture = false
    }

    fun onEncoded(presentationTimeUs: Long, qp: Int?, isKeyFrame: Boolean) {
        val picture = pictureTimeUs ?: return
        if (presentationTimeUs < picture) return
        val lowest = lowestQp
        if (qp != null && (isKeyFrame || lowest == null || qp < lowest)) {
            lowestQp = qp
            framesSinceLowestQp = 0
            framesSinceSettled = 0
        } else {
            framesSinceLowestQp++
        }
    }

    fun reset() {
        hasNewPicture = false
        pictureTimeUs = null
        lowestQp = null
        framesSinceLowestQp = 0
        framesSinceSettled = 0
    }
}
