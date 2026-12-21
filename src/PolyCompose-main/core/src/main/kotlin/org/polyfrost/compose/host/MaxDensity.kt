package org.polyfrost.compose.host

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

public val LocalMaxDensity: ProvidableCompositionLocal<Float> = compositionLocalOf { Float.POSITIVE_INFINITY }
