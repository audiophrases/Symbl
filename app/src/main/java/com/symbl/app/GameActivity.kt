package com.symbl.app

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager

class GameActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this); Sfx.init(this); Speaker.init(this); Haptics.init(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val id = intent.getStringExtra("game") ?: "mirror"
        val view = Games.byId(id).factory(this)
        setContentView(view)
        view.setOnApplyWindowInsetsListener { v, insets ->
            (v as BaseGameView).topInset = insets.getInsets(android.view.WindowInsets.Type.statusBars()).top.toFloat()
            insets
        }
    }

    override fun onPause() {
        super.onPause()
        Speaker.stop()
    }
}
