package dev.qnc.scorekeeper

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

private val AppBackground = Color(0xFF0B0E14)
private val TopSurface = Color(0xFF121721)
private val SheetSurface = Color(0xFF151B26)
private val ElevatedCard = Color(0xFF1D2432)
private val KeySurface = Color(0xFF222B3B)
private val SubtleBorder = Color(0xFF293345)
private val MutedText = Color(0xFF94A3B8)
private val EmeraldAccent = Color(0xFF10B981)
private val EmeraldText = Color(0xFF5EEAD4)
private val CrimsonAccent = Color(0xFFEF4444)
private val CrimsonText = Color(0xFFFCA5A5)
private val SkyAccent = Color(0xFF38BDF8)
private val GoldColor = Color(0xFFFFD54F)
private val SilverColor = Color(0xFFE2E8F0)
private val BronzeColor = Color(0xFFF4A261)

private data class ActiveScoreEntry(
    val player: Player,
    val initialMode: ScoreEntryMode,
)

private data class SelectedRoundCell(
    val round: Int,
    val row: PlayerRoundScore,
)

private enum class HistoryTab {
    SCORESHEET,
    LOG,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreKeeperScreen(
    storage: ScoreStorage,
) {
    var boardState by remember { mutableStateOf(storage.load()) }
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun updateState(transform: (ScoreBoardState) -> ScoreBoardState) {
        val next = transform(boardState)
        boardState = next
        storage.save(next)
    }

    var activeScoreEntry by remember { mutableStateOf<ActiveScoreEntry?>(null) }
    var showAddPlayerSheet by remember { mutableStateOf(false) }
    var editingPlayer by remember { mutableStateOf<Player?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var historyTab by remember { mutableStateOf(HistoryTab.SCORESHEET) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearPlayersConfirm by remember { mutableStateOf(false) }

    val leaderIds = remember(boardState.players, boardState.highestWins) {
        findLeaderIds(boardState.players, boardState.highestWins)
    }
    val topThreeRanks = remember(boardState.players, boardState.highestWins) {
        computeTopThreeRanks(boardState.players, boardState.highestWins)
    }
    val currentRoundEdits = remember(boardState.history, boardState.currentRound) {
        currentRoundEditsByPlayer(boardState)
    }
    val chronologicalSummaries = remember(boardState) {
        buildChronologicalRoundSummaries(boardState)
    }

    val scoredCountThisRound = remember(boardState.players, currentRoundEdits) {
        boardState.players.count { currentRoundEdits[it.id].orEmpty().isNotEmpty() }
    }

    val leaderSummary = remember(boardState.players, leaderIds) {
        when {
            boardState.players.isEmpty() -> "Add players to begin"
            leaderIds.isEmpty() -> "All tied"
            leaderIds.size == 1 -> {
                val leader = boardState.players.first { it.id == leaderIds.first() }
                "${leader.name} leads · ${leader.score}"
            }
            else -> {
                val score = boardState.players.first { it.id == leaderIds.first() }.score
                "${leaderIds.size} tied for 1st · $score"
            }
        }
    }

    // Explicitly records every score adjustment into boardState.currentRound (never auto-advances).
    fun applyScoreChange(player: Player, mode: ScoreEntryMode, amount: Int) {
        val newScore = computeNewScore(player.score, mode, amount)
        val entry = ScoreHistoryEntry(
            id = UUID.randomUUID().toString(),
            playerId = player.id,
            playerName = player.name,
            previousScore = player.score,
            newScore = newScore,
            mode = mode,
            inputValue = amount,
            round = boardState.currentRound,
            timestampMs = System.currentTimeMillis(),
        )
        updateState { state ->
            state.copy(
                players = state.players.map { p ->
                    if (p.id == player.id) p.copy(score = newScore) else p
                },
                history = (listOf(entry) + state.history).take(1000),
            )
        }
    }

    fun undoLastAction() {
        val currentRoundHasEdits = boardState.history.any { it.round == boardState.currentRound }
        if (!currentRoundHasEdits && boardState.currentRound > 1) {
            updateState { it.copy(currentRound = (it.currentRound - 1).coerceAtLeast(1)) }
            return
        }
        val latest = boardState.history.firstOrNull() ?: return
        updateState { state ->
            state.copy(
                players = state.players.map { p ->
                    if (p.id == latest.playerId) p.copy(score = latest.previousScore) else p
                },
                currentRound = latest.round.coerceAtLeast(1),
                history = state.history.drop(1),
            )
        }
    }

    fun startNextRound() {
        val previousRound = boardState.currentRound
        val nextRound = previousRound + 1
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        updateState { it.copy(currentRound = nextRound) }
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Started Round $nextRound",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                val hasEditsInNext = boardState.history.any { it.round == nextRound }
                if (!hasEditsInNext && boardState.currentRound == nextRound) {
                    updateState { it.copy(currentRound = previousRound) }
                }
            }
        }
    }

    val canUndo = boardState.history.isNotEmpty() || boardState.currentRound > 1

    Scaffold(
        containerColor = AppBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF141B27), AppBackground),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left: Title & Win Mode pill
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Score Keeper",
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier.clickable {
                                    updateState { it.copy(highestWins = !it.highestWins) }
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = if (boardState.highestWins) "Highest" else "Lowest",
                                        color = SkyAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Toggle highest or lowest wins",
                                        tint = SkyAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (leaderIds.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = GoldColor,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = leaderSummary,
                                color = MutedText,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Right action pills: Add Player, History Table, More Menu
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderIconButton(
                            onClick = { showAddPlayerSheet = true },
                            contentDescription = "Add player",
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        HeaderIconButton(
                            onClick = { showHistorySheet = true },
                            contentDescription = "Round history table",
                            highlighted = boardState.history.isNotEmpty(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = null,
                                tint = if (boardState.history.isNotEmpty()) SkyAccent else MutedText,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Box {
                            HeaderIconButton(
                                onClick = { showMenu = true },
                                contentDescription = "More options",
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = SheetSurface,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Round history table", color = Color.White) },
                                    onClick = {
                                        showMenu = false
                                        showHistorySheet = true
                                    },
                                )
                                if (canUndo) {
                                    DropdownMenuItem(
                                        text = { Text("Undo last action", color = Color.White) },
                                        onClick = {
                                            showMenu = false
                                            undoLastAction()
                                        },
                                    )
                                }
                                HorizontalDivider(color = SubtleBorder)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (boardState.highestWins) {
                                                "Sort by highest score"
                                            } else {
                                                "Sort by lowest score"
                                            },
                                            color = Color.White,
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        updateState { state ->
                                            val sorted = if (state.highestWins) {
                                                state.players.sortedByDescending { it.score }
                                            } else {
                                                state.players.sortedBy { it.score }
                                            }
                                            state.copy(players = sorted)
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (boardState.highestWins) {
                                                "Switch to lowest wins"
                                            } else {
                                                "Switch to highest wins"
                                            },
                                            color = Color.White,
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        updateState { it.copy(highestWins = !it.highestWins) }
                                    },
                                )
                                HorizontalDivider(color = SubtleBorder)
                                DropdownMenuItem(
                                    text = { Text("New game (reset scores to 0)", color = Color.White) },
                                    onClick = {
                                        showMenu = false
                                        showResetConfirm = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Clear all players", color = CrimsonText) },
                                    onClick = {
                                        showMenu = false
                                        showClearPlayersConfirm = true
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (boardState.players.isNotEmpty()) {
                Surface(
                    color = TopSurface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, SubtleBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (canUndo) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(ElevatedCard)
                                        .border(1.dp, SubtleBorder, CircleShape)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            undoLastAction()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = "Undo",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Round ${boardState.currentRound}",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                val allScored = scoredCountThisRound == boardState.players.size
                                Text(
                                    text = "$scoredCountThisRound of ${boardState.players.size} edited",
                                    color = if (allScored) EmeraldText else MutedText,
                                    fontSize = 12.sp,
                                    fontWeight = if (allScored) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }

                        Button(
                            onClick = { startNextRound() },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (scoredCountThisRound > 0) EmeraldAccent else ElevatedCard,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = "New Round",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (boardState.players.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ElevatedCard)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = GoldColor,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Ready to play",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Add players to track scores across rounds. Your game saves automatically.",
                        color = MutedText,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = { showAddPlayerSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Player", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 4.dp,
                    bottom = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    items = boardState.players,
                    key = { _, player -> player.id },
                ) { _, player ->
                    PlayerScoreCard(
                        player = player,
                        rank = topThreeRanks[player.id],
                        roundEdits = currentRoundEdits[player.id].orEmpty(),
                        currentRound = boardState.currentRound,
                        onEditPlayer = { editingPlayer = player },
                        onSubtractTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeScoreEntry = ActiveScoreEntry(player, ScoreEntryMode.SUBTRACT)
                        },
                        onScoreTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeScoreEntry = ActiveScoreEntry(player, ScoreEntryMode.ADD)
                        },
                        onAddTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeScoreEntry = ActiveScoreEntry(player, ScoreEntryMode.ADD)
                        },
                    )
                }
            }
        }
    }

    // Instant Tactile Numpad Score Entry Sheet
    activeScoreEntry?.let { entry ->
        val latestPlayer = boardState.players.find { it.id == entry.player.id } ?: entry.player
        val playerEditsThisRound = currentRoundEdits[latestPlayer.id].orEmpty()
        ScoreEntrySheet(
            player = latestPlayer,
            roundNumber = boardState.currentRound,
            roundEdits = playerEditsThisRound,
            initialMode = entry.initialMode,
            onDismiss = { activeScoreEntry = null },
            onApply = { mode, amount ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                applyScoreChange(latestPlayer, mode, amount)
                activeScoreEntry = null
            },
        )
    }

    // Add Player Bottom Sheet
    if (showAddPlayerSheet) {
        val nextColorIndex = remember(boardState.players) {
            val used = boardState.players.map { it.colorIndex }.toSet()
            (0 until PlayerColorPalette.size).firstOrNull { it !in used }
                ?: (boardState.players.size % PlayerColorPalette.size)
        }
        PlayerEditorSheet(
            title = "Add Player",
            initialName = "",
            initialColorIndex = nextColorIndex,
            canMoveUp = false,
            canMoveDown = false,
            canDelete = false,
            onDismiss = { showAddPlayerSheet = false },
            onSave = { name, colorIndex ->
                val cleanName = name.trim().ifEmpty { "Player ${boardState.players.size + 1}" }
                updateState { state ->
                    state.copy(
                        players = state.players + Player(
                            id = UUID.randomUUID().toString(),
                            name = cleanName,
                            score = 0,
                            colorIndex = colorIndex,
                        ),
                    )
                }
                showAddPlayerSheet = false
            },
        )
    }

    // Edit Player Bottom Sheet
    editingPlayer?.let { target ->
        val idx = boardState.players.indexOfFirst { it.id == target.id }
        if (idx >= 0) {
            PlayerEditorSheet(
                title = "Edit Player",
                initialName = target.name,
                initialColorIndex = target.colorIndex,
                canMoveUp = idx > 0,
                canMoveDown = idx < boardState.players.lastIndex,
                canDelete = true,
                onDismiss = { editingPlayer = null },
                onMoveUp = {
                    updateState { state ->
                        val list = state.players.toMutableList()
                        val i = list.indexOfFirst { it.id == target.id }
                        if (i > 0) {
                            val item = list.removeAt(i)
                            list.add(i - 1, item)
                        }
                        state.copy(players = list)
                    }
                },
                onMoveDown = {
                    updateState { state ->
                        val list = state.players.toMutableList()
                        val i = list.indexOfFirst { it.id == target.id }
                        if (i in 0 until list.lastIndex) {
                            val item = list.removeAt(i)
                            list.add(i + 1, item)
                        }
                        state.copy(players = list)
                    }
                },
                onDelete = {
                    updateState { state ->
                        state.copy(players = state.players.filterNot { it.id == target.id })
                    }
                    editingPlayer = null
                },
                onSave = { name, colorIndex ->
                    val cleanName = name.trim().ifEmpty { target.name }
                    updateState { state ->
                        state.copy(
                            players = state.players.map { p ->
                                if (p.id == target.id) {
                                    p.copy(name = cleanName, colorIndex = colorIndex)
                                } else {
                                    p
                                }
                            },
                        )
                    }
                    editingPlayer = null
                },
            )
        } else {
            editingPlayer = null
        }
    }

    // Round Scoresheet & History Bottom Sheet
    if (showHistorySheet) {
        RoundHistorySheet(
            boardState = boardState,
            chronologicalSummaries = chronologicalSummaries,
            topThreeRanks = topThreeRanks,
            selectedTab = historyTab,
            canUndo = canUndo,
            onSelectTab = { historyTab = it },
            onStartNextRound = { startNextRound() },
            onUndo = { undoLastAction() },
            onDismiss = { showHistorySheet = false },
        )
    }

    // Reset Scores Confirmation
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = SheetSurface,
            title = { Text("Start a new game?", color = Color.White, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "Keep all players, reset every score to 0, return to Round 1, and clear round history.",
                    color = MutedText,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        updateState { state ->
                            state.copy(
                                players = state.players.map { it.copy(score = 0) },
                                currentRound = 1,
                                history = emptyList(),
                            )
                        }
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                ) {
                    Text("Reset Game", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = MutedText)
                }
            },
        )
    }

    // Clear All Players Confirmation
    if (showClearPlayersConfirm) {
        AlertDialog(
            onDismissRequest = { showClearPlayersConfirm = false },
            containerColor = SheetSurface,
            title = { Text("Clear all players?", color = Color.White, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "Remove all players and start with a blank board.",
                    color = MutedText,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        updateState { state ->
                            state.copy(
                                players = emptyList(),
                                currentRound = 1,
                                history = emptyList(),
                            )
                        }
                        showClearPlayersConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                ) {
                    Text("Clear All", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearPlayersConfirm = false }) {
                    Text("Cancel", color = MutedText)
                }
            },
        )
    }
}

@Composable
private fun HeaderIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    highlighted: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (highlighted) SkyAccent.copy(alpha = 0.14f) else ElevatedCard)
            .border(
                width = 1.dp,
                color = if (highlighted) SkyAccent.copy(alpha = 0.35f) else SubtleBorder,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun RankBadge(rank: Int) {
    val accentColor = when (rank) {
        1 -> GoldColor
        2 -> SilverColor
        else -> BronzeColor
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xCC0B0E14))
            .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rankLabel(rank),
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun PlayerScoreCard(
    player: Player,
    rank: Int?,
    roundEdits: List<ScoreHistoryEntry>,
    currentRound: Int,
    onEditPlayer: () -> Unit,
    onSubtractTap: () -> Unit,
    onScoreTap: () -> Unit,
    onAddTap: () -> Unit,
) {
    val style = colorStyleForIndex(player.colorIndex)
    val cardShape = RoundedCornerShape(20.dp)
    val borderColor = if (rank == 1) {
        GoldColor.copy(alpha = 0.55f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }

    val roundNetDelta = if (roundEdits.isNotEmpty()) {
        roundEdits.last().newScore - roundEdits.first().previousScore
    } else {
        0
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(style.gradientStart, style.gradientEnd),
                ),
            )
            .border(width = if (rank == 1) 1.5.dp else 1.dp, color = borderColor, shape = cardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Rank pill + Name + Explicit Round Edit Chain (+10 +50 -15)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onEditPlayer)
                    .padding(vertical = 2.dp, horizontal = 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (rank != null) {
                        RankBadge(rank = rank)
                    }
                    Text(
                        text = player.name,
                        color = style.content,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (roundEdits.isNotEmpty()) {
                    val chainText = formatEditChain(roundEdits, separator = " ")
                    val showNetSuffix = roundEdits.size > 1
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x4D0B0E14))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = chainText,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (showNetSuffix) {
                            Text(
                                text = "(${formatSignedDelta(roundNetDelta)})",
                                color = if (roundNetDelta >= 0) EmeraldText else CrimsonText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                } else {
                    Text(
                        text = "R$currentRound · no edits yet",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: (-) button, Animated Total Score (defaults to Add), (+) button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(style.buttonContainer)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable(onClick = onSubtractTap),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Subtract from ${player.name}",
                        tint = style.content,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .widthIn(min = 64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onScoreTap)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = player.score,
                        transitionSpec = {
                            if (targetState >= initialState) {
                                (slideInVertically { -it / 2 } + fadeIn())
                                    .togetherWith(slideOutVertically { it / 2 } + fadeOut())
                            } else {
                                (slideInVertically { it / 2 } + fadeIn())
                                    .togetherWith(slideOutVertically { -it / 2 } + fadeOut())
                            }
                        },
                        label = "scoreRoll",
                    ) { animatedScore ->
                        Text(
                            text = animatedScore.toString(),
                            color = style.content,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(style.buttonContainer)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable(onClick = onAddTap),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add to ${player.name}",
                        tint = style.content,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScoreEntrySheet(
    player: Player,
    roundNumber: Int,
    roundEdits: List<ScoreHistoryEntry>,
    initialMode: ScoreEntryMode,
    onDismiss: () -> Unit,
    onApply: (ScoreEntryMode, Int) -> Unit,
) {
    var mode by remember { mutableStateOf(initialMode) }
    var rawDigits by remember { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current
    val playerStyle = colorStyleForIndex(player.colorIndex)

    val parsedAmount = parseScoreInput(rawDigits, mode)
    val previewScore = parsedAmount?.let { computeNewScore(player.score, mode, it) }

    val modeAccent = when (mode) {
        ScoreEntryMode.ADD -> EmeraldAccent
        ScoreEntryMode.SUBTRACT -> CrimsonAccent
        ScoreEntryMode.SET -> SkyAccent
    }

    fun appendDigit(digit: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (rawDigits.length >= 7) return
        rawDigits = if (rawDigits == "0") digit else rawDigits + digit
    }

    fun backspace() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (rawDigits.isNotEmpty()) {
            rawDigits = rawDigits.dropLast(1)
        }
    }

    fun toggleSignOrClear() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (mode == ScoreEntryMode.SET) {
            rawDigits = if (rawDigits.startsWith("-")) {
                rawDigits.removePrefix("-")
            } else {
                "-$rawDigits"
            }
        } else {
            rawDigits = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SheetSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
        ) {
            // Player Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(playerStyle.gradientStart)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = player.name,
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val roundSub = if (roundEdits.isNotEmpty()) {
                            "Round $roundNumber: ${formatEditChain(roundEdits)}"
                        } else {
                            "Round $roundNumber · Current: ${player.score}"
                        }
                        Text(
                            text = roundSub,
                            color = MutedText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = player.score.toString(),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-way Mode Switcher: + Add | - Sub | = Set
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppBackground)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ModeSegmentButton(
                    label = "+ Add",
                    selected = mode == ScoreEntryMode.ADD,
                    selectedColor = EmeraldAccent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        mode = ScoreEntryMode.ADD
                        rawDigits = rawDigits.removePrefix("-")
                    },
                )
                ModeSegmentButton(
                    label = "− Sub",
                    selected = mode == ScoreEntryMode.SUBTRACT,
                    selectedColor = CrimsonAccent,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        mode = ScoreEntryMode.SUBTRACT
                        rawDigits = rawDigits.removePrefix("-")
                    },
                )
                ModeSegmentButton(
                    label = "= Set",
                    selected = mode == ScoreEntryMode.SET,
                    selectedColor = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f),
                    onClick = { mode = ScoreEntryMode.SET },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Numeric Display Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = AppBackground,
                border = BorderStroke(1.5.dp, modeAccent.copy(alpha = 0.65f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val prefix = when (mode) {
                        ScoreEntryMode.ADD -> "+ "
                        ScoreEntryMode.SUBTRACT -> "− "
                        ScoreEntryMode.SET -> ""
                    }
                    val displayText = if (rawDigits.isEmpty()) "0" else "$prefix$rawDigits"
                    Text(
                        text = displayText,
                        color = if (rawDigits.isEmpty()) MutedText.copy(alpha = 0.45f) else Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val previewLine = when {
                        parsedAmount == null || previewScore == null -> when (mode) {
                            ScoreEntryMode.ADD -> "Tap digits below or a quick button"
                            ScoreEntryMode.SUBTRACT -> "Tap digits below or a quick button"
                            ScoreEntryMode.SET -> "Enter exact new total score"
                        }
                        mode == ScoreEntryMode.ADD -> "${player.score} + $parsedAmount = $previewScore"
                        mode == ScoreEntryMode.SUBTRACT -> "${player.score} − $parsedAmount = $previewScore"
                        else -> "${player.score} → $previewScore"
                    }
                    Text(
                        text = previewLine,
                        color = if (previewScore != null) modeAccent else MutedText,
                        fontSize = 14.sp,
                        fontWeight = if (previewScore != null) FontWeight.SemiBold else FontWeight.Normal,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick-Tap Chips (1-tap immediate apply)
            if (mode != ScoreEntryMode.SET) {
                val prefix = if (mode == ScoreEntryMode.ADD) "+" else "−"
                val quickSteps = listOf(1, 5, 10, 25, 50)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickSteps.forEach { step ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onApply(mode, step) },
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "$prefix$step",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(vertical = 9.dp),
                            )
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onApply(ScoreEntryMode.SET, 0) },
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "Reset player score to 0",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 9.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Built-in 3x4 Tactile Numpad (zero keyboard flicker!)
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowDigits.forEach { digit ->
                            NumpadKey(
                                modifier = Modifier.weight(1f),
                                onClick = { appendDigit(digit) },
                            ) {
                                Text(
                                    text = digit,
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                // Bottom Row: C or +/- | 0 | Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NumpadKey(
                        modifier = Modifier.weight(1f),
                        containerColor = ElevatedCard,
                        onClick = { toggleSignOrClear() },
                    ) {
                        Text(
                            text = if (mode == ScoreEntryMode.SET) "+/−" else "C",
                            color = MutedText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    NumpadKey(
                        modifier = Modifier.weight(1f),
                        onClick = { appendDigit("0") },
                    ) {
                        Text(
                            text = "0",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    NumpadKey(
                        modifier = Modifier.weight(1f),
                        containerColor = ElevatedCard,
                        onClick = { backspace() },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Confirm CTA
            Button(
                onClick = {
                    val value = parseScoreInput(rawDigits, mode) ?: return@Button
                    onApply(mode, value)
                },
                enabled = parsedAmount != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = modeAccent,
                    disabledContainerColor = modeAccent.copy(alpha = 0.28f),
                    contentColor = Color.White,
                    disabledContentColor = Color.White.copy(alpha = 0.45f),
                ),
            ) {
                val ctaLabel = when {
                    parsedAmount == null -> "Enter a number"
                    mode == ScoreEntryMode.ADD -> "Add $parsedAmount"
                    mode == ScoreEntryMode.SUBTRACT -> "Subtract $parsedAmount"
                    else -> "Set Score to $parsedAmount"
                }
                Text(ctaLabel, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NumpadKey(
    modifier: Modifier = Modifier,
    containerColor: Color = KeySurface,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, SubtleBorder.copy(alpha = 0.7f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoundHistorySheet(
    boardState: ScoreBoardState,
    chronologicalSummaries: List<RoundSummary>,
    topThreeRanks: Map<String, Int>,
    selectedTab: HistoryTab,
    canUndo: Boolean,
    onSelectTab: (HistoryTab) -> Unit,
    onStartNextRound: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    var inspectedCell by remember { mutableStateOf<SelectedRoundCell?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SheetSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Scoresheet",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Round ${boardState.currentRound} · ${boardState.history.size} edits saved",
                        color = MutedText,
                        fontSize = 12.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onStartNextRound,
                        border = BorderStroke(1.dp, SubtleBorder),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("+ Rd ${boardState.currentRound + 1}", color = EmeraldText, fontSize = 13.sp)
                    }
                    if (canUndo) {
                        OutlinedButton(
                            onClick = {
                                inspectedCell = null
                                onUndo()
                            },
                            border = BorderStroke(1.dp, SubtleBorder),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppBackground)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ModeSegmentButton(
                    label = "By Round",
                    selected = selectedTab == HistoryTab.SCORESHEET,
                    selectedColor = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(HistoryTab.SCORESHEET) },
                )
                ModeSegmentButton(
                    label = "All Edits",
                    selected = selectedTab == HistoryTab.LOG,
                    selectedColor = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(HistoryTab.LOG) },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (boardState.history.isEmpty() && boardState.currentRound <= 1) {
                Text(
                    text = "No scores recorded yet. Add points on the board and each round will appear as a column here.",
                    color = MutedText,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else if (selectedTab == HistoryTab.SCORESHEET) {
                RoundHistoryTable(
                    chronologicalRounds = chronologicalSummaries,
                    currentRound = boardState.currentRound,
                    topThreeRanks = topThreeRanks,
                    selectedCell = inspectedCell,
                    onSelectCell = { inspectedCell = it },
                )

                // Detailed Breakdown Banner when user taps any scored round cell
                inspectedCell?.let { detail ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.4f)),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Round ${detail.round} · ${detail.row.playerName}",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Total: ${detail.row.totalAfterRound}",
                                    color = SkyAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Edits: ${formatEditChain(detail.row.edits)}  (Net ${formatSignedDelta(detail.row.delta)})",
                                color = MutedText,
                                fontSize = 13.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = boardState.history,
                        key = { it.id },
                    ) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedCard)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "R${item.round} · ${item.playerName}",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                                Text(
                                    text = "${item.previousScore} → ${item.newScore}",
                                    color = MutedText,
                                    fontSize = 13.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                            Text(
                                text = formatEditToken(item),
                                color = when (item.mode) {
                                    ScoreEntryMode.ADD -> EmeraldText
                                    ScoreEntryMode.SUBTRACT -> CrimsonText
                                    ScoreEntryMode.SET -> SkyAccent
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundHistoryTable(
    chronologicalRounds: List<RoundSummary>,
    currentRound: Int,
    topThreeRanks: Map<String, Int>,
    selectedCell: SelectedRoundCell?,
    onSelectCell: (SelectedRoundCell?) -> Unit,
) {
    val latestSummary = chronologicalRounds.lastOrNull() ?: return
    val players = latestSummary.playerScores

    val horizontalScrollState = rememberScrollState()
    val verticalScrollState = rememberScrollState()

    // Start scrolled to the latest round column on the right when opened or when a new round is added.
    LaunchedEffect(chronologicalRounds.size, horizontalScrollState.maxValue) {
        if (horizontalScrollState.maxValue > 0) {
            horizontalScrollState.scrollTo(horizontalScrollState.maxValue)
        }
    }

    val playerColWidth = 108.dp
    val roundColWidth = 74.dp
    val totalColWidth = 56.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppBackground)
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp)),
    ) {
        // Pinned Header Row: Player | R1 R2 R3 ... | Total
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ElevatedCard)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Player",
                color = MutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .width(playerColWidth)
                    .padding(start = 12.dp, end = 6.dp),
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizontalScrollState),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                chronologicalRounds.forEach { summary ->
                    val isCurrent = summary.round == currentRound
                    Box(
                        modifier = Modifier.width(roundColWidth),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "R${summary.round}",
                            color = if (isCurrent) EmeraldText else MutedText,
                            fontSize = 12.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(SubtleBorder),
            )

            Text(
                text = "Total",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .width(totalColWidth)
                    .padding(start = 4.dp, end = 12.dp),
            )
        }

        HorizontalDivider(color = SubtleBorder)

        // Vertically scrollable player rows with synchronized horizontal scrolling
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(verticalScrollState),
        ) {
            players.forEachIndexed { rowIndex, playerMeta ->
                val style = colorStyleForIndex(playerMeta.colorIndex)
                val rowBg = if (rowIndex % 2 == 0) Color.Transparent else Color(0x0DFFFFFF)
                val rank = topThreeRanks[playerMeta.playerId]

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(rowBg)
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Pinned Player Name + color dot
                    Row(
                        modifier = Modifier
                            .width(playerColWidth)
                            .padding(start = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(style.gradientStart)
                                .border(0.75.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = playerMeta.playerName,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (rank != null) {
                                Text(
                                    text = rankLabel(rank),
                                    color = when (rank) {
                                        1 -> GoldColor
                                        2 -> SilverColor
                                        else -> BronzeColor
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // Scrollable +/- round columns (with multi-edit breakdown underneath)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScrollState),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        chronologicalRounds.forEach { summary ->
                            val cell = summary.playerScores.firstOrNull { it.playerId == playerMeta.playerId }
                            val isSelected = selectedCell?.round == summary.round &&
                                selectedCell.row.playerId == playerMeta.playerId
                            val cellText = when {
                                cell == null || !cell.scoredInRound -> "—"
                                else -> formatSignedDelta(cell.delta)
                            }
                            val cellColor = when {
                                cell == null || !cell.scoredInRound -> MutedText.copy(alpha = 0.42f)
                                cell.delta > 0 -> EmeraldText
                                cell.delta < 0 -> CrimsonText
                                else -> MutedText
                            }
                            val hasMultiEdits = cell != null &&
                                (cell.edits.size > 1 || cell.edits.any { it.mode == ScoreEntryMode.SET })

                            Column(
                                modifier = Modifier
                                    .width(roundColWidth)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) SkyAccent.copy(alpha = 0.16f) else Color.Transparent)
                                    .clickable(enabled = cell != null && cell.scoredInRound) {
                                        if (cell != null) {
                                            onSelectCell(
                                                if (isSelected) null else SelectedRoundCell(summary.round, cell),
                                            )
                                        }
                                    }
                                    .padding(horizontal = 3.dp, vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = cellText,
                                    color = cellColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                                if (hasMultiEdits && cell != null) {
                                    Text(
                                        text = formatEditChain(cell.edits, separator = ""),
                                        color = MutedText.copy(alpha = 0.85f),
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(SubtleBorder),
                    )

                    // Pinned Current Total
                    Text(
                        text = playerMeta.totalAfterRound.toString(),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .width(totalColWidth)
                            .padding(start = 4.dp, end = 12.dp),
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = if (chronologicalRounds.size > 2) {
            "Swipe rounds left/right · Tap any round cell to view edits"
        } else {
            "Tap any round cell to inspect edits"
        },
        color = MutedText,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ModeSegmentButton(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) selectedColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else MutedText,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerEditorSheet(
    title: String,
    initialName: String,
    initialColorIndex: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onSave: (String, Int) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedColor by remember { mutableIntStateOf(initialColorIndex) }
    val focusRequester = remember { FocusRequester() }
    val previewStyle = colorStyleForIndex(selectedColor)

    LaunchedEffect(Unit) {
        delay(80)
        focusRequester.requestFocus()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SheetSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (canDelete || canMoveUp || canMoveDown) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onMoveUp != null) {
                            IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move up",
                                    tint = if (canMoveUp) Color.White else MutedText.copy(alpha = 0.35f),
                                )
                            }
                        }
                        if (onMoveDown != null) {
                            IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move down",
                                    tint = if (canMoveDown) Color.White else MutedText.copy(alpha = 0.35f),
                                )
                            }
                        }
                        if (canDelete && onDelete != null) {
                            IconButton(onClick = onDelete) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete player",
                                    tint = CrimsonText,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Live Card Color Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(previewStyle.gradientStart, previewStyle.gradientEnd),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = name.ifBlank { "Player Name" },
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = previewStyle.name,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(32) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = true,
                label = { Text("Player name", color = MutedText) },
                textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onSave(name, selectedColor) },
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SkyAccent,
                    unfocusedBorderColor = SubtleBorder,
                    focusedContainerColor = AppBackground,
                    unfocusedContainerColor = AppBackground,
                ),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Card color",
                color = MutedText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp),
            ) {
                itemsIndexed(PlayerColorPalette) { index, style ->
                    val isSelected = index == selectedColor
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(style.gradientStart, style.gradientEnd),
                                ),
                            )
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.22f),
                                shape = CircleShape,
                            )
                            .clickable { selectedColor = index },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = style.name,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onSave(name, selectedColor) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
            ) {
                Text("Save Player", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
