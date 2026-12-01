package com.antor.boipodo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** নিচের নেভিগেশনের একটি ট্যাব। [label] বাংলা কী — দেখানোর সময় [tr] দিয়ে অনূদিত হয়। */
data class NavTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val iconOff: ImageVector,
)

/** প্রিমিয়াম নিচের নেভিগেশন বার: গোলাকার ওপরের কোণ, অ্যানিমেটেড পিল ইন্ডিকেটর, সূক্ষ্ম বর্ডার */
@Composable
fun BoiBottomBar(tabs: List<NavTab>, selected: String, onSelect: (String) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        border = BorderStroke(1.dp, MaterialTheme.extras.cardBorder),
        shadowElevation = 10.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEach { t -> BottomBarItem(t, t.id == selected) { onSelect(t.id) } }
        }
    }
}

@Composable
private fun RowScope.BottomBarItem(tab: NavTab, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val pill by animateColorAsState(if (selected) cs.primaryContainer else Color.Transparent, label = "pill")
    val iconTint by animateColorAsState(if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant, label = "icon")
    val textTint by animateColorAsState(if (selected) cs.primary else cs.onSurfaceVariant, label = "text")
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(20.dp))
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(pill).padding(horizontal = 20.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (selected) tab.icon else tab.iconOff, null, tint = iconTint)
        }
        Text(
            tr(tab.label),
            style = MaterialTheme.typography.labelSmall,
            color = textTint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
