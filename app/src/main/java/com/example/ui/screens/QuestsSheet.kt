package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CreatorProfile
import com.example.model.DailyQuestDef
import com.example.model.GameConfig
import com.example.model.QuestTier
import com.example.model.SponsorChallengeState
import com.example.model.StoryQuestDef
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
fun QuestsSheetContent(
    profile: CreatorProfile,
    sponsorChallenge: SponsorChallengeState,
    onClaimStory: (StoryQuestDef) -> Unit,
    onClaimDaily: (DailyQuestDef) -> Unit,
    onStartSponsorChallenge: () -> Unit,
    onTriggerGlobalTrend: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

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
            Text("Quest Tracker", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = StudioCardElevated,
                modifier = Modifier.border(1.dp, TrophyGold.copy(alpha = 0.5f), RoundedCornerShape(50.dp))
            ) {
                Text(
                    "${profile.claimedQuests.size}/${GameConfig.STORY_QUESTS.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TrophyGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = StudioDeep,
            contentColor = TrophyGold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = TrophyGold
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier.height(48.dp),
                text = { Text("Story", style = MaterialTheme.typography.labelLarge, color = if (selectedTab == 0) TrophyGold else TextSecondary) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier.height(48.dp),
                text = { Text("Daily", style = MaterialTheme.typography.labelLarge, color = if (selectedTab == 1) TrophyGold else TextSecondary) }
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedTab == 0) {
                QuestTier.entries.forEach { tier ->
                    item(key = "header_${tier.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tier.label, style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                            Text(tier.rangeLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    val quests = GameConfig.STORY_QUESTS.filter { it.tier == tier }
                    items(quests, key = { it.id }) { q ->
                        val claimed = q.id in profile.claimedQuests
                        val progress = q.progressOf(profile, sponsorChallenge.completed)
                        val ready = !claimed && progress >= q.targetValue
                        val fraction = (progress.toFloat() / q.targetValue.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    when {
                                        ready -> TrophyGold
                                        claimed -> NeonEmerald.copy(alpha = 0.4f)
                                        else -> StudioBorder
                                    },
                                    RoundedCornerShape(16.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(q.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(q.objective, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        Text("Reward: ${q.rewardLabel}", style = MaterialTheme.typography.labelSmall, color = TrophyGold)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    when {
                                        claimed -> {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Claimed", tint = NeonEmerald, modifier = Modifier.size(28.dp))
                                        }
                                        ready -> {
                                            Button(
                                                onClick = { onClaimStory(q) },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = TrophyGold, contentColor = StudioVoid),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("claim_${q.id}")
                                            ) {
                                                Text("CLAIM", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                        q.id == "mega_brand_deal" -> {
                                            Button(
                                                onClick = onStartSponsorChallenge,
                                                enabled = !sponsorChallenge.active,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ViralMagenta, contentColor = TextPrimary),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("start_sponsor_challenge_button")
                                            ) {
                                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (sponsorChallenge.active) GameConfig.formatTimer(sponsorChallenge.remainingSeconds) else "START")
                                            }
                                        }
                                        q.id == "billion_global_trend" -> {
                                            Button(
                                                onClick = onTriggerGlobalTrend,
                                                enabled = profile.cash >= GameConfig.TRENDING_EVENT_COST,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ViralMagenta, contentColor = TextPrimary),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("trigger_global_trend_button")
                                            ) {
                                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("$15M")
                                            }
                                        }
                                        else -> {
                                            Text(
                                                "${GameConfig.formatCompact(progress)}/${GameConfig.formatCompact(q.targetValue)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { if (claimed) 1f else fraction },
                                    color = if (claimed || ready) NeonEmerald else NeonCyan,
                                    trackColor = StudioCardElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50.dp))
                                )
                            }
                        }
                    }
                }
            } else {
                items(GameConfig.DAILY_QUESTS, key = { it.id }) { d ->
                    val claimed = d.id in profile.dailyClaimed
                    val progress = d.progressOf(profile)
                    val ready = !claimed && progress >= d.targetValue
                    val fraction = (progress.toFloat() / d.targetValue.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StudioCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (ready) TrophyGold else StudioBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(d.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(d.objective, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text("Reward: ${d.rewardLabel}", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                                }
                                if (claimed) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Claimed", tint = NeonEmerald, modifier = Modifier.size(28.dp))
                                } else if (ready) {
                                    Button(
                                        onClick = { onClaimDaily(d) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TrophyGold, contentColor = StudioVoid),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("claim_${d.id}")
                                    ) {
                                        Text("CLAIM", style = MaterialTheme.typography.labelLarge)
                                    }
                                } else {
                                    Text(
                                        "${GameConfig.formatCompact(progress)}/${GameConfig.formatCompact(d.targetValue)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { if (claimed) 1f else fraction },
                                color = if (claimed || ready) NeonEmerald else TrophyGold,
                                trackColor = StudioCardElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}
