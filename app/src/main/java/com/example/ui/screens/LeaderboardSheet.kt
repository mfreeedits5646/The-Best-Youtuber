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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Announcement
import com.example.model.CreatorProfile
import com.example.model.GameConfig
import com.example.model.UiState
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
fun LeaderboardSheetContent(
    currentUserId: String,
    topSubsState: UiState<List<CreatorProfile>>,
    topCashState: UiState<List<CreatorProfile>>,
    announcementsState: UiState<List<Announcement>>,
    onVisitStudio: (CreatorProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Top 50 Subs", "Top 50 Cash", "Live Feed")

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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text("Global Leaderboards", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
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
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == idx) NeonCyan else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (selectedTab) {
                0 -> LeaderboardList(
                    state = topSubsState,
                    currentUserId = currentUserId,
                    metricFormatter = { "${GameConfig.formatCompact(it.subscribers)} Subs" },
                    metricColor = TrophyGold,
                    onVisitStudio = onVisitStudio
                )
                1 -> LeaderboardList(
                    state = topCashState,
                    currentUserId = currentUserId,
                    metricFormatter = { GameConfig.formatCash(it.cash) },
                    metricColor = NeonEmerald,
                    onVisitStudio = onVisitStudio
                )
                2 -> AnnouncementsList(announcementsState)
            }
        }
    }
}

@Composable
private fun LeaderboardList(
    state: UiState<List<CreatorProfile>>,
    currentUserId: String,
    metricFormatter: (CreatorProfile) -> String,
    metricColor: Color,
    onVisitStudio: (CreatorProfile) -> Unit
) {
    when (state) {
        UiState.Loading -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NeonCyan)
        }
        is UiState.Error -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(state.message, color = TextSecondary, style = MaterialTheme.typography.bodyLarge)
        }
        is UiState.Success -> {
            val list = state.data
            if (list.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No creators ranked yet — start recording to claim #1!",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(list, key = { _, item -> item.userId.ifBlank { item.id } }) { index, creator ->
                        val isMe = creator.userId == currentUserId
                        val rankColor = when (index) {
                            0 -> TrophyGold
                            1 -> Color(0xFFDDE4EE)
                            2 -> Color(0xFFFF8A65)
                            else -> TextSecondary
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isMe) StudioCardElevated else StudioCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (isMe) NeonCyan.copy(alpha = 0.7f) else StudioBorder,
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(rankColor.copy(alpha = 0.16f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("#${index + 1}", style = MaterialTheme.typography.labelMedium, color = rankColor)
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "${creator.creatorName} (You)" else creator.creatorName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${creator.studioEnum.displayName} · ♥ ${creator.likesReceived}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = metricFormatter(creator),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = metricColor
                                )
                                if (!isMe) {
                                    Spacer(Modifier.width(6.dp))
                                    Button(
                                        onClick = { onVisitStudio(creator) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonCyan,
                                            contentColor = StudioVoid
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("visit_studio_${index}")
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = "Visit studio", modifier = Modifier.size(16.dp))
                                    }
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
private fun AnnouncementsList(state: UiState<List<Announcement>>) {
    when (state) {
        UiState.Loading -> Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ViralMagenta)
        }
        is UiState.Error -> Box(Modifier.fillMaxWidth().height(220.dp).padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = TextSecondary)
        }
        is UiState.Success -> {
            val items = state.data
            if (items.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(220.dp).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No global events yet — trigger Trending #1 or hit 1B Subs!", color = TextSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(items, key = { idx, a -> a.id.ifBlank { "ann_$idx" } }) { _, ann ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StudioCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ViralMagenta.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = ViralMagenta, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(ann.kindEnum.label, style = MaterialTheme.typography.labelLarge, color = TrophyGold)
                                    Text(
                                        "${ann.creatorName} · ${GameConfig.formatCompact(ann.subscribers)} Subs",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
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
