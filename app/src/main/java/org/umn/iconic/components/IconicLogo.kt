package org.umn.iconic.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.umn.iconic.ui.theme.PurplePrimary

@Composable
fun IconicLogo(fontSize: Int = 22) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "ICONIC",
            color = PurplePrimary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize.sp,
            letterSpacing = 1.sp
        )
    }
}