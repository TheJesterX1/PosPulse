package com.pospulse.core.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.hapticfeedback.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.pospulse.core.domain.model.BasketItem
import com.pospulse.core.domain.model.OrderType
import com.pospulse.core.domain.model.Product
import com.pospulse.core.ui.theme.*

// ─── Glassmorphism modifier ───────────────────────────────────────────────────

fun Modifier.glassCard(
    cornerRadius  : Dp    = Rd.lg,
    backgroundAlpha: Float = 0.06f,
    borderAlpha   : Float = 0.12f
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(Color.White.copy(alpha = backgroundAlpha))
    .border(
        width = 0.5.dp,
        brush = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = borderAlpha * 2f),
                Color.White.copy(alpha = borderAlpha * 0.4f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )

// ─── Indigo glow shadow modifier ──────────────────────────────────────────────

fun Modifier.indigoGlow(
    radius : Dp    = 20.dp,
    alpha  : Float = 0.35f
): Modifier = this.drawBehind {
    drawIntoCanvas { canvas ->
        val paint = Paint().also { p ->
            p.asFrameworkPaint().setShadowLayer(
                radius.toPx(), 0f, 4f,
                android.graphics.Color.argb(
                    (alpha * 255).toInt(), 99, 102, 241
                )
            )
        }
        canvas.drawRoundRect(
            left   = 0f, top = 0f,
            right  = size.width, bottom = size.height,
            radiusX = Rd.lg.toPx(), radiusY = Rd.lg.toPx(),
            paint  = paint
        )
    }
}

// ─── Animated ambient background ─────────────────────────────────────────────

@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "ambientBg")
    val offset by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(10_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "bgOffset"
    )
    Box(modifier = modifier.drawBehind {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF6366F1).copy(0.12f), Color.Transparent),
                center = Offset(size.width * (0.15f + offset * 0.1f), size.height * 0.1f),
                radius = size.width * 0.55f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF06B6D4).copy(0.08f), Color.Transparent),
                center = Offset(size.width * (0.85f - offset * 0.1f), size.height * 0.65f),
                radius = size.width * 0.45f
            )
        )
    })
}

// ─── Low-stock pulsing glow ───────────────────────────────────────────────────

@Composable
fun LowStockGlow(
    modifier: Modifier = Modifier,
    content : @Composable () -> Unit
) {
    val inf   = rememberInfiniteTransition(label = "lowStock")
    val alpha by inf.animateFloat(
        0.25f, 0.85f,
        infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowAlpha"
    )
    Box(
        modifier = modifier
            .border(
                width  = 1.5.dp,
                color  = PulseColors.Amber400.copy(alpha),
                shape  = RoundedCornerShape(Rd.lg)
            )
            .background(
                PulseColors.AmberGlow.copy(alpha = alpha * 0.5f),
                RoundedCornerShape(Rd.lg)
            )
    ) { content() }
}

// ─── Product Card ─────────────────────────────────────────────────────────────

@Composable
fun ProductCard(
    product       : Product,
    currencySymbol: String,
    onTap         : (Product, Offset) -> Unit,
    modifier      : Modifier = Modifier
) {
    val haptic   = LocalHapticFeedback.current
    var pressed  by remember { mutableStateOf(false) }
    var cardPos  by remember { mutableStateOf(Offset.Zero) }
    val scale    by animateFloatAsState(
        if (pressed) 0.92f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "cardScale"
    )

    val cardContent = @Composable {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .glassCard()
                .scale(scale)
                .onGloballyPositioned { coords ->
                    cardPos = coords.positionInWindow()
                }
                .pointerInput(product.id) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            tryAwaitRelease()
                            pressed = false
                        },
                        onTap = {
                            val centerOffset = Offset(
                                cardPos.x + size.width / 2f,
                                cardPos.y + size.height / 2f
                            )
                            onTap(product, centerOffset)
                        }
                    )
                }
                .padding(Sp.md)
        ) {
            Column(
                modifier            = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Category badge
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(Rd.md))
                        .background(Color(product.categoryColor).copy(0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(product.categoryIcon, fontSize = 20.sp)
                }

                Column(verticalArrangement = Arrangement.spacedBy(Sp.xs)) {
                    Text(
                        product.name,
                        style    = MaterialTheme.typography.titleSmall,
                        color    = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "$currencySymbol${String.format("%.2f", product.price)}",
                        style      = MaterialTheme.typography.titleMedium,
                        color      = PulseColors.Indigo400,
                        fontFamily = FontFamily.Monospace
                    )
                    if (product.isLowStock) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Sp.xs)
                        ) {
                            Box(
                                Modifier.size(5.dp).clip(CircleShape)
                                    .background(PulseColors.Amber400)
                            )
                            Text(
                                "${product.stockQty} left",
                                style = MaterialTheme.typography.labelSmall,
                                color = PulseColors.Amber400
                            )
                        }
                    }
                }
            }
        }
    }

    if (product.isLowStock) {
        LowStockGlow(modifier = modifier) { cardContent() }
    } else {
        Box(modifier = modifier) { cardContent() }
    }
}

// ─── Basket item row ──────────────────────────────────────────────────────────

@Composable
fun BasketItemRow(
    item          : BasketItem,
    currencySymbol: String,
    onIncrement   : () -> Unit,
    onDecrement   : () -> Unit,
    onRemove      : () -> Unit,
    modifier      : Modifier = Modifier
) {
    Row(
        modifier              = modifier
            .fillMaxWidth()
            .padding(vertical = Sp.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.product.name,
                style    = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "$currencySymbol${String.format("%.2f", item.product.price)} each",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Quantity stepper
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Sp.sm)
        ) {
            QtyButton(
                icon    = if (item.quantity == 1) Icons.Default.Delete else Icons.Default.Remove,
                tint    = if (item.quantity == 1) PulseColors.Rose400 else MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { if (item.quantity == 1) onRemove() else onDecrement() }
            )
            Text(
                "${item.quantity}",
                style     = MaterialTheme.typography.labelLarge,
                modifier  = Modifier.widthIn(min = 20.dp),
                textAlign = TextAlign.Center
            )
            QtyButton(
                icon    = Icons.Default.Add,
                tint    = PulseColors.Indigo400,
                onClick = onIncrement
            )
        }

        Text(
            "$currencySymbol${String.format("%.2f", item.lineTotal)}",
            style      = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            modifier   = Modifier.widthIn(min = 58.dp),
            textAlign  = TextAlign.End
        )
    }
}

@Composable
private fun QtyButton(
    icon   : androidx.compose.ui.graphics.vector.ImageVector,
    tint   : Color,
    onClick: () -> Unit
) {
    Box(
        modifier         = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
    }
}

// ─── Basket tab chip ──────────────────────────────────────────────────────────

@Composable
fun BasketTabChip(
    label    : String,
    itemCount: Int,
    isActive : Boolean,
    onClick  : () -> Unit,
    modifier : Modifier = Modifier
) {
    val bg   by animateColorAsState(
        if (isActive) PulseColors.Indigo500 else MaterialTheme.colorScheme.surfaceVariant,
        label = "tabBg"
    )
    val fg   by animateColorAsState(
        if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabFg"
    )
    Row(
        modifier              = modifier
            .clip(RoundedCornerShape(Rd.full))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = Sp.md, vertical = Sp.sm),
        horizontalArrangement = Arrangement.spacedBy(Sp.xs),
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
        if (itemCount > 0) {
            Box(
                modifier = Modifier
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) Color.White.copy(0.25f)
                        else PulseColors.Indigo500.copy(0.15f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$itemCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) Color.White else PulseColors.Indigo500
                )
            }
        }
    }
}

// ─── Order type badge ─────────────────────────────────────────────────────────

@Composable
fun OrderTypeBadge(
    orderType  : OrderType,
    tableNumber: String?,
    modifier   : Modifier = Modifier
) {
    val (icon, label, color) = when (orderType) {
        OrderType.DINE_IN -> Triple("🍽️", tableNumber?.let { "Table $it" }.takeIf { !it.isNullOrBlank() } ?: "Dine-In", PulseColors.Cyan400)
        OrderType.TAKEOUT -> Triple("🥡", "Takeout", PulseColors.Emerald400)
    }
    Row(
        modifier              = modifier
            .clip(RoundedCornerShape(Rd.full))
            .background(color.copy(0.12f))
            .padding(horizontal = Sp.md, vertical = Sp.xs),
        horizontalArrangement = Arrangement.spacedBy(Sp.xs),
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 11.sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

// ─── Sale success overlay ─────────────────────────────────────────────────────

@Composable
fun SaleSuccessOverlay(
    visible  : Boolean,
    total    : String,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter   = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(),
        exit    = scaleOut() + fadeOut()
    ) {
        Box(
            modifier         = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(0.75f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier              = Modifier
                    .padding(Sp.xl)
                    .glassCard(Rd.xxl)
                    .padding(Sp.xxxl),
                horizontalAlignment   = Alignment.CenterHorizontally,
                verticalArrangement   = Arrangement.spacedBy(Sp.lg)
            ) {
                Text("✅", fontSize = 64.sp)
                Text(
                    "Sale Complete!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PulseColors.Emerald400
                )
                Text(
                    total,
                    style      = MaterialTheme.typography.displayMedium,
                    color      = Color.White,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    "Tap anywhere to continue",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Flying item dot (add-to-cart animation) ──────────────────────────────────

class FlyItemState {
    val items = mutableStateListOf<FlyItem>()
    fun launch(item: FlyItem) { items += item }
    fun dismiss(id: String)   { items.removeAll { it.id == id } }
}

data class FlyItem(
    val id     : String,
    val start  : Offset,
    val end    : Offset,
    val emoji  : String
)

@Composable
fun rememberFlyItemState() = remember { FlyItemState() }

@Composable
fun FlyItemOverlay(state: FlyItemState, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        state.items.forEach { fly ->
            key(fly.id) { FlyDot(fly, onDone = { state.dismiss(fly.id) }) }
        }
    }
}

@Composable
private fun FlyDot(fly: FlyItem, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(fly.id) {
        progress.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        onDone()
    }
    val x     = lerp(fly.start.x, fly.end.x, progress.value)
    val y     = lerp(fly.start.y, fly.end.y, progress.value)
    val scale = lerp(1f, 0.25f, progress.value)
    val alpha = lerp(1f, 0f, ((progress.value - 0.65f) / 0.35f).coerceIn(0f, 1f))
    Box(
        modifier         = Modifier
            .offset { IntOffset(x.toInt() - 20, y.toInt() - 20) }
            .size(40.dp)
            .scale(scale)
            .alpha(alpha)
            .clip(CircleShape)
            .background(PulseColors.Indigo500.copy(0.9f)),
        contentAlignment = Alignment.Center
    ) {
        Text(fly.emoji, fontSize = 18.sp)
    }
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

// ─── Confetti particle system ─────────────────────────────────────────────────

private data class Particle(
    val x: Float, val y: Float,
    val vx: Float, val vy: Float,
    val rotation: Float, val rotSpeed: Float,
    val color: Color, val size: Float,
    val isRect: Boolean, val alpha: Float = 1f
)

@Composable
fun ConfettiOverlay(active: Boolean, modifier: Modifier = Modifier) {
    if (!active) return
    val colors = listOf(
        PulseColors.Indigo400, PulseColors.Cyan400, PulseColors.Emerald400,
        PulseColors.Amber400, Color.White, PulseColors.Rose400
    )
    var particles by remember {
        mutableStateOf(
            List(55) { spawnParticle(colors, 0f, 0f) }
        )
    }
    var canvasWidth  by remember { mutableFloatStateOf(0f) }
    var canvasHeight by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(active) {
        if (active) {
            particles = List(55) { spawnParticle(colors, canvasWidth, canvasHeight * 0.6f) }
        }
    }

    val gravity = 0.45f
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned {
                canvasWidth  = it.size.width.toFloat()
                canvasHeight = it.size.height.toFloat()
            }
    ) {
        particles = particles.mapNotNull { p ->
            val np = p.copy(
                x      = p.x + p.vx,
                y      = p.y + p.vy + gravity,
                rotation = p.rotation + p.rotSpeed,
                alpha  = (p.alpha - 0.007f).coerceAtLeast(0f)
            )
            if (np.alpha <= 0f) return@mapNotNull null
            withTransform({ rotate(np.rotation, pivot = Offset(np.x, np.y)) }) {
                if (np.isRect) {
                    drawRect(
                        color   = np.color.copy(alpha = np.alpha),
                        topLeft = Offset(np.x - np.size / 2, np.y - np.size / 4),
                        size    = androidx.compose.ui.geometry.Size(np.size, np.size / 2)
                    )
                } else {
                    drawCircle(
                        color  = np.color.copy(alpha = np.alpha),
                        radius = np.size / 2,
                        center = Offset(np.x, np.y)
                    )
                }
            }
            np
        }
    }
}

private fun spawnParticle(colors: List<Color>, w: Float, y: Float): Particle {
    val angle   = (Math.random() * 180).toFloat()
    val speed   = (Math.random() * 18 + 8).toFloat()
    val rad     = Math.toRadians(angle.toDouble())
    return Particle(
        x        = if (w > 0) (Math.random() * w).toFloat() else 400f,
        y        = y,
        vx       = (Math.cos(rad) * speed).toFloat(),
        vy       = -(Math.sin(rad) * speed).toFloat(),
        rotation = (Math.random() * 360).toFloat(),
        rotSpeed = ((Math.random() - 0.5) * 8).toFloat(),
        color    = colors.random(),
        size     = (Math.random() * 14 + 7).toFloat(),
        isRect   = Math.random() > 0.4
    )
}
