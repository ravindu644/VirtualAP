package com.virtualap.app.ui.util

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A sign of waiting stays this long at least: a reload that answers at once would only flicker. */
const val MIN_LOADING_MILLIS = 600L

/** Runs [work] behind a sign of waiting, and returns after [MIN_LOADING_MILLIS] at the earliest. */
suspend fun <T> withMinLoading(work: suspend () -> T): T = coroutineScope {
    val shown = launch { delay(MIN_LOADING_MILLIS) }
    work().also { shown.join() }
}

/**
 * Standardized loading indicator sizes.
 */
enum class LoadingSize(val size: Dp) {
    /** Google's own minimum. */
    Small(24.dp),
    Large(48.dp),
    /** Inside the 240dp setup hero. The indicator only fills about 80% of its box, so
     *  this is what it takes to carry the same weight as the 96dp glyph it stands in for. */
    Hero(144.dp)
}

/** The M3 Expressive loading indicator at one of the app's standard sizes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingIndicator(
    size: LoadingSize,
    modifier: Modifier = Modifier,
    color: Color? = null
) {
    androidx.compose.material3.LoadingIndicator(
        modifier = modifier.size(size.size),
        color = color ?: MaterialTheme.colorScheme.primary
    )
}

/** The loading indicator of a page that waits for its first answer. */
@Composable
fun FullScreenLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator(LoadingSize.Large) }
}
