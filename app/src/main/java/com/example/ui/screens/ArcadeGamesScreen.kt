package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.ArcadeGameType
import com.example.model.ArcadeHighScores
import com.example.model.BusStopZone
import com.example.model.ObstacleStyle
import com.example.model.PickupStyle
import com.example.model.RoadObstacle
import com.example.model.RoadPickup
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.abs
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcadeGamesScreen(
    initialGameId: String?,
    highScores: ArcadeHighScores,
    onRecordScore: (ArcadeGameType, Int, Int) -> Boolean,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val glass = LocalGlassTokens.current
    val isMr = lang == AppLanguage.MARATHI

    var activeGame by remember(initialGameId) {
        mutableStateOf(ArcadeGameType.fromId(initialGameId))
    }

    BackHandler(enabled = activeGame != null) {
        activeGame = null
    }

    if (activeGame == null) {
        // ─── 3-Game Arcade Hub Selector ───────────────────────────────────────
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = glass.glassDockFill),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("arcade_hub_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = if (isMr) "गेम्स झोन — 3 व्हेईकल गेम्स" else "Games Zone — 3 Vehicle Games",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isMr) "कार रेस • सिटी बस ड्रायव्हर • सुपर बाईक रायडर" else "Car Race • City Bus Driver • Super Bike Rider",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("arcade_hub_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(ArcadeGameType.entries, key = { it.id }) { game ->
                    val accent = Color(game.accentHex)
                    val best = highScores.bestFor(game)
                    LuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("arcade_game_card_${game.id}"),
                        cornerRadius = 22.dp,
                        accentTint = accent,
                        onClick = { activeGame = game }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = gameIcon(game),
                                    contentDescription = game.titleEn,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isMr) game.titleMr else game.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isMr) game.subtitleMr else game.subtitleEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isMr) "बेस्ट स्कोर: $best" else "Best Score: $best",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Button(
                                onClick = { activeGame = game },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("play_game_${game.id}")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isMr) "खेळा" else "Play", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    } else {
        // ─── Live 60 FPS Playable Game Screen ─────────────────────────────────
        PlayableVehicleGameCanvas(
            gameType = activeGame!!,
            previousBest = highScores.bestFor(activeGame!!),
            isMr = isMr,
            onRecordScore = onRecordScore,
            onSwitchGame = { next -> activeGame = next },
            onExitToHub = { activeGame = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayableVehicleGameCanvas(
    gameType: ArcadeGameType,
    previousBest: Int,
    isMr: Boolean,
    onRecordScore: (ArcadeGameType, Int, Int) -> Boolean,
    onSwitchGame: (ArcadeGameType) -> Unit,
    onExitToHub: () -> Unit
) {
    val accent = Color(gameType.accentHex)

    // Core simulation state (reset cleanly when gameType or restartCounter changes)
    var restartCounter by remember(gameType) { mutableIntStateOf(0) }
    var isPaused by remember(gameType, restartCounter) { mutableStateOf(false) }
    var isGameOver by remember(gameType, restartCounter) { mutableStateOf(false) }
    var gameOverReason by remember(gameType, restartCounter) { mutableStateOf("") }
    var isNewRecord by remember(gameType, restartCounter) { mutableStateOf(false) }

    var score by remember(gameType, restartCounter) { mutableIntStateOf(0) }
    var scoreAccumulator by remember(gameType, restartCounter) { mutableFloatStateOf(0f) }
    var passengersPicked by remember(gameType, restartCounter) { mutableIntStateOf(0) }

    var targetLane by remember(gameType, restartCounter) { mutableIntStateOf(1) }
    var laneFloat by remember(gameType, restartCounter) { mutableFloatStateOf(1f) }
    var leanDegrees by remember(gameType, restartCounter) { mutableFloatStateOf(0f) }

    // Energy / Nitro (Car), Fuel (Bus), Jump Charge (Bike)
    var meter by remember(gameType, restartCounter) {
        mutableFloatStateOf(
            when (gameType) {
                ArcadeGameType.CAR_RACE -> 0.55f
                ArcadeGameType.BUS_SIM -> 1.0f
                ArcadeGameType.BIKE_STUNT -> 1.0f
            }
        )
    }
    var boostTimer by remember(gameType, restartCounter) { mutableFloatStateOf(0f) }
    var jumpTimer by remember(gameType, restartCounter) { mutableFloatStateOf(0f) } // Bike jump 0..0.75s
    var roadScroll by remember(gameType, restartCounter) { mutableFloatStateOf(0f) }
    var elapsedTime by remember(gameType, restartCounter) { mutableFloatStateOf(0f) }
    var toastBanner by remember(gameType, restartCounter) { mutableStateOf<String?>(null) }
    var toastTimer by remember(gameType, restartCounter) { mutableFloatStateOf(0f) }

    var nextEntityId by remember(gameType, restartCounter) { mutableLongStateOf(1L) }
    var obstacleSpawnTimer by remember(gameType, restartCounter) { mutableFloatStateOf(0.8f) }
    var pickupSpawnTimer by remember(gameType, restartCounter) { mutableFloatStateOf(1.2f) }
    var busStopSpawnTimer by remember(gameType, restartCounter) { mutableFloatStateOf(2.8f) }

    var obstacles by remember(gameType, restartCounter) { mutableStateOf<List<RoadObstacle>>(emptyList()) }
    var pickups by remember(gameType, restartCounter) { mutableStateOf<List<RoadPickup>>(emptyList()) }
    var busStops by remember(gameType, restartCounter) { mutableStateOf<List<BusStopZone>>(emptyList()) }

    fun triggerSpecialAction() {
        if (isPaused || isGameOver) return
        when (gameType) {
            ArcadeGameType.CAR_RACE -> {
                if (meter >= 0.25f && boostTimer <= 0f) {
                    boostTimer = 2.6f
                    meter = (meter - 0.35f).coerceAtLeast(0f)
                    toastBanner = if (isMr) "नायट्रो बूस्ट! 2x स्कोर" else "NITRO BOOST! 2x Score"
                    toastTimer = 1.6f
                }
            }
            ArcadeGameType.BUS_SIM -> {
                if (meter >= 0.2f && boostTimer <= 0f) {
                    boostTimer = 1.8f
                    meter = (meter - 0.08f).coerceAtLeast(0.05f)
                    toastBanner = if (isMr) "एक्सप्रेस बूस्ट!" else "EXPRESS BOOST!"
                    toastTimer = 1.2f
                }
            }
            ArcadeGameType.BIKE_STUNT -> {
                if (jumpTimer <= 0f && meter >= 0.3f) {
                    jumpTimer = 0.72f
                    meter = (meter - 0.35f).coerceAtLeast(0f)
                    score += 35
                    toastBanner = if (isMr) "सुपर जंप +35!" else "STUNT JUMP +35!"
                    toastTimer = 1.1f
                }
            }
        }
    }

    fun endGame(reasonEn: String, reasonMr: String) {
        if (isGameOver) return
        isGameOver = true
        gameOverReason = if (isMr) reasonMr else reasonEn
        isNewRecord = onRecordScore(gameType, score, passengersPicked)
    }

    // 60 FPS Real-Time Game Physics Loop
    LaunchedEffect(gameType, restartCounter, isPaused, isGameOver) {
        if (isPaused || isGameOver) return@LaunchedEffect
        var lastNanos = 0L
        while (!isPaused && !isGameOver) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = frameNanos
                elapsedTime += dt

                // Speed curve scales smoothly with score
                val baseSpeed = when (gameType) {
                    ArcadeGameType.CAR_RACE -> 0.56f + (score / 2200f).coerceAtMost(0.45f)
                    ArcadeGameType.BUS_SIM -> 0.44f + (score / 2800f).coerceAtMost(0.32f)
                    ArcadeGameType.BIKE_STUNT -> 0.64f + (score / 2000f).coerceAtMost(0.50f)
                }
                val boostMult = if (boostTimer > 0f) 1.55f else 1f
                val worldSpeed = baseSpeed * boostMult
                roadScroll += worldSpeed * dt

                // Timers
                if (boostTimer > 0f) boostTimer = (boostTimer - dt).coerceAtLeast(0f)
                if (jumpTimer > 0f) jumpTimer = (jumpTimer - dt).coerceAtLeast(0f)
                if (toastTimer > 0f) {
                    toastTimer -= dt
                    if (toastTimer <= 0f) toastBanner = null
                }

                // Meter dynamics
                when (gameType) {
                    ArcadeGameType.CAR_RACE -> {
                        meter = (meter + dt * 0.045f).coerceAtMost(1f)
                    }
                    ArcadeGameType.BUS_SIM -> {
                        meter = (meter - dt * 0.032f).coerceAtLeast(0f)
                        if (meter <= 0f) {
                            endGame("Out of Fuel! Pick up green fuel cans or stop at Bus Stops.", "इंधन संपले! हिरवे फ्युएल कॅन किंवा बस स्टॉपवर थांबा.")
                            return@withFrameNanos
                        }
                    }
                    ArcadeGameType.BIKE_STUNT -> {
                        meter = (meter + dt * 0.22f).coerceAtMost(1f)
                    }
                }

                // Distance score
                val mult = if (boostTimer > 0f) 2f else 1f
                scoreAccumulator += worldSpeed * dt * 28f * mult
                if (scoreAccumulator >= 1f) {
                    val add = scoreAccumulator.toInt()
                    score += add
                    scoreAccumulator -= add
                }

                // Smooth lateral steering & lean angle
                val steerSpeed = when (gameType) {
                    ArcadeGameType.CAR_RACE -> 10.5f
                    ArcadeGameType.BUS_SIM -> 7.2f
                    ArcadeGameType.BIKE_STUNT -> 13.5f
                }
                val diff = targetLane - laneFloat
                laneFloat += diff * (steerSpeed * dt).coerceAtMost(1f)
                leanDegrees = (diff * 16f).coerceIn(-16f, 16f)

                // Spawn Obstacles
                obstacleSpawnTimer -= dt
                if (obstacleSpawnTimer <= 0f) {
                    val lane = Random.nextInt(0, 3)
                    val style = when (gameType) {
                        ArcadeGameType.CAR_RACE -> listOf(
                            ObstacleStyle.SEDAN_BLUE,
                            ObstacleStyle.SEDAN_WHITE,
                            ObstacleStyle.TRUCK_ORANGE
                        ).random()
                        ArcadeGameType.BUS_SIM -> listOf(
                            ObstacleStyle.AUTO_YELLOW,
                            ObstacleStyle.SEDAN_WHITE,
                            ObstacleStyle.ROAD_BARRIER
                        ).random()
                        ArcadeGameType.BIKE_STUNT -> listOf(
                            ObstacleStyle.SEDAN_BLUE,
                            ObstacleStyle.ROAD_BARRIER,
                            ObstacleStyle.TRUCK_ORANGE
                        ).random()
                    }
                    // Prevent completely impossible 3-lane wall at top
                    val recentTopLanes = obstacles.filter { it.yNorm < 0.24f }.map { it.lane }.toSet()
                    if (recentTopLanes.size < 2 || lane in recentTopLanes) {
                        obstacles = obstacles + RoadObstacle(
                            id = nextEntityId++,
                            lane = lane,
                            yNorm = -0.14f,
                            speedFactor = if (style == ObstacleStyle.ROAD_BARRIER) 1.0f else Random.nextFloat() * 0.18f + 0.72f,
                            style = style
                        )
                    }
                    val minInterval = when (gameType) {
                        ArcadeGameType.CAR_RACE -> 0.72f
                        ArcadeGameType.BUS_SIM -> 0.96f
                        ArcadeGameType.BIKE_STUNT -> 0.65f
                    }
                    obstacleSpawnTimer = (minInterval + Random.nextFloat() * 0.45f) / boostMult
                }

                // Spawn Pickups
                pickupSpawnTimer -= dt
                if (pickupSpawnTimer <= 0f) {
                    val lane = Random.nextInt(0, 3)
                    val style = when (gameType) {
                        ArcadeGameType.CAR_RACE -> if (Random.nextFloat() < 0.3f) PickupStyle.NITRO else PickupStyle.COIN
                        ArcadeGameType.BUS_SIM -> if (Random.nextFloat() < 0.48f) PickupStyle.FUEL else PickupStyle.COIN
                        ArcadeGameType.BIKE_STUNT -> if (Random.nextFloat() < 0.35f) PickupStyle.STAR else PickupStyle.COIN
                    }
                    pickups = pickups + RoadPickup(
                        id = nextEntityId++,
                        lane = lane,
                        yNorm = -0.08f,
                        style = style
                    )
                    pickupSpawnTimer = 1.1f + Random.nextFloat() * 0.9f
                }

                // Spawn Bus Stops (Bus Simulator mode only)
                if (gameType == ArcadeGameType.BUS_SIM) {
                    busStopSpawnTimer -= dt
                    if (busStopSpawnTimer <= 0f) {
                        busStops = busStops + BusStopZone(
                            id = nextEntityId++,
                            yNorm = -0.12f,
                            passengerCount = Random.nextInt(1, 4)
                        )
                        busStopSpawnTimer = 4.2f + Random.nextFloat() * 2.0f
                    }
                }

                // Advance & evaluate Bus Stops
                if (busStops.isNotEmpty()) {
                    busStops = busStops.mapNotNull { stop ->
                        val nextY = stop.yNorm + worldSpeed * dt
                        if (nextY > 1.18f) null
                        else {
                            val inZone = !stop.served && abs(nextY - 0.78f) < 0.085f && abs(laneFloat - 2f) < 0.42f
                            if (inZone) {
                                val bonus = stop.passengerCount * 45
                                score += bonus
                                passengersPicked += stop.passengerCount
                                meter = (meter + 0.22f).coerceAtMost(1f)
                                toastBanner = if (isMr) "+${stop.passengerCount} प्रवासी • +$bonus!" else "+${stop.passengerCount} Boarded • +$bonus!"
                                toastTimer = 1.4f
                                stop.copy(yNorm = nextY, served = true)
                            } else {
                                stop.copy(yNorm = nextY)
                            }
                        }
                    }
                }

                // Advance & evaluate Pickups
                if (pickups.isNotEmpty()) {
                    pickups = pickups.mapNotNull { p ->
                        val nextY = p.yNorm + worldSpeed * dt
                        if (nextY > 1.12f) null
                        else {
                            val hit = abs(nextY - 0.78f) < 0.075f && abs(p.lane - laneFloat) < 0.45f
                            if (hit) {
                                when (p.style) {
                                    PickupStyle.COIN -> {
                                        score += 25
                                    }
                                    PickupStyle.NITRO -> {
                                        meter = (meter + 0.38f).coerceAtMost(1f)
                                        score += 30
                                        toastBanner = if (isMr) "+नायट्रो चार्ज!" else "+NITRO CHARGED!"
                                        toastTimer = 1.0f
                                    }
                                    PickupStyle.FUEL -> {
                                        meter = (meter + 0.34f).coerceAtMost(1f)
                                        score += 20
                                        toastBanner = if (isMr) "+इंधन भरले!" else "+FUEL REFILLED!"
                                        toastTimer = 1.0f
                                    }
                                    PickupStyle.STAR -> {
                                        score += 60
                                        toastBanner = if (isMr) "स्टार बोनस +60!" else "STAR BONUS +60!"
                                        toastTimer = 1.0f
                                    }
                                }
                                null
                            } else {
                                p.copy(yNorm = nextY)
                            }
                        }
                    }
                }

                // Advance & evaluate Obstacles + Collisions + Bike Near-Miss
                val playerHitHeight = when (gameType) {
                    ArcadeGameType.CAR_RACE -> 0.088f
                    ArcadeGameType.BUS_SIM -> 0.115f
                    ArcadeGameType.BIKE_STUNT -> 0.075f
                }
                val isInvulnerable = (gameType == ArcadeGameType.CAR_RACE && boostTimer > 0f) ||
                    (gameType == ArcadeGameType.BIKE_STUNT && jumpTimer > 0f)

                var crashed = false
                obstacles = obstacles.mapNotNull { obs ->
                    val nextY = obs.yNorm + worldSpeed * obs.speedFactor * dt
                    if (nextY > 1.18f) null
                    else {
                        val sameLane = abs(obs.lane - laneFloat) < 0.42f
                        val yOverlap = abs(nextY - 0.78f) < playerHitHeight
                        if (sameLane && yOverlap) {
                            if (isInvulnerable) {
                                // Smash through during Nitro or jump over on Bike!
                                score += 40
                                toastBanner = if (gameType == ArcadeGameType.BIKE_STUNT) {
                                    if (isMr) "जंप ओव्हर +40!" else "JUMP CLEAR +40!"
                                } else {
                                    if (isMr) "नायट्रो स्मॅश +40!" else "NITRO SMASH +40!"
                                }
                                toastTimer = 0.9f
                                null
                            } else {
                                crashed = true
                                obs.copy(yNorm = nextY)
                            }
                        } else {
                            // Near-miss combo for Bike Rider
                            var updated = obs.copy(yNorm = nextY)
                            if (
                                gameType == ArcadeGameType.BIKE_STUNT &&
                                !obs.nearMissAwarded &&
                                nextY > 0.80f &&
                                abs(obs.lane - laneFloat) in 0.55f..1.25f
                            ) {
                                score += 50
                                toastBanner = if (isMr) "क्लोज पास +50!" else "NEAR MISS +50!"
                                toastTimer = 0.85f
                                updated = updated.copy(nearMissAwarded = true)
                            }
                            updated
                        }
                    }
                }

                if (crashed) {
                    endGame(
                        reasonEn = "Crash! Watch out for oncoming traffic.",
                        reasonMr = "टक्कर झाली! पुन्हा प्रयत्न करा."
                    )
                }
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFF0A0D18),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xEE111625)),
                navigationIcon = {
                    IconButton(
                        onClick = onExitToHub,
                        modifier = Modifier.testTag("game_exit_to_hub_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Games Hub",
                            tint = Color.White
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(gameIcon(gameType), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = if (isMr) gameType.titleMr else gameType.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = if (isMr) "स्कोर: $score  •  बेस्ट: ${maxOf(previousBest, score)}" else "Score: $score  •  Best: ${maxOf(previousBest, score)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE047),
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { if (!isGameOver) isPaused = !isPaused },
                        modifier = Modifier.testTag("game_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isPaused) "Resume" else "Pause",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { restartCounter++ },
                        modifier = Modifier.testTag("game_restart_top_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Restart",
                            tint = Color.White
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact HUD Bar (Nitro / Fuel / Jump + Passengers for Bus)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF151B2E))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (gameType == ArcadeGameType.BUS_SIM) Icons.Filled.LocalGasStation else Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = if (gameType == ArcadeGameType.BUS_SIM && meter < 0.25f) Color(0xFFEF4444) else accent,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (gameType) {
                            ArcadeGameType.CAR_RACE -> if (isMr) "नायट्रो मीटर" else "Nitro Gauge"
                            ArcadeGameType.BUS_SIM -> if (isMr) "बस इंधन (Fuel)" else "Bus Fuel"
                            ArcadeGameType.BIKE_STUNT -> if (isMr) "जंप एनर्जी" else "Stunt Jump Energy"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                    LinearProgressIndicator(
                        progress = { meter.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (gameType == ArcadeGameType.BUS_SIM && meter < 0.25f) Color(0xFFEF4444) else accent,
                        trackColor = Color(0xFF334155)
                    )
                }
                if (gameType == ArcadeGameType.BUS_SIM) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1E293B)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.People, contentDescription = null, tint = Color(0xFFFDE047), modifier = Modifier.size(15.dp))
                            Text(
                                text = "$passengersPicked",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live Game Canvas (supports drag/swipe steering too!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(gameType, restartCounter) {
                        var dragAccum = 0f
                        detectHorizontalDragGestures(
                            onDragEnd = { dragAccum = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                if (isPaused || isGameOver) return@detectHorizontalDragGestures
                                dragAccum += dragAmount
                                if (dragAccum > 68f) {
                                    targetLane = (targetLane + 1).coerceAtMost(2)
                                    dragAccum = 0f
                                } else if (dragAccum < -68f) {
                                    targetLane = (targetLane - 1).coerceAtLeast(0)
                                    dragAccum = 0f
                                }
                            }
                        )
                    }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("arcade_game_canvas")
                ) {
                    drawArcadeRoadWorld(
                        gameType = gameType,
                        roadScroll = roadScroll,
                        boostActive = boostTimer > 0f
                    )
                    busStops.forEach { stop -> drawBusStopZone(stop) }
                    pickups.forEach { p -> drawRoadPickup(p, elapsedTime * 6f) }
                    obstacles.forEach { obs -> drawRoadObstacle(obs) }
                    drawPlayerVehicle(
                        gameType = gameType,
                        lanePosFloat = laneFloat,
                        leanDegrees = leanDegrees,
                        boostActive = boostTimer > 0f,
                        jumpProgress = (jumpTimer / 0.72f).coerceIn(0f, 1f),
                        flamePhase = elapsedTime
                    )
                }

                // Floating Bonus Feedback Toast
                toastBanner?.let { text ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                // Bus Stop Hint at bottom-right when playing Bus Sim
                if (gameType == ArcadeGameType.BUS_SIM && elapsedTime < 5f && !isGameOver) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xCC0F172A),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 50.dp)
                    ) {
                        Text(
                            text = if (isMr) "उजव्या लेनवरील पिवळ्या बस स्टॉपवरून प्रवासी घ्या!" else "Align in Right Lane at Yellow Bus Stops to board passengers!",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFDE047),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Pause Overlay
                if (isPaused && !isGameOver) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xBB000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, accent)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (isMr) "गेम थांबवला आहे" else "Game Paused",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = { isPaused = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isMr) "पुन्हा सुरू करा" else "Resume")
                                }
                                OutlinedButton(onClick = onExitToHub) {
                                    Text(if (isMr) "इतर गेम निवडा" else "Switch Game", color = Color.White)
                                }
                            }
                        }
                    }
                }

                // Game Over Overlay
                if (isGameOver) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xCC050814)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = Color(0xFF171E31),
                            border = BorderStroke(1.5.dp, accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (isNewRecord) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFF59E0B)
                                    ) {
                                        Text(
                                            text = if (isMr) "नवीन हाय स्कोर!" else "NEW HIGH SCORE!",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.Black,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (isMr) "गेम ओव्हर" else "Game Over",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = gameOverReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "$score",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color(0xFFFDE047),
                                    fontWeight = FontWeight.Black
                                )
                                if (gameType == ArcadeGameType.BUS_SIM) {
                                    Text(
                                        text = if (isMr) "प्रवासी पोहोचवले: $passengersPicked" else "Passengers Picked Up: $passengersPicked",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF86EFAC)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Button(
                                    onClick = { restartCounter++ },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("game_play_again_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isMr) "पुन्हा खेळा" else "Play Again", fontWeight = FontWeight.Bold)
                                }

                                // Quick 1-tap Switch to the other 2 games
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ArcadeGameType.entries.filter { it != gameType }.forEach { other ->
                                        FilledTonalButton(
                                            onClick = { onSwitchGame(other) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = if (isMr) other.titleMr.substringBefore(" ") else other.badge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Tactile Arcade Steering Controls (Left / Special Action / Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111625))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        if (!isPaused && !isGameOver) targetLane = (targetLane - 1).coerceAtLeast(0)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .testTag("game_steer_left_btn"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Steer Left",
                        modifier = Modifier.size(34.dp)
                    )
                }

                Button(
                    onClick = ::triggerSpecialAction,
                    enabled = !isPaused && !isGameOver && meter >= 0.25f,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(60.dp)
                        .testTag("game_special_action_btn"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isMr) gameType.actionLabelMr else gameType.actionLabelEn,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (!isPaused && !isGameOver) targetLane = (targetLane + 1).coerceAtMost(2)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .testTag("game_steer_right_btn"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Steer Right",
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    }
}

internal fun gameIcon(game: ArcadeGameType): ImageVector = when (game) {
    ArcadeGameType.CAR_RACE -> Icons.Filled.DirectionsCar
    ArcadeGameType.BUS_SIM -> Icons.Filled.DirectionsBus
    ArcadeGameType.BIKE_STUNT -> Icons.Filled.TwoWheeler
}
