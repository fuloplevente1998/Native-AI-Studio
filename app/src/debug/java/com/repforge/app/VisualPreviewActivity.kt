package com.repforge.app

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager

/** An empty, debug-only window for instrumented RemoteViews previews. */
class VisualPreviewActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
