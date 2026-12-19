package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CreatorProfile
import com.example.model.GameConfig
import com.example.model.StudioTier
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCardElevated
import com.example.ui.theme.StudioDeep
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.ViralMagenta

@Composable
fun UpgradesSheetContent(
    profile: CreatorProfile,
    onUpgradeCamera: () -> Unit,
    onUpgradeMic: () -> Unit,
    onUpgradePc: () -> Unit,
    onUpgradeLighting: () -> Unit,
    onBuyStudio: (StudioTier) -> Unit,
    onHireEditor: () -> Unit,
    onUnlockAutoRecord: () -> Unit,
    onRebirth: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Gear", "Studios", "Team", "Network")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioDeep)
            .padding(bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Studio Upgrades",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = StudioCardElevated,
                modifier = Modifier.border(1.dp, NeonEmerald.copy(alpha = 0.6f), RoundedCornerShape(50.dp))
            ) {
                Text(
                    text = GameConfig.formatCash(profile.cash),
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonEmerald,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = StudioDeep,
            contentColor = NeonCyan,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = NeonCyan
                )
            }
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.height(48.dp),
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == idx) NeonCyan else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        val camNext = GameConfig.CAMERA_LEVELS.firstOrNull { it.level == profile.cameraLevel + 1 }
                        val camCurr = GameConfig.CAMERA_LEVELS.firstOrNull { it.level == profile.cameraLevel }
                        UpgradeRowCard(
                            icon = Icons.Rounded.Videocam,
                            accent = NeonCyan,
                            title = "Camera · Lv.${profile.cameraLevel}",
                            subtitle = camNext?.let { "${camCurr?.name} → ${it.name} (${it.statSummary})" }
                                ?: "${camCurr?.name} (MAX)",
                            costLabel = camNext?.let { GameConfig.formatCash(it.cost) },
                            canAfford = camNext != null && profile.cash >= camNext.cost,
                            testTag = "upgrade_camera_button",
                            onClick = onUpgradeCamera
                        )
                    }
                    item {
                        val micNext = GameConfig.MIC_LEVELS.firstOrNull { it.level == profile.micLevel + 1 }
                        val micCurr = GameConfig.MIC_LEVELS.firstOrNull { it.level == profile.micLevel }
                        UpgradeRowCard(
                            icon = Icons.Rounded.Mic,
                            accent = TrophyGold,
                            title = "Microphone · Lv.${profile.micLevel}",
                            subtitle = micNext?.let { "${micCurr?.name} → ${it.name} (${it.statSummary})" }
                                ?: "${micCurr?.name} (MAX)",
                            costLabel = micNext?.let { GameConfig.formatCash(it.cost) },
                            canAfford = micNext != null && profile.cash >= micNext.cost,
                            testTag = "upgrade_mic_button",
                            onClick = onUpgradeMic
                        )
                    }
                    item {
                        val pcNext = GameConfig.PC_LEVELS.firstOrNull { it.level == profile.pcLevel + 1 }
                        val pcCurr = GameConfig.PC_LEVELS.firstOrNull { it.level == profile.pcLevel }
                        UpgradeRowCard(
                            icon = Icons.Rounded.Computer,
                            accent = NeonEmerald,
                            title = "Editing PC · Lv.${profile.pcLevel}",
                            subtitle = pcNext?.let { "${pcCurr?.name} → ${it.name} (${it.statSummary})" }
                                ?: "${pcCurr?.name} (MAX)",
                            costLabel = pcNext?.let { GameConfig.formatCash(it.cost) },
                            canAfford = pcNext != null && profile.cash >= pcNext.cost,
                            testTag = "upgrade_pc_button",
                            onClick = onUpgradePc
                        )
                    }
                    item {
                        val ltNext = GameConfig.LIGHTING_LEVELS.firstOrNull { it.level == profile.lightingLevel + 1 }
                        val ltCurr = GameConfig.LIGHTING_LEVELS.firstOrNull { it.level == profile.lightingLevel }
                        UpgradeRowCard(
                            icon = Icons.Rounded.Lightbulb,
                            accent = ViralMagenta,
                            title = "Lighting · Lv.${profile.lightingLevel}",
                            subtitle = ltNext?.let { "${ltCurr?.name} → ${it.name} (${it.statSummary})" }
                                ?: "${ltCurr?.name} (MAX)",
                            costLabel = ltNext?.let { GameConfig.formatCash(it.cost) },
                            canAfford = ltNext != null && profile.cash >= ltNext.cost,
                            testTag = "upgrade_lighting_button",
                            onClick = onUpgradeLighting
                        )
                    }
                }
                1 -> {
                    items(StudioTier.entries, key = { it.tierIndex }) { tier ->
                        val owned = profile.studioTier >= tier.tierIndex
                        UpgradeRowCard(
                            icon = if (tier == StudioTier.MEGA_MANSION) Icons.Rounded.FlightTakeoff else Icons.Rounded.HomeWork,
                            accent = if (tier == StudioTier.MEGA_MANSION) TrophyGold else NeonCyan,
                            title = tier.displayName,
                            subtitle = "${tier.viewMultiplier.toInt()}x Studio Views Multiplier",
                            costLabel = if (owned) null else GameConfig.formatCash(tier.unlockCost),
                            canAfford = !owned && profile.cash >= tier.unlockCost,
                            badgeText = if (owned) "UNLOCKED" else null,
                            testTag = "studio_tier_${tier.tierIndex}_button",
                            onClick = { onBuyStudio(tier) }
                        )
                    }
                }
                2 -> {
                    item {
                        UpgradeRowCard(
                            icon = Icons.Rounded.AutoMode,
                            accent = NeonCyan,
                            title = "Auto-Record Module",
                            subtitle = if (profile.autoRecordUnlocked) "Unlocked! Toggle on HUD anytime" else "Automatically records clips every second",
                            costLabel = if (profile.autoRecordUnlocked) null else GameConfig.formatCash(GameConfig.AUTO_RECORD_UNLOCK_COST),
                            canAfford = !profile.autoRecordUnlocked && profile.cash >= GameConfig.AUTO_RECORD_UNLOCK_COST,
                            badgeText = if (profile.autoRecordUnlocked) "OWNED" else null,
                            testTag = "unlock_auto_record_button",
                            onClick = onUnlockAutoRecord
                        )
                    }
                    item {
                        val maxed = profile.aiEditors >= 10
                        val cost = GameConfig.aiEditorCost(profile.aiEditors)
                        UpgradeRowCard(
                            icon = Icons.Rounded.SmartToy,
                            accent = NeonEmerald,
                            title = "AI Video Editor · ${profile.aiEditors}/10",
                            subtitle = "Each editor drone uploads passive Views, Subs & Cash!",
                            costLabel = if (maxed) null else GameConfig.formatCash(cost),
                            canAfford = !maxed && profile.cash >= cost,
                            badgeText = if (maxed) "MAX" else null,
                            testTag = "hire_ai_editor_button",
                            onClick = onHireEditor
                        )
                    }
                    item {
                        UpgradeRowCard(
                            icon = Icons.Rounded.AutoMode,
                            accent = ViralMagenta,
                            title = "Auto-Editor Bot",
                            subtitle = if (profile.autoEditUnlocked) "Unlocked! Automatically uploads your clips" else "Unlock FREE via 'Consistency' quest (10 uploads)",
                            costLabel = null,
                            canAfford = false,
                            badgeText = if (profile.autoEditUnlocked) "OWNED" else "QUEST",
                            testTag = "auto_editor_status_card",
                            onClick = {}
                        )
                    }
                }
                3 -> {
                    item {
                        val reqSubs = GameConfig.rebirthRequiredSubs(profile.rebirthCount)
                        val canRebirth = profile.subscribers >= reqSubs
                        val permMult = String.format(java.util.Locale.US, "%.2fx", GameConfig.permanentSubMultiplier(profile))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, ViralMagenta.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = ViralMagenta, modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("Network Expansion (Rebirth)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                        Text(
                                            "Networks Launched: ${profile.rebirthCount} · Multiplier: $permMult",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TrophyGold
                                        )
                                    }
                                }
                                Text(
                                    "Launch a secondary channel! Keeps your Subscribers, Studio, Play Buttons & Cash, resets gear levels, and grants a permanent +75% Sub Multiplier so 1 Billion Subs is fast & epic.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Button(
                                    onClick = onRebirth,
                                    enabled = canRebirth,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ViralMagenta,
                                        contentColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("rebirth_button")
                                ) {
                                    Text(
                                        text = if (canRebirth) "GO VIRAL & EXPAND!" else "Requires ${GameConfig.formatCompact(reqSubs)} Subs",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeRowCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    costLabel: String?,
    canAfford: Boolean,
    badgeText: String? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            if (costLabel != null) {
                Button(
                    onClick = onClick,
                    enabled = canAfford,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = StudioVoid,
                        disabledContainerColor = StudioCardElevated,
                        disabledContentColor = TextSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag)
                ) {
                    Text(costLabel, style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.18f),
                    modifier = Modifier.border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = badgeText ?: "MAX",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
