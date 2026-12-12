package com.venavaz.player

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.venavaz.player.playback.PlayerHolder
import com.venavaz.player.ui.VenavazApp
import com.venavaz.player.ui.PlayerUi
import com.venavaz.player.ui.theme.VenavazTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlayerHolder.ensureServiceConnected(applicationContext)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                VenavazTheme {
                    VenavazApp(this)
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!PlayerUi.isReady()) return
        val state = PlayerUi.state
        if (state.pipEnabled && state.isVideo && PlayerHolder.player.isPlaying &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            enterPictureInPictureMode(PictureInPictureParams.Builder().build())
        }
    }
}
