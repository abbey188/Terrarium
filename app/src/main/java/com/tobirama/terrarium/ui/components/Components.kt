package com.tobirama.terrarium.ui.components

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars

import androidx.compose.ui.text.withStyle

import androidx.compose.ui.semantics.clearAndSetSemantics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.ui.garden.TokenMark
import com.tobirama.terrarium.ui.garden.drawMark
import com.tobirama.terrarium.ui.pixel.ComposeSink
import com.tobirama.terrarium.ui.pixel.PixelSink
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Terrarium

// ---------- icons: 24x24 stroke paths copied from the design boards ----------

private fun circle(cx: Float, cy: Float, r: Float) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"
private fun rr(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}a$r $r 0 0 1 ${-r} ${r}h${-(w - 2 * r)}a$r $r 0 0 1 ${-r} ${-r}v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}z"

private fun strokeIcon(vararg paths: String, width: Float = 1.8f): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        paths.forEach {
            addPath(
                pathData = addPathNodes(it), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

object Icons {
    val Sliders = strokeIcon("M4 7h9M17 7h3M4 17h3M11 17h9", circle(15f, 7f, 2f), circle(9f, 17f, 2f))
    val Sun = strokeIcon(circle(12f, 12f, 4f), "M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M5.6 18.4L7 17M17 7l1.4-1.4")
    val Moon = strokeIcon("M20 14.5A8 8 0 0 1 9.5 4 8 8 0 1 0 20 14.5z")
    val Home = strokeIcon("M4 11l8-7 8 7v9a1 1 0 0 1-1 1h-4v-6H9v6H5a1 1 0 0 1-1-1z")
    val Leaf = strokeIcon("M5 19c0-8 5-13 14-14 0 9-5 14-13 14", "M5 19l8-8")
    val Compass = strokeIcon(circle(12f, 12f, 8f), "M15.5 8.5l-2 5-5 2 2-5z")
    val Flame = strokeIcon("M12 3c1 3 5 5 5 10a5 5 0 0 1-10 0c0-2 1-3 2-4 0 2 1 3 2 3 0-3-1-6 1-9z")
    val Widgets = strokeIcon(rr(4f, 4f, 7f, 7f, 1.5f), rr(13f, 4f, 7f, 7f, 1.5f), rr(4f, 13f, 16f, 7f, 1.5f))
    val Search = strokeIcon(circle(11f, 11f, 6f), "M20 20l-4.5-4.5", width = 2f)
    val Chevron = strokeIcon("M9 5l7 7-7 7", width = 2f)
    val Close = strokeIcon("M6 6l12 12M18 6L6 18", width = 2f)
    val Dice = strokeIcon(rr(4f, 4f, 16f, 16f, 3f), circle(9f, 9f, 1f), circle(15f, 9f, 1f), circle(9f, 15f, 1f), circle(15f, 15f, 1f))
    val Back = strokeIcon("M15 5l-7 7 7 7", width = 2f)
    val Shield = strokeIcon("M12 3l7 3v5c0 5-3 8-7 10-4-2-7-5-7-10V6z", width = 2f)
    val ChevronDown = strokeIcon("M6 9l6 6 6-6", width = 2f)
}

// ---------- pixel art in layout ----------

/** Draws an 8x8 (or [grid]) pixel picture into a box of [size]. */
@Composable
fun PixelArt(size: Dp, grid: Int = 8, modifier: Modifier = Modifier, draw: PixelSink.() -> Unit) {
    Canvas(modifier.size(size)) {
        ComposeSink(this, this.size.width / grid).draw()
    }
}

/** A token mark on a 40 dp rounded tile tinted with the mark colour, as in lists. */
@Composable
fun MarkTile(mark: TokenMark, modifier: Modifier = Modifier, tile: Dp = 40.dp, markSize: Dp = 28.dp) {
    Box(
        modifier.size(tile).background(Color(mark.tint).copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        // Own offscreen layer: a 16x16 logo is many rects, so scrolling reuses the rasterised tile.
        Box(Modifier.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }) {
            PixelArt(markSize) { drawMark(mark, 0f, 0f) }
        }
    }
}

// ---------- controls ----------

@Composable
fun CircleIconButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    Box(
        modifier.size(44.dp).clip(CircleShape).background(t.card).border(1.dp, t.border, CircleShape)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = t.text, modifier = Modifier.size(22.dp))
    }
}

/** Chip: height 32, radius 16, 1 dp border, 13 sp text. */
@Composable
fun InfoChip(text: String, modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    Box(
        modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(t.card)
            .border(1.dp, t.border, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = t.text2, fontFamily = Inter, fontSize = 13.sp)
    }
}

/**
 * Attribution, placed once at the bottom of each screen's scroll content (not on cards, not
 * sticky): small, low-contrast but readable, links to coingecko.com. Plain text, no logo, and
 * worded as a data source only.
 */
@Composable
fun CoinGeckoAttribution(modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    Text(
        androidx.compose.ui.text.buildAnnotatedString {
            append("Data provided by ")
            withStyle(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) { append("CoinGecko") }
        },
        modifier.padding(top = 16.dp, bottom = 4.dp)
            .clickable(onClickLabel = "Open coingecko.com", role = Role.Button) { uri.openUri(COINGECKO_URL) },
        color = t.muted, fontFamily = Inter, fontSize = 11.sp, lineHeight = 14.sp,
    )
}

const val COINGECKO_URL = "https://www.coingecko.com"

/**
 * "Sample data": a small, non-tappable label shown wherever the numbers come from the bundled
 * sample (Home, Tokens, Discover; the widgets draw the same text). See [DataLabels.showsSample].
 */
@Composable
fun SampleLabel(modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    Box(
        modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(t.card)
            .border(1.dp, t.border, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp)
            .clearAndSetSemantics { contentDescription = com.tobirama.terrarium.data.DataLabels.SAMPLE_SPOKEN },
        contentAlignment = Alignment.Center,
    ) {
        Text(com.tobirama.terrarium.data.DataLabels.SAMPLE, color = t.text2, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

/** Vitals chip under the dome: 36 dp, pixel icon + label. */
@Composable
fun VitalChip(text: String, onClick: (() -> Unit)? = null, icon: PixelSink.() -> Unit) {
    val t = Terrarium.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.height(36.dp).clip(shape).background(t.card).border(1.dp, t.border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PixelArt(18.dp, draw = icon)
        Text(text, color = t.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

/** Segmented control: container radius 16 padding 4, items height 36 radius 12, active = accent. */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 36.dp,
    itemMinWidth: Dp = 52.dp,
    fill: Boolean = false,
    background: Color = Terrarium.colors.card,
    fontSize: Int = 14,
) {
    val t = Terrarium.colors
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(background)
            .border(1.dp, t.border, RoundedCornerShape(16.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                (if (fill) Modifier.weight(1f) else Modifier.defaultMinSize(minWidth = itemMinWidth))
                    .height(itemHeight).clip(RoundedCornerShape(12.dp))
                    .background(if (on) t.accent else Color.Transparent)
                    .semantics { this.selected = on }
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) Color.White else t.text2, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = fontSize.sp)
            }
        }
    }
}

/** Card: radius 20, 1 dp border, card background. */
fun Modifier.card(border: Color, bg: Color, radius: Dp = 20.dp) =
    this.clip(RoundedCornerShape(radius)).background(bg).border(1.dp, border, RoundedCornerShape(radius))

/** Pressable-looking button with a darker 4 dp bottom edge. */
@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Color = Terrarium.colors.accent,
    edge: Color = Terrarium.colors.accentDark,
    textColor: Color = Color.White,
    height: Dp = 44.dp,
) {
    Box(
        modifier.height(height + 4.dp).drawBehind {
            val r = CornerRadius(16.dp.toPx())
            drawRoundRect(edge, Offset(0f, 4.dp.toPx()), size.copy(height = size.height - 4.dp.toPx()), r)
            drawRoundRect(fill, Offset.Zero, size.copy(height = size.height - 4.dp.toPx()), r)
        }.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick)
            .padding(bottom = 4.dp).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = textColor, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

// ---------- floating nav ----------

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Home), TOKENS("Tokens", Icons.Leaf), DISCOVER("Discover", Icons.Compass),
    STREAK("Streak", Icons.Flame), SETTINGS("Settings", Icons.Sliders),
}

/**
 * Space the floating nav takes at the bottom (64 dp pill + 12 dp margin + a little air), not
 * counting the system navigation inset. Scroll content ends with this plus that inset.
 */
val NAV_CLEARANCE = 92.dp

/**
 * When the floating nav shows: it hides while the user scrolls down and comes back when they
 * scroll up or pull past the top. [consumedY] is what the content scrolled (negative = moved up,
 * i.e. the user scrolled down); [overscrollY] > 0 means the content is at its top.
 */
object NavVisibility {
    const val THRESHOLD = 6f

    fun next(shown: Boolean, consumedY: Float, overscrollY: Float): Boolean = when {
        overscrollY > 0f -> true
        consumedY <= -THRESHOLD -> false
        consumedY >= THRESHOLD -> true
        else -> shown
    }
}

/** Bottom padding for scroll content: the floating nav plus the system navigation inset. */
@Composable
fun navBottomPadding(): androidx.compose.ui.unit.Dp =
    NAV_CLEARANCE + androidx.compose.foundation.layout.WindowInsets.navigationBars
        .asPaddingValues().calculateBottomPadding()

/** Floating glass pill: active item shows a capsule with its label, others icon only. */
@Composable
fun FloatingNav(current: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    Row(
        modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).fillMaxWidth().height(64.dp)
            .clip(RoundedCornerShape(32.dp)).background(t.nav).border(1.dp, t.border, RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab -> NavItem(tab, tab == current) { onSelect(tab) } }
    }
}

@Composable
private fun RowScope.NavItem(tab: Tab, active: Boolean, onClick: () -> Unit) {
    val t = Terrarium.colors
    if (active) {
        Row(
            Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(t.navActiveBg)
                .semantics { selected = true; contentDescription = tab.label }
                .clickable(role = Role.Tab, onClick = onClick).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(tab.icon, null, tint = t.navActiveText, modifier = Modifier.size(22.dp))
            Text(tab.label, color = t.navActiveText, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
    } else {
        Box(
            Modifier.size(44.dp).clip(CircleShape).semantics { contentDescription = tab.label }
                .clickable(role = Role.Tab, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(tab.icon, null, tint = t.muted, modifier = Modifier.size(22.dp))
        }
    }
}
