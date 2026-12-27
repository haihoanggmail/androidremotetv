package com.hachihi.remote.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hachihi.remote.data.AppLang
import com.hachihi.remote.data.Strings

/**
 * Chiếu nguyên màn hình điện thoại lên TV bằng tính năng Cast / Smart View có sẵn của máy
 * (độ trễ thấp, có cả âm thanh). TV / box phải hỗ trợ Google Cast (FPT Play Box, Chromecast, Android TV...).
 * Không yêu cầu quyền nhạy cảm WRITE_SETTINGS: hướng dẫn mở Cài đặt nhanh / Cài đặt hiển thị.
 */
@Composable
fun ScreenMirrorCard(lang: AppLang) {
    val context = LocalContext.current
    var showHelp by remember { mutableStateOf(false) }

    fun startMirroring() {
        if (!com.hachihi.remote.mirror.ScreenMirror.openCastPicker(context)) showHelp = true
    }

    fun openDisplaySettings() {
        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            showHelp = true
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                Strings.t(lang, "Chiếu màn hình điện thoại", "Mirror phone screen"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                Strings.t(
                    lang,
                    "Chiếu toàn bộ màn hình và âm thanh lên TV / Box. Điện thoại và TV cần chung Wi-Fi.",
                    "Cast your whole screen and audio to the TV / box. Phone and TV must be on the same Wi-Fi."
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { startMirroring() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(Strings.t(lang, "Chiếu màn hình lên TV", "Mirror screen to TV"))
            }

            OutlinedButton(
                onClick = { openDisplaySettings() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ScreenRotation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(Strings.t(lang, "Mở Cài đặt xoay màn hình", "Open rotation settings"))
            }
            Text(
                Strings.t(
                    lang,
                    "Để xoay ngang khi chiếu: vuốt từ trên xuống mở Cài đặt nhanh → bật Tự động xoay (Auto-rotate), không cần cấp quyền sửa hệ thống.",
                    "To rotate landscape while casting: swipe down Quick Settings → enable Auto-rotate (no system-write permission needed)."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("OK") } },
            title = { Text(Strings.t(lang, "Chiếu màn hình thủ công", "Mirror manually")) },
            text = {
                Text(
                    Strings.t(
                        lang,
                        "Máy bạn không mở được màn hình Cast trực tiếp.\n\n1. Vuốt từ trên xuống để mở bảng điều khiển nhanh.\n2. Chọn Cast / Smart View / Phản chiếu màn hình (có thể cần vuốt sang trang kế hoặc bấm nút sửa).\n3. Chọn TV / Box của bạn và bấm Bắt đầu.",
                        "Your phone can't open the Cast screen directly.\n\n1. Swipe down to open Quick Settings.\n2. Tap Cast / Smart View / Screen mirroring (you may need to swipe or edit the tiles).\n3. Pick your TV / box and tap Start."
                    )
                )
            }
        )
    }
}
