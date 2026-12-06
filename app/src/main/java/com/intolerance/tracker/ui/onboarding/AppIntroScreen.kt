package com.intolerance.tracker.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppBottomBar
import kotlinx.coroutines.launch

private val MaxSlideWidth = 480.dp

/** First-launch tour of the main tabs. [onFinish] covers both "Skip" and "Get started". */
@Composable
fun AppIntroScreen(onFinish: () -> Unit) {
    val slides = appIntroSlides
    val pagerState = rememberPagerState { slides.size }
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == slides.lastIndex

    // Back steps through the slides; on the first one it is swallowed so the tour is not lost by accident.
    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // The real tab bar, so each slide points at its icon. Tapping a tab jumps to its slide.
            AppBottomBar(
                currentRoute = slides[pagerState.currentPage].tab.route,
                onNavigate = { route ->
                    val page = slides.indexOfFirst { it.tab.route == route }
                    if (page >= 0) scope.launch { pagerState.animateScrollToPage(page) }
                },
                emphasizeSelected = true
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .safeDrawingPadding()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Alignment.CenterEnd) {
                TextButton(onClick = onFinish) { Text(stringResource(R.string.intro_skip)) }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                SlideContent(slides[page])
            }
            Row(
                modifier = Modifier.widthIn(max = MaxSlideWidth).fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PageIndicator(pageCount = slides.size, currentPage = pagerState.currentPage)
                NextButton(
                    label = stringResource(if (isLastPage) R.string.intro_get_started else R.string.intro_next),
                    onClick = {
                        if (isLastPage) {
                            onFinish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    }
                )
            }
        }
    }
}

/** Scrolls when large font sizes do not fit; centred otherwise. */
@Composable
private fun SlideContent(slide: AppIntroSlide) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(144.dp),
            shape = RoundedCornerShape(48.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(slide.tab.icon, contentDescription = null, modifier = Modifier.size(64.dp))
            }
        }
        Spacer(Modifier.height(32.dp))
        Text(
            text = stringResource(slide.title),
            modifier = Modifier.widthIn(max = MaxSlideWidth).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(slide.body),
            modifier = Modifier.widthIn(max = MaxSlideWidth),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Filled button whose corners tighten while pressed. Shared with [LanguageSelectScreen]. */
@Composable
internal fun NextButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed) 12.dp else 28.dp, label = "buttonCorner")
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(corner),
        interactionSource = interactionSource
    ) {
        Text(label)
    }
}
