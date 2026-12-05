package io.github.octoclonius.libreauto.projection.video

internal class FrameSettler(private val decoderDepth: Int, private val settleFrames: Int) {

    private var hasNewPicture = false
    private var pictureMicros: Long? = null
    private var lowestQp: Int? = null
    private var framesSinceLowestQp = 0
    private var framesSinceSettled = 0

    private val isSettled: Boolean
        get() = framesSinceLowestQp >= settleFrames

    val needsFrame: Boolean
        get() =
            hasNewPicture ||
                pictureMicros != null && (!isSettled || framesSinceSettled < decoderDepth)

    fun onNewPicture() {
        hasNewPicture = true
    }

    fun onDrawn(presentationMicros: Long) {
        if (hasNewPicture) {
            pictureMicros = presentationMicros
            lowestQp = null
            framesSinceLowestQp = 0
            framesSinceSettled = 0
        } else if (isSettled) {
            framesSinceSettled++
        }
        hasNewPicture = false
    }

    fun onEncoded(presentationMicros: Long, qp: Int?, isKeyFrame: Boolean) {
        val picture = pictureMicros ?: return
        if (presentationMicros < picture) return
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
        pictureMicros = null
        lowestQp = null
        framesSinceLowestQp = 0
        framesSinceSettled = 0
    }
}
