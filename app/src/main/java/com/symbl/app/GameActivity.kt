package com.symbl.app

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import android.view.WindowManager
import androidx.core.content.FileProvider
import java.io.File

class GameActivity : Activity() {

    private var gameView: BaseGameView? = null
    private var huntFile: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this); Ui.apply(this); Sfx.init(this); Speaker.init(this); Haptics.init(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.setBackgroundColor(Ui.BG)

        val id = intent.getStringExtra("game") ?: "mirror"
        val view = Games.byId(id).factory(this)
        gameView = view
        setContentView(view)
        view.setOnApplyWindowInsetsListener { v, insets ->
            (v as BaseGameView).topInset = insets.getInsets(android.view.WindowInsets.Type.statusBars()).top.toFloat()
            insets
        }
    }

    fun requestMic() {
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
    }

    fun launchHuntCamera() {
        try {
            val dir = File(cacheDir, "hunt").apply { mkdirs() }
            val file = File(dir, "shot.jpg")
            huntFile = file
            val uri = FileProvider.getUriForFile(this, "com.symbl.app.fileprovider", file)
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                clipData = ClipData.newRawUri("photo", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            startActivityForResult(intent, REQ_CAMERA)
        } catch (_: Exception) {
            (gameView as? LetterHuntView)?.onPhotoCancelled()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CAMERA) {
            val file = huntFile
            val hunt = gameView as? LetterHuntView ?: return
            if (resultCode == RESULT_OK && file != null && file.exists()) {
                hunt.onPhotoTaken(file, FileProvider.getUriForFile(this, "com.symbl.app.fileprovider", file))
            } else {
                hunt.onPhotoCancelled()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        Speaker.stop()
    }

    companion object {
        const val REQ_MIC = 71
        const val REQ_CAMERA = 72
    }
}
