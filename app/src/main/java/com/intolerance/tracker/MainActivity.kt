package com.intolerance.tracker

import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.locale.ActivityRecreator
import com.intolerance.tracker.ui.theme.AppliedThemeState
import com.intolerance.tracker.ui.theme.FodmapGuideThemeHost
import com.intolerance.tracker.ui.navigation.DeepLink
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var activityRecreator: ActivityRecreator

    private val deepLink = mutableStateOf<DeepLink?>(null)
    private var keepSplashOnScreen = true

    private fun isDarkAppearance(): Boolean = AppliedThemeState.resolvedDark

    private fun applyOpaqueWindowBackground() {
        val backgroundRes = if (isDarkAppearance()) {
            R.color.window_background_dark
        } else {
            R.color.window_background_light
        }
        window.setBackgroundDrawableResource(backgroundRes)
        window.decorView.setBackgroundResource(backgroundRes)
    }

    private fun enableAppEdgeToEdge() {
        if (isDarkAppearance()) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                ),
                navigationBarStyle = SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            )
        }
        applyOpaqueWindowBackground()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { keepSplashOnScreen }
        super.onCreate(savedInstanceState)
        activityRecreator.register(this)
        enableAppEdgeToEdge()
        handleIntent(intent)
        setContent {
            FodmapGuideThemeHost(
                deepLink = deepLink.value,
                onDeepLinkConsumed = {
                    deepLink.value = null
                },
                onContentReady = {
                    keepSplashOnScreen = false
                }
            )
        }
    }

    override fun onDestroy() {
        activityRecreator.unregister(this)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val route = intent?.getStringExtra(EXTRA_NAV_ROUTE)
        val challengeId = intent?.getLongExtra(EXTRA_CHALLENGE_ID, -1L) ?: -1L
        deepLink.value = DeepLink.parse(route, challengeId)
    }

    companion object {
        const val EXTRA_NAV_ROUTE = "nav_route"
        const val EXTRA_CHALLENGE_ID = "challenge_id"
    }
}


