package com.iaso.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iaso.app.core.model.DoseState

@Composable
fun StatusBadge(state: DoseState, modifier: Modifier = Modifier) {
    val (bgColor, textColor, label) = when (state) {
        DoseState.UPCOMING -> Triple(Color(0xFFE2E8F0), Color(0xFF334155), "Upcoming")
        DoseState.DUE -> Triple(Color(0xFFCCE8E7), Color(0xFF003737), "Due Now")
        DoseState.TAKEN -> Triple(Color(0xFFDCFCE7), Color(0xFF14532D), "Taken")
        DoseState.SNOOZED -> Triple(Color(0xFFFEF3C7), Color(0xFF78350F), "Snoozed")
        DoseState.SKIPPED -> Triple(Color(0xFFF1F5F9), Color(0xFF475569), "Skipped")
        DoseState.MISSED -> Triple(Color(0xFFFEE2E2), Color(0xFF7F1D1D), "Missed")
        DoseState.CANCELLED -> Triple(Color(0xFFF1F5F9), Color(0xFF94A3B8), "Cancelled")
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}
