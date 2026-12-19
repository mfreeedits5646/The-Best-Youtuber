package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CreatorProfile
import com.example.model.GameConfig
import com.example.model.PlayButtonTier
import com.example.ui.theme.GalaxyViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RedDiamond
import com.example.ui.theme.SilverPlaque
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioDeep
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

@Composable
fun ProfileSheetContent(
    profile: CreatorProfile,
    onSaveCustomization: (String, Int) -> Unit,
    onSignOut: () -> Unit
) {
    var channelName by remember(profile.creatorName) { mutableStateOf(profile.creatorName) }
    var selectedColorIdx by remember(profile.avatarColorIndex) { mutableIntStateOf(profile.avatarColorIndex) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Creator Profile & Trophies", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

        // Play Button Wall Showcase
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play Button Wall", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PlayButtonTier.entries.forEach { btn ->
                        val unlocked = profile.subscribers >= btn.requiredSubs
                        val plaqueColor = when (btn) {
                            PlayButtonTier.SILVER -> SilverPlaque
                            PlayButtonTier.GOLD -> TrophyGold
                            PlayButtonTier.DIAMOND -> NeonCyan
                            PlayButtonTier.RED_DIAMOND -> RedDiamond
                            PlayButtonTier.GALAXY -> GalaxyViolet
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (unlocked) plaqueColor.copy(alpha = 0.28f) else StudioVoid)
                                    .border(
                                        1.5.dp,
                                        if (unlocked) plaqueColor else StudioBorder,
                                        RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = btn.title,
                                    tint = if (unlocked) plaqueColor else StudioBorder,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = GameConfig.formatCompact(btn.requiredSubs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) plaqueColor else TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Lifetime stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile("Uploads", GameConfig.formatCompact(profile.totalUploads), NeonCyan, Modifier.weight(1f))
            StatTile("Views", GameConfig.formatCompact(profile.lifetimeViews), TrophyGold, Modifier.weight(1f))
            StatTile("Likes", GameConfig.formatCompact(profile.likesReceived), NeonEmerald, Modifier.weight(1f))
        }

        // Channel Customization
        OutlinedTextField(
            value = channelName,
            onValueChange = { if (it.length <= 24) channelName = it },
            label = { Text("Channel Name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("channel_name_input")
        )

        Text("3D Avatar Hoodie Color", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GameConfig.AVATAR_PALETTES.forEachIndexed { idx, (hex, label) ->
                val selected = selectedColorIdx == idx
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (selected) 3.dp else 1.dp, if (selected) TextPrimary else StudioBorder, CircleShape)
                        .clickable { selectedColorIdx = idx }
                        .testTag("avatar_color_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = label, tint = StudioVoid, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        Button(
            onClick = { onSaveCustomization(channelName, selectedColorIdx) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = StudioVoid),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("save_profile_button")
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Save Studio Profile", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RedDiamond, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.label_sign_out), color = RedDiamond, style = MaterialTheme.typography.labelLarge)
        }

        Text(
            text = "${stringResource(R.string.studio_credit)} · v1.0",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioCard,
        modifier = modifier.border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
