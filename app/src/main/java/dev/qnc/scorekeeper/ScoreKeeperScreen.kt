package dev.qnc.scorekeeper

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Undo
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.UUID

private val AppBackground = Color(0xFF121619)
private val DialogSurface = Color(0xFF1C2126)
private val MutedText = Color(0xFF9BA4AE)
private val SubtleBorder = Color(0xFF2D353D)

private data class ActiveScoreEntry(
    val player: Player,
    val initialMode: ScoreEntryMode,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreKeeperScreen(
    storage: ScoreStorage,
) {
    var boardState by remember { mutableStateOf(storage.load()) }

    fun updateState(transform: (ScoreBoardState) -> ScoreBoardState) {
        val next = transform(boardState)
        boardState = next
        storage.save(next)
    }

    var activeScoreEntry by remember { mutableStateOf<ActiveScoreEntry?>(null) }
    var showAddPlayerDialog by remember { mutableStateOf(false) }
    var editingPlayer by remember { mutableStateOf<Player?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearPlayersConfirm by remember { mutableStateOf(false) }

    val leaderIds = remember(boardState.players, boardState.highestWins) {
        findLeaderIds(boardState.players, boardState.highestWins)
    }

    val leaderTitle = remember(boardState.players, leaderIds) {
        when {
            boardState.players.isEmpty() -> "Score Keeper"
            leaderIds.isEmpty() -> "Tied"
            leaderIds.size == 1 -> boardState.players.first { it.id == leaderIds.first() }.name
            else -> "${leaderIds.size} Tied"
        }
    }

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
            timestampMs = System.currentTimeMillis(),
        )
        updateState { state ->
            state.copy(
                players = state.players.map { p ->
                    if (p.id == player.id) p.copy(score = newScore) else p
                },
                history = (listOf(entry) + state.history).take(60),
            )
        }
    }

    fun undoLastChange() {
        val latest = boardState.history.firstOrNull() ?: return
        updateState { state ->
            state.copy(
                players = state.players.map { p ->
                    if (p.id == latest.playerId) p.copy(score = latest.previousScore) else p
                },
                history = state.history.drop(1),
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar matching the clean minimal layout of the reference screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Quick Highest / Lowest toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            updateState { it.copy(highestWins = !it.highestWins) }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (boardState.highestWins) "High" else "Low",
                        color = Color(0xFFE6ECF2),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Toggle highest or lowest wins",
                        tint = MutedText,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // Center: Current leader & mode
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            updateState { it.copy(highestWins = !it.highestWins) }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = leaderTitle,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (boardState.highestWins) "Highest" else "Lowest",
                        color = MutedText,
                        fontSize = 12.sp,
                    )
                }

                // Right actions: Add player, History/Undo, Menu
                IconButton(onClick = { showAddPlayerDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add player",
                        tint = Color(0xFFE6ECF2),
                        modifier = Modifier.size(26.dp),
                    )
                }

                IconButton(onClick = { showHistorySheet = true }) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Score history and undo",
                        tint = if (boardState.history.isNotEmpty()) Color(0xFFE6ECF2) else MutedText,
                        modifier = Modifier.size(23.dp),
                    )
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = Color(0xFFE6ECF2),
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = DialogSurface,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Reset all scores to 0", color = Color.White) },
                            onClick = {
                                showMenu = false
                                showResetConfirm = true
                            },
                        )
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
                        if (boardState.history.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Undo last score change", color = Color.White) },
                                onClick = {
                                    showMenu = false
                                    undoLastChange()
                                },
                            )
                        }
                        HorizontalDivider(color = SubtleBorder)
                        DropdownMenuItem(
                            text = { Text("Clear all players", color = Color(0xFFFF7A7A)) },
                            onClick = {
                                showMenu = false
                                showClearPlayersConfirm = true
                            },
                        )
                    }
                }
            }

            // Player Cards List
            if (boardState.players.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No players yet",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap + to add players and start keeping score.",
                            color = MutedText,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { showAddPlayerDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A8B51)),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Player", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 4.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = boardState.players,
                        key = { _, player -> player.id },
                    ) { _, player ->
                        PlayerScoreCard(
                            player = player,
                            isLeader = player.id in leaderIds,
                            onEditPlayer = { editingPlayer = player },
                            onSubtractTap = {
                                activeScoreEntry = ActiveScoreEntry(player, ScoreEntryMode.SUBTRACT)
                            },
                            onScoreTap = {
                                activeScoreEntry = ActiveScoreEntry(player, ScoreEntryMode.SET)
                            },
                            onAddTap = {
                                activeScoreEntry = ActiveScoreEntry(player, ScoreEntryMode.ADD)
                            },
                        )
                    }
                }
            }
        }
    }

    // Fast Numeric Score Entry Dialog
    activeScoreEntry?.let { entry ->
        val latestPlayer = boardState.players.find { it.id == entry.player.id } ?: entry.player
        ScoreEntryDialog(
            player = latestPlayer,
            initialMode = entry.initialMode,
            onDismiss = { activeScoreEntry = null },
            onApply = { mode, amount ->
                applyScoreChange(latestPlayer, mode, amount)
                activeScoreEntry = null
            },
        )
    }

    // Add Player Dialog
    if (showAddPlayerDialog) {
        val nextColorIndex = remember(boardState.players) {
            val used = boardState.players.map { it.colorIndex }.toSet()
            (0 until PlayerColorPalette.size).firstOrNull { it !in used }
                ?: (boardState.players.size % PlayerColorPalette.size)
        }
        PlayerEditorDialog(
            title = "Add Player",
            initialName = "",
            initialColorIndex = nextColorIndex,
            canMoveUp = false,
            canMoveDown = false,
            canDelete = false,
            onDismiss = { showAddPlayerDialog = false },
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
                showAddPlayerDialog = false
            },
        )
    }

    // Edit Player Dialog
    editingPlayer?.let { target ->
        val idx = boardState.players.indexOfFirst { it.id == target.id }
        if (idx >= 0) {
            PlayerEditorDialog(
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

    // Score History & Undo Bottom Sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = DialogSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Score History",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (boardState.history.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { undoLastChange() },
                            border = BorderStroke(1.dp, SubtleBorder),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Undo,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Undo Last", color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (boardState.history.isEmpty()) {
                    Text(
                        text = "No score changes yet.",
                        color = MutedText,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        itemsIndexed(boardState.history) { _, item ->
                            val actionLabel = when (item.mode) {
                                ScoreEntryMode.ADD -> "+${item.inputValue}"
                                ScoreEntryMode.SUBTRACT -> "−${item.inputValue}"
                                ScoreEntryMode.SET -> "set to ${item.inputValue}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF262C33))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.playerName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                    )
                                    Text(
                                        text = "${item.previousScore} → ${item.newScore}",
                                        color = MutedText,
                                        fontSize = 13.sp,
                                    )
                                }
                                Text(
                                    text = actionLabel,
                                    color = when (item.mode) {
                                        ScoreEntryMode.ADD -> Color(0xFF5AE2A0)
                                        ScoreEntryMode.SUBTRACT -> Color(0xFFFF8686)
                                        ScoreEntryMode.SET -> Color(0xFF7AC5F8)
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Reset Scores Confirmation
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = DialogSurface,
            title = { Text("Reset all scores?", color = Color.White) },
            text = {
                Text(
                    "Set every player's score back to 0 and clear score history.",
                    color = MutedText,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        updateState { state ->
                            state.copy(
                                players = state.players.map { it.copy(score = 0) },
                                history = emptyList(),
                            )
                        }
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB81D1D)),
                ) {
                    Text("Reset to 0", color = Color.White)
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
            containerColor = DialogSurface,
            title = { Text("Clear all players?", color = Color.White) },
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
                            state.copy(players = emptyList(), history = emptyList())
                        }
                        showClearPlayersConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB81D1D)),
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
private fun PlayerScoreCard(
    player: Player,
    isLeader: Boolean,
    onEditPlayer: () -> Unit,
    onSubtractTap: () -> Unit,
    onScoreTap: () -> Unit,
    onAddTap: () -> Unit,
) {
    val style = colorStyleForIndex(player.colorIndex)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 82.dp),
        shape = RoundedCornerShape(22.dp),
        color = style.container,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: optional leader dot + player name (tap to rename/recolor/delete)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onEditPlayer)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLeader) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(style.content),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = player.name,
                    color = style.content,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: (-) button, tappable score number, (+) button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(style.buttonContainer)
                        .clickable(onClick = onSubtractTap),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Subtract from ${player.name}",
                        tint = style.content,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .widthIn(min = 66.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onScoreTap)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = player.score.toString(),
                        color = style.content,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(style.buttonContainer)
                        .clickable(onClick = onAddTap),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add to ${player.name}",
                        tint = style.content,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreEntryDialog(
    player: Player,
    initialMode: ScoreEntryMode,
    onDismiss: () -> Unit,
    onApply: (ScoreEntryMode, Int) -> Unit,
) {
    var mode by remember { mutableStateOf(initialMode) }
    var textValue by remember { mutableStateOf(TextFieldValue("")) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val playerStyle = colorStyleForIndex(player.colorIndex)

    LaunchedEffect(Unit) {
        delay(80)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val parsedAmount = parseScoreInput(textValue.text, mode)
    val previewScore = parsedAmount?.let { computeNewScore(player.score, mode, it) }

    val modeAccent = when (mode) {
        ScoreEntryMode.ADD -> Color(0xFF0E9F5D)
        ScoreEntryMode.SUBTRACT -> Color(0xFFD63B3B)
        ScoreEntryMode.SET -> Color(0xFF2B88D8)
    }

    fun submitIfValid() {
        val value = parseScoreInput(textValue.text, mode) ?: return
        onApply(mode, value)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(playerStyle.container)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = player.name,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Current score: ${player.score}",
                        color = MutedText,
                        fontSize = 13.sp,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 3-way Mode Selector: + Add | - Sub | = Set
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF121619))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ModeSegmentButton(
                        label = "+ Add",
                        selected = mode == ScoreEntryMode.ADD,
                        selectedColor = Color(0xFF0E9F5D),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            mode = ScoreEntryMode.ADD
                            if (textValue.text.startsWith("-")) {
                                val cleaned = textValue.text.removePrefix("-")
                                textValue = TextFieldValue(cleaned, TextRange(cleaned.length))
                            }
                        },
                    )
                    ModeSegmentButton(
                        label = "− Sub",
                        selected = mode == ScoreEntryMode.SUBTRACT,
                        selectedColor = Color(0xFFD63B3B),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            mode = ScoreEntryMode.SUBTRACT
                            if (textValue.text.startsWith("-")) {
                                val cleaned = textValue.text.removePrefix("-")
                                textValue = TextFieldValue(cleaned, TextRange(cleaned.length))
                            }
                        },
                    )
                    ModeSegmentButton(
                        label = "= Set",
                        selected = mode == ScoreEntryMode.SET,
                        selectedColor = Color(0xFF2B88D8),
                        modifier = Modifier.weight(1f),
                        onClick = { mode = ScoreEntryMode.SET },
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Numeric Input Field (auto-focused)
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { incoming ->
                        val filtered = buildString {
                            incoming.text.forEachIndexed { i, ch ->
                                when {
                                    ch.isDigit() -> append(ch)
                                    ch == '-' && i == 0 && mode == ScoreEntryMode.SET -> append(ch)
                                }
                            }
                        }.take(9)
                        textValue = incoming.copy(
                            text = filtered,
                            selection = TextRange(filtered.length),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = when (mode) {
                                ScoreEntryMode.ADD -> "Amount to add"
                                ScoreEntryMode.SUBTRACT -> "Amount to subtract"
                                ScoreEntryMode.SET -> "New score"
                            },
                            color = MutedText.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            fontSize = 18.sp,
                        )
                    },
                    trailingIcon = if (mode == ScoreEntryMode.SET) {
                        {
                            TextButton(
                                onClick = {
                                    val toggled = if (textValue.text.startsWith("-")) {
                                        textValue.text.removePrefix("-")
                                    } else {
                                        "-${textValue.text}"
                                    }
                                    textValue = TextFieldValue(toggled, TextRange(toggled.length))
                                },
                            ) {
                                Text("+/−", color = Color(0xFF7AC5F8), fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        null
                    },
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = "tnum",
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { submitIfValid() },
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = modeAccent,
                        unfocusedBorderColor = SubtleBorder,
                        cursorColor = modeAccent,
                        focusedContainerColor = Color(0xFF14191E),
                        unfocusedContainerColor = Color(0xFF14191E),
                    ),
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Live Preview Line
                val previewText = when {
                    parsedAmount == null || previewScore == null -> when (mode) {
                        ScoreEntryMode.ADD -> "Type points to add, or tap a quick button"
                        ScoreEntryMode.SUBTRACT -> "Type points to subtract, or tap a quick button"
                        ScoreEntryMode.SET -> "Type the exact new score"
                    }
                    mode == ScoreEntryMode.ADD -> "${player.score} + $parsedAmount = $previewScore"
                    mode == ScoreEntryMode.SUBTRACT -> "${player.score} − $parsedAmount = $previewScore"
                    else -> "${player.score} → $previewScore"
                }

                Text(
                    text = previewText,
                    color = if (previewScore != null) Color.White else MutedText,
                    fontSize = if (previewScore != null) 16.sp else 12.sp,
                    fontWeight = if (previewScore != null) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(12.dp))

                // One-tap Quick Chips for fast common jumps
                if (mode != ScoreEntryMode.SET) {
                    val prefix = if (mode == ScoreEntryMode.ADD) "+" else "−"
                    val quickValues = listOf(1, 5, 10, 25)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickValues.forEach { step ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onApply(mode, step) },
                                color = Color(0xFF262D34),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = "$prefix$step",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onApply(ScoreEntryMode.SET, 0) },
                        color = Color(0xFF262D34),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "Reset to 0",
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { submitIfValid() },
                enabled = parsedAmount != null,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = modeAccent,
                    disabledContainerColor = modeAccent.copy(alpha = 0.35f),
                ),
            ) {
                val label = when {
                    parsedAmount == null -> "Apply"
                    mode == ScoreEntryMode.ADD -> "Add $parsedAmount"
                    mode == ScoreEntryMode.SUBTRACT -> "Subtract $parsedAmount"
                    else -> "Set $parsedAmount"
                }
                Text(label, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedText)
            }
        },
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

@Composable
private fun PlayerEditorDialog(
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

    LaunchedEffect(Unit) {
        delay(80)
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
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
                                    tint = Color(0xFFFF7A7A),
                                )
                            }
                        }
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine = true,
                    label = { Text("Player name", color = MutedText) },
                    textStyle = TextStyle(color = Color.White, fontSize = 18.sp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSave(name, selectedColor) },
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF53A3D8),
                        unfocusedBorderColor = SubtleBorder,
                        focusedContainerColor = Color(0xFF14191E),
                        unfocusedContainerColor = Color(0xFF14191E),
                    ),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Card color",
                    color = MutedText,
                    fontSize = 13.sp,
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                ) {
                    itemsIndexed(PlayerColorPalette) { index, style ->
                        val isSelected = index == selectedColor
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(style.container)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                )
                                .clickable { selectedColor = index },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = style.name,
                                    tint = style.content,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, selectedColor) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A8B51)),
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedText)
            }
        },
    )
}
