package com.xeno.knoxsgamespace.engine

import android.graphics.Bitmap
import android.graphics.Canvas

/**
 * Magnifier engine.
 *
 * The actual screen capture comes from a MediaProjection session owned by
 * the caller (service/activity). This class just applies zoom and crop.
 *
 * LIMITATION: MediaProjection requires a runtime user consent dialog.
 * It cannot be started silently.
 */
class MagnifierEngine {

    private var zoom: Float = 2.0f

    fun setZoom(z: Float) {
        zoom = z.coerceIn(1f, 5f)
    }

    fun getZoom(): Float = zoom

    /**
     * Crops a center region of `source` and scales it up by `zoom` into a
     * bitmap of `viewWidth x viewHeight`.
     *
     * Drawing is clipped by the output bitmap, so source edges remain valid
     * even when the selected pivot is near an edge.
     */
    fun magnify(
        source: Bitmap,
        viewWidth: Int,
        viewHeight: Int,
        pivotX: Int = source.width / 2,
        pivotY: Int = source.height / 2
    ): Bitmap {
        require(viewWidth > 0 && viewHeight > 0) {
            "Magnifier output dimensions must be greater than zero"
        }
        require(!source.isRecycled && source.width > 0 && source.height > 0) {
            "Source bitmap must be valid and not recycled"
        }

        val output = Bitmap.createBitmap(
            viewWidth,
            viewHeight,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(output)

        val safePivotX = pivotX.coerceIn(0, source.width)
        val safePivotY = pivotY.coerceIn(0, source.height)

        // Map the selected source pivot to the center of the output, then zoom.
        canvas.translate(viewWidth / 2f, viewHeight / 2f)
        canvas.scale(zoom, zoom)
        canvas.translate(-safePivotX.toFloat(), -safePivotY.toFloat())
        canvas.drawBitmap(source, 0f, 0f, null)

        return output
    }
}
