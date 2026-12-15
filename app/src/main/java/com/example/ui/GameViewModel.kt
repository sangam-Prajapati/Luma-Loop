package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticController
import com.example.audio.PentatonicSynth
import com.example.data.DailyDateUtil
import com.example.data.PlayerProgress
import com.example.data.ProgressRepository
import com.example.engine.GameMode
import com.example.engine.GeneratedLevel
import com.example.engine.LevelGenerator
import com.example.engine.SilhouetteCatalog
import com.example.engine.SilhouetteMilestone
import com.example.engine.TileBitmask
import com.example.ui.theme.LumaThemeId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PraiseTier {
    GOOD,
    EXCELLENT
}

data class ComboPraiseBanner(
    val tier: PraiseTier,
    val eventId: Long
)

data class TapAnimationEvent(
    val row: Int,
    val col: Int,
    val deltaAngle: Float = -90f,
    val newlyConnectedMask: Int = 0,
    val eventId: Long
)

data class GameUiState(
    val isReady: Boolean = false,
    val levelNumber: Int = 1,
    val isDailyChallenge: Boolean = false,
    val mode: GameMode = GameMode.CONNECT,
    val themeId: LumaThemeId = LumaThemeId.NEON,
    val rows: Int = 3,
    val cols: Int = 3,
    val grid: List<List<Int>> = emptyList(),
    val solvedGrid: List<List<Int>> = emptyList(),
    val silhouette: SilhouetteMilestone? = null,
    val isSolved: Boolean = false,
    val solvedEventId: Long = 0L,
    val matchedEdges: Int = 0,
    val totalEdges: Int = 0,
    val connectedPairs: Int = 0,
    val harmonyProgress: Float = 0f,
    val canUndo: Boolean = false,
    val hintCell: Pair<Int, Int>? = null,
    val praiseBanner: ComboPraiseBanner? = null,
    val unlockedSilhouettes: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val connectLevel: Int = 1,
    val breakLevel: Int = 1,
    val totalSolved: Int = 0,
    val dailyStreak: Int = 0,
    val dailyCompletedToday: Boolean = false,
    val lastTapEvent: TapAnimationEvent? = null,
    val boardRevision: Long = 0L
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProgressRepository(application.applicationContext)
    private val synth = PentatonicSynth(application.applicationContext)
    private val haptics = HapticController(application.applicationContext)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var tapCounter = 0L
    private var boardRevisionCounter = 0L
    private var solvedCounter = 0L
    private var praiseCounter = 0L
    private var shuffleNonce = 0L

    // Undo move stack (up to 30 steps) storing (row, col) of clockwise rotations
    private val undoStack = ArrayDeque<Pair<Int, Int>>()

    // Rolling timestamps (ms) of recent positive line connections for 3s / 6s combo detection
    private val recentConnectionTimestamps = ArrayDeque<Long>()
    private var lastGoodTriggerMs = 0L
    private var praiseDismissJob: Job? = null

    init {
        viewModelScope.launch {
            val saved: PlayerProgress = repository.progressFlow.first()
            val todayKey = DailyDateUtil.todayDateKey()
            val startMode = saved.activeMode
            val startLevel = saved.currentLevelFor(startMode)
            val generated = LevelGenerator.generate(startLevel, startMode)
            _uiState.value = buildStateForLevel(
                generated = generated,
                isDailyChallenge = false,
                themeId = LumaThemeId.fromKey(saved.themeId),
                unlockedSilhouettes = saved.unlockedSilhouettes,
                soundEnabled = saved.soundEnabled,
                hapticsEnabled = saved.hapticsEnabled,
                connectLevel = saved.connectLevel,
                breakLevel = saved.breakLevel,
                totalSolved = saved.totalSolved,
                dailyStreak = saved.dailyStreak,
                dailyCompletedToday = saved.lastDailyCompletedDate == todayKey
            )
        }
    }

    fun onTileTap(row: Int, col: Int) {
        val current = _uiState.value
        if (!current.isReady || current.isSolved) return
        if (row !in 0 until current.rows || col !in 0 until current.cols) return

        val oldMask = current.grid[row][col]
        if (!TileBitmask.isRotatable(oldMask)) return

        val prevMatchedMask = matchedDirectionMask(current.grid, row, col)
        val newMask = TileBitmask.rotateCW(oldMask)
        val updatedGrid = replaceCell(current.grid, row, col, newMask)
        val newMatchedMask = matchedDirectionMask(updatedGrid, row, col)

        val newlyPositiveMask = when (current.mode) {
            GameMode.CONNECT -> newMatchedMask and prevMatchedMask.inv()
            GameMode.BREAK -> prevMatchedMask and newMatchedMask.inv()
        }

        // Push to undo stack (capped at 30)
        undoStack.addLast(row to col)
        if (undoStack.size > 30) {
            undoStack.removeFirst()
        }

        val evaluation = TileBitmask.evaluateBoard(updatedGrid, current.mode)
        val nextTapEvent = TapAnimationEvent(
            row = row,
            col = col,
            deltaAngle = -90f,
            newlyConnectedMask = newlyPositiveMask,
            eventId = ++tapCounter
        )

        val progressDelta = when (current.mode) {
            GameMode.CONNECT -> evaluation.connectedPairs - current.connectedPairs
            GameMode.BREAK -> current.connectedPairs - evaluation.connectedPairs
        }
        val triggeredPraise = evaluateComboStreak(progressDelta)

        val updatedHint = current.hintCell?.let { (hr, hc) ->
            if (hr == row && hc == col && newMask == current.solvedGrid[hr][hc]) {
                null
            } else {
                current.hintCell
            }
        }

        val unlockedSet = if (evaluation.isSolved && current.silhouette != null) {
            current.unlockedSilhouettes + current.silhouette.id
        } else {
            current.unlockedSilhouettes
        }

        val nextSolvedEventId = if (evaluation.isSolved) ++solvedCounter else current.solvedEventId
        val nextTotalSolved = if (evaluation.isSolved) current.totalSolved + 1 else current.totalSolved

        val optimisticDailyDone = if (evaluation.isSolved && current.isDailyChallenge) {
            true
        } else {
            current.dailyCompletedToday
        }
        val optimisticStreak = if (evaluation.isSolved && current.isDailyChallenge && !current.dailyCompletedToday) {
            current.dailyStreak + 1
        } else {
            current.dailyStreak
        }

        _uiState.value = current.copy(
            grid = updatedGrid,
            isSolved = evaluation.isSolved,
            solvedEventId = nextSolvedEventId,
            matchedEdges = evaluation.matchedEdges,
            totalEdges = evaluation.totalEdges,
            connectedPairs = evaluation.connectedPairs,
            harmonyProgress = computeHarmony(evaluation.matchedEdges, evaluation.totalEdges, current.mode),
            canUndo = !evaluation.isSolved && undoStack.isNotEmpty(),
            hintCell = if (evaluation.isSolved) null else updatedHint,
            praiseBanner = triggeredPraise ?: current.praiseBanner,
            unlockedSilhouettes = unlockedSet,
            totalSolved = nextTotalSolved,
            dailyStreak = optimisticStreak,
            dailyCompletedToday = optimisticDailyDone,
            lastTapEvent = nextTapEvent
        )

        if (triggeredPraise != null) {
            schedulePraiseAutoDismiss(triggeredPraise.eventId)
        }

        if (evaluation.isSolved) {
            undoStack.clear()
            haptics.performLevelSolved(current.hapticsEnabled)
            synth.playWinArpeggio(current.soundEnabled)
            viewModelScope.launch {
                repository.incrementTotalSolved()
                current.silhouette?.let { milestone ->
                    repository.unlockSilhouette(milestone.id)
                }
                if (current.isDailyChallenge) {
                    val persistedStreak = repository.recordDailyCompleted(
                        todayKey = DailyDateUtil.todayDateKey(),
                        yesterdayKey = DailyDateUtil.yesterdayDateKey()
                    )
                    _uiState.update {
                        it.copy(dailyStreak = persistedStreak, dailyCompletedToday = true)
                    }
                }
            }
        } else {
            haptics.performTapTick(current.hapticsEnabled)
            when (triggeredPraise?.tier) {
                PraiseTier.EXCELLENT -> synth.playExcellentCombo(current.soundEnabled)
                PraiseTier.GOOD -> synth.playGoodCombo(current.soundEnabled)
                null -> {
                    val noteIndex = when (current.mode) {
                        GameMode.CONNECT -> evaluation.connectedPairs
                        GameMode.BREAK -> (evaluation.totalEdges / 2 - evaluation.connectedPairs).coerceAtLeast(0)
                    }
                    synth.playTapChime(noteIndex, current.soundEnabled)
                }
            }
        }
    }

    fun onUndo() {
        val current = _uiState.value
        if (!current.isReady || current.isSolved || undoStack.isEmpty()) return

        val (row, col) = undoStack.removeLast()
        if (row !in 0 until current.rows || col !in 0 until current.cols) return

        val oldMask = current.grid[row][col]
        if (!TileBitmask.isRotatable(oldMask)) return

        // Rotate counter-clockwise (3 CW steps) to undo the previous clockwise tap
        val newMask = TileBitmask.rotateSteps(oldMask, 3)
        val updatedGrid = replaceCell(current.grid, row, col, newMask)
        val evaluation = TileBitmask.evaluateBoard(updatedGrid, current.mode)

        haptics.performTapTick(current.hapticsEnabled)
        synth.playTapChime(0, current.soundEnabled)

        _uiState.value = current.copy(
            grid = updatedGrid,
            matchedEdges = evaluation.matchedEdges,
            totalEdges = evaluation.totalEdges,
            connectedPairs = evaluation.connectedPairs,
            harmonyProgress = computeHarmony(evaluation.matchedEdges, evaluation.totalEdges, current.mode),
            canUndo = undoStack.isNotEmpty(),
            lastTapEvent = TapAnimationEvent(
                row = row,
                col = col,
                deltaAngle = +90f,
                newlyConnectedMask = 0,
                eventId = ++tapCounter
            )
        )
    }

    fun onStartDailyZen() {
        val current = _uiState.value
        haptics.performTapTick(current.hapticsEnabled)
        shuffleNonce = 0L
        resetTransientBoardState()
        val todayKey = DailyDateUtil.todayDateKey()
        val generated = LevelGenerator.generateDaily(todayKey)
        _uiState.value = buildStateForLevel(
            generated = generated,
            isDailyChallenge = true,
            themeId = current.themeId,
            unlockedSilhouettes = current.unlockedSilhouettes,
            soundEnabled = current.soundEnabled,
            hapticsEnabled = current.hapticsEnabled,
            connectLevel = current.connectLevel,
            breakLevel = current.breakLevel,
            totalSolved = current.totalSolved,
            dailyStreak = current.dailyStreak,
            dailyCompletedToday = current.dailyCompletedToday
        )
    }

    fun onReturnFromDaily() {
        val current = _uiState.value
        haptics.performTapTick(current.hapticsEnabled)
        shuffleNonce = 0L
        val targetLevel = when (current.mode) {
            GameMode.CONNECT -> current.connectLevel
            GameMode.BREAK -> current.breakLevel
        }
        loadLevel(levelNumber = targetLevel, mode = current.mode, persistHighest = false)
    }

    fun onJumpToLevel(targetLevel: Int) {
        val current = _uiState.value
        val maxUnlocked = when (current.mode) {
            GameMode.CONNECT -> current.connectLevel
            GameMode.BREAK -> current.breakLevel
        }
        val clamped = targetLevel.coerceIn(1, maxUnlocked)
        haptics.performTapTick(current.hapticsEnabled)
        shuffleNonce = 0L
        loadLevel(levelNumber = clamped, mode = current.mode, persistHighest = false)
    }

    private fun evaluateComboStreak(newlyConnectedLines: Int): ComboPraiseBanner? {
        if (newlyConnectedLines <= 0) return null
        val nowMs = SystemClock.elapsedRealtime()
        repeat(newlyConnectedLines) {
            recentConnectionTimestamps.addLast(nowMs)
        }
        while (recentConnectionTimestamps.isNotEmpty() && nowMs - recentConnectionTimestamps.first() > 6000L) {
            recentConnectionTimestamps.removeFirst()
        }

        val countIn6Sec = recentConnectionTimestamps.size
        if (countIn6Sec >= 5) {
            recentConnectionTimestamps.clear()
            lastGoodTriggerMs = nowMs
            return ComboPraiseBanner(tier = PraiseTier.EXCELLENT, eventId = ++praiseCounter)
        }

        val countIn3Sec = recentConnectionTimestamps.count { nowMs - it <= 3000L }
        if (countIn3Sec >= 3 && nowMs - lastGoodTriggerMs >= 2200L) {
            lastGoodTriggerMs = nowMs
            return ComboPraiseBanner(tier = PraiseTier.GOOD, eventId = ++praiseCounter)
        }

        return null
    }

    private fun schedulePraiseAutoDismiss(eventId: Long) {
        praiseDismissJob?.cancel()
        praiseDismissJob = viewModelScope.launch {
            delay(1850L)
            _uiState.update { state ->
                if (state.praiseBanner?.eventId == eventId) {
                    state.copy(praiseBanner = null)
                } else {
                    state
                }
            }
        }
    }

    private fun resetTransientBoardState() {
        undoStack.clear()
        recentConnectionTimestamps.clear()
        lastGoodTriggerMs = 0L
        praiseDismissJob?.cancel()
    }

    fun onNextLevel() {
        val current = _uiState.value
        if (current.isDailyChallenge) {
            onReturnFromDaily()
            return
        }
        val nextLevel = current.levelNumber + 1
        shuffleNonce = 0L
        loadLevel(levelNumber = nextLevel, mode = current.mode, persistHighest = true)
    }

    fun onSkipLevel() {
        val current = _uiState.value
        if (current.isDailyChallenge) {
            onReturnFromDaily()
            return
        }
        val nextLevel = current.levelNumber + 1
        shuffleNonce = 0L
        haptics.performTapTick(current.hapticsEnabled)
        loadLevel(levelNumber = nextLevel, mode = current.mode, persistHighest = true)
    }

    fun onShuffleBoard() {
        val current = _uiState.value
        shuffleNonce++
        resetTransientBoardState()
        haptics.performTapTick(current.hapticsEnabled)
        val generated = if (current.isDailyChallenge) {
            LevelGenerator.generateDaily(DailyDateUtil.todayDateKey(), shuffleSalt = shuffleNonce)
        } else {
            LevelGenerator.generate(
                levelNumber = current.levelNumber,
                mode = current.mode,
                shuffleSalt = shuffleNonce
            )
        }
        _uiState.value = buildStateForLevel(
            generated = generated,
            isDailyChallenge = current.isDailyChallenge,
            themeId = current.themeId,
            unlockedSilhouettes = current.unlockedSilhouettes,
            soundEnabled = current.soundEnabled,
            hapticsEnabled = current.hapticsEnabled,
            connectLevel = current.connectLevel,
            breakLevel = current.breakLevel,
            totalSolved = current.totalSolved,
            dailyStreak = current.dailyStreak,
            dailyCompletedToday = current.dailyCompletedToday
        )
    }

    fun onRequestHint() {
        val current = _uiState.value
        if (current.isSolved || !current.isReady) return

        var found: Pair<Int, Int>? = null
        outer@ for (r in 0 until current.rows) {
            for (c in 0 until current.cols) {
                val mask = current.grid[r][c]
                if (TileBitmask.isRotatable(mask) && mask != current.solvedGrid[r][c]) {
                    found = r to c
                    break@outer
                }
            }
        }
        if (found != null) {
            haptics.performTapTick(current.hapticsEnabled)
            _uiState.update { it.copy(hintCell = found) }
        }
    }

    fun onSelectMode(mode: GameMode) {
        val current = _uiState.value
        if (current.mode == mode && !current.isDailyChallenge) return
        haptics.performTapTick(current.hapticsEnabled)
        shuffleNonce = 0L
        val targetLevel = when (mode) {
            GameMode.CONNECT -> current.connectLevel
            GameMode.BREAK -> current.breakLevel
        }
        viewModelScope.launch {
            repository.saveMode(mode)
        }
        loadLevel(levelNumber = targetLevel, mode = mode, persistHighest = false)
    }

    fun onSelectTheme(themeId: LumaThemeId) {
        val current = _uiState.value
        if (current.themeId == themeId) return
        haptics.performTapTick(current.hapticsEnabled)
        _uiState.update { it.copy(themeId = themeId) }
        viewModelScope.launch {
            repository.saveTheme(themeId.key)
        }
    }

    fun onToggleSound() {
        val next = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch {
            repository.setSoundEnabled(next)
        }
        if (next) {
            synth.playTapChime(2, soundEnabled = true)
        }
    }

    fun onToggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        _uiState.update { it.copy(hapticsEnabled = next) }
        viewModelScope.launch {
            repository.setHapticsEnabled(next)
        }
        if (next) {
            haptics.performTapTick(hapticsEnabled = true)
        }
    }

    fun onPlaySilhouette(milestone: SilhouetteMilestone) {
        val current = _uiState.value
        haptics.performTapTick(current.hapticsEnabled)
        shuffleNonce = 0L
        viewModelScope.launch {
            repository.saveMode(GameMode.CONNECT)
        }
        loadLevel(
            levelNumber = milestone.milestoneLevel,
            mode = GameMode.CONNECT,
            persistHighest = false
        )
    }

    fun onResetProgress() {
        val current = _uiState.value
        shuffleNonce = 0L
        resetTransientBoardState()
        viewModelScope.launch {
            repository.resetProgress()
        }
        val generated = LevelGenerator.generate(1, GameMode.CONNECT)
        _uiState.value = buildStateForLevel(
            generated = generated,
            isDailyChallenge = false,
            themeId = current.themeId,
            unlockedSilhouettes = emptySet(),
            soundEnabled = current.soundEnabled,
            hapticsEnabled = current.hapticsEnabled,
            connectLevel = 1,
            breakLevel = 1,
            totalSolved = 0,
            dailyStreak = 0,
            dailyCompletedToday = false
        )
    }

    private fun loadLevel(levelNumber: Int, mode: GameMode, persistHighest: Boolean) {
        val current = _uiState.value
        resetTransientBoardState()
        val generated = LevelGenerator.generate(levelNumber, mode, shuffleSalt = shuffleNonce)
        val newConnectLevel = if (mode == GameMode.CONNECT && persistHighest) {
            maxOf(current.connectLevel, levelNumber)
        } else {
            current.connectLevel
        }
        val newBreakLevel = if (mode == GameMode.BREAK && persistHighest) {
            maxOf(current.breakLevel, levelNumber)
        } else {
            current.breakLevel
        }

        _uiState.value = buildStateForLevel(
            generated = generated,
            isDailyChallenge = false,
            themeId = current.themeId,
            unlockedSilhouettes = current.unlockedSilhouettes,
            soundEnabled = current.soundEnabled,
            hapticsEnabled = current.hapticsEnabled,
            connectLevel = newConnectLevel,
            breakLevel = newBreakLevel,
            totalSolved = current.totalSolved,
            dailyStreak = current.dailyStreak,
            dailyCompletedToday = current.dailyCompletedToday
        )

        if (persistHighest) {
            viewModelScope.launch {
                repository.saveLevel(mode, if (mode == GameMode.CONNECT) newConnectLevel else newBreakLevel)
            }
        }
    }

    private fun buildStateForLevel(
        generated: GeneratedLevel,
        isDailyChallenge: Boolean,
        themeId: LumaThemeId,
        unlockedSilhouettes: Set<String>,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        connectLevel: Int,
        breakLevel: Int,
        totalSolved: Int,
        dailyStreak: Int,
        dailyCompletedToday: Boolean
    ): GameUiState {
        val eval = TileBitmask.evaluateBoard(generated.initialGrid, generated.mode)
        return GameUiState(
            isReady = true,
            levelNumber = generated.levelNumber,
            isDailyChallenge = isDailyChallenge,
            mode = generated.mode,
            themeId = themeId,
            rows = generated.rows,
            cols = generated.cols,
            grid = generated.initialGrid,
            solvedGrid = generated.solvedGrid,
            silhouette = generated.silhouette,
            isSolved = eval.isSolved,
            solvedEventId = 0L,
            matchedEdges = eval.matchedEdges,
            totalEdges = eval.totalEdges,
            connectedPairs = eval.connectedPairs,
            harmonyProgress = computeHarmony(eval.matchedEdges, eval.totalEdges, generated.mode),
            canUndo = false,
            hintCell = null,
            praiseBanner = null,
            unlockedSilhouettes = unlockedSilhouettes,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            connectLevel = connectLevel,
            breakLevel = breakLevel,
            totalSolved = totalSolved,
            dailyStreak = dailyStreak,
            dailyCompletedToday = dailyCompletedToday,
            lastTapEvent = null,
            boardRevision = ++boardRevisionCounter
        )
    }

    private fun replaceCell(grid: List<List<Int>>, row: Int, col: Int, value: Int): List<List<Int>> =
        grid.mapIndexed { r, rowList ->
            if (r == row) {
                rowList.mapIndexed { c, old -> if (c == col) value else old }
            } else {
                rowList
            }
        }

    private fun matchedDirectionMask(grid: List<List<Int>>, row: Int, col: Int): Int {
        var result = 0
        for (dir in TileBitmask.DIRECTIONS) {
            if (TileBitmask.isEdgeMatched(grid, row, col, dir)) {
                result = result or dir
            }
        }
        return result
    }

    private fun computeHarmony(matchedEdges: Int, totalEdges: Int, mode: GameMode): Float {
        if (totalEdges <= 0) return 0f
        val ratio = matchedEdges.toFloat() / totalEdges.toFloat()
        return when (mode) {
            GameMode.CONNECT -> ratio.coerceIn(0f, 1f)
            GameMode.BREAK -> (1f - ratio).coerceIn(0f, 1f)
        }
    }

    override fun onCleared() {
        super.onCleared()
        synth.release()
    }

    companion object {
        val totalMilestones: Int = SilhouetteCatalog.milestones.size
    }
}
