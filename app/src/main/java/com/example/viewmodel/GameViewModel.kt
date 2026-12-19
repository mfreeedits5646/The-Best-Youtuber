package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.model.Announcement
import com.example.model.AnnouncementKind
import com.example.model.CreatorProfile
import com.example.model.DailyQuestDef
import com.example.model.FloatingPopup
import com.example.model.GameConfig
import com.example.model.PopupColor
import com.example.model.SponsorChallengeState
import com.example.model.StoryQuestDef
import com.example.model.StudioTier
import com.example.model.UiState
import com.example.model.VideoCategory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

class GameViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _profile = MutableStateFlow<CreatorProfile?>(null)
    val profile: StateFlow<CreatorProfile?> = _profile.asStateFlow()

    private val _loadState = MutableStateFlow<UiState<CreatorProfile>>(UiState.Loading)
    val loadState: StateFlow<UiState<CreatorProfile>> = _loadState.asStateFlow()

    private val _trendingTopic = MutableStateFlow(GameConfig.currentTrendingTopic())
    val trendingTopic: StateFlow<Pair<VideoCategory, Int>> = _trendingTopic.asStateFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _popups = MutableStateFlow<List<FloatingPopup>>(emptyList())
    val popups: StateFlow<List<FloatingPopup>> = _popups.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _pulseTimestampMs = MutableStateFlow(0L)
    val pulseTimestampMs: StateFlow<Long> = _pulseTimestampMs.asStateFlow()

    private val _sponsorChallenge = MutableStateFlow(SponsorChallengeState())
    val sponsorChallenge: StateFlow<SponsorChallengeState> = _sponsorChallenge.asStateFlow()

    private val _visitingStudio = MutableStateFlow<CreatorProfile?>(null)
    val visitingStudio: StateFlow<CreatorProfile?> = _visitingStudio.asStateFlow()

    private val _visitingLiked = MutableStateFlow(false)
    val visitingLiked: StateFlow<Boolean> = _visitingLiked.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val popupIdGen = AtomicLong(1L)
    private var isDirty = false
    private var lastCloudSaveMs = 0L
    private var crownAnnouncementSent = false

    val topSubscribers: StateFlow<UiState<List<CreatorProfile>>> =
        repository.observeTopSubscribers()
            .map<List<CreatorProfile>, UiState<List<CreatorProfile>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing top subscribers", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load leaderboard"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val topCash: StateFlow<UiState<List<CreatorProfile>>> =
        repository.observeTopCash()
            .map<List<CreatorProfile>, UiState<List<CreatorProfile>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing top cash", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load cash leaderboard"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val announcements: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements()
            .map<List<Announcement>, UiState<List<Announcement>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing announcements", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load announcements"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        initializeProfile()
        startGameLoop()
    }

    fun initializeProfile() {
        viewModelScope.launch {
            _loadState.value = UiState.Loading
            val result = repository.getOrCreateProfile(currentUserId, initialDisplayName)
            result.onSuccess { loaded ->
                val checked = ensureDailyReset(loaded)
                crownAnnouncementSent = checked.diamondCrownUnlocked
                _profile.value = checked
                _loadState.value = UiState.Success(checked)
                if (checked != loaded) {
                    saveNow(checked)
                }
            }.onFailure { err ->
                _loadState.value = UiState.Error(err.localizedMessage ?: "Failed to load creator studio")
            }
        }
    }

    private fun ensureDailyReset(p: CreatorProfile): CreatorProfile {
        val today = GameConfig.utcDayKey()
        return if (p.dailyKey != today) {
            p.copy(
                dailyKey = today,
                dailyGamingUploads = 0,
                dailyCashEarned = 0L,
                dailyStudiosLiked = 0,
                dailyClaimed = emptyList()
            )
        } else p
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                _nowMs.value = now
                _trendingTopic.value = GameConfig.currentTrendingTopic(now)

                // Sponsor challenge countdown
                val sc = _sponsorChallenge.value
                if (sc.active && !sc.completed) {
                    val nextSec = sc.remainingSeconds - 1
                    if (nextSec <= 0) {
                        _sponsorChallenge.value = SponsorChallengeState(active = false, completed = false)
                        showToast("Brand Deal timer expired — try again!")
                    } else {
                        _sponsorChallenge.value = sc.copy(remainingSeconds = nextSec)
                    }
                }

                // Idle automation tick (Auto-Record, Auto-Edit, AI Video Editors)
                val current = _profile.value
                if (current != null) {
                    var updated = ensureDailyReset(current)
                    var changed = (updated != current)

                    if (updated.autoRecordUnlocked && updated.autoRecordOn) {
                        val gained = GameConfig.viewsPerRecordTap(updated, now)
                        updated = updated.copy(
                            pendingViews = (updated.pendingViews + gained).coerceAtMost(10_000_000_000_000L),
                            lifetimeViews = (updated.lifetimeViews + gained).coerceAtMost(100_000_000_000_000L)
                        )
                        recordSponsorViews(gained)
                        changed = true
                    }

                    // Passive AI Video Editors generate & auto-upload clips!
                    if (updated.aiEditors > 0) {
                        val passiveViews = (GameConfig.viewsPerRecordTap(updated, now) * updated.aiEditors * 0.65).toLong().coerceAtLeast(10L)
                        val (subs, cash) = GameConfig.calculateUploadRewards(updated, passiveViews)
                        updated = updated.copy(
                            lifetimeViews = (updated.lifetimeViews + passiveViews).coerceAtMost(100_000_000_000_000L),
                            subscribers = (updated.subscribers + subs).coerceAtMost(100_000_000_000L),
                            cash = (updated.cash + cash).coerceAtMost(100_000_000_000_000L),
                            dailyCashEarned = (updated.dailyCashEarned + cash).coerceAtMost(100_000_000_000_000L)
                        )
                        recordSponsorViews(passiveViews)
                        changed = true
                    }

                    if (updated.autoEditUnlocked && updated.autoEditOn && updated.pendingViews > 0L) {
                        updated = applyUpload(updated)
                        changed = true
                    }

                    if (changed) {
                        updated = checkOneBillionMilestone(updated)
                        _profile.value = updated
                        isDirty = true
                    }

                    if (isDirty && now - lastCloudSaveMs >= 5000L) {
                        saveNow(updated)
                    }
                }
            }
        }
    }

    fun onRecordTap() {
        val current = _profile.value ?: return
        val now = System.currentTimeMillis()
        val gained = GameConfig.viewsPerRecordTap(current, now)
        val (trending, _) = _trendingTopic.value
        val isTrendingHit = current.categoryEnum == trending
        val updated = current.copy(
            pendingViews = (current.pendingViews + gained).coerceAtMost(10_000_000_000_000L),
            lifetimeViews = (current.lifetimeViews + gained).coerceAtMost(100_000_000_000_000L)
        )
        _profile.value = updated
        _pulseTimestampMs.value = now
        isDirty = true
        recordSponsorViews(gained)
        spawnPopup(
            text = if (isTrendingHit) "+${GameConfig.formatCompact(gained)} 3x" else "+${GameConfig.formatCompact(gained)}",
            colorType = if (isTrendingHit) PopupColor.VIRAL else PopupColor.VIEWS
        )
    }

    fun onEditAndUploadTap() {
        val current = _profile.value ?: return
        if (current.pendingViews <= 0L) {
            showToast("Record clips first to get views!")
            return
        }
        val viewsToProcess = current.pendingViews
        val (subs, cash) = GameConfig.calculateUploadRewards(current, viewsToProcess)
        val updated = checkOneBillionMilestone(applyUpload(current))
        _profile.value = updated
        _pulseTimestampMs.value = System.currentTimeMillis()
        spawnPopup("+${GameConfig.formatCompact(subs)} Subs", PopupColor.SUBS)
        spawnPopup("+${GameConfig.formatCash(cash)}", PopupColor.CASH)
        saveNow(updated)
    }

    private fun applyUpload(p: CreatorProfile): CreatorProfile {
        val views = p.pendingViews.coerceAtLeast(0L)
        if (views == 0L) return p
        val (subs, cash) = GameConfig.calculateUploadRewards(p, views)
        val gamingInc = if (p.categoryEnum == VideoCategory.GAMING) 1 else 0
        return p.copy(
            pendingViews = 0L,
            subscribers = (p.subscribers + subs).coerceAtMost(100_000_000_000L),
            cash = (p.cash + cash).coerceAtMost(100_000_000_000_000L),
            totalUploads = (p.totalUploads + 1L).coerceAtMost(10_000_000L),
            uploadStreak = (p.uploadStreak + 1L).coerceAtMost(10_000_000L),
            highestSingleVideoViews = maxOf(p.highestSingleVideoViews, views),
            dailyGamingUploads = (p.dailyGamingUploads + gamingInc).coerceAtMost(100_000),
            dailyCashEarned = (p.dailyCashEarned + cash).coerceAtMost(100_000_000_000_000L)
        )
    }

    private fun recordSponsorViews(views: Long) {
        val sc = _sponsorChallenge.value
        if (!sc.active || sc.completed) return
        val total = sc.viewsEarned + views
        if (total >= sc.targetViews) {
            _sponsorChallenge.value = sc.copy(viewsEarned = sc.targetViews, completed = true, active = false)
            showToast("Brand Deal complete! Claim $5M Cash in Quests!")
        } else {
            _sponsorChallenge.value = sc.copy(viewsEarned = total)
        }
    }

    fun startSponsorChallenge() {
        val p = _profile.value ?: return
        if ("mega_brand_deal" in p.claimedQuests) {
            showToast("Brand Deal already claimed!")
            return
        }
        _sponsorChallenge.value = SponsorChallengeState(
            active = true,
            viewsEarned = 0L,
            targetViews = GameConfig.SPONSOR_CHALLENGE_TARGET_VIEWS,
            remainingSeconds = GameConfig.SPONSOR_CHALLENGE_DURATION_SEC,
            completed = false
        )
        showToast("Brand Deal LIVE: Record 500K views in 2:00!")
    }

    fun selectCategory(category: VideoCategory) {
        val p = _profile.value ?: return
        val updated = p.copy(selectedCategory = category.name)
        _profile.value = updated
        saveNow(updated)
    }

    fun toggleAutoRecord() {
        val p = _profile.value ?: return
        if (!p.autoRecordUnlocked) {
            if (p.cash < GameConfig.AUTO_RECORD_UNLOCK_COST) {
                showToast("Need ${GameConfig.formatCash(GameConfig.AUTO_RECORD_UNLOCK_COST)} to unlock Auto-Record")
                return
            }
            val updated = p.copy(
                cash = p.cash - GameConfig.AUTO_RECORD_UNLOCK_COST,
                autoRecordUnlocked = true,
                autoRecordOn = true
            )
            _profile.value = updated
            showToast("Auto-Record unlocked & enabled!")
            saveNow(updated)
        } else {
            val updated = p.copy(autoRecordOn = !p.autoRecordOn)
            _profile.value = updated
            saveNow(updated)
        }
    }

    fun toggleAutoEdit() {
        val p = _profile.value ?: return
        if (!p.autoEditUnlocked) {
            showToast("Complete 'Consistency' quest (10 uploads) to unlock Auto-Editor Bot!")
            return
        }
        val updated = p.copy(autoEditOn = !p.autoEditOn)
        _profile.value = updated
        saveNow(updated)
    }

    fun upgradeCamera() {
        val p = _profile.value ?: return
        val next = GameConfig.CAMERA_LEVELS.firstOrNull { it.level == p.cameraLevel + 1 } ?: return
        if (p.cash < next.cost) { showToast("Need ${GameConfig.formatCash(next.cost)}"); return }
        val updated = p.copy(cash = p.cash - next.cost, cameraLevel = next.level)
        _profile.value = updated
        showToast("Camera upgraded to ${next.name}!")
        saveNow(updated)
    }

    fun upgradeMic() {
        val p = _profile.value ?: return
        val next = GameConfig.MIC_LEVELS.firstOrNull { it.level == p.micLevel + 1 } ?: return
        if (p.cash < next.cost) { showToast("Need ${GameConfig.formatCash(next.cost)}"); return }
        val updated = p.copy(cash = p.cash - next.cost, micLevel = next.level)
        _profile.value = updated
        showToast("Mic upgraded to ${next.name}!")
        saveNow(updated)
    }

    fun upgradePc() {
        val p = _profile.value ?: return
        val next = GameConfig.PC_LEVELS.firstOrNull { it.level == p.pcLevel + 1 } ?: return
        if (p.cash < next.cost) { showToast("Need ${GameConfig.formatCash(next.cost)}"); return }
        val updated = p.copy(cash = p.cash - next.cost, pcLevel = next.level)
        _profile.value = updated
        showToast("PC upgraded to ${next.name}!")
        saveNow(updated)
    }

    fun upgradeLighting() {
        val p = _profile.value ?: return
        val next = GameConfig.LIGHTING_LEVELS.firstOrNull { it.level == p.lightingLevel + 1 } ?: return
        if (p.cash < next.cost) { showToast("Need ${GameConfig.formatCash(next.cost)}"); return }
        val updated = p.copy(cash = p.cash - next.cost, lightingLevel = next.level)
        _profile.value = updated
        showToast("Lighting upgraded to ${next.name}!")
        saveNow(updated)
    }

    fun buyStudioTier(tier: StudioTier) {
        val p = _profile.value ?: return
        if (p.studioTier >= tier.tierIndex) return
        if (p.cash < tier.unlockCost) { showToast("Need ${GameConfig.formatCash(tier.unlockCost)}"); return }
        val updated = p.copy(cash = p.cash - tier.unlockCost, studioTier = tier.tierIndex)
        _profile.value = updated
        _pulseTimestampMs.value = System.currentTimeMillis()
        showToast("Moved into ${tier.displayName}!")
        saveNow(updated)
    }

    fun hireAiEditor() {
        val p = _profile.value ?: return
        if (p.aiEditors >= 10) return
        val cost = GameConfig.aiEditorCost(p.aiEditors)
        if (p.cash < cost) { showToast("Need ${GameConfig.formatCash(cost)}"); return }
        val updated = p.copy(cash = p.cash - cost, aiEditors = p.aiEditors + 1)
        _profile.value = updated
        showToast("Hired AI Video Editor #${updated.aiEditors}!")
        saveNow(updated)
    }

    fun triggerGlobalTrendingEvent() {
        val p = _profile.value ?: return
        if (p.cash < GameConfig.TRENDING_EVENT_COST) {
            showToast("Need ${GameConfig.formatCash(GameConfig.TRENDING_EVENT_COST)} for Trending #1 event")
            return
        }
        val untilMs = System.currentTimeMillis() + GameConfig.TRENDING_EVENT_DURATION_MS
        val updated = p.copy(
            cash = p.cash - GameConfig.TRENDING_EVENT_COST,
            trendingEventUntilMs = untilMs
        )
        _profile.value = updated
        showToast("TRENDING #1 LIVE! 2.5x Views boost!")
        saveNow(updated)
        viewModelScope.launch {
            repository.publishAnnouncement(updated.creatorName, AnnouncementKind.TRENDING_1, updated.subscribers)
        }
    }

    fun performRebirth() {
        val p = _profile.value ?: return
        val reqSubs = GameConfig.rebirthRequiredSubs(p.rebirthCount)
        if (p.subscribers < reqSubs) {
            showToast("Need ${GameConfig.formatCompact(reqSubs)} Subs to Expand Network")
            return
        }
        val updated = p.copy(
            rebirthCount = (p.rebirthCount + 1).coerceAtMost(1000),
            pendingViews = 0L,
            cash = p.cash + 500L * (p.rebirthCount + 1),
            cameraLevel = 1,
            micLevel = 0,
            pcLevel = 1,
            lightingLevel = 0
        )
        _profile.value = updated
        _pulseTimestampMs.value = System.currentTimeMillis()
        showToast("Network Expanded! Permanent +75% Sub Multiplier!")
        saveNow(updated)
        viewModelScope.launch {
            repository.publishAnnouncement(updated.creatorName, AnnouncementKind.REBIRTH, updated.subscribers)
        }
    }

    fun claimStoryQuest(quest: StoryQuestDef) {
        val p = _profile.value ?: return
        if (quest.id in p.claimedQuests) return
        val prog = quest.progressOf(p, _sponsorChallenge.value.completed)
        if (prog < quest.targetValue) {
            showToast("Keep grinding to finish ${quest.title}!")
            return
        }
        val now = System.currentTimeMillis()
        var updated = p.copy(
            claimedQuests = (p.claimedQuests + quest.id).take(40),
            cash = (p.cash + quest.cashReward).coerceAtMost(100_000_000_000_000L),
            subscribers = (p.subscribers + quest.subsReward).coerceAtMost(100_000_000_000L),
            autoEditUnlocked = p.autoEditUnlocked || quest.unlocksAutoEditor,
            autoEditOn = p.autoEditOn || quest.unlocksAutoEditor,
            viralBoostUntilMs = if (quest.viralBoostMinutes > 0) {
                maxOf(p.viralBoostUntilMs, now) + quest.viralBoostMinutes * 60_000L
            } else p.viralBoostUntilMs,
            diamondCrownUnlocked = p.diamondCrownUnlocked || quest.unlocksCrown
        )
        updated = checkOneBillionMilestone(updated)
        _profile.value = updated
        spawnPopup(quest.rewardLabel, PopupColor.VIRAL)
        showToast("Claimed: ${quest.title}!")
        saveNow(updated)
    }

    fun claimDailyQuest(quest: DailyQuestDef) {
        val p = _profile.value ?: return
        if (quest.id in p.dailyClaimed) return
        if (quest.progressOf(p) < quest.targetValue) return
        val updated = checkOneBillionMilestone(
            p.copy(
                dailyClaimed = (p.dailyClaimed + quest.id).take(10),
                cash = (p.cash + quest.cashReward).coerceAtMost(100_000_000_000_000L),
                subscribers = (p.subscribers + quest.subsReward).coerceAtMost(100_000_000_000L)
            )
        )
        _profile.value = updated
        spawnPopup(quest.rewardLabel, PopupColor.CASH)
        showToast("Daily reward claimed!")
        saveNow(updated)
    }

    fun visitCreatorStudio(target: CreatorProfile) {
        if (target.userId == currentUserId) {
            showToast("That's already your studio!")
            return
        }
        _visitingStudio.value = target
        _visitingLiked.value = false
        viewModelScope.launch {
            repository.hasLikedStudio(target.userId)
                .onSuccess { liked -> _visitingLiked.value = liked }
        }
    }

    fun closeVisitedStudio() {
        _visitingStudio.value = null
        _visitingLiked.value = false
    }

    fun likeVisitedStudio() {
        val target = _visitingStudio.value ?: return
        val p = _profile.value ?: return
        if (_visitingLiked.value) {
            showToast("You already liked this studio!")
            return
        }
        viewModelScope.launch {
            repository.likeStudioAtomically(target.userId)
                .onSuccess {
                    _visitingLiked.value = true
                    _visitingStudio.value = target.copy(likesReceived = target.likesReceived + 1L)
                    val updated = p.copy(dailyStudiosLiked = (p.dailyStudiosLiked + 1).coerceAtMost(100_000))
                    _profile.value = updated
                    saveNow(updated)
                    showToast("Liked ${target.creatorName}'s studio!")
                }
                .onFailure {
                    showToast("Could not like studio right now.")
                }
        }
    }

    fun recordCollabAtVisitedStudio() {
        val target = _visitingStudio.value ?: return
        val p = _profile.value ?: return
        val bonusViews = (GameConfig.viewsPerRecordTap(p) * 18L).coerceAtLeast(250L)
        viewModelScope.launch {
            repository.recordCollab(p.creatorName, target.userId, target.creatorName, bonusViews)
                .onSuccess {
                    val updated = p.copy(
                        collabCount = (p.collabCount + 1).coerceAtMost(100_000),
                        pendingViews = (p.pendingViews + bonusViews).coerceAtMost(10_000_000_000_000L),
                        lifetimeViews = (p.lifetimeViews + bonusViews).coerceAtMost(100_000_000_000_000L)
                    )
                    _profile.value = updated
                    _pulseTimestampMs.value = System.currentTimeMillis()
                    saveNow(updated)
                    spawnPopup("COLLAB +${GameConfig.formatCompact(bonusViews)}", PopupColor.VIRAL)
                    showToast("Collab recorded with ${target.creatorName}!")
                }
                .onFailure {
                    showToast("Collab failed — try again!")
                }
        }
    }

    fun updateProfileCustomization(newName: String, avatarColorIndex: Int) {
        val p = _profile.value ?: return
        val sanitized = newName
            .replace(Regex("[^a-zA-Z0-9 _-]"), "")
            .trim()
            .ifBlank { p.creatorName }
            .take(30)
        val updated = p.copy(
            creatorName = sanitized,
            avatarColorIndex = avatarColorIndex.coerceIn(0, 5)
        )
        _profile.value = updated
        showToast("Studio profile saved!")
        saveNow(updated)
    }

    fun nextStoryQuest(p: CreatorProfile): StoryQuestDef? =
        GameConfig.STORY_QUESTS.firstOrNull { it.id !in p.claimedQuests }

    fun flushSaveBeforeSignOut() {
        val p = _profile.value ?: return
        if (isDirty) {
            saveNow(p)
        }
    }

    private fun checkOneBillionMilestone(p: CreatorProfile): CreatorProfile {
        if (p.subscribers >= GameConfig.ONE_BILLION && !p.diamondCrownUnlocked) {
            val crowned = p.copy(diamondCrownUnlocked = true)
            if (!crownAnnouncementSent) {
                crownAnnouncementSent = true
                showToast("1 BILLION SUBS! Diamond Crown unlocked!")
                viewModelScope.launch {
                    repository.publishAnnouncement(
                        crowned.creatorName,
                        AnnouncementKind.DIAMOND_CROWN_1B,
                        crowned.subscribers
                    )
                }
            }
            return crowned
        }
        return p
    }

    private fun saveNow(profileToSave: CreatorProfile) {
        isDirty = false
        lastCloudSaveMs = System.currentTimeMillis()
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveProfile(profileToSave)
                .onFailure {
                    isDirty = true
                }
            _isSaving.value = false
        }
    }

    private fun spawnPopup(text: String, colorType: PopupColor) {
        val id = popupIdGen.incrementAndGet()
        val xFrac = 0.22f + Random.nextFloat() * 0.56f
        val popup = FloatingPopup(id, text, colorType, xFrac)
        _popups.update { (it + popup).takeLast(6) }
        viewModelScope.launch {
            delay(1150L)
            _popups.update { list -> list.filterNot { it.id == id } }
        }
    }

    fun showToast(msg: String) {
        _statusToast.value = msg
        viewModelScope.launch {
            delay(2600L)
            if (_statusToast.value == msg) _statusToast.value = null
        }
    }

    private companion object {
        const val TAG = "GameVM"
    }
}
