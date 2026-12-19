package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.pow

enum class QuestTier(val label: String, val rangeLabel: String) {
    STARTER("Starter Quests", "0 - 10K Subs"),
    RISING("Rising Creator", "10K - 1M Subs"),
    MEGA_STAR("Mega Star", "1M - 100M Subs"),
    ROAD_TO_1B("Road to 1 Billion", "100M - 1B Subs")
}

data class StoryQuestDef(
    val id: String,
    val tier: QuestTier,
    val title: String,
    val objective: String,
    val rewardLabel: String,
    val targetValue: Long,
    val cashReward: Long = 0L,
    val subsReward: Long = 0L,
    val viralBoostMinutes: Int = 0,
    val unlocksAutoEditor: Boolean = false,
    val unlocksCrown: Boolean = false
) {
    fun progressOf(p: CreatorProfile, sponsorDone: Boolean): Long = when (id) {
        "starter_first_upload" -> p.totalUploads
        "starter_buy_mic" -> p.micLevel.toLong()
        "starter_silver_dream" -> p.subscribers
        "rising_go_viral" -> p.highestSingleVideoViews
        "rising_garage_studio" -> p.studioTier.toLong()
        "rising_consistency" -> p.uploadStreak
        "mega_collab_event" -> p.collabCount.toLong()
        "mega_brand_deal" -> if (sponsorDone || id in p.claimedQuests) 500_000L else 0L
        "mega_hired_help" -> p.aiEditors.toLong()
        "billion_world_tour" -> p.studioTier.toLong()
        "billion_global_trend" -> if (p.trendingEventUntilMs > 0L || id in p.claimedQuests) 1L else 0L
        "billion_final_milestone" -> p.subscribers
        else -> 0L
    }
}

data class DailyQuestDef(
    val id: String,
    val title: String,
    val objective: String,
    val rewardLabel: String,
    val targetValue: Long,
    val cashReward: Long,
    val subsReward: Long
) {
    fun progressOf(p: CreatorProfile): Long = when (id) {
        "daily_gaming_5" -> p.dailyGamingUploads.toLong()
        "daily_cash_50k" -> p.dailyCashEarned
        "daily_like_3" -> p.dailyStudiosLiked.toLong()
        else -> 0L
    }
}

data class GearUpgradeInfo(
    val level: Int,
    val name: String,
    val cost: Long,
    val statSummary: String
)

object GameConfig {
    const val ONE_BILLION = 1_000_000_000L
    const val TRENDING_ROTATION_MS = 5 * 60 * 1000L // 5 minutes
    const val AUTO_RECORD_UNLOCK_COST = 750L
    const val SPONSOR_CHALLENGE_DURATION_SEC = 120
    const val SPONSOR_CHALLENGE_TARGET_VIEWS = 500_000L
    const val TRENDING_EVENT_COST = 15_000_000L
    const val TRENDING_EVENT_DURATION_MS = 3 * 60 * 1000L

    val CAMERA_LEVELS = listOf(
        GearUpgradeInfo(1, "Cheap Phone", 0L, "+10 views/tap"),
        GearUpgradeInfo(2, "HD Webcam", 450L, "+65 views/tap"),
        GearUpgradeInfo(3, "DSLR Creator Cam", 6_500L, "+380 views/tap"),
        GearUpgradeInfo(4, "4K Cinema Rig", 110_000L, "+2.8K views/tap"),
        GearUpgradeInfo(5, "8K Hollywood Array", 6_000_000L, "+24K views/tap")
    )

    val MIC_LEVELS = listOf(
        GearUpgradeInfo(0, "Phone Mic", 0L, "1.0x Subs"),
        GearUpgradeInfo(1, "USB Podcast Mic", 120L, "1.45x Subs"),
        GearUpgradeInfo(2, "Boom Condenser", 1_800L, "2.1x Subs"),
        GearUpgradeInfo(3, "Studio Shure Mic", 28_000L, "3.2x Subs"),
        GearUpgradeInfo(4, "Broadcast Arm Pro", 600_000L, "5.0x Subs"),
        GearUpgradeInfo(5, "Gold Concert Mic", 18_000_000L, "8.0x Subs")
    )

    val PC_LEVELS = listOf(
        GearUpgradeInfo(1, "Lag Laptop", 0L, "1.0x Cash"),
        GearUpgradeInfo(2, "Dual-Monitor Rig", 600L, "1.6x Cash"),
        GearUpgradeInfo(3, "RGB Gaming PC", 12_000L, "2.6x Cash"),
        GearUpgradeInfo(4, "Creator Workstation", 240_000L, "4.5x Cash"),
        GearUpgradeInfo(5, "Quantum Render Farm", 14_000_000L, "8.5x Cash")
    )

    val LIGHTING_LEVELS = listOf(
        GearUpgradeInfo(0, "Bedroom Lamp", 0L, "1.0x Views"),
        GearUpgradeInfo(1, "Clip Ring Light", 300L, "1.35x Views"),
        GearUpgradeInfo(2, "Neon RGB Strips", 4_200L, "1.9x Views"),
        GearUpgradeInfo(3, "Dual Softboxes", 58_000L, "2.8x Views"),
        GearUpgradeInfo(4, "Cyber Wall Panels", 900_000L, "4.2x Views"),
        GearUpgradeInfo(5, "Laser Stage Rig", 22_000_000L, "6.5x Views")
    )

    val STORY_QUESTS = listOf(
        // Starter Quests (0 – 10K Subs)
        StoryQuestDef(
            id = "starter_first_upload",
            tier = QuestTier.STARTER,
            title = "First Upload",
            objective = "Record and upload your very first video",
            rewardLabel = "$100 + 50 Subs",
            targetValue = 1L,
            cashReward = 100L,
            subsReward = 50L
        ),
        StoryQuestDef(
            id = "starter_buy_mic",
            tier = QuestTier.STARTER,
            title = "Upgrade Time",
            objective = "Buy your first Microphone",
            rewardLabel = "$250 Cash",
            targetValue = 1L,
            cashReward = 250L
        ),
        StoryQuestDef(
            id = "starter_silver_dream",
            tier = QuestTier.STARTER,
            title = "Silver Dream",
            objective = "Reach 1,000 Subscribers",
            rewardLabel = "2x Views Boost (10m)",
            targetValue = 1_000L,
            viralBoostMinutes = 10
        ),
        // Rising Creator Quests (10K – 1M Subs)
        StoryQuestDef(
            id = "rising_go_viral",
            tier = QuestTier.RISING,
            title = "Go Viral",
            objective = "Hit 50,000 Views in one upload",
            rewardLabel = "$10,000 Cash",
            targetValue = 50_000L,
            cashReward = 10_000L
        ),
        StoryQuestDef(
            id = "rising_garage_studio",
            tier = QuestTier.RISING,
            title = "Studio Makeover",
            objective = "Move into the Garage Studio",
            rewardLabel = "15,000 Subs",
            targetValue = 1L,
            subsReward = 15_000L
        ),
        StoryQuestDef(
            id = "rising_consistency",
            tier = QuestTier.RISING,
            title = "Consistency",
            objective = "Upload 10 videos in a row",
            rewardLabel = "Auto-Editor Bot",
            targetValue = 10L,
            unlocksAutoEditor = true
        ),
        // Mega Star Quests (1M – 100M Subs)
        StoryQuestDef(
            id = "mega_collab_event",
            tier = QuestTier.MEGA_STAR,
            title = "Collab Event",
            objective = "Visit another player's studio & collab",
            rewardLabel = "+5% Sub Multiplier",
            targetValue = 1L,
            subsReward = 100_000L
        ),
        StoryQuestDef(
            id = "mega_brand_deal",
            tier = QuestTier.MEGA_STAR,
            title = "Brand Deal",
            objective = "Record 500K Views in 2 minutes",
            rewardLabel = "$5M Cash",
            targetValue = 500_000L,
            cashReward = 5_000_000L
        ),
        StoryQuestDef(
            id = "mega_hired_help",
            tier = QuestTier.MEGA_STAR,
            title = "Hired Help",
            objective = "Recruit 3 AI Video Editors",
            rewardLabel = "2M Subs",
            targetValue = 3L,
            subsReward = 2_000_000L
        ),
        // Road to 1 Billion (100M – 1B Subs)
        StoryQuestDef(
            id = "billion_world_tour",
            tier = QuestTier.ROAD_TO_1B,
            title = "World Tour",
            objective = "Unlock Mega Mansion & Private Jet",
            rewardLabel = "15M Subs",
            targetValue = 3L,
            subsReward = 15_000_000L
        ),
        StoryQuestDef(
            id = "billion_global_trend",
            tier = QuestTier.ROAD_TO_1B,
            title = "Global Trend",
            objective = "Trigger a Trending #1 server event",
            rewardLabel = "50M Subs",
            targetValue = 1L,
            subsReward = 50_000_000L
        ),
        StoryQuestDef(
            id = "billion_final_milestone",
            tier = QuestTier.ROAD_TO_1B,
            title = "The Final Milestone",
            objective = "Reach 1,000,000,000 Subscribers",
            rewardLabel = "1B Diamond Crown",
            targetValue = ONE_BILLION,
            unlocksCrown = true
        )
    )

    val DAILY_QUESTS = listOf(
        DailyQuestDef(
            id = "daily_gaming_5",
            title = "Gaming Grind",
            objective = "Upload 5 Gaming Videos",
            rewardLabel = "$2,500 + 800 Subs",
            targetValue = 5L,
            cashReward = 2_500L,
            subsReward = 800L
        ),
        DailyQuestDef(
            id = "daily_cash_50k",
            title = "Ad Revenue Run",
            objective = "Collect $50,000 in Ad Revenue",
            rewardLabel = "12,000 Subs",
            targetValue = 50_000L,
            cashReward = 0L,
            subsReward = 12_000L
        ),
        DailyQuestDef(
            id = "daily_like_3",
            title = "Creator Support",
            objective = "Like 3 Friend Studios",
            rewardLabel = "$15,000 + 5K Subs",
            targetValue = 3L,
            cashReward = 15_000L,
            subsReward = 5_000L
        )
    )

    fun cameraBaseViews(level: Int): Long = when (level.coerceIn(1, 5)) {
        1 -> 12L
        2 -> 68L
        3 -> 390L
        4 -> 2_900L
        else -> 25_000L
    }

    fun micSubMultiplier(level: Int): Double = when (level.coerceIn(0, 5)) {
        0 -> 1.0
        1 -> 1.45
        2 -> 2.1
        3 -> 3.2
        4 -> 5.0
        else -> 8.0
    }

    fun pcCashMultiplier(level: Int): Double = when (level.coerceIn(1, 5)) {
        1 -> 1.0
        2 -> 1.6
        3 -> 2.6
        4 -> 4.5
        else -> 8.5
    }

    fun lightingViewMultiplier(level: Int): Double = when (level.coerceIn(0, 5)) {
        0 -> 1.0
        1 -> 1.35
        2 -> 1.9
        3 -> 2.8
        4 -> 4.2
        else -> 6.5
    }

    fun aiEditorCost(currentCount: Int): Long {
        if (currentCount >= 10) return Long.MAX_VALUE
        return (5_000.0 * 3.1.pow(currentCount.toDouble())).toLong()
    }

    fun rebirthRequiredSubs(currentRebirths: Int): Long =
        (250_000.0 * 3.5.pow(currentRebirths.toDouble())).toLong().coerceAtMost(500_000_000L)

    fun permanentSubMultiplier(p: CreatorProfile): Double {
        val rebirthBonus = 1.0 + p.rebirthCount * 0.75
        val collabQuestBonus = if ("mega_collab_event" in p.claimedQuests) 1.05 else 1.0
        val extraCollabBonus = 1.0 + (p.collabCount.coerceAtMost(20) * 0.02)
        return rebirthBonus * collabQuestBonus * extraCollabBonus
    }

    fun currentTrendingTopic(nowMs: Long = System.currentTimeMillis()): Pair<VideoCategory, Int> {
        val slot = (nowMs / TRENDING_ROTATION_MS)
        val index = (slot % VideoCategory.entries.size).toInt().let { if (it < 0) it + 4 else it }
        val elapsedInSlot = (nowMs % TRENDING_ROTATION_MS)
        val secondsLeft = ((TRENDING_ROTATION_MS - elapsedInSlot) / 1000L).toInt().coerceAtLeast(1)
        return VideoCategory.entries[index] to secondsLeft
    }

    fun viewsPerRecordTap(p: CreatorProfile, nowMs: Long = System.currentTimeMillis()): Long {
        val cam = cameraBaseViews(p.cameraLevel).toDouble()
        val studio = p.studioEnum.viewMultiplier
        val light = lightingViewMultiplier(p.lightingLevel)
        val (trending, _) = currentTrendingTopic(nowMs)
        val trendMult = if (p.categoryEnum == trending) 3.0 else 1.0
        val viralMult = if (p.viralBoostUntilMs > nowMs) 2.0 else 1.0
        val globalTrendMult = if (p.trendingEventUntilMs > nowMs) 2.5 else 1.0
        val rebirthMult = 1.0 + p.rebirthCount * 0.5
        return (cam * studio * light * trendMult * viralMult * globalTrendMult * rebirthMult).toLong().coerceAtLeast(10L)
    }

    fun calculateUploadRewards(p: CreatorProfile, views: Long): Pair<Long, Long> {
        val micMult = micSubMultiplier(p.micLevel)
        val pcMult = pcCashMultiplier(p.pcLevel)
        val permSubMult = permanentSubMultiplier(p)
        val subs = (views * 0.34 * micMult * permSubMult).toLong().coerceAtLeast(1L)
        val cash = (views * 0.58 * pcMult * (1.0 + p.rebirthCount * 0.35)).toLong().coerceAtLeast(2L)
        return subs to cash
    }

    fun utcDayKey(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(nowMs))
    }

    fun formatCompact(value: Long): String {
        val abs = if (value < 0) -value else value
        val sign = if (value < 0) "-" else ""
        return when {
            abs >= 1_000_000_000_000L -> String.format(Locale.US, "%s%.2fT", sign, abs / 1_000_000_000_000.0)
            abs >= 1_000_000_000L -> String.format(Locale.US, "%s%.2fB", sign, abs / 1_000_000_000.0)
            abs >= 1_000_000L -> String.format(Locale.US, "%s%.2fM", sign, abs / 1_000_000.0)
            abs >= 10_000L -> String.format(Locale.US, "%s%.1fK", sign, abs / 1_000.0)
            abs >= 1_000L -> String.format(Locale.US, "%s%.1fK", sign, abs / 1_000.0)
            else -> "$sign$abs"
        }
    }

    fun formatCash(value: Long): String = "$${formatCompact(value)}"

    fun formatTimer(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    val AVATAR_PALETTES = listOf(
        0xFF00E5FF.toInt() to "Neon Cyan",
        0xFFFF2E93.toInt() to "Viral Pink",
        0xFF00E676.toInt() to "Cash Green",
        0xFFFFD600.toInt() to "Trophy Gold",
        0xFF8C52FF.toInt() to "Galaxy Purple",
        0xFFFF5252.toInt() to "Red Diamond"
    )
}
