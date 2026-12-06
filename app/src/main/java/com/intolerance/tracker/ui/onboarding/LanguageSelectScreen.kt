package com.intolerance.tracker.ui.onboarding

import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.data.preferences.AppLanguage
import java.util.Locale

private val MaxContentWidth = 480.dp

/**
 * First launch only, before the intro slides. The device language is preselected and the
 * headline, hint and button switch to whichever language is tapped, so the choice previews itself.
 */
@Composable
fun LanguageSelectScreen(onSelect: (AppLanguage) -> Unit) {
    val systemLanguage = LocalConfiguration.current.locales[0].language
    var selected by rememberSaveable {
        mutableStateOf(if (systemLanguage == "fr") AppLanguage.FRENCH else AppLanguage.ENGLISH)
    }
    val res = localizedResources(selected)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(96.dp),
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(44.dp))
                    }
                }
                Spacer(Modifier.height(28.dp))
                CrossfadeText(res.getString(R.string.language_select_title)) {
                    Text(
                        text = it,
                        modifier = Modifier.widthIn(max = MaxContentWidth).semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(32.dp))
                Column(
                    modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxWidth().selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppLanguage.entries.forEach { language ->
                        LanguageOption(
                            nativeName = res.nativeName(language),
                            localizedName = res.localizedName(language),
                            code = language.toLanguageTag().substringBefore('-').uppercase(Locale.ROOT),
                            selected = language == selected,
                            onClick = { selected = language }
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                CrossfadeText(res.getString(R.string.language_select_hint)) {
                    Text(
                        text = it,
                        modifier = Modifier.widthIn(max = MaxContentWidth),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            NextButton(
                label = res.getString(R.string.language_select_continue),
                onClick = { onSelect(selected) },
                modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            )
        }
    }
}

@Composable
private fun CrossfadeText(text: String, content: @Composable (String) -> Unit) {
    AnimatedContent(targetState = text, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "languageText") {
        content(it)
    }
}

/** Resources in [language], independent of the locale the app is currently running in. */
@Composable
private fun localizedResources(language: AppLanguage): Resources {
    val context = LocalContext.current
    return remember(context, language) {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(language.toLanguageTag()))
        context.createConfigurationContext(config).resources
    }
}

private fun Resources.nativeName(language: AppLanguage): String = getString(
    when (language) {
        AppLanguage.ENGLISH -> R.string.language_english
        AppLanguage.FRENCH -> R.string.language_french
    }
)

private fun Resources.localizedName(language: AppLanguage): String = getString(
    when (language) {
        AppLanguage.ENGLISH -> R.string.language_english_name
        AppLanguage.FRENCH -> R.string.language_french_name
    }
)
