package com.venavaz.player

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.util.Rational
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

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (PlayerUi.isReady()) {
            PlayerUi.state.isInPip = isInPictureInPictureMode
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!PlayerUi.isReady()) return
        val state = PlayerUi.state
        if (state.pipEnabled && state.isVideo && PlayerHolder.player.isPlaying &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val videoSize = PlayerHolder.player.videoSize
            val paramsBuilder = PictureInPictureParams.Builder()
            if (videoSize.width > 0 && videoSize.height > 0) {
                val ratio = videoSize.width.toFloat() / videoSize.height.toFloat()
                val aspectRatio = when {
                    ratio < 0.42f -> Rational(42, 100)
                    ratio > 2.39f -> Rational(239, 100)
                    else -> Rational(videoSize.width, videoSize.height)
                }
                paramsBuilder.setAspectRatio(aspectRatio)
            }
            enterPictureInPictureMode(paramsBuilder.build())
        }
    }
}
