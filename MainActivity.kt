package com.icamera.app

import android.Manifest.permission.*
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.video.*
import androidx.camera.view.*
import androidx.camera.view.video.AudioConfig
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
  private lateinit var camera: LifecycleCameraController
  private lateinit var shutter: View
  private lateinit var status: TextView
  private var recording: Recording? = null
  private var videoMode = false
  private var timer = 0
  private var last: Pair<Uri, String>? = null
  private var countdown: Runnable? = null

  private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { start() }

  override fun onCreate(state: Bundle?) {
    super.onCreate(state)
    permissions.launch(arrayOf(CAMERA, RECORD_AUDIO))
  }

  private fun granted(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
  private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
  private fun toast(id: Int) = Toast.makeText(this, id, Toast.LENGTH_SHORT).show()

  private fun label(id: Int, action: (TextView) -> Unit) = TextView(this).apply {
    setText(id); setTextColor(Color.WHITE); textSize = 14f; gravity = Gravity.CENTER
    setPadding(dp(12), dp(14), dp(12), dp(14)); setOnClickListener { action(this) }
  }
  private fun row(vararg views: View) = LinearLayout(this).apply {
    gravity = Gravity.CENTER
    views.forEach { addView(it) }
  }
  private fun circle(color: Int) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL; setColor(color); setStroke(dp(5), Color.LTGRAY)
  }

  private fun start() {
    if (!granted(CAMERA)) {
      setContentView(label(R.string.denied) { permissions.launch(arrayOf(CAMERA, RECORD_AUDIO)) })
      return
    }
    camera = LifecycleCameraController(this).apply {
      imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
      videoCaptureQualitySelector = QualitySelector.from(Quality.FHD, FallbackStrategy.lowerQualityOrHigherThan(Quality.FHD))
      setEnabledUseCases(CameraController.IMAGE_CAPTURE)
      bindToLifecycle(this@MainActivity)
    }
    val preview = PreviewView(this).apply { controller = camera; scaleType = PreviewView.ScaleType.FIT_CENTER }
    val grid = GridView(this).apply { visibility = View.GONE }
    status = label(R.string.photo) {}

    val top = row(
      label(R.string.flash) {
        if (videoMode) camera.enableTorch(camera.torchState.value != TorchState.ON)
        else {
          camera.imageCaptureFlashMode = (camera.imageCaptureFlashMode + 1) % 3
          it.text = getString(R.string.flash) + " " + arrayOf("A", "✓", "✕")[camera.imageCaptureFlashMode]
        }
      },
      label(R.string.grid) { grid.visibility = if (grid.visibility == View.GONE) View.VISIBLE else View.GONE },
      label(R.string.timer) {
        timer = when (timer) { 0 -> 3; 3 -> 10; else -> 0 }
        it.text = getString(R.string.timer) + " " + timer + "s"
      },
      label(R.string.exposure) { exposureDialog() },
      label(R.string.info) {
        AlertDialog.Builder(this).setMessage(capabilityReport(this)).setPositiveButton(android.R.string.ok, null).show()
      })

    val zooms = row(*listOf(1f, 2f, 4f).map { z ->
      label(R.string.photo) {
        val max = camera.zoomState.value?.maxZoomRatio ?: 1f
        camera.setZoomRatio(z.coerceAtMost(max))
      }.apply { text = "${z.toInt()}×"; setTextColor(Color.YELLOW) }
    }.toTypedArray())

    val modes = row(label(R.string.photo) { setMode(false) }, label(R.string.video) { setMode(true) })

    shutter = View(this).apply {
      background = circle(Color.WHITE); contentDescription = "Shutter"
      layoutParams = LinearLayout.LayoutParams(dp(76), dp(76)).apply { setMargins(dp(40), 0, dp(40), 0) }
      setOnClickListener { press() }
    }
    val bottom = row(
      label(R.string.last) {
        last?.let { (uri, mime) ->
          startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }
      },
      shutter,
      label(R.string.flip) {
        val next = if (camera.cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA)
          CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        if (recording == null && countdown == null && camera.initializationFuture.isDone && camera.hasCamera(next))
          camera.cameraSelector = next
      })

    val root = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK); fitsSystemWindows = true
      addView(top)
      addView(status)
      addView(FrameLayout(context).apply { addView(preview); addView(grid) }, LinearLayout.LayoutParams(-1, 0, 1f))
      addView(zooms); addView(modes); addView(bottom)
    }
    setContentView(root)
  }

  private fun exposureDialog() {
    val e = camera.cameraInfo?.exposureState ?: return
    if (!e.isExposureCompensationSupported) return
    val range = e.exposureCompensationRange
    val bar = SeekBar(this).apply {
      min = range.lower; max = range.upper; progress = e.exposureCompensationIndex
      setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(s: SeekBar, v: Int, user: Boolean) {
          if (user) camera.cameraControl?.setExposureCompensationIndex(v)
        }
        override fun onStartTrackingTouch(s: SeekBar) {}
        override fun onStopTrackingTouch(s: SeekBar) {}
      })
    }
    AlertDialog.Builder(this).setTitle(R.string.exposure).setView(bar).show()
  }

  private fun setMode(video: Boolean) {
    if (recording != null || countdown != null) return
    videoMode = video
    camera.setEnabledUseCases(if (video) CameraController.VIDEO_CAPTURE else CameraController.IMAGE_CAPTURE)
    shutter.background = circle(if (video) Color.RED else Color.WHITE)
    status.setText(if (video) R.string.video else R.string.photo)
  }

  private fun cancelCountdown() {
    countdown?.let { shutter.removeCallbacks(it) }
    countdown = null
  }

  private fun press() {
    recording?.let { it.stop(); return }
    if (countdown != null) { cancelCountdown(); return }
    var left = timer
    countdown = object : Runnable {
      override fun run() {
        if (left > 0) { status.text = "${left--}"; shutter.postDelayed(this, 1000) }
        else { countdown = null; if (videoMode) record() else capture() }
      }
    }.also { it.run() }
  }

  private fun capture() {
    if (!camera.initializationFuture.isDone) return
    val options = ImageCapture.OutputFileOptions.Builder(contentResolver,
      MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaValues("image/jpeg", "DCIM")).build()
    status.setText(R.string.photo)
    camera.takePicture(options, ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageSavedCallback {
      override fun onImageSaved(r: ImageCapture.OutputFileResults) {
        r.savedUri?.let { last = it to "image/jpeg" }
        toast(R.string.saved)
      }
      override fun onError(e: ImageCaptureException) = toast(R.string.error)
    })
  }

  private fun record() {
    if (!camera.initializationFuture.isDone) return
    val options = MediaStoreOutputOptions.Builder(contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
      .setContentValues(mediaValues("video/mp4", "DCIM")).build()
    val audio = if (granted(RECORD_AUDIO)) AudioConfig.create(true) else AudioConfig.AUDIO_DISABLED
    recording = camera.startRecording(options, audio, ContextCompat.getMainExecutor(this)) { e ->
      if (e is VideoRecordEvent.Status) {
        val s = e.recordingStats.recordedDurationNanos / 1_000_000_000
        status.text = "● %02d:%02d".format(s / 60, s % 60)
      } else if (e is VideoRecordEvent.Finalize) {
        recording = null
        status.setText(R.string.video)
        if (e.hasError()) toast(R.string.error)
        else { last = e.outputResults.outputUri to "video/mp4"; toast(R.string.saved) }
      }
    }
  }

  override fun onStop() {
    if (::shutter.isInitialized) cancelCountdown()
    recording?.stop()
    super.onStop()
  }
}
