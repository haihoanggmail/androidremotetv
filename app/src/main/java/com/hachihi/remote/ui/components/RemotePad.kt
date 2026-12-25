package com.hachihi.remote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hachihi.remote.R
import com.hachihi.remote.data.AppLang
import com.hachihi.remote.data.AppShortcut
import com.hachihi.remote.data.RemoteSkin
import com.hachihi.remote.data.Strings
import com.hachihi.remote.ui.theme.RemoteBlackBodyBottom
import com.hachihi.remote.ui.theme.RemoteBlackBodyTop
import com.hachihi.remote.ui.theme.RemoteBlackButton
import com.hachihi.remote.ui.theme.RemoteBlackOk
import com.hachihi.remote.ui.theme.RemoteBlackOkBorder
import com.hachihi.remote.ui.theme.RemoteBlackPower
import com.hachihi.remote.ui.theme.RemoteBlackRing
import com.hachihi.remote.ui.theme.RemoteBlackRocker
import com.hachihi.remote.ui.theme.RemoteGreyBodyBottom
import com.hachihi.remote.ui.theme.RemoteGreyBodyTop
import com.hachihi.remote.ui.theme.RemoteGreyButton
import com.hachihi.remote.ui.theme.RemoteGreyOk
import com.hachihi.remote.ui.theme.RemoteGreyPower
import com.hachihi.remote.ui.theme.RemoteGreyRing
import com.hachihi.remote.ui.theme.RemoteGreyRingIcon
import com.hachihi.remote.ui.theme.RemoteGreyRocker
import com.hachihi.remote.ui.theme.TclBlue
import com.hachihi.remote.ui.theme.TclGreen
import com.hachihi.remote.ui.theme.TclRed
import com.hachihi.remote.ui.theme.TclYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun RemotePad(
    lang: AppLang,
    skin: RemoteSkin,
    isTclLayout: Boolean,
    touchpadMode: Boolean,
    irSending: Boolean,
    controlEnabled: Boolean,
    powerEnabled: Boolean,
    remoteAppsEnabled: Boolean,
    shortcuts: List<AppShortcut>,
    onPressKey: (String) -> Unit,
    onPowerClick: () -> Unit,
    onToggleTouchpad: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onVoiceClick: () -> Unit,
    ledColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val isGrey = skin == RemoteSkin.GREY
    val bodyBrush = if (isGrey) {
        Brush.verticalGradient(listOf(RemoteGreyBodyTop, RemoteGreyBodyBottom))
    } else {
        Brush.verticalGradient(listOf(RemoteBlackBodyTop, RemoteBlackBodyBottom))
    }
    val btnBg = if (isGrey) RemoteGreyButton else RemoteBlackButton
    val rockerBg = if (isGrey) RemoteGreyRocker else RemoteBlackRocker
    val ringBg = if (isGrey) RemoteGreyRing else RemoteBlackRing
    val ringIconTint = if (isGrey) RemoteGreyRingIcon else Color(0xFFCFD4DC)
    val okBg = if (isGrey) RemoteGreyOk else RemoteBlackOk
    val powerBg = if (isGrey) Color.White else RemoteBlackPower
    val powerTint = if (isGrey) RemoteGreyPower else Color.White
    val irColor by animateColorAsState(if (irSending) Color(0xFFFF3B30) else Color(0xFF451010), label = "ir_led")
    var showNumpad by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .widthIn(max = 336.dp)
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(34.dp))
            .clip(RoundedCornerShape(34.dp))
            .background(bodyBrush)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(34.dp))
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Đèn trạng thái: xanh = đã gửi/đang kết nối tốt, vàng = đang gửi/đang kết nối, đỏ = lỗi/mất kết nối
            Box(
                modifier = Modifier
                    .size(if (ledColor != null) 12.dp else 8.dp)
                    .clip(CircleShape)
                    .background(ledColor ?: irColor)
                    .then(
                        if (ledColor != null) Modifier.border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                        else if (irSending) Modifier.border(2.dp, Color(0xFFFF6961), CircleShape) else Modifier
                    )
            )

            if (isTclLayout) {
                // ===== TCL Legacy Remote Layout =====
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoundRemoteButton(Icons.AutoMirrored.Rounded.VolumeMute, stringResource(R.string.cd_mute), btnBg, Color.White, controlEnabled, "btn_mute") { onPressKey("VOLUME_MUTE") }
                    Text("SMART TV", color = Color.White.copy(alpha = 0.72f), letterSpacing = 3.sp, style = MaterialTheme.typography.titleSmall)
                    RoundRemoteButton(Icons.Rounded.PowerSettingsNew, stringResource(R.string.cd_power), powerBg, powerTint, powerEnabled, "btn_power", onClick = onPowerClick)
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoundRemoteButton(Icons.Rounded.Input, "Input", btnBg, Color.White, controlEnabled, "btn_source") { onPressKey("SOURCE") }
                    RoundRemoteButton(Icons.Rounded.Menu, stringResource(R.string.cd_menu), btnBg, Color.White, controlEnabled, "btn_menu") { onPressKey("MENU") }
                }

                DPadRing(ringBg, ringIconTint, okBg, if (isGrey) Color.Transparent else RemoteBlackOkBorder, controlEnabled, onPressKey)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoundRemoteButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), btnBg, Color.White, controlEnabled, "btn_back") { onPressKey("BACK") }
                    RoundRemoteButton(Icons.Rounded.Home, stringResource(R.string.cd_home), if (isGrey) Color.White else btnBg, if (isGrey) Color(0xFF333333) else Color.White, controlEnabled, "btn_home") { onPressKey("HOME") }
                    RoundRemoteButton(Icons.Rounded.Tv, "Smart TV", btnBg, Color.White, controlEnabled, "btn_smarttv") { onPressKey("SMARTTV") }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VerticalRocker("VOL", rockerBg, controlEnabled, { onPressKey("VOLUME_UP") }, { onPressKey("VOLUME_DOWN") }, "vol")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RoundRemoteButton(Icons.Rounded.Info, "Info", btnBg, Color.White, controlEnabled, "btn_info", size = 48.dp) { onPressKey("INFO") }
                            TextRemoteButton("123", btnBg, Color.White, controlEnabled, "btn_numpad_toggle", size = 48.dp) { showNumpad = !showNumpad }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RoundRemoteButton(Icons.Rounded.Settings, stringResource(R.string.cd_settings), btnBg, Color.White, controlEnabled, "btn_settings", size = 48.dp) { onPressKey("SETTINGS") }
                            RoundRemoteButton(Icons.Rounded.SmartDisplay, "TV", btnBg, Color.White, controlEnabled, "btn_tv", size = 48.dp) { onPressKey("TV") }
                        }
                    }
                    VerticalRocker("CH", rockerBg, controlEnabled, { onPressKey("CHANNEL_UP") }, { onPressKey("CHANNEL_DOWN") }, "ch")
                }

                if (showNumpad) {
                    NumberPadGrid(btnBg, controlEnabled, includeMuteDel = false, onPressKey = onPressKey)
                }

                MediaRow(btnBg, controlEnabled, onPressKey)

                // TCL Color Buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "RED" to TclRed,
                        "GREEN" to TclGreen,
                        "YELLOW" to TclYellow,
                        "BLUE" to TclBlue
                    ).forEach { (key, col) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable(enabled = controlEnabled) { onPressKey(key) }
                                .testTag("btn_tcl_${key.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (controlEnabled) col else col.copy(alpha = 0.4f))
                            )
                        }
                    }
                }

                // TCL App Shortcuts
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PillRemoteButton("YouTube", btnBg, controlEnabled, Modifier.weight(1f)) { onPressKey("YOUTUBE") }
                        PillRemoteButton(Strings.t(lang, "Ứng dụng", "Apps"), btnBg, controlEnabled, Modifier.weight(1f)) { onPressKey("ALLAPP") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PillRemoteButton(Strings.t(lang, "Cửa hàng", "Store"), btnBg, controlEnabled, Modifier.weight(1f)) { onPressKey("APPSTORE") }
                        PillRemoteButton(Strings.t(lang, "Hướng dẫn", "Guide"), btnBg, controlEnabled, Modifier.weight(1f)) { onPressKey("GUIDE") }
                    }
                }
            } else {
                // ===== FPT / Android TV Remote v2 Layout =====
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TV BOX", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        RoundRemoteButton(Icons.Rounded.PowerSettingsNew, stringResource(R.string.cd_power), powerBg, powerTint, powerEnabled, "btn_power", onClick = onPowerClick)
                    }
                    Text("• •\nMIC", color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    RoundRemoteButton(
                        icon = Icons.Rounded.TouchApp,
                        contentDescription = stringResource(R.string.cd_touchpad),
                        bg = if (touchpadMode) MaterialTheme.colorScheme.primary else btnBg,
                        tint = Color.White,
                        enabled = true,
                        testTag = "btn_touchpad_toggle",
                        onClick = onToggleTouchpad
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextRemoteButton("SET", btnBg, Color.White, controlEnabled, "btn_settings") { onPressKey("SETTINGS") }
                    RoundRemoteButton(Icons.Rounded.Menu, stringResource(R.string.cd_menu), btnBg, Color.White, controlEnabled, "btn_menu") { onPressKey("MENU") }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoundRemoteButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), btnBg, Color.White, controlEnabled, "btn_back") { onPressKey("BACK") }
                    RoundRemoteButton(
                        icon = Icons.Rounded.Home,
                        contentDescription = stringResource(R.string.cd_home),
                        bg = if (isGrey) Color.White else btnBg,
                        tint = if (isGrey) Color(0xFF333333) else Color.White,
                        enabled = controlEnabled,
                        testTag = "btn_home"
                    ) { onPressKey("HOME") }
                }

                if (touchpadMode) {
                    SwipeTouchpad(lang, rockerBg, controlEnabled, onPressKey)
                } else {
                    DPadRing(ringBg, ringIconTint, okBg, if (isGrey) Color.Transparent else RemoteBlackOkBorder, controlEnabled, onPressKey)
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VerticalRocker("CH", rockerBg, controlEnabled, { onPressKey("CHANNEL_UP") }, { onPressKey("CHANNEL_DOWN") }, "ch")
                    RoundRemoteButton(
                        icon = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_mic),
                        bg = if (isGrey) Color.White else btnBg,
                        tint = Color(0xFF1A73E8),
                        enabled = remoteAppsEnabled,
                        testTag = "btn_mic",
                        size = 56.dp,
                        onClick = onVoiceClick
                    )
                    VerticalRocker("VOL", rockerBg, controlEnabled, { onPressKey("VOLUME_UP") }, { onPressKey("VOLUME_DOWN") }, "vol")
                }

                PillRemoteButton(
                    text = if (showNumpad) Strings.t(lang, "Ẩn phím số", "Hide numbers") else Strings.t(lang, "123 · Phím số", "123 · Numpad"),
                    bg = Color(0xFF394250),
                    enabled = true,
                    modifier = Modifier.fillMaxWidth()
                ) { showNumpad = !showNumpad }

                if (showNumpad) {
                    NumberPadGrid(btnBg, controlEnabled, includeMuteDel = true, onPressKey = onPressKey)
                }

                MediaRow(btnBg, controlEnabled, onPressKey)

                // Pinned apps inside remote
                if (shortcuts.isNotEmpty()) {
                    shortcuts.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { s ->
                                PillRemoteButton(
                                    text = s.name,
                                    bg = if (remoteAppsEnabled) Color(0xFF1D4ED8) else btnBg,
                                    enabled = remoteAppsEnabled,
                                    modifier = Modifier.weight(1f)
                                ) { onLaunchApp(s.appUrl) }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Text(
                text = "hachihi.vn",
                color = Color.White.copy(alpha = 0.65f),
                letterSpacing = 3.sp,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun DPadRing(
    ringBg: Color,
    iconTint: Color,
    okBg: Color,
    okBorder: Color,
    enabled: Boolean,
    onPressKey: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(210.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(ringBg)
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
    ) {
        RepeatableIconButton(
            icon = Icons.Rounded.KeyboardArrowUp,
            cd = stringResource(R.string.cd_dpad_up),
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_dpad_up",
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_UP")
        }
        RepeatableIconButton(
            icon = Icons.Rounded.KeyboardArrowDown,
            cd = stringResource(R.string.cd_dpad_down),
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_dpad_down",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_DOWN")
        }
        RepeatableIconButton(
            icon = Icons.Rounded.KeyboardArrowLeft,
            cd = stringResource(R.string.cd_dpad_left),
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_dpad_left",
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_LEFT")
        }
        RepeatableIconButton(
            icon = Icons.Rounded.KeyboardArrowRight,
            cd = stringResource(R.string.cd_dpad_right),
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_dpad_right",
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_RIGHT")
        }

        Surface(
            shape = CircleShape,
            color = if (enabled) okBg else okBg.copy(alpha = 0.5f),
            border = if (okBorder != Color.Transparent) BorderStroke(1.dp, okBorder) else null,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(82.dp)
                .clickable(enabled = enabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPressKey("DPAD_CENTER")
                }
                .testTag("btn_dpad_ok")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("OK", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun SwipeTouchpad(
    lang: AppLang,
    bg: Color,
    enabled: Boolean,
    onPressKey: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPressKey("DPAD_CENTER")
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { dragX = 0f; dragY = 0f },
                    onDrag = { _, dragAmount ->
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                    },
                    onDragEnd = {
                        if (abs(dragX) > 28f || abs(dragY) > 28f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val key = if (abs(dragX) > abs(dragY)) {
                                if (dragX > 0) "DPAD_RIGHT" else "DPAD_LEFT"
                            } else {
                                if (dragY > 0) "DPAD_DOWN" else "DPAD_UP"
                            }
                            onPressKey(key)
                        }
                    }
                )
            }
            .testTag("swipe_touchpad")
    ) {
        Text(
            text = Strings.t(lang, "↕ ↔  Vuốt để di chuyển\nChạm để OK", "↕ ↔  Swipe to navigate\nTap for OK"),
            color = Color.White.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun VerticalRocker(
    label: String,
    bg: Color,
    enabled: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    tagPrefix: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(28.dp))
            .background(bg)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
            .padding(vertical = 4.dp, horizontal = 4.dp)
    ) {
        RepeatableIconButton(
            icon = if (label == "VOL") Icons.Rounded.Add else Icons.Rounded.KeyboardArrowUp,
            cd = "$label +",
            tint = Color.White,
            enabled = enabled,
            testTag = "btn_${tagPrefix}_up",
            onAction = onUp
        )
        Text(label, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        RepeatableIconButton(
            icon = if (label == "VOL") Icons.Rounded.Remove else Icons.Rounded.KeyboardArrowDown,
            cd = "$label -",
            tint = Color.White,
            enabled = enabled,
            testTag = "btn_${tagPrefix}_down",
            onAction = onDown
        )
    }
}

@Composable
private fun MediaRow(bg: Color, enabled: Boolean, onPressKey: (String) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        RoundRemoteButton(Icons.Rounded.FastRewind, "Rewind", bg, Color.White, enabled, "btn_rewind") { onPressKey("MEDIA_REWIND") }
        RoundRemoteButton(Icons.Rounded.PlayArrow, "Play/Pause", bg, Color.White, enabled, "btn_play_pause") { onPressKey("MEDIA_PLAY_PAUSE") }
        RoundRemoteButton(Icons.Rounded.FastForward, "Forward", bg, Color.White, enabled, "btn_forward") { onPressKey("MEDIA_FAST_FORWARD") }
    }
}

@Composable
private fun NumberPadGrid(
    bg: Color,
    enabled: Boolean,
    includeMuteDel: Boolean,
    onPressKey: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { d ->
                    TextRemoteButton(d, bg, Color.White, enabled, "btn_num_$d") { onPressKey("KEYCODE_$d") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            if (includeMuteDel) {
                RoundRemoteButton(Icons.AutoMirrored.Rounded.VolumeMute, stringResource(R.string.cd_mute), bg, Color.White, enabled, "btn_mute_num") { onPressKey("VOLUME_MUTE") }
            } else {
                Spacer(Modifier.size(50.dp))
            }
            TextRemoteButton("0", bg, Color.White, enabled, "btn_num_0") { onPressKey("KEYCODE_0") }
            if (includeMuteDel) {
                RoundRemoteButton(Icons.AutoMirrored.Rounded.Backspace, "Delete", bg, Color.White, enabled, "btn_del") { onPressKey("DEL") }
            } else {
                Spacer(Modifier.size(50.dp))
            }
        }
    }
}

@Composable
private fun RoundRemoteButton(
    icon: ImageVector,
    contentDescription: String,
    bg: Color,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    size: Dp = 50.dp,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = CircleShape,
        color = if (enabled) bg else bg.copy(alpha = 0.45f),
        shadowElevation = if (enabled) 4.dp else 0.dp,
        modifier = Modifier
            .size(size.coerceAtLeast(48.dp))
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun TextRemoteButton(
    label: String,
    bg: Color,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    size: Dp = 50.dp,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = CircleShape,
        color = if (enabled) bg else bg.copy(alpha = 0.45f),
        shadowElevation = if (enabled) 4.dp else 0.dp,
        modifier = Modifier
            .size(size.coerceAtLeast(48.dp))
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (enabled) tint else tint.copy(alpha = 0.45f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PillRemoteButton(
    text: String,
    bg: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = Color.White,
            disabledContainerColor = bg.copy(alpha = 0.4f),
            disabledContentColor = Color.White.copy(alpha = 0.45f)
        ),
        modifier = modifier.height(48.dp)
    ) {
        Text(text = text, maxLines = 1, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun RepeatableIconButton(
    icon: ImageVector,
    cd: String,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onAction: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { onAction() },
                    onPress = {
                        val repeatJob = scope.launch {
                            delay(450L)
                            while (true) {
                                onAction()
                                delay(250L)
                            }
                        }
                        tryAwaitRelease()
                        repeatJob.cancel()
                    }
                )
            }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = cd,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            modifier = Modifier.size(28.dp)
        )
    }
}
