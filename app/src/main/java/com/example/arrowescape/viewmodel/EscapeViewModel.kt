package com.example.arrowescape.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.arrowescape.audio.AudioEngine
import com.example.arrowescape.audio.BgmTrack
import com.example.arrowescape.audio.HapticsHelper
import com.example.arrowescape.data.EscapeAudioSettings
import com.example.arrowescape.data.EscapeLevelRecord
import com.example.arrowescape.data.ProgressStorage
import com.example.arrowescape.data.SavedEscapeProgress
import com.example.arrowescape.engine.ArrowAnimState
import com.example.arrowescape.engine.ArrowStatus
import com.example.arrowescape.engine.BackgroundPreset
import com.example.arrowescape.engine.DottedTrailPoint
import com.example.arrowescape.engine.EscapeCheckResult
import com.example.arrowescape.engine.EscapeParticle
import com.example.arrowescape.engine.GeneratedSnakeLevel
import com.example.arrowescape.engine.GridPt
import com.example.arrowescape.engine.LevelCatalog
import com.example.arrowescape.engine.LevelMilestone
import com.example.arrowescape.engine.LevelSpec
import com.example.arrowescape.engine.PraiseBannerEvent
import com.example.arrowescape.engine.PraiseTier
import com.example.arrowescape.engine.SnakeGenerator
import com.example.arrowescape.engine.SnakePhysics
import com.example.arrowescape.engine.WindingArrow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

enum class AppScreen {
    SPLASH,
    MENU,
    LEVEL_SELECT,
    ACHIEVEMENTS,
    STATISTICS,
    GAMEPLAY,
    SETTINGS,
}

enum class GameOverlay {
    NONE,
    PAUSED,
    GAME_OVER,
    LEVEL_COMPLETE,
}

data class CompletionSummary(
    val levelNumber: Int,
    val title: String,
    val isDailyChallenge: Boolean,
    val heartsLeft: Int,
    val mistakes: Int,
    val stars: Int,
    val elapsedSec: Int,
    val arrowsTotal: Int,
    val bestStreak: Int,
    val coinsEarned: Int,
    val hintsEarned: Int,
    val newMilestones: List<LevelMilestone>,
    val isNewBest: Boolean,
    val hasNextLevel: Boolean,
)

data class EscapeUiState(
    val screen: AppScreen = AppScreen.SPLASH,
    val overlay: GameOverlay = GameOverlay.NONE,
    val isLoading: Boolean = false,
    val progress: SavedEscapeProgress = SavedEscapeProgress(),
    val todayDayKey: Int = EscapeViewModel.currentDayKey(),

    val spec: LevelSpec = LevelCatalog.getSpec(1),
    val cols: Int = 11,
    val rows: Int = 13,
    val maskCells: Set<GridPt> = emptySet(),
    val arrows: List<WindingArrow> = emptyList(),
    val animStates: Map<Int, ArrowAnimState> = emptyMap(),

    val hearts: Int = 3,
    val mistakesInLevel: Int = 0,
    val totalArrows: Int = 0,
    val escapedArrows: Int = 0,
    val streak: Int = 0,
    val bestStreakInLevel: Int = 0,
    val elapsedSecFloat: Float = 0f,
    val hintArrowId: Int? = null,
    val selectedArrowId: Int? = null,
    val blockedClueText: String? = null,
    val dottedTrails: List<DottedTrailPoint> = emptyList(),
    val particles: List<EscapeParticle> = emptyList(),
    val praiseEvent: PraiseBannerEvent? = null,
    val confettiBurstId: Long = 0L,
    val heartPulseSeq: Int = 0,
    val boardClockSec: Float = 0f,
    val customBgVersion: Int = 0,
    val customBgIsDark: Boolean = false,
    val completion: CompletionSummary? = null,
) {
    val arrowsRemaining: Int get() = (totalArrows - escapedArrows).coerceAtLeast(0)
    val progressFraction: Float
        get() = if (totalArrows <= 0) 0f else (escapedArrows.toFloat() / totalArrows).coerceIn(0f, 1f)
    val elapsedSec: Int get() = elapsedSecFloat.toInt()
    val dailyCompletedToday: Boolean get() = progress.lastDailyCompletedDay == todayDayKey
    val effectiveBgIsDark: Boolean
        get() = when (progress.settings.backgroundPreset) {
            BackgroundPreset.CUSTOM_IMAGE -> customBgIsDark
            else -> progress.settings.backgroundPreset.isDark
        }
}

class EscapeViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val storage = ProgressStorage(application)
    private val audio = AudioEngine()
    private val haptics = HapticsHelper(application)
    private val rng = Random(2026L)

    private val _uiState = MutableStateFlow(EscapeUiState())
    val uiState: StateFlow<EscapeUiState> = _uiState.asStateFlow()

    private var activeArrows = LinkedHashMap<Int, WindingArrow>()
    private var occupancy = IntArray(0)
    private var animMap = HashMap<Int, ArrowAnimState>()
    private var particleList = ArrayList<EscapeParticle>()
    private var trailList = ArrayList<DottedTrailPoint>()

    private var praiseTimerSec = 0f
    private var clueTimerSec = 0f
    private var pendingCompleteSec = -1f
    private var pendingGameOverSec = -1f
    private var praiseSeq = 0L
    private var confettiSeq = 0L
    private var lastReturnScreen = AppScreen.MENU
    private var isPausedByLifecycle = false
    private var loadToken = 0
    private var lastTapArrowId = -1
    private var lastTapMs = 0L
    private var lastWholeSec = -1

    init {
        val loaded = storage.load()
        applyAudioSettings(loaded.settings)
        val initialIsDark = loaded.settings.customBgPath?.let { path ->
            runCatching { detectDarkBitmap(path) }.getOrDefault(false)
        } ?: false

        _uiState.update {
            it.copy(
                progress = loaded,
                todayDayKey = currentDayKey(),
                spec = LevelCatalog.getSpec(loaded.highestUnlockedLevel),
                customBgIsDark = initialIsDark,
            )
        }
        audio.setTrack(BgmTrack.MAIN_MENU)
        audio.startMusic()
    }

    private fun applyAudioSettings(s: EscapeAudioSettings) {
        audio.musicEnabled = s.musicEnabled
        audio.musicVolume = s.musicVolume
        audio.sfxEnabled = s.sfxEnabled
        audio.sfxVolume = s.sfxVolume
        haptics.enabled = s.vibrationEnabled
    }

    fun finishSplash() {
        if (_uiState.value.screen == AppScreen.SPLASH) {
            audio.setTrack(BgmTrack.MAIN_MENU)
            _uiState.update { it.copy(screen = AppScreen.MENU) }
        }
    }

    fun playContinue() {
        audio.playButtonClick()
        haptics.tick()
        startLevel(_uiState.value.progress.highestUnlockedLevel)
    }

    fun startDailyChallenge() {
        audio.playButtonClick()
        haptics.tick()
        val dayKey = currentDayKey()
        _uiState.update { it.copy(todayDayKey = dayKey) }
        startSpec(LevelCatalog.getDailySpec(dayKey))
    }

    fun openLevelSelect() {
        audio.playButtonClick()
        haptics.tick()
        audio.setTrack(BgmTrack.MAIN_MENU)
        _uiState.update { it.copy(screen = AppScreen.LEVEL_SELECT, overlay = GameOverlay.NONE) }
    }

    fun openAchievements() {
        audio.playButtonClick()
        haptics.tick()
        val cur = _uiState.value.screen
        if (cur != AppScreen.ACHIEVEMENTS && cur != AppScreen.STATISTICS && cur != AppScreen.SETTINGS) {
            lastReturnScreen = cur
        }
        _uiState.update { it.copy(screen = AppScreen.ACHIEVEMENTS, overlay = GameOverlay.NONE) }
    }

    fun openStatistics() {
        audio.playButtonClick()
        haptics.tick()
        val cur = _uiState.value.screen
        if (cur != AppScreen.STATISTICS && cur != AppScreen.ACHIEVEMENTS && cur != AppScreen.SETTINGS) {
            lastReturnScreen = cur
        }
        _uiState.update { it.copy(screen = AppScreen.STATISTICS, overlay = GameOverlay.NONE) }
    }

    fun openSettings() {
        audio.playButtonClick()
        haptics.tick()
        val cur = _uiState.value.screen
        if (cur != AppScreen.SETTINGS) lastReturnScreen = cur
        _uiState.update { it.copy(screen = AppScreen.SETTINGS) }
    }

    fun goToMainMenu() {
        audio.playButtonClick()
        haptics.tick()
        pendingCompleteSec = -1f
        pendingGameOverSec = -1f
        audio.setTrack(BgmTrack.MAIN_MENU)
        _uiState.update {
            it.copy(
                screen = AppScreen.MENU,
                overlay = GameOverlay.NONE,
                praiseEvent = null,
                blockedClueText = null,
            )
        }
    }

    fun handleBack() {
        val st = _uiState.value
        when {
            st.screen == AppScreen.SETTINGS -> {
                audio.playButtonClick()
                _uiState.update { it.copy(screen = lastReturnScreen) }
            }
            st.screen == AppScreen.ACHIEVEMENTS || st.screen == AppScreen.STATISTICS -> goToMainMenu()
            st.screen == AppScreen.GAMEPLAY && st.overlay == GameOverlay.PAUSED -> resumeGame()
            st.screen == AppScreen.GAMEPLAY && (st.overlay == GameOverlay.GAME_OVER || st.overlay == GameOverlay.LEVEL_COMPLETE) -> {
                if (st.spec.isDailyChallenge) goToMainMenu() else openLevelSelect()
            }
            st.screen == AppScreen.GAMEPLAY -> {
                if (st.spec.isDailyChallenge) goToMainMenu() else openLevelSelect()
            }
            st.screen == AppScreen.LEVEL_SELECT -> goToMainMenu()
        }
    }

    fun pauseGame() {
        val st = _uiState.value
        if (st.screen != AppScreen.GAMEPLAY || st.overlay != GameOverlay.NONE) return
        audio.playButtonClick()
        haptics.tick()
        _uiState.update { it.copy(overlay = GameOverlay.PAUSED) }
    }

    fun resumeGame() {
        audio.playButtonClick()
        haptics.tick()
        _uiState.update { it.copy(overlay = GameOverlay.NONE) }
    }

    fun startLevel(levelNumber: Int) {
        val safe = levelNumber.coerceIn(1, LevelCatalog.TOTAL_LEVELS)
        startSpec(LevelCatalog.getSpec(safe))
    }

    private fun startSpec(spec: LevelSpec) {
        val token = ++loadToken
        pendingCompleteSec = -1f
        pendingGameOverSec = -1f
        praiseTimerSec = 0f
        clueTimerSec = 0f
        audio.setTrack(BgmTrack.GAMEPLAY)

        _uiState.update {
            it.copy(
                screen = AppScreen.GAMEPLAY,
                overlay = GameOverlay.NONE,
                isLoading = true,
                spec = spec,
                hearts = 3,
                mistakesInLevel = 0,
                hintArrowId = null,
                selectedArrowId = null,
                blockedClueText = null,
                dottedTrails = emptyList(),
                praiseEvent = null,
                completion = null,
                particles = emptyList(),
            )
        }

        viewModelScope.launch {
            val generated = withContext(Dispatchers.Default) {
                SnakeGenerator.generate(spec)
            }
            if (token != loadToken) return@launch
            applyLevel(generated)
        }
    }

    private fun applyLevel(gen: GeneratedSnakeLevel) {
        activeArrows = LinkedHashMap(gen.arrows.size)
        animMap = HashMap(gen.arrows.size)
        for (a in gen.arrows) {
            activeArrows[a.id] = a
            animMap[a.id] = ArrowAnimState(status = ArrowStatus.IDLE)
        }
        occupancy = SnakePhysics.buildOccupancy(activeArrows.values, gen.cols, gen.rows)
        particleList = ArrayList()
        trailList = ArrayList()
        pendingCompleteSec = -1f
        pendingGameOverSec = -1f
        praiseTimerSec = 0f
        clueTimerSec = 0f
        lastWholeSec = -1
        lastTapArrowId = -1
        lastTapMs = 0L

        _uiState.update {
            it.copy(
                isLoading = false,
                spec = gen.spec,
                cols = gen.cols,
                rows = gen.rows,
                maskCells = gen.maskCells,
                arrows = gen.arrows,
                animStates = animMap.toMap(),
                hearts = 3,
                mistakesInLevel = 0,
                totalArrows = gen.arrows.size,
                escapedArrows = 0,
                streak = 0,
                bestStreakInLevel = 0,
                elapsedSecFloat = 0f,
                hintArrowId = null,
                selectedArrowId = null,
                blockedClueText = null,
                dottedTrails = emptyList(),
                particles = emptyList(),
                praiseEvent = null,
                completion = null,
            )
        }
    }

    fun restartLevel() {
        audio.playButtonClick()
        haptics.tick()
        val cur = _uiState.value.spec
        if (cur.isDailyChallenge) startSpec(cur) else startLevel(cur.levelNumber)
    }

    fun nextLevel() {
        audio.playButtonClick()
        haptics.tick()
        val cur = _uiState.value.spec
        if (cur.isDailyChallenge) {
            openLevelSelect()
        } else {
            startLevel((cur.levelNumber + 1).coerceAtMost(LevelCatalog.TOTAL_LEVELS))
        }
    }

    fun onArrowPressDown(arrowId: Int) {
        val st = _uiState.value
        if (st.screen != AppScreen.GAMEPLAY || st.overlay != GameOverlay.NONE || st.isLoading) return
        val status = animMap[arrowId]?.status ?: return
        if (status == ArrowStatus.EXITING || status == ArrowStatus.ESCAPED) return
        audio.playArrowSelect()
        _uiState.update { it.copy(selectedArrowId = arrowId) }
    }

    fun onArrowPressCancel() {
        if (_uiState.value.selectedArrowId != null) {
            _uiState.update { it.copy(selectedArrowId = null) }
        }
    }

    fun onArrowTapped(arrowId: Int) {
        val st = _uiState.value
        if (st.screen != AppScreen.GAMEPLAY || st.overlay != GameOverlay.NONE || st.isLoading) return

        val nowMs = System.currentTimeMillis()
        if (arrowId == lastTapArrowId && nowMs - lastTapMs < 180L) {
            _uiState.update { it.copy(selectedArrowId = null) }
            return
        }
        lastTapArrowId = arrowId
        lastTapMs = nowMs

        val arrow = activeArrows[arrowId] ?: return
        val anim = animMap[arrowId] ?: return
        if (anim.status == ArrowStatus.EXITING || anim.status == ArrowStatus.ESCAPED) return

        when (val check = SnakePhysics.checkEscape(arrow, occupancy, st.cols, st.rows)) {
            is EscapeCheckResult.Clear -> handleClearEscape(arrow)
            is EscapeCheckResult.Blocked -> handleBlockedTap(arrow, check)
        }
    }

    private fun handleClearEscape(arrow: WindingArrow) {
        val st = _uiState.value
        for (p in arrow.cells) {
            occupancy[p.y * st.cols + p.x] = -1
        }
        activeArrows.remove(arrow.id)

        if (st.progress.settings.dottedTrailEnabled) {
            for (p in arrow.cells) {
                trailList.add(
                    DottedTrailPoint(
                        x = p.x + 0.5f,
                        y = p.y + 0.5f,
                        life = 1.45f,
                        maxLife = 1.45f,
                    )
                )
            }
            if (trailList.size > 520) {
                trailList.subList(0, trailList.size - 520).clear()
            }
        }

        val exitDist = SnakePhysics.computeExitTravelCells(arrow, st.cols, st.rows)
        animMap[arrow.id] = ArrowAnimState(
            status = ArrowStatus.EXITING,
            travelCells = 0f,
            exitDistanceCells = exitDist,
            isHinted = false,
        )

        val newEscaped = st.escapedArrows + 1
        val newStreak = st.streak + 1
        val newBestStreak = maxOf(st.bestStreakInLevel, newStreak)

        audio.playSnakeMove()
        audio.playArrowEscape(newStreak)
        haptics.tick()
        spawnEscapeSparks(arrow.head.x + 0.5f, arrow.head.y + 0.5f, arrow.dir.dx.toFloat(), arrow.dir.dy.toFloat())

        var nextPraise = st.praiseEvent
        var nextConfetti = st.confettiBurstId
        val tier = PraiseTier.forMove(newStreak, newEscaped, st.totalArrows)
        if (tier != null) {
            nextPraise = PraiseBannerEvent(id = ++praiseSeq, tier = tier, streak = newStreak)
            praiseTimerSec = if (tier.isMajor) 1.55f else 1.05f
            if (tier.isMajor) {
                audio.playAchievement(tier)
                haptics.success()
                nextConfetti = ++confettiSeq
            }
        }

        if (activeArrows.isEmpty()) {
            pendingCompleteSec = 0.42f
        }

        val updatedProgress = st.progress.copy(
            totalEscapedArrows = st.progress.totalEscapedArrows + 1,
            bestStreak = maxOf(st.progress.bestStreak, newBestStreak),
        )

        _uiState.update {
            it.copy(
                animStates = animMap.toMap(),
                escapedArrows = newEscaped,
                streak = newStreak,
                bestStreakInLevel = newBestStreak,
                selectedArrowId = null,
                hintArrowId = if (it.hintArrowId == arrow.id) null else it.hintArrowId,
                blockedClueText = null,
                dottedTrails = trailList.toList(),
                particles = particleList.toList(),
                praiseEvent = nextPraise,
                confettiBurstId = nextConfetti,
                progress = updatedProgress,
            )
        }
    }

    private fun handleBlockedTap(arrow: WindingArrow, blocked: EscapeCheckResult.Blocked) {
        val st = _uiState.value
        val newHearts = (st.hearts - 1).coerceAtLeast(0)
        val newMistakes = st.mistakesInLevel + 1

        animMap[arrow.id] = ArrowAnimState(
            status = ArrowStatus.ERROR_RED,
            errorTimerSec = 1.15f,
            errorDurationSec = 1.15f,
            nudgeCells = 0.14f,
            isHinted = false,
        )

        val blocker = activeArrows[blocked.blockerArrowId]
        val clueMsg = if (blocker != null) {
            "Blocked ${arrow.dir.label} — clear the ${blocker.dir.label.lowercase()} arrow first"
        } else {
            "Blocked ${arrow.dir.label} — another arrow is in its path"
        }
        clueTimerSec = 2.0f

        audio.playIncorrectMove()
        audio.playHeartLost()
        haptics.error()

        if (newHearts <= 0) {
            pendingGameOverSec = 0.58f
        }

        val updatedProgress = st.progress.copy(totalMistakes = st.progress.totalMistakes + 1)

        _uiState.update {
            it.copy(
                animStates = animMap.toMap(),
                hearts = newHearts,
                mistakesInLevel = newMistakes,
                heartPulseSeq = it.heartPulseSeq + 1,
                streak = 0,
                selectedArrowId = null,
                blockedClueText = clueMsg,
                progress = updatedProgress,
            )
        }
    }

    fun triggerHint() {
        val st = _uiState.value
        if (st.screen != AppScreen.GAMEPLAY || st.overlay != GameOverlay.NONE || activeArrows.isEmpty()) return
        if (st.progress.hintsRemaining <= 0) {
            clueTimerSec = 1.9f
            _uiState.update { it.copy(blockedClueText = "No hints left — clear a level to earn +1 hint") }
            return
        }

        val hint = SnakePhysics.pickHintArrow(activeArrows.values, occupancy, st.cols, st.rows) ?: return

        for ((id, a) in animMap) {
            if (a.isHinted && id != hint.id) animMap[id] = a.copy(isHinted = false)
        }
        animMap[hint.id]?.let { cur ->
            if (cur.status == ArrowStatus.IDLE) animMap[hint.id] = cur.copy(isHinted = true)
        }

        val updatedProgress = st.progress.copy(hintsRemaining = (st.progress.hintsRemaining - 1).coerceAtLeast(0))
        storage.save(updatedProgress)

        clueTimerSec = 2.3f
        audio.playHint()
        haptics.tick()
        _uiState.update {
            it.copy(
                animStates = animMap.toMap(),
                hintArrowId = hint.id,
                blockedClueText = "Hint: tap the glowing arrow escaping ${hint.dir.label}",
                progress = updatedProgress,
            )
        }
    }

    /** Selects an unlocked theme or purchases it with coins if locked. */
    fun selectOrUnlockBackgroundPreset(preset: BackgroundPreset) {
        val cur = _uiState.value.progress
        if (preset == BackgroundPreset.CUSTOM_IMAGE || preset.isUnlocked(cur.unlockedThemes, cur.completedCount)) {
            updateSettings { it.copy(backgroundPreset = preset) }
            audio.playButtonClick()
            haptics.tick()
            return
        }
        if (cur.coins >= preset.coinCost) {
            val updated = cur.copy(
                coins = cur.coins - preset.coinCost,
                unlockedThemes = cur.unlockedThemes + preset.name,
                settings = cur.settings.copy(backgroundPreset = preset),
            )
            storage.save(updated)
            audio.playAchievement(PraiseTier.EXCELLENT)
            haptics.success()
            _uiState.update { it.copy(progress = updated) }
        } else {
            audio.playIncorrectMove()
            haptics.error()
        }
    }

    fun saveCustomBackground(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val input = appContext.contentResolver.openInputStream(uri) ?: return@runCatching null
                    val rawBytes = input.use { it.readBytes() }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
                    val maxDim = 1440
                    var sample = 1
                    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                        ?: return@runCatching null
                    val outFile = File(appContext.filesDir, "custom_bg.jpg")
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                    }
                    val isDark = isBitmapDark(bmp)
                    bmp.recycle()
                    outFile.absolutePath to isDark
                }.getOrNull()
            } ?: return@launch

            val (path, isDark) = result
            val cur = _uiState.value.progress
            val updatedSettings = cur.settings.copy(
                backgroundPreset = BackgroundPreset.CUSTOM_IMAGE,
                customBgPath = path,
            )
            val saved = cur.copy(settings = updatedSettings)
            storage.save(saved)
            _uiState.update {
                it.copy(
                    progress = saved,
                    customBgIsDark = isDark,
                    customBgVersion = it.customBgVersion + 1,
                )
            }
        }
    }

    fun updateSettings(transform: (EscapeAudioSettings) -> EscapeAudioSettings) {
        val cur = _uiState.value.progress
        val updatedSettings = transform(cur.settings)
        applyAudioSettings(updatedSettings)
        val saved = cur.copy(settings = updatedSettings)
        storage.save(saved)
        _uiState.update { it.copy(progress = saved) }
    }

    fun testAudio() {
        audio.playAchievement(PraiseTier.MASTER_SOLVER)
        haptics.success()
    }

    fun resetProgress() {
        audio.playButtonClick()
        val keep = _uiState.value.progress.settings
        val fresh = SavedEscapeProgress(settings = keep)
        storage.save(fresh)
        _uiState.update { it.copy(progress = fresh, spec = LevelCatalog.getSpec(1)) }
    }

    fun onAppPause() {
        isPausedByLifecycle = true
        audio.setPaused(true)
        storage.save(_uiState.value.progress)
    }

    fun onAppResume() {
        isPausedByLifecycle = false
        audio.setPaused(false)
    }

    override fun onCleared() {
        super.onCleared()
        storage.save(_uiState.value.progress)
        audio.release()
    }

    fun tick(rawDt: Float) {
        if (isPausedByLifecycle) return
        val dt = rawDt.coerceIn(0f, 0.05f)
        val st = _uiState.value
        if (st.screen != AppScreen.GAMEPLAY || st.isLoading || st.overlay == GameOverlay.PAUSED) return

        var animChanged = false
        var needEmit = false
        var newElapsed = st.elapsedSecFloat
        val newClock = st.boardClockSec + dt

        if (st.overlay == GameOverlay.NONE) {
            newElapsed += dt
            val whole = newElapsed.toInt()
            if (whole != lastWholeSec) {
                lastWholeSec = whole
                needEmit = true
            }
        }

        val keys = animMap.keys.toList()
        for (id in keys) {
            val a = animMap[id] ?: continue
            when (a.status) {
                ArrowStatus.EXITING -> {
                    animChanged = true
                    val speedCellsPerSec = (15f + a.exitDistanceCells * 0.72f).coerceIn(15f, 38f)
                    val nextTravel = a.travelCells + speedCellsPerSec * dt
                    if (nextTravel >= a.exitDistanceCells) {
                        animMap[id] = a.copy(status = ArrowStatus.ESCAPED, travelCells = a.exitDistanceCells)
                    } else {
                        animMap[id] = a.copy(travelCells = nextTravel)
                    }
                }
                ArrowStatus.ERROR_RED -> {
                    animChanged = true
                    val left = a.errorTimerSec - dt
                    if (left <= 0f) {
                        animMap[id] = ArrowAnimState(status = ArrowStatus.IDLE)
                    } else {
                        val p = 1f - (left / a.errorDurationSec).coerceIn(0f, 1f)
                        val nudge = sin(p * PI.toFloat() * 4f) * (1f - p).pow(1.4f) * 0.14f
                        animMap[id] = a.copy(errorTimerSec = left, nudgeCells = nudge)
                    }
                }
                else -> {}
            }
        }

        if (trailList.isNotEmpty()) {
            needEmit = true
            var i = trailList.lastIndex
            while (i >= 0) {
                val t = trailList[i]
                val nextLife = t.life - dt
                if (nextLife <= 0f) trailList.removeAt(i)
                else trailList[i] = t.copy(life = nextLife)
                i--
            }
        }

        if (particleList.isNotEmpty()) {
            needEmit = true
            var i = particleList.lastIndex
            while (i >= 0) {
                val p = particleList[i]
                val nextLife = p.life - dt
                if (nextLife <= 0f) particleList.removeAt(i)
                else particleList[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vx = p.vx * 0.92f,
                    vy = p.vy * 0.92f,
                    life = nextLife,
                )
                i--
            }
        }

        var nextPraise = st.praiseEvent
        if (praiseTimerSec > 0f) {
            praiseTimerSec -= dt
            if (praiseTimerSec <= 0f) {
                nextPraise = null
                needEmit = true
            }
        }

        var nextClue = st.blockedClueText
        if (clueTimerSec > 0f) {
            clueTimerSec -= dt
            if (clueTimerSec <= 0f) {
                nextClue = null
                needEmit = true
            }
        }

        if (st.hintArrowId != null) needEmit = true

        if (pendingCompleteSec > 0f) {
            pendingCompleteSec -= dt
            if (pendingCompleteSec <= 0f) {
                pendingCompleteSec = -1f
                finishLevelSuccess(newElapsed)
                return
            }
        }

        if (pendingGameOverSec > 0f) {
            pendingGameOverSec -= dt
            if (pendingGameOverSec <= 0f) {
                pendingGameOverSec = -1f
                triggerGameOver(newElapsed.toInt())
                return
            }
        }

        if (animChanged || needEmit) {
            _uiState.update {
                it.copy(
                    animStates = if (animChanged) animMap.toMap() else it.animStates,
                    dottedTrails = if (trailList.isNotEmpty() || it.dottedTrails.isNotEmpty()) trailList.toList() else it.dottedTrails,
                    particles = if (particleList.isNotEmpty() || it.particles.isNotEmpty()) particleList.toList() else it.particles,
                    praiseEvent = nextPraise,
                    blockedClueText = nextClue,
                    elapsedSecFloat = newElapsed,
                    boardClockSec = newClock,
                )
            }
        }
    }

    private fun triggerGameOver(elapsedSecInt: Int) {
        val st = _uiState.value
        val saved = st.progress.copy(totalPlayTimeSec = st.progress.totalPlayTimeSec + elapsedSecInt.coerceAtLeast(1))
        storage.save(saved)
        audio.playGameOver()
        haptics.gameOver()
        _uiState.update {
            it.copy(
                progress = saved,
                overlay = GameOverlay.GAME_OVER,
                praiseEvent = null,
            )
        }
    }

    private fun finishLevelSuccess(elapsedSecFloat: Float) {
        val st = _uiState.value
        val spec = st.spec
        val elapsedInt = elapsedSecFloat.toInt().coerceAtLeast(1)
        val stars = st.hearts.coerceIn(1, 3)

        val saved: SavedEscapeProgress
        val isNewBest: Boolean
        val coinsEarned: Int
        val hintsEarned: Int
        val newMilestones: List<LevelMilestone>

        if (spec.isDailyChallenge) {
            val today = currentDayKey()
            val firstToday = st.progress.lastDailyCompletedDay != today
            coinsEarned = if (firstToday) 120 + stars * 15 else 30
            hintsEarned = if (firstToday) 2 else 0
            newMilestones = emptyList()
            isNewBest = firstToday
            saved = st.progress.copy(
                totalPlayTimeSec = st.progress.totalPlayTimeSec + elapsedInt,
                bestStreak = maxOf(st.progress.bestStreak, st.bestStreakInLevel),
                coins = st.progress.coins + coinsEarned,
                hintsRemaining = st.progress.hintsRemaining + hintsEarned,
                dailyCompletedCount = if (firstToday) st.progress.dailyCompletedCount + 1 else st.progress.dailyCompletedCount,
                lastDailyCompletedDay = today,
            )
        } else {
            val prev = st.progress.records[spec.levelNumber]
            isNewBest = prev == null || stars > prev.stars || (stars == prev.stars && elapsedInt < prev.bestTimeSec)
            val updatedRec = EscapeLevelRecord(
                levelNumber = spec.levelNumber,
                stars = maxOf(prev?.stars ?: 0, stars),
                bestHeartsLeft = maxOf(prev?.bestHeartsLeft ?: 0, st.hearts),
                bestTimeSec = if (prev == null || prev.bestTimeSec == 0) elapsedInt else minOf(prev.bestTimeSec, elapsedInt),
                completedCount = (prev?.completedCount ?: 0) + 1,
            )
            val newRecords = st.progress.records.toMutableMap().apply { put(spec.levelNumber, updatedRec) }
            val completedCount = newRecords.values.count { it.completedCount > 0 }
            newMilestones = LevelMilestone.newlyUnlocked(completedCount, st.progress.unlockedMilestones)
            val unlockedSet = st.progress.unlockedMilestones + newMilestones.map { it.requiredLevels }
            hintsEarned = 1 + newMilestones.sumOf { it.rewardHints }
            coinsEarned = 25 + (spec.levelNumber / 10) + stars * 10 + newMilestones.sumOf { it.rewardCoins }

            val nextUnlock = maxOf(
                st.progress.highestUnlockedLevel,
                (spec.levelNumber + 1).coerceAtMost(LevelCatalog.TOTAL_LEVELS),
            )
            saved = st.progress.copy(
                highestUnlockedLevel = nextUnlock,
                records = newRecords,
                totalPlayTimeSec = st.progress.totalPlayTimeSec + elapsedInt,
                bestStreak = maxOf(st.progress.bestStreak, st.bestStreakInLevel),
                coins = st.progress.coins + coinsEarned,
                hintsRemaining = st.progress.hintsRemaining + hintsEarned,
                unlockedMilestones = unlockedSet,
            )
        }
        storage.save(saved)

        audio.setTrack(BgmTrack.VICTORY)
        audio.playLevelCompleted()
        haptics.complete()

        _uiState.update {
            it.copy(
                overlay = GameOverlay.LEVEL_COMPLETE,
                progress = saved,
                praiseEvent = null,
                blockedClueText = null,
                confettiBurstId = ++confettiSeq,
                completion = CompletionSummary(
                    levelNumber = spec.levelNumber,
                    title = spec.title,
                    isDailyChallenge = spec.isDailyChallenge,
                    heartsLeft = st.hearts,
                    mistakes = st.mistakesInLevel,
                    stars = stars,
                    elapsedSec = elapsedInt,
                    arrowsTotal = st.totalArrows,
                    bestStreak = st.bestStreakInLevel,
                    coinsEarned = coinsEarned,
                    hintsEarned = hintsEarned,
                    newMilestones = newMilestones,
                    isNewBest = isNewBest,
                    hasNextLevel = !spec.isDailyChallenge && spec.levelNumber < LevelCatalog.TOTAL_LEVELS,
                ),
            )
        }
    }

    private fun spawnEscapeSparks(cx: Float, cy: Float, dx: Float, dy: Float) {
        for (i in 0 until 8) {
            val angle = rng.nextDouble() * 2.0 * PI
            val speed = 1.2f + rng.nextFloat() * 3.0f
            particleList.add(
                EscapeParticle(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * speed).toFloat() + dx * 1.4f,
                    vy = (sin(angle) * speed).toFloat() + dy * 1.4f,
                    life = 0.28f + rng.nextFloat() * 0.20f,
                    maxLife = 0.48f,
                    radius = 0.08f + rng.nextFloat() * 0.06f,
                    colorKey = if (i % 2 == 0) 0 else 1,
                )
            )
        }
    }

    private fun detectDarkBitmap(path: String): Boolean {
        val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
        val bmp = BitmapFactory.decodeFile(path, opts) ?: return false
        val dark = isBitmapDark(bmp)
        bmp.recycle()
        return dark
    }

    private fun isBitmapDark(bmp: Bitmap): Boolean {
        var totalLum = 0.0
        var count = 0
        val stepX = (bmp.width / 12).coerceAtLeast(1)
        val stepY = (bmp.height / 12).coerceAtLeast(1)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val c = bmp.getPixel(x, y)
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                totalLum += (0.299 * r + 0.587 * g + 0.114 * b)
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count == 0) false else (totalLum / count) < 135.0
    }

    companion object {
        fun currentDayKey(): Int {
            val cal = Calendar.getInstance()
            return cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
        }
    }
}
