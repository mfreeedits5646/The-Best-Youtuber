package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class VideoCategory(val label: String, val shortLabel: String) {
    GAMING("Gaming", "Game"),
    VLOGS("Vlogs", "Vlog"),
    CHALLENGES("Challenges", "Dare"),
    TECH("Tech", "Tech");

    companion object {
        fun fromRaw(raw: String?): VideoCategory =
            entries.firstOrNull { it.name == raw } ?: GAMING
    }
}

enum class StudioTier(val tierIndex: Int, val displayName: String, val unlockCost: Long, val viewMultiplier: Double) {
    BEDROOM(0, "Tiny Bedroom", 0L, 1.0),
    GARAGE(1, "Garage Studio", 3_500L, 3.0),
    PRO_LOFT(2, "Pro Creator Loft", 180_000L, 10.0),
    MEGA_MANSION(3, "Mega Mansion & Jet", 50_000_000L, 35.0);

    companion object {
        fun fromIndex(index: Int): StudioTier =
            entries.firstOrNull { it.tierIndex == index } ?: BEDROOM
    }
}

enum class PlayButtonTier(
    val id: String,
    val title: String,
    val requiredSubs: Long
) {
    SILVER("silver", "Silver Play Button", 100_000L),
    GOLD("gold", "Gold Play Button", 1_000_000L),
    DIAMOND("diamond", "Diamond Play Button", 10_000_000L),
    RED_DIAMOND("red_diamond", "Red Diamond Button", 100_000_000L),
    GALAXY("galaxy", "Galaxy Play Button", 1_000_000_000L)
}

enum class AnnouncementKind(val label: String) {
    TRENDING_1("TRENDING #1"),
    DIAMOND_CROWN_1B("1B DIAMOND CROWN"),
    REBIRTH("NETWORK EXPANSION");

    companion object {
        fun fromRaw(raw: String?): AnnouncementKind =
            entries.firstOrNull { it.name == raw } ?: TRENDING_1
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class CreatorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorName: String = "NewCreator",
    val subscribers: Long = 0L,
    val cash: Long = 0L,
    val lifetimeViews: Long = 0L,
    val pendingViews: Long = 0L,
    val totalUploads: Long = 0L,
    val uploadStreak: Long = 0L,
    val highestSingleVideoViews: Long = 0L,
    val studioTier: Int = 0,
    val cameraLevel: Int = 1,
    val micLevel: Int = 0,
    val pcLevel: Int = 1,
    val lightingLevel: Int = 0,
    val aiEditors: Int = 0,
    val autoRecordUnlocked: Boolean = false,
    val autoEditUnlocked: Boolean = false,
    val autoRecordOn: Boolean = false,
    val autoEditOn: Boolean = false,
    val rebirthCount: Int = 0,
    val collabCount: Int = 0,
    val likesReceived: Long = 0L,
    val claimedQuests: List<String> = emptyList(),
    val dailyKey: String = "2026-12-19",
    val dailyGamingUploads: Int = 0,
    val dailyCashEarned: Long = 0L,
    val dailyStudiosLiked: Int = 0,
    val dailyClaimed: List<String> = emptyList(),
    val selectedCategory: String = VideoCategory.GAMING.name,
    val viralBoostUntilMs: Long = 0L,
    val trendingEventUntilMs: Long = 0L,
    val diamondCrownUnlocked: Boolean = false,
    val avatarColorIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: VideoCategory get() = VideoCategory.fromRaw(selectedCategory)
    val studioEnum: StudioTier get() = StudioTier.fromIndex(studioTier)

    fun unlockedPlayButtons(): List<PlayButtonTier> =
        PlayButtonTier.entries.filter { subscribers >= it.requiredSubs }

    /**
     * Exact creation payload aligned 1:1 with firestore.rules profileRequiredKeys().
     * Never includes @DocumentId "id".
     */
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "creatorName" to creatorName.trim().ifBlank { "NewCreator" }.take(30),
        "subscribers" to subscribers.coerceIn(0L, 100_000_000_000L),
        "cash" to cash.coerceIn(0L, 100_000_000_000_000L),
        "lifetimeViews" to lifetimeViews.coerceIn(0L, 100_000_000_000_000L),
        "pendingViews" to pendingViews.coerceIn(0L, 10_000_000_000_000L),
        "totalUploads" to totalUploads.coerceIn(0L, 10_000_000L),
        "uploadStreak" to uploadStreak.coerceIn(0L, 10_000_000L),
        "highestSingleVideoViews" to highestSingleVideoViews.coerceIn(0L, 10_000_000_000_000L),
        "studioTier" to studioTier.coerceIn(0, 3),
        "cameraLevel" to cameraLevel.coerceIn(1, 5),
        "micLevel" to micLevel.coerceIn(0, 5),
        "pcLevel" to pcLevel.coerceIn(1, 5),
        "lightingLevel" to lightingLevel.coerceIn(0, 5),
        "aiEditors" to aiEditors.coerceIn(0, 10),
        "autoRecordUnlocked" to autoRecordUnlocked,
        "autoEditUnlocked" to autoEditUnlocked,
        "autoRecordOn" to autoRecordOn,
        "autoEditOn" to autoEditOn,
        "rebirthCount" to rebirthCount.coerceIn(0, 1000),
        "collabCount" to collabCount.coerceIn(0, 100_000),
        "likesReceived" to 0L,
        "claimedQuests" to claimedQuests.take(40),
        "dailyKey" to dailyKey.ifBlank { "2026-12-19" }.take(20),
        "dailyGamingUploads" to dailyGamingUploads.coerceIn(0, 100_000),
        "dailyCashEarned" to dailyCashEarned.coerceIn(0L, 100_000_000_000_000L),
        "dailyStudiosLiked" to dailyStudiosLiked.coerceIn(0, 100_000),
        "dailyClaimed" to dailyClaimed.take(10),
        "selectedCategory" to VideoCategory.fromRaw(selectedCategory).name,
        "viralBoostUntilMs" to viralBoostUntilMs.coerceIn(0L, 9_999_999_999_999L),
        "trendingEventUntilMs" to trendingEventUntilMs.coerceIn(0L, 9_999_999_999_999L),
        "diamondCrownUnlocked" to diamondCrownUnlocked,
        "avatarColorIndex" to avatarColorIndex.coerceIn(0, 5),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    /**
     * Partial owner update map aligned 1:1 with firestore.rules profileOwnerMutableKeys().
     * Preserves immutable userId, createdAt, and server-atomic likesReceived.
     */
    fun toOwnerUpdateMap(): Map<String, Any> = mapOf(
        "creatorName" to creatorName.trim().ifBlank { "NewCreator" }.take(30),
        "subscribers" to subscribers.coerceIn(0L, 100_000_000_000L),
        "cash" to cash.coerceIn(0L, 100_000_000_000_000L),
        "lifetimeViews" to lifetimeViews.coerceIn(0L, 100_000_000_000_000L),
        "pendingViews" to pendingViews.coerceIn(0L, 10_000_000_000_000L),
        "totalUploads" to totalUploads.coerceIn(0L, 10_000_000L),
        "uploadStreak" to uploadStreak.coerceIn(0L, 10_000_000L),
        "highestSingleVideoViews" to highestSingleVideoViews.coerceIn(0L, 10_000_000_000_000L),
        "studioTier" to studioTier.coerceIn(0, 3),
        "cameraLevel" to cameraLevel.coerceIn(1, 5),
        "micLevel" to micLevel.coerceIn(0, 5),
        "pcLevel" to pcLevel.coerceIn(1, 5),
        "lightingLevel" to lightingLevel.coerceIn(0, 5),
        "aiEditors" to aiEditors.coerceIn(0, 10),
        "autoRecordUnlocked" to autoRecordUnlocked,
        "autoEditUnlocked" to autoEditUnlocked,
        "autoRecordOn" to autoRecordOn,
        "autoEditOn" to autoEditOn,
        "rebirthCount" to rebirthCount.coerceIn(0, 1000),
        "collabCount" to collabCount.coerceIn(0, 100_000),
        "claimedQuests" to claimedQuests.take(40),
        "dailyKey" to dailyKey.ifBlank { "2026-12-19" }.take(20),
        "dailyGamingUploads" to dailyGamingUploads.coerceIn(0, 100_000),
        "dailyCashEarned" to dailyCashEarned.coerceIn(0L, 100_000_000_000_000L),
        "dailyStudiosLiked" to dailyStudiosLiked.coerceIn(0, 100_000),
        "dailyClaimed" to dailyClaimed.take(10),
        "selectedCategory" to VideoCategory.fromRaw(selectedCategory).name,
        "viralBoostUntilMs" to viralBoostUntilMs.coerceIn(0L, 9_999_999_999_999L),
        "trendingEventUntilMs" to trendingEventUntilMs.coerceIn(0L, 9_999_999_999_999L),
        "diamondCrownUnlocked" to diamondCrownUnlocked,
        "avatarColorIndex" to avatarColorIndex.coerceIn(0, 5),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CollabEvent(
    @DocumentId val id: String = "",
    val guestUserId: String = "",
    val guestName: String = "",
    val hostUserId: String = "",
    val hostName: String = "",
    val viewsBonus: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorName: String = "",
    val kind: String = AnnouncementKind.TRENDING_1.name,
    val subscribers: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val kindEnum: AnnouncementKind get() = AnnouncementKind.fromRaw(kind)
}

data class FloatingPopup(
    val id: Long,
    val text: String,
    val colorType: PopupColor,
    val xFraction: Float
)

enum class PopupColor { VIEWS, SUBS, CASH, VIRAL }

data class SponsorChallengeState(
    val active: Boolean = false,
    val viewsEarned: Long = 0L,
    val targetViews: Long = 500_000L,
    val remainingSeconds: Int = 0,
    val completed: Boolean = false
)
