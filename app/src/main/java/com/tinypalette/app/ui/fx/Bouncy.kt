package com.tinypalette.app.ui.fx

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.audio.UiSfx

/**
 * Squash on press, spring back with overshoot, tiny haptic tick. Used by every kid button.
 * [sound] is the cute UI clip to play on tap; pass a different [UiSfx] to give an icon its own
 * voice, or null to stay silent (the caller plays its own sound instead).
 */
@Composable
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    sound: UiSfx? = UiSfx.BUTTON,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val s by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bounce"
    )
    return this
        .scale(s)
        .clickable(interactionSource = source, indication = null, enabled = enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            sound?.let { GameAudio.playUi(it, volume = 0.9f) }
            onClick()
        }
}
