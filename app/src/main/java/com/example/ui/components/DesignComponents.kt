package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.SubjectType
import com.example.ui.theme.BiologyRose
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardGlass
import com.example.ui.theme.ChemistryEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MathsAmber
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PhysicsCyan

fun SubjectType.accentColor(): Color = when (this) {
    SubjectType.PHYSICS -> PhysicsCyan
    SubjectType.CHEMISTRY -> ChemistryEmerald
    SubjectType.MATHEMATICS -> MathsAmber
    SubjectType.BIOLOGY -> BiologyRose
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = CardBorder.copy(alpha = 0.7f),
    containerColor: Color = CardGlass.copy(alpha = 0.75f),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SubjectChipBadge(
    subject: SubjectType,
    modifier: Modifier = Modifier
) {
    val color = subject.accentColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = subject.shortCode,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AnimatedProgressRing(
    progress: Float,
    color: Color,
    centerTitle: String,
    centerSubtitle: String,
    size: Dp = 112.dp,
    strokeWidth: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "ringProgress"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            drawArc(
                color = color.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(color, LuminousViolet, color)),
                startAngle = -90f,
                sweepAngle = animated * 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WeeklyStudyBarChart(
    dayLabels: List<String>,
    minutesPerDay: List<Int>,
    targetMinutes: Int,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(targetMinutes, minutesPerDay.maxOrNull() ?: 60, 60)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .semantics(mergeDescendants = true) {}
        ) {
            val count = minutesPerDay.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.44f).coerceAtMost(32.dp.toPx())
            val chartH = size.height - 12.dp.toPx()

            // Target dashed/reference line
            val targetRatio = (targetMinutes.toFloat() / maxVal).coerceIn(0f, 1f)
            val targetY = chartH * (1f - targetRatio)
            drawLine(
                color = LuminousViolet.copy(alpha = 0.45f),
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 1.5.dp.toPx()
            )

            minutesPerDay.forEachIndexed { idx, mins ->
                val ratio = (mins.toFloat() / maxVal).coerceIn(0f, 1f)
                val barH = (chartH * ratio).coerceAtLeast(if (mins > 0) 6.dp.toPx() else 3.dp.toPx())
                val left = idx * slotW + (slotW - barW) / 2f
                val top = chartH - barH
                drawRoundRect(
                    brush = if (mins > 0) {
                        Brush.verticalGradient(listOf(ElectricBlue, LuminousViolet))
                    } else {
                        Brush.verticalGradient(listOf(CardBorder.copy(alpha = 0.4f), CardBorder.copy(alpha = 0.25f)))
                    },
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            dayLabels.forEachIndexed { idx, lbl ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${minutesPerDay.getOrElse(idx) { 0 }}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveAlarmOverlayDialog(
    alarmLabel: String,
    onStop: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = MidnightNavy,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        Brush.linearGradient(listOf(ElectricBlue, LuminousViolet)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Alarm, contentDescription = "Study Alarm", tint = Color.White)
            }
        },
        title = {
            Text(
                text = "TULE STUDY ALARM",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = alarmLabel,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricBlue
                )
                Text(
                    text = "Time for your scheduled HSC Science study session.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15).forEach { mins ->
                        OutlinedButton(
                            onClick = { onSnooze(mins) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${mins}m")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onStop,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Icon(Icons.Filled.NotificationsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Stop Alarm")
            }
        }
    )
}
