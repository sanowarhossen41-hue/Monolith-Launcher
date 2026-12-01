package com.monolith.launcher.ui

import android.content.Intent
import android.provider.AlarmClock
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiquidGlassClockWidget(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            val msToNextMinute = (60_000L - (current % 60_000L)).coerceAtLeast(250L)
            delay(msToNextMinute)
        }
    }

    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val timeText = remember(nowMillis, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm"
        SimpleDateFormat(pattern, Locale.getDefault()).format(dateObj)
    }
    val amPmText = remember(nowMillis, is24Hour) {
        if (is24Hour) "" else SimpleDateFormat("a", Locale.getDefault()).format(dateObj)
    }
    val dayOfWeek = remember(nowMillis) {
        SimpleDateFormat("EEEE", Locale.getDefault()).format(dateObj)
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(dateObj)
    }

    val backdrop = LocalWallpaperBackdrop.current
    val primaryTextColor = if (backdrop.topStripLuminance > 0.62f) {
        Color(0xFF14161A).copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.95f)
    }
    val secondaryTextColor = if (backdrop.topStripLuminance > 0.62f) {
        Color(0xFF14161A).copy(alpha = 0.62f)
    } else {
        Color.White.copy(alpha = 0.66f)
    }

    LiquidGlassBox(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                    }
                },
            ),
        cornerRadius = 28.dp,
        shape = RoundedCornerShape(28.dp),
        enableRefraction = true,
        refractionStrengthPx = 9f,
        elevation = 10.dp,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    color = primaryTextColor,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1.2).sp,
                )
                if (amPmText.isNotEmpty()) {
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = amPmText,
                        color = secondaryTextColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = dayOfWeek,
                    color = primaryTextColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = dateText,
                    color = secondaryTextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
fun LiquidGlassSearchPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillRadius = 21.dp
    LiquidGlassBox(
        modifier = modifier
            .height(40.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        cornerRadius = pillRadius,
        shape = RoundedCornerShape(pillRadius),
        enableRefraction = true,
        refractionStrengthPx = 7f,
        elevation = 8.dp,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            SearchGlyph(color = Color.White.copy(alpha = 0.78f), size = 14.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Search",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.2.sp,
            )
        }
    }
}
