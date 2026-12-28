package com.fashyy.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.*
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource

private val Inter = FontFamily(
    Font(R.font.inter_400), Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold), Font(R.font.inter_800, FontWeight.ExtraBold)
)
val Mono = FontFamily(Font(R.font.jetbrains_400))
val Corner = RoundedCornerShape(8.dp)
val Ink @Composable get() = MaterialTheme.colorScheme.primary
val Paper @Composable get() = MaterialTheme.colorScheme.surface
val Muted @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val Panel @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val Line @Composable get() = MaterialTheme.colorScheme.outlineVariant

@Composable
fun FashyyTheme(theme: String, content: @Composable () -> Unit) {
    val dark = theme == "Dark" || theme == "System" && isSystemInDarkTheme()
    val colors = if (dark) darkColorScheme(
        primary = Color.White, onPrimary = Color.Black, background = Color(0xff101012),
        surface = Color(0xff101012), onSurface = Color(0xfff4f4f5), surfaceVariant = Color(0xff242427),
        onSurfaceVariant = Color(0xffc4c4ca), outlineVariant = Color(0xff44444b),
        outline = Color(0xff929299), secondary = Color(0xffd4d4d8),
        onSecondary = Color(0xff171719), secondaryContainer = Color(0xff303034), onSecondaryContainer = Color(0xfff4f4f5),
        primaryContainer = Color(0xff303034), onPrimaryContainer = Color.White,
        tertiary = Color(0xffd4d4d8), onTertiary = Color(0xff171719),
        tertiaryContainer = Color(0xff303034), onTertiaryContainer = Color.White,
        surfaceTint = Color.Transparent, surfaceContainer = Color(0xff1b1b1e),
        surfaceContainerHigh = Color(0xff242427), surfaceContainerHighest = Color(0xff303034),
        surfaceContainerLow = Color(0xff161618), surfaceContainerLowest = Color(0xff0c0c0e)
    ) else lightColorScheme(
        primary = Color.Black, onPrimary = Color.White, background = Color.White,
        surface = Color.White, onSurface = Color.Black, surfaceVariant = Color(0xfff5f5f5),
        onSurfaceVariant = Color(0xff666666), outlineVariant = Color(0xffe5e5e5),
        outline = Color(0xff777777), secondary = Color(0xff242424),
        onSecondary = Color.White, secondaryContainer = Color(0xffededed), onSecondaryContainer = Color.Black,
        primaryContainer = Color(0xffededed), onPrimaryContainer = Color.Black,
        tertiary = Color(0xff444444), onTertiary = Color.White,
        tertiaryContainer = Color(0xffededed), onTertiaryContainer = Color.Black,
        surfaceTint = Color.Transparent
    )
    val body = androidx.compose.ui.text.TextStyle(fontFamily = Inter, fontSize = 14.sp, lineHeight = 21.sp)
    MaterialTheme(colorScheme = colors, typography = Typography(bodyMedium = body, bodyLarge = body, titleMedium = body.copy(
        fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp
    )), content = content)
}

@Composable
fun Heading(value: String, modifier: Modifier = Modifier) {
    Text(value.uppercase(), modifier, fontFamily = Inter, fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp, lineHeight = 30.sp, letterSpacing = (-0.56).sp,
        style = MaterialTheme.typography.titleMedium)
}

@Composable
fun Label(value: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Text(value.uppercase(), modifier, fontFamily = Inter, fontWeight = FontWeight.Bold,
        fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.48.sp, color = color)
}

@Composable
fun Hint(value: String, modifier: Modifier = Modifier) {
    Text(value.uppercase(), modifier, fontFamily = Mono, color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
}

@Composable
fun Action(value: String, modifier: Modifier = Modifier, filled: Boolean = false,
           enabled: Boolean = true, click: () -> Unit) {
    val background = if (filled && enabled) Ink else Panel
    Surface(onClick = click, enabled = enabled, modifier = modifier.heightIn(min = 48.dp),
        shape = Corner, color = background, contentColor = if (filled && enabled) MaterialTheme.colorScheme.onPrimary else Ink,
        border = BorderStroke(1.dp, if (filled && enabled) Ink else Line)) {
        Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(value.uppercase(), fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                lineHeight = 15.sp, letterSpacing = 0.48.sp, textAlign = TextAlign.Center,
                color = if (enabled) Color.Unspecified else Muted)
        }
    }
}

@Composable
fun Field(value: String, title: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(title) },
        shape = Corner, singleLine = true)
}

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, Corner).border(1.dp, Line, Corner).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Label(title)
        content()
    }
}

@Composable
fun Choices(options: List<String>, current: String, choose: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            Action(option, filled = option == current) { choose(option) }
        }
    }
}

@Composable
fun Page(title: String, back: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (back != null) IconButton(back) {
                Text("←", Modifier.semantics { contentDescription = "Back" }, fontSize = 26.sp)
            }
            Heading(title, Modifier.weight(1f))
        }
        content()
    }
}

@Composable
fun ActionRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
fun StartupSplash(onFinished: () -> Unit) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(280))
        delay(340)
        alpha.animateTo(0f, tween(260))
        onFinished()
    }
    Surface(Modifier.fillMaxSize(), color = Paper) {
        Column(Modifier.alpha(alpha.value), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Image(painterResource(R.drawable.fashyy_icon), contentDescription = null, modifier = Modifier.size(112.dp))
            Spacer(Modifier.height(16.dp))
            Text("Fashyy", fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
        }
    }
}
