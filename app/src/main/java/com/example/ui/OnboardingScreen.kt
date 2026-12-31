package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.fluidicaPlaceholderPalette
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme
import com.example.ui.theme.artShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The artwork colours the app draws for songs without a cover. */
private class ArtTone(seed: Long) {
    val bright: Color
    val mid: Color
    val dark: Color

    init {
        val (first, second, third) = fluidicaPlaceholderPalette(seed)
        bright = first
        mid = second
        dark = third
    }
}

private val Teal = ArtTone(0)
private val Violet = ArtTone(1)
private val Amber = ArtTone(2)
private val Emerald = ArtTone(3)
private val Rose = ArtTone(4)

private class Slide(
    val title: String,
    val body: String,
    val tone: ArtTone,
    val picture: @Composable (isActive: Boolean) -> Unit
)

private val slides = listOf(
    Slide(
        title = "Your music, your colours",
        body = "Fluidica plays the songs on your phone, even without internet, and takes its colours from the album art.",
        tone = Teal,
        picture = { AlbumFan() }
    ),
    Slide(
        title = "Swipe to skip",
        body = "Swipe the mini player left for the next song or right for the last one. Tap it to open the full player.",
        tone = Amber,
        picture = { SwipingMiniPlayer() }
    ),
    Slide(
        title = "Follow the lyrics",
        body = "In the full player, tap the microphone, then Fetch. Tap any line to jump to that part of the song.",
        tone = Violet,
        picture = { isActive -> LyricLines(isActive) }
    ),
    Slide(
        title = "Shape the sound",
        body = "Settings has a 5-band equalizer and crossfade. Music pauses by itself when your phone rings.",
        tone = Rose,
        picture = { EqualizerBars() }
    ),
    Slide(
        title = "Find your songs",
        body = "Android will ask to let Fluidica access music and audio. Allow it, and your library fills itself.",
        tone = Emerald,
        picture = { LibraryRows() }
    )
)

/** Shown on the first launch, and again from Settings when [isReplay] is true. */
@Composable
fun OnboardingScreen(isReplay: Boolean, onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val page = pagerState.currentPage
    val isLastPage = page == slides.lastIndex

    BackHandler(enabled = page > 0 || isReplay) {
        if (page > 0) scope.launch { pagerState.animateScrollToPage(page - 1) } else onFinish()
    }

    Surface(
        color = FluidicaTheme.colors.background,
        contentColor = FluidicaTheme.colors.onBackground,
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // The glow follows the swipe from one slide's colour to the next
                    val position = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, slides.lastIndex.toFloat())
                    val from = position.toInt()
                    val to = (from + 1).coerceAtMost(slides.lastIndex)
                    val glow = lerp(slides[from].tone.mid, slides[to].tone.mid, position - from)
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(glow.copy(alpha = 0.42f), Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.30f),
                            radius = size.maxDimension * 0.55f
                        )
                    )
                }
                .systemBarsPadding()
        ) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isLastPage) {
                    TextButton(onClick = onFinish, modifier = Modifier.testTag("onboarding_skip")) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = FluidicaTheme.colors.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { index ->
                SlidePage(slide = slides[index], isActive = index == pagerState.currentPage)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 24.dp)
            ) {
                PageDots(current = page, count = slides.size)
                Button(
                    onClick = {
                        if (isLastPage) onFinish() else scope.launch { pagerState.animateScrollToPage(page + 1) }
                    },
                    shape = FluidicaFullShape,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("onboarding_next")
                ) {
                    Text(
                        text = if (isLastPage) "Start playing" else "Next",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SlidePage(slide: Slide, isActive: Boolean) {
    // Scrolls on small screens and with large text
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clearAndSetSemantics { }
        ) {
            slide.picture(isActive)
        }
        Spacer(modifier = Modifier.height(32.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 464.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = slide.title,
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = slide.body,
                style = MaterialTheme.typography.bodyLarge,
                color = FluidicaTheme.colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PageDots(current: Int, count: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clearAndSetSemantics { contentDescription = "Slide ${current + 1} of $count" }
    ) {
        repeat(count) { index ->
            val isCurrent = index == current
            val width by animateDpAsState(if (isCurrent) 24.dp else 8.dp, label = "DotWidth")
            val color by animateColorAsState(
                if (isCurrent) MaterialTheme.colorScheme.primary
                else FluidicaTheme.colors.onSurfaceVariant.copy(alpha = 0.35f),
                label = "DotColor"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(8.dp)
                    .clip(FluidicaFullShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun ArtTile(
    tone: ArtTone,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = FluidicaRadius.Base,
    showNote: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .artShadow(shape = shape)
            .clip(shape)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(tone.bright, tone.mid, tone.dark),
                        center = Offset(this.size.width * 0.28f, this.size.height * 0.25f),
                        radius = this.size.maxDimension * 1.15f
                    )
                )
            }
    ) {
        if (showNote) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(size * 0.42f)
            )
        }
    }
}

/** A line standing in for text. */
@Composable
private fun TextBar(width: Dp, height: Dp, color: Color) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(FluidicaFullShape)
            .background(color)
    )
}

@Composable
private fun AlbumFan() {
    Box(contentAlignment = Alignment.Center) {
        ArtTile(Violet, 140.dp, Modifier.offset(x = (-76).dp, y = 14.dp).rotate(-12f), showNote = false)
        ArtTile(Amber, 140.dp, Modifier.offset(x = 76.dp, y = 14.dp).rotate(12f), showNote = false)
        ArtTile(Teal, 184.dp, cornerRadius = 20.dp)
    }
}

@Composable
private fun SwipingMiniPlayer() {
    val shift by rememberInfiniteTransition(label = "Swipe").animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 3200
                0f at 0
                0f at 700
                -56f at 1300 using FastOutSlowInEasing
                -56f at 1700
                0f at 2200 using FastOutSlowInEasing
                0f at 3200
            }
        ),
        label = "SwipeShift"
    )
    val shape = RoundedCornerShape(18.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ArtTile(Amber, 148.dp, cornerRadius = 16.dp)
        Spacer(modifier = Modifier.height(28.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .offset(x = shift.dp)
                .width(272.dp)
                .artShadow(shape = shape)
                .clip(shape)
                .background(FluidicaTheme.colors.card)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.26f), shape)
                .padding(10.dp)
        ) {
            ArtTile(Amber, 44.dp, cornerRadius = 8.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                TextBar(104.dp, 9.dp, FluidicaTheme.colors.onSurface.copy(alpha = 0.85f))
                TextBar(68.dp, 7.dp, FluidicaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f))
            }
            Icon(Icons.Filled.Pause, contentDescription = null, tint = FluidicaTheme.colors.onSurface)
            Spacer(modifier = Modifier.width(6.dp))
        }
    }
}

@Composable
private fun LyricLines(isActive: Boolean) {
    val widths = remember { listOf(188, 236, 156, 212, 128) }
    var current by remember { mutableIntStateOf(1) }
    LaunchedEffect(isActive) {
        while (isActive) {
            delay(1100)
            current = (current + 1) % widths.size
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.width(248.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Violet.mid)
        ) {
            Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        widths.forEachIndexed { index, width ->
            val color by animateColorAsState(
                if (index == current) FluidicaTheme.colors.onBackground
                else FluidicaTheme.colors.onSurfaceVariant.copy(alpha = 0.30f),
                animationSpec = tween(350),
                label = "LyricColor"
            )
            TextBar(width.dp, 16.dp, color)
        }
    }
}

@Composable
private fun EqualizerBars() {
    val transition = rememberInfiniteTransition(label = "Equalizer")
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(212.dp)
    ) {
        listOf(0.45f to 0.80f, 0.70f to 0.52f, 0.36f to 0.62f, 0.60f to 0.96f, 0.82f to 0.50f).forEachIndexed { index, (from, to) ->
            val level by transition.animateFloat(
                initialValue = from,
                targetValue = to,
                animationSpec = infiniteRepeatable(
                    tween(durationMillis = 900 + index * 170, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse
                ),
                label = "Band$index"
            )
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(FluidicaRadius.Base))
                    .background(FluidicaTheme.colors.onSurface.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(level)
                        .clip(RoundedCornerShape(FluidicaRadius.Base))
                        .background(Brush.verticalGradient(listOf(Rose.bright, Rose.mid)))
                )
            }
        }
    }
}

@Composable
private fun LibraryRows() {
    val shape = RoundedCornerShape(20.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .width(288.dp)
            .artShadow(shape = shape)
            .clip(shape)
            .background(FluidicaTheme.colors.card)
            .padding(18.dp)
    ) {
        listOf(Triple(Emerald, 112, 72), Triple(Violet, 92, 60), Triple(Amber, 126, 80)).forEach { (tone, title, artist) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtTile(tone, 52.dp, cornerRadius = 10.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    TextBar(title.dp, 10.dp, FluidicaTheme.colors.onSurface.copy(alpha = 0.85f))
                    TextBar(artist.dp, 8.dp, FluidicaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
