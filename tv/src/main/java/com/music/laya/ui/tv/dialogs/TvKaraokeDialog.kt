package com.music.laya.ui.tv.dialogs

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.music.laya.R
import com.music.laya.playback.Karaoke
import com.music.laya.ui.tv.components.TvDialog
import com.music.laya.ui.tv.components.TvListRow
import com.music.laya.ui.tv.components.tvInitialFocus
import com.music.laya.ui.tv.theme.TvGlass
import com.music.laya.ui.tv.theme.TvType
import kotlin.math.roundToInt

/**
 * Sing along's controls as a tvOS sheet, opened by long-pressing the mic:
 * the phone's long-press capsule has no remote equivalent, so vocal level
 * and transpose are rows that left and right step down and up, like the
 * reverb's. Select steps up as well. Level persists with the switch;
 * transpose is per-song and resets on track change, as everywhere else.
 */
@Composable
fun TvKaraokeDialog(onDismiss: () -> Unit) {
    val enabled by Karaoke.enabled.collectAsState()
    val level by Karaoke.level.collectAsState()
    val transpose by Karaoke.transpose.collectAsState()

    TvDialog(title = stringResource(R.string.tv_sing_along), width = 512.dp, onDismissRequest = onDismiss) {
        TvListRow(
            title = stringResource(R.string.tv_sing_along),
            value = if (enabled) stringResource(R.string.tv_on) else stringResource(R.string.off),
            modifier = Modifier.tvInitialFocus(),
            onClick = { Karaoke.setEnabled(!enabled) },
        )
        Spacer(modifier = Modifier.height(10.dp))
        TvStepRow(
            title = stringResource(R.string.tv_karaoke_vocal_level),
            value = "${(level * 100).roundToInt()}%",
            onStep = { Karaoke.setLevel(((level * 100).roundToInt() + it * 5) / 100f) },
        )
        Spacer(modifier = Modifier.height(5.dp))
        TvStepRow(
            title = stringResource(R.string.tv_karaoke_transpose),
            value = if (transpose > 0) "+$transpose" else "$transpose",
            onStep = { Karaoke.setTranspose(transpose + it) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.tv_reverb_hint),
            style = TvType.Caption,
            color = TvGlass.TextTertiary,
        )
    }
}
