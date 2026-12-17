package com.icamera.app

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CameraManager
import android.provider.MediaStore
import android.view.View

fun mediaValues(mime: String, dir: String) = ContentValues().apply {
  put(MediaStore.MediaColumns.DISPLAY_NAME, "iCamera_${System.currentTimeMillis()}")
  put(MediaStore.MediaColumns.MIME_TYPE, mime)
  put(MediaStore.MediaColumns.RELATIVE_PATH, "$dir/iCamera")
}

/** Reports what the device really exposes through Camera2. */
fun capabilityReport(context: Context): String {
  val m = context.getSystemService(CameraManager::class.java)
  return "${android.os.Build.MODEL} / Android ${android.os.Build.VERSION.RELEASE}\n\n" +
    m.cameraIdList.joinToString("\n\n") { id ->
      val c = m.getCameraCharacteristics(id)
      val map = c.get(C.SCALER_STREAM_CONFIGURATION_MAP)
      "Camera $id (facing ${c.get(C.LENS_FACING)}, level ${c.get(C.INFO_SUPPORTED_HARDWARE_LEVEL)})\n" +
      "JPEG: ${map?.getOutputSizes(ImageFormat.JPEG)?.maxByOrNull { it.width * it.height }}\n" +
      "Focal: ${c.get(C.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.joinToString()}\n" +
      "FPS: ${c.get(C.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)?.joinToString()}\n" +
      "ISO: ${c.get(C.SENSOR_INFO_SENSITIVITY_RANGE)}\n" +
      "OIS modes: ${c.get(C.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.joinToString()}"
    }
}

class GridView(context: Context) : View(context) {
  private val paint = Paint().apply { color = 0x66FFFFFF; strokeWidth = 2f }
  override fun onDraw(canvas: Canvas) {
    for (i in 1..2) {
      canvas.drawLine(width * i / 3f, 0f, width * i / 3f, height.toFloat(), paint)
      canvas.drawLine(0f, height * i / 3f, width.toFloat(), height * i / 3f, paint)
    }
  }
}
