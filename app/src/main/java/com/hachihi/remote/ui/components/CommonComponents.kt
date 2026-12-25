package com.hachihi.remote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hachihi.remote.R
import com.hachihi.remote.data.AppLang
import com.hachihi.remote.data.ConnectionState
import com.hachihi.remote.data.Strings
import com.hachihi.remote.data.ThemeMode
import com.hachihi.remote.data.TvDevice
import com.hachihi.remote.ui.theme.JetBrainsMono
import com.hachihi.remote.ui.theme.StatusCast
import com.hachihi.remote.ui.theme.StatusConnected
import com.hachihi.remote.ui.theme.StatusConnecting
import com.hachihi.remote.ui.theme.StatusError
import com.hachihi.remote.ui.theme.StatusPairing
import com.hachihi.remote.ui.theme.StatusUnknown

fun statusColor(state: ConnectionState): Color = when (state) {
    ConnectionState.CONNECTED -> StatusConnected
    ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> StatusConnecting
    ConnectionState.PAIRING -> StatusPairing
    ConnectionState.ERROR, ConnectionState.OFFLINE -> StatusError
    ConnectionState.CAST -> StatusCast
    ConnectionState.UNKNOWN -> StatusUnknown
}

@Composable
fun StatusPill(
    state: ConnectionState,
    lang: AppLang,
    extraText: String = "",
    modifier: Modifier = Modifier
) {
    val bg = statusColor(state)
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = Strings.stateLabel(lang, state) + extraText,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun HachihiTopBar(
    lang: AppLang,
    themeMode: ThemeMode,
    selectedDevices: List<TvDevice>,
    isRemoteScreen: Boolean,
    remoteOnlyMode: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleRemoteOnly: () -> Unit,
    onTapDeviceChip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var themeExpanded by remember { mutableStateOf(false) }
    val allConnected = selectedDevices.isNotEmpty() && selectedDevices.all {
        it.state == ConnectionState.CONNECTED || it.state == ConnectionState.CAST
    }
    val chipLabel = when (selectedDevices.size) {
        0 -> Strings.t(lang, "Chọn TV", "Select TV")
        1 -> selectedDevices.first().name
        else -> Strings.t(lang, "Nhóm ${selectedDevices.size} TV", "${selectedDevices.size} TVs")
    }

    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.hachihi_logo),
                contentDescription = stringResource(R.string.cd_app_logo),
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White)
                    .padding(2.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HACHIHI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val verCtx = androidx.compose.ui.platform.LocalContext.current
                val verName = androidx.compose.runtime.remember(verCtx) {
                    com.hachihi.remote.update.UpdateChecker.currentVersion(verCtx).second
                }
                Text(
                    text = "Smart Remote v$verName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clickable(onClick = onTapDeviceChip)
                    .testTag("top_device_chip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    selectedDevices.isEmpty() -> Color.LightGray
                                    allConnected -> Color(0xFF4ADE80)
                                    else -> Color(0xFFF87171)
                                }
                            )
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Nút chiếu màn hình: luôn hiện ở mọi tab, bấm 1 lần là mở danh sách TV để chọn.
            val castCtx = androidx.compose.ui.platform.LocalContext.current
            IconButton(
                onClick = {
                    if (!com.hachihi.remote.mirror.ScreenMirror.openCastPicker(castCtx)) {
                        android.widget.Toast.makeText(
                            castCtx,
                            Strings.t(lang, "Vuốt từ trên xuống, chọn Cast / Smart View / Phản chiếu màn hình", "Swipe down and tap Cast / Smart View / Screen mirroring"),
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                },
                modifier = Modifier.testTag("cast_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cast,
                    contentDescription = Strings.t(lang, "Chiếu màn hình lên TV", "Mirror screen to TV"),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }

            Box {
                IconButton(
                    onClick = { themeExpanded = true },
                    modifier = Modifier.testTag("theme_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = stringResource(R.string.cd_theme),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                DropdownMenu(
                    expanded = themeExpanded,
                    onDismissRequest = { themeExpanded = false }
                ) {
                    ThemeMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(Strings.themeLabel(lang, mode)) },
                            leadingIcon = {
                                if (mode == themeMode) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                }
                            },
                            onClick = {
                                themeExpanded = false
                                onSelectTheme(mode)
                            }
                        )
                    }
                }
            }

            if (isRemoteScreen) {
                IconButton(
                    onClick = onToggleRemoteOnly,
                    modifier = Modifier.testTag("fullscreen_toggle_button")
                ) {
                    Icon(
                        imageVector = if (remoteOnlyMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = stringResource(R.string.cd_fullscreen),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun PairingPinDialog(
    lang: AppLang,
    deviceName: String,
    secondsLeft: Int,
    error: String,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { Icon(Icons.Rounded.Tv, contentDescription = null) },
        title = {
            Text(Strings.t(lang, "Ghép nối $deviceName", "Pair $deviceName"))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = Strings.t(
                        lang,
                        "Nhập mã 6 ký tự (0–9, A–F) hiển thị trên TV. Còn lại: ${secondsLeft}s",
                        "Enter the 6-character code (0–9, A–F) shown on TV. Time left: ${secondsLeft}s"
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6) pin = it.uppercase() },
                    label = { Text("PIN (6 hex)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pairing_pin_input")
                )
                if (error.isNotEmpty()) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(pin) },
                enabled = pin.length == 6,
                modifier = Modifier.testTag("pairing_submit_button")
            ) {
                Text(Strings.t(lang, "Xác nhận", "Confirm"))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(Strings.t(lang, "Hủy", "Cancel"))
            }
        }
    )
}

@Composable
fun PinPromptDialog(
    lang: AppLang,
    title: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(
                    text = Strings.t(lang, "Mã PIN phụ huynh (4–8 chữ số). Lần đầu là đặt mã mới.", "Parental PIN (4–8 digits). First time sets a new PIN."),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    label = { Text("PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pin) },
                enabled = pin.length in 4..8
            ) {
                Text(Strings.t(lang, "Xác nhận", "OK"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(lang, "Hủy", "Cancel")) }
        }
    )
}

@Composable
fun PowerConfirmDialog(
    lang: AppLang,
    deviceName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(lang, "Nguồn TV", "TV Power")) },
        text = {
            Text(Strings.t(lang, "Đổi trạng thái nguồn của $deviceName?", "Toggle power state for $deviceName?"))
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("power_confirm_button")) {
                Text(Strings.t(lang, "Gửi lệnh", "Send"))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(Strings.t(lang, "Hủy", "Cancel"))
            }
        }
    )
}

@Composable
fun ToastOverlay(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (message.isBlank()) return
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
            }
        }
    }
}
