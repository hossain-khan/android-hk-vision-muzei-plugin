package com.hossainkhan.vision.circuit.info

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.google.android.apps.muzei.api.MuzeiContract
import com.hossainkhan.vision.BuildConfig
import com.hossainkhan.vision.R
import com.hossainkhan.vision.circuit.journal.EssayReaderScreen
import com.hossainkhan.vision.data.model.ContentItem
import com.hossainkhan.vision.data.model.SiteInfo
import com.hossainkhan.vision.data.preferences.ThemeMode
import com.hossainkhan.vision.data.preferences.UserPreferencesRepository
import com.hossainkhan.vision.data.repository.VisionRepository
import com.hossainkhan.vision.ui.components.openInCustomTab
import com.hossainkhan.vision.ui.theme.MuzeiBrandBlue
import com.hossainkhan.vision.ui.theme.MuzeiInstalledAccent
import com.hossainkhan.vision.ui.theme.MuzeiInstalledAccentLight
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.serialization.CircuitSerializable
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

private const val MUZEI_PACKAGE_NAME = "net.nurik.roman.muzei"
private const val MUZEI_PLAY_STORE_LINK = "https://play.google.com/store/apps/details?id=$MUZEI_PACKAGE_NAME"

@Serializable
@CircuitSerializable(AppScope::class)
data object InfoScreen : Screen {
    @Immutable
    data class State(
        val siteInfo: SiteInfo? = null,
        val pages: List<ContentItem> = emptyList(),
        val themeMode: ThemeMode = ThemeMode.DARK,
        val eventSink: (Event) -> Unit = {},
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        data class SetThemeMode(
            val mode: ThemeMode,
        ) : Event

        data class OpenPage(
            val slug: String,
        ) : Event
    }
}

@AssistedInject
class InfoPresenter(
    @Assisted private val navigator: Navigator,
    private val repository: VisionRepository,
    private val preferences: UserPreferencesRepository,
) : Presenter<InfoScreen.State> {
    @Composable
    override fun present(): InfoScreen.State {
        val scope = rememberCoroutineScope()
        var siteInfo by remember { mutableStateOf<SiteInfo?>(null) }
        var pages by remember { mutableStateOf<List<ContentItem>>(emptyList()) }
        val themeMode by preferences.themeMode.collectAsState(initial = ThemeMode.DARK)

        LaunchedEffect(Unit) {
            repository.getSiteInfo().onSuccess { info ->
                siteInfo =
                    info.copy(
                        tagline = info.tagline.replace("though H.K.'s", "through H.K.'s"),
                        socials = info.socials.filter { it.name.lowercase() in ALLOWED_SOCIAL_NAMES },
                    )
            }
            repository.getPages().onSuccess { allPages ->
                pages = allPages.filter { it.slug.lowercase() in ALLOWED_PAGE_SLUGS }
            }
        }

        return InfoScreen.State(
            siteInfo = siteInfo,
            pages = pages,
            themeMode = themeMode,
        ) { event ->
            when (event) {
                is InfoScreen.Event.SetThemeMode -> {
                    scope.launch { preferences.setThemeMode(event.mode) }
                }

                is InfoScreen.Event.OpenPage -> {
                    navigator.goTo(EssayReaderScreen(slug = event.slug, isPage = true))
                }
            }
        }
    }

    private companion object {
        val ALLOWED_PAGE_SLUGS = setOf("about")
        val ALLOWED_SOCIAL_NAMES = setOf("facebook", "instagram", "google-play")
    }

    @CircuitInject(InfoScreen::class, AppScope::class)
    @AssistedFactory
    interface Factory {
        fun create(navigator: Navigator): InfoPresenter
    }
}

@CircuitInject(InfoScreen::class, AppScope::class)
@Composable
fun InfoContent(
    state: InfoScreen.State,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isMuzeiInstalled =
        remember(context) {
            try {
                context.packageManager.getLaunchIntentForPackage(MUZEI_PACKAGE_NAME) != null
            } catch (_: Exception) {
                false
            }
        }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier =
                    Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = state.siteInfo?.title ?: "H.K. Vision",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = state.siteInfo?.tagline ?: "Photography archive & exhibition by Hossain Khan.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                state.siteInfo?.counts?.let { counts ->
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            StatChip(label = "Projects", value = counts.projects.toString(), modifier = Modifier.weight(1f))
                            StatChip(label = "Essays", value = counts.posts.toString(), modifier = Modifier.weight(1f))
                            StatChip(label = "Pages", value = counts.pages.toString(), modifier = Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = state.themeMode == mode,
                                    onClick = { state.eventSink(InfoScreen.Event.SetThemeMode(mode)) },
                                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                                    label = { Text(mode.label) },
                                )
                            }
                        }
                    }
                }

                item {
                    MuzeiFeatureCard(
                        isMuzeiInstalled = isMuzeiInstalled,
                        themeMode = state.themeMode,
                        onActionClick = { launchMuzeiOrPlayStore(context) },
                    )
                }

                if (state.pages.isNotEmpty()) {
                    item {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                        ) {
                            state.pages.forEachIndexed { index, page ->
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable { state.eventSink(InfoScreen.Event.OpenPage(page.slug)) }
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = page.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Icon(
                                        painter = painterResource(R.drawable.ic_open_in_browser),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (index < state.pages.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }

                state.siteInfo?.socials?.takeIf { it.isNotEmpty() }?.let { socials ->
                    item {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                        ) {
                            socials.forEachIndexed { index, social ->
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable { openInCustomTab(context, social.url) }
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = formatSocialLabel(social.name),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Icon(
                                        painter = painterResource(R.drawable.ic_open_in_browser),
                                        contentDescription = "Open link",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (index < socials.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "H.K. Vision v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MuzeiFeatureCard(
    isMuzeiInstalled: Boolean,
    themeMode: ThemeMode,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark =
        when (themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
    val statusColor =
        when {
            isMuzeiInstalled && isDark -> MuzeiInstalledAccent
            isMuzeiInstalled -> MuzeiInstalledAccentLight
            else -> MaterialTheme.colorScheme.primary
        }
    val ambientAlpha = if (isDark) 0.18f else 0.10f

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .background(
                    Brush.radialGradient(
                        colors =
                            listOf(
                                MuzeiBrandBlue.copy(alpha = ambientAlpha),
                                Color.Transparent,
                            ),
                        center = Offset(x = 80f, y = 80f),
                        radius = 480f,
                    ),
                ).border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(20.dp),
                ),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.muzei_app_icon),
                    contentDescription = "Muzei Live Wallpaper icon",
                    modifier =
                        Modifier
                            .size(56.dp)
                            .shadow(elevation = 6.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                shape = CircleShape,
                            ),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Muzei Live Wallpaper",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                        )
                        Text(
                            text = if (isMuzeiInstalled) "Installed" else "Companion App",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                        )
                    }
                }
            }

            Text(
                text = "Rotate H.K. Vision photography automatically as your home & lock screen wallpaper.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = onActionClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isMuzeiInstalled) "Choose H.K. Vision in Muzei" else "Get Muzei on Google Play")
            }

            if (isMuzeiInstalled) {
                Text(
                    text = "Updates every 3 hours by default inside Muzei.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatSocialLabel(rawName: String): String =
    when (rawName.lowercase()) {
        "google-play" -> "Google Play"
        else -> rawName.replace("-", " ").split(" ").joinToString(" ") { word -> word.replaceFirstChar(Char::uppercase) }
    }

private fun launchMuzeiOrPlayStore(context: Context) {
    val candidates =
        listOfNotNull(
            MuzeiContract.Sources.createChooseProviderIntent(BuildConfig.HK_VISION_MUZEI_PROVIDER_AUTHORITY),
            context.packageManager.getLaunchIntentForPackage(MUZEI_PACKAGE_NAME),
            Intent(Intent.ACTION_VIEW, MUZEI_PLAY_STORE_LINK.toUri()),
        )
    for (intent in candidates) {
        try {
            context.startActivity(intent)
            return
        } catch (_: Exception) {
            // Try next fallback intent.
        }
    }
    Toast.makeText(context, "Unable to open Muzei or Google Play.", Toast.LENGTH_LONG).show()
}
