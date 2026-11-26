package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember

data class ScrollMetrics(
    val progress: Float,
    val thumbFraction: Float
)

data class ConfigScrollMetrics(
    val thumbMin: Float,
    val thumbMax: Float,
    val thumbDefault: Float,
    val usaOffsetPixel: Boolean,
    val offsetDivisore: Float = 500f
) {
    companion object {
        val STANDARD = ConfigScrollMetrics(
            thumbMin = 0.18f,
            thumbMax = 0.75f,
            thumbDefault = 0.28f,
            usaOffsetPixel = false
        )
        val CONTINUA = ConfigScrollMetrics(
            thumbMin = 0.15f,
            thumbMax = 1f,
            thumbDefault = 1f,
            usaOffsetPixel = true,
            offsetDivisore = 500f
        )
    }
}

fun calcolaScrollMetrics(
    totalItems: Int,
    visibleItems: Int,
    firstVisibleIndex: Int,
    firstVisibleOffset: Int,
    config: ConfigScrollMetrics
): ScrollMetrics {
    val progress = if (totalItems <= 0 || visibleItems >= totalItems) {
        0f
    } else {
        val maxFirstIndex = (totalItems - visibleItems).coerceAtLeast(1)
        val offset = if (config.usaOffsetPixel) {
            firstVisibleOffset.toFloat() / config.offsetDivisore
        } else {
            0f
        }
        ((firstVisibleIndex.toFloat() + offset) / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
    }

    val thumbFraction = if (totalItems <= 0 || visibleItems >= totalItems) {
        config.thumbDefault
    } else {
        (visibleItems.toFloat() / totalItems.toFloat()).coerceIn(config.thumbMin, config.thumbMax)
    }

    return ScrollMetrics(
        progress = progress,
        thumbFraction = thumbFraction
    )
}

@Composable
fun LazyListState.rememberScrollMetrics(config: ConfigScrollMetrics): ScrollMetrics {
    return remember(this, config) {
        derivedStateOf {
            calcolaScrollMetrics(
                totalItems = layoutInfo.totalItemsCount,
                visibleItems = layoutInfo.visibleItemsInfo.size,
                firstVisibleIndex = firstVisibleItemIndex,
                firstVisibleOffset = firstVisibleItemScrollOffset,
                config = config
            )
        }
    }.value
}
