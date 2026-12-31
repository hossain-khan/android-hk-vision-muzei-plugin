package com.hossainkhan.vision

import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import com.hossainkhan.vision.circuit.exhibitions.ExhibitionsScreen
import com.hossainkhan.vision.circuit.gallery.GalleryScreen
import com.hossainkhan.vision.circuit.info.InfoScreen
import com.hossainkhan.vision.circuit.journal.JournalScreen
import com.hossainkhan.vision.data.preferences.ThemeMode
import com.hossainkhan.vision.data.preferences.UserPreferencesRepository
import com.hossainkhan.vision.ui.theme.HkVisionAppTheme
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.overlay.ContentWithOverlays
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
import com.slack.circuitx.gesturenavigation.GestureNavigationDecorationFactory
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.android.ActivityKey

private enum class TopLevelTab(
    val label: String,
    @param:DrawableRes val iconRes: Int,
    val screen: Screen,
) {
    EXHIBITIONS("Home", R.drawable.ic_exhibitions, ExhibitionsScreen),
    GALLERY("Gallery", R.drawable.ic_gallery, GalleryScreen),
    JOURNAL("Journal", R.drawable.ic_journal, JournalScreen),
    INFO("Info", R.drawable.ic_info, InfoScreen),
}

@ActivityKey
@ContributesIntoMap(AppScope::class, binding = binding<Activity>())
class MainActivity(
    private val circuit: Circuit,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ComponentActivity() {
    @OptIn(ExperimentalSharedTransitionApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        setContent {
            val themeMode by userPreferencesRepository.themeMode.collectAsState(initial = ThemeMode.DARK)
            val darkTheme =
                when (themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                }

            HkVisionAppTheme(darkTheme = darkTheme) {
                CircuitCompositionLocals(circuit) {
                    val navStack = rememberSaveableNavStack(root = ExhibitionsScreen)
                    val navigator = rememberCircuitNavigator(navStack)
                    val currentScreen = navStack.topRecord?.screen
                    val isTopLevel = TopLevelTab.entries.any { it.screen == currentScreen }

                    SharedElementTransitionLayout {
                        ContentWithOverlays {
                            if (isTopLevel) {
                                NavigationSuiteScaffold(
                                    navigationSuiteItems = {
                                        TopLevelTab.entries.forEach { tab ->
                                            item(
                                                selected = currentScreen == tab.screen,
                                                onClick = {
                                                    if (currentScreen != tab.screen) {
                                                        navigator.resetRoot(tab.screen)
                                                    }
                                                },
                                                icon = {
                                                    Icon(
                                                        painter = painterResource(tab.iconRes),
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                            )
                                        }
                                    },
                                ) {
                                    NavigableCircuitContent(
                                        navigator = navigator,
                                        navStack = navStack,
                                        decoratorFactory = remember { GestureNavigationDecorationFactory() },
                                    )
                                }
                            } else {
                                NavigableCircuitContent(
                                    navigator = navigator,
                                    navStack = navStack,
                                    decoratorFactory = remember { GestureNavigationDecorationFactory() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
