package com.example.shootergame


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.shootergame.R
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Alignment
import android.util.Log

import kotlin.math.abs

data class Shooter(
    val x: Float, val width: Float
)
data class Block(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rainy: Boolean = false,
    val villain: Boolean = false,
    val hitPoints: Int = 1
)
data class Projectile(
    val x: Float, val y: Float, val speed: Float
)

@Composable
fun ShooterGameScreen() {BoxWithConstraints(
    modifier = Modifier.fillMaxSize().background(Color.Black)
) {
    val playfieldWidth = constraints.maxWidth.toFloat()
    val playfieldHeight = constraints.maxHeight.toFloat()
    val shooterWidth = playfieldWidth * 0.1f
    val shooterHeight = playfieldHeight * 0.11f
    val blockWidth = playfieldWidth / 7f
    val blockHeight = playfieldHeight * 0.053f
    val projectileWidth = playfieldWidth * 0.022f
    val projectileHeight = playfieldHeight * 0.027f

    var shooterX by remember { mutableStateOf(playfieldWidth / 2 - shooterWidth / 2) }
    var blocks by remember { mutableStateOf(listOf<Block>()) }
    var projectiles by remember { mutableStateOf(listOf<Projectile>()) }
    var score by remember { mutableStateOf(0) }
    var highScore by remember { mutableStateOf(0) }
    var isGameOver by remember { mutableStateOf(false) }
    var blockSpeed by remember { mutableStateOf(2f) }

    // Block descent and difficulty progression
    LaunchedEffect(isGameOver) {
        while (!isGameOver) {
            blocks = blocks.map { it.copy(y = it.y + blockSpeed) }
            blocks = blocks.filter { it.y < playfieldHeight }
            val planeY = playfieldHeight - shooterHeight - playfieldHeight * 0.2f // <-- Add this line
            if (blocks.any { block ->
                    (block.rainy || block.villain) && android.graphics.RectF.intersects(
                        android.graphics.RectF(
                            shooterX,
                            planeY,
                            shooterX + shooterWidth,
                            planeY + shooterHeight
                        ),
                        android.graphics.RectF(
                            block.x,
                            block.y,
                            block.x + block.width,
                            block.y + block.height
                        )
                    )
                }) {
                isGameOver = true
                highScore = maxOf(score, highScore)
            }
            delay(16)
        }
    }

    // Projectiles movement
    LaunchedEffect(isGameOver) {
        while (!isGameOver) {
            projectiles = projectiles.map { it.copy(y = it.y - it.speed) }
            projectiles = projectiles.filter { it.y > -projectileHeight }
            delay(8)
        }
    }

    // Block generation
    LaunchedEffect(isGameOver) {
        while (!isGameOver) {

            val villainChance = 8 // 1 in 8 rows (~10 seconds)

            // Add a new row of blocks at the top
            val row = (0 until (playfieldWidth / blockWidth).toInt()).mapNotNull { col ->
                val isVillain = (0 until villainChance).random() == 0
                when {
                    isVillain -> Block(
                        x = col * blockWidth,
                        y = 0f,
                        width = blockWidth,
                        height = blockHeight * 1.5f,
                        villain = true,
                        hitPoints = 5
                    )
                    (0..1).random() == 1 -> Block(
                        x = col * blockWidth,
                        y = 0f,
                        width = blockWidth,
                        height = blockHeight,
                        rainy = (0..4).random() == 0
                    )
                    else -> null
                }
            }
            blocks = blocks + row
            delay(1200L.coerceAtLeast(400L + 1200L - blockSpeed.toLong() * 200))
            // Increase speed over time
            blockSpeed = (blockSpeed + 0.05f).coerceAtMost(8f)
        }
    }

    // Collision detection
    LaunchedEffect(blocks, projectiles, isGameOver) {
        if (!isGameOver) {
            val hitBlocks = mutableSetOf<Int>()
            val hitProjectiles = mutableSetOf<Int>()
            val updatedBlocks = blocks.toMutableList()
            blocks.forEachIndexed { i, block ->
                projectiles.forEachIndexed { j, proj ->
                    if (proj.x + projectileWidth > block.x &&
                        proj.x < block.x + block.width &&
                        proj.y < block.y + block.height &&
                        proj.y + projectileHeight > block.y
                    ) {
                        if (block.villain) {
                            updatedBlocks[i] = block.copy(hitPoints = block.hitPoints - 1)
                            if (block.hitPoints - 1 <= 0) hitBlocks.add(i)
                        } else {
                            hitBlocks.add(i)
                        }
                        hitProjectiles.add(j)
                    }
                }
            }
            if (hitBlocks.isNotEmpty()) {
                score += hitBlocks.size
                blocks = updatedBlocks.filterIndexed { i, _ -> i !in hitBlocks }
                projectiles = projectiles.filterIndexed { j, _ -> j !in hitProjectiles }
            } else {
                blocks = updatedBlocks
                projectiles = projectiles.filterIndexed { j, _ -> j !in hitProjectiles }
            }
        }
    }

    Box(
        modifier = Modifier
            .size(playfieldWidth.dp, playfieldHeight.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF87CEEB), Color.White)
                )
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    shooterX = (shooterX + dragAmount.x)
                        .coerceIn(0f, playfieldWidth - shooterWidth)
                }
                detectTapGestures {
                    if (!isGameOver) {
                        projectiles = projectiles + Projectile(
                            x = shooterX + shooterWidth / 2 - projectileWidth / 2,
                            y = playfieldHeight - shooterHeight - projectileHeight,
                            speed = 10f
                        )
                    }
                }
            }
    ) {
        // Blocks
        Canvas(modifier = Modifier.fillMaxSize()) {
            blocks.forEach { block ->
                if (!block.villain) {
                    val baseX = block.x
                    val baseY = block.y
                    val w = block.width
                    val h = block.height
                    val cloudColor = if (block.rainy) Color(0xFFB0B0B0) else Color.White

                    // Draw cloud body
                    drawOval(
                        color = cloudColor,
                        topLeft = Offset(baseX + w * 0.2f, baseY + h * 0.2f),
                        size = androidx.compose.ui.geometry.Size(w * 0.6f, h * 0.6f)
                    )
                    drawOval(
                        color = cloudColor,
                        topLeft = Offset(baseX, baseY + h * 0.4f),
                        size = androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.4f)
                    )
                    drawOval(
                        color = cloudColor,
                        topLeft = Offset(baseX + w * 0.6f, baseY + h * 0.4f),
                        size = androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.4f)
                    )
                    drawOval(
                        color = cloudColor,
                        topLeft = Offset(baseX + w * 0.3f, baseY),
                        size = androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.4f)
                    )

                    // Draw raindrops for rainy clouds
                    if (block.rainy) {
                        for (i in 0..2) {
                            drawLine(
                                color = Color.Blue,
                                start = Offset(baseX + w * (0.35f + i * 0.15f), baseY + h * 0.8f),
                                end = Offset(baseX + w * (0.35f + i * 0.15f), baseY + h),
                                strokeWidth = w * 0.04f
                            )
                        }
                    }
                }
            }
        }

        blocks.filter { it.villain }.forEach { block ->
            Image(
                painter = painterResource(id = R.drawable.spacevillain),
                contentDescription = "Villain",
                modifier = Modifier
                    .offset { IntOffset(block.x.toInt(), block.y.toInt()) }
                    .size(block.width.dp * 0.5f, block.height.dp * 0.5f)
            )
        }
        // Projectiles
        Canvas(modifier = Modifier.fillMaxSize()) {
            projectiles.forEach { proj ->
                drawRect(
                    color = Color.Yellow,
                    topLeft = Offset(proj.x, proj.y),
                    size = androidx.compose.ui.geometry.Size(projectileWidth, projectileHeight)
                )
            }
        }
        // Shooter
        Image(
            painter = painterResource(id = R.drawable.plane),
            contentDescription = "Shooter",
            modifier = Modifier
                .offset { IntOffset(shooterX.toInt(), (playfieldHeight - shooterHeight - playfieldHeight * 0.2f).toInt()) }
                .size(shooterWidth.dp, shooterHeight.dp)
        )

        // Fire projectile on tap
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures {
                        if (!isGameOver) {
                            projectiles = projectiles + Projectile(
                                x = shooterX + shooterWidth / 2 * 2.5f /*- projectileWidth / 2*/,
                                y = playfieldHeight - shooterHeight - projectileHeight,
                                speed = 10f
                            )
                        }
                    }
                }
        )
        // Score
        Text(
            text = "Score: $score  High: $highScore",
            color = Color.White,
            modifier = Modifier
                .padding(8.dp)
                .align(Alignment.TopStart)
        )
        // Game Over
        if (isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA000000))
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Game Over",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text("Score: $score", color = Color.White)
                    Button(onClick = {
                        // Restart game
                        shooterX = playfieldWidth / 2 - shooterWidth / 2
                        blocks = listOf()
                        projectiles = listOf()
                        score = 0
                        blockSpeed = 2f
                        isGameOver = false
                    }) {
                        Text("Restart")
                    }
                }
            }
        }
    }
}
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ShooterGameScreen()
        }
    }
}