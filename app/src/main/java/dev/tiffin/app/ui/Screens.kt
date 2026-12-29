package dev.tiffin.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import dev.tiffin.app.domain.*
import kotlinx.coroutines.delay

private val ink = Color(0xff153e34)
private val muted = Color(0xff50655f)
private val cream = Color(0xfffbf8f0)
private val mint = Color(0xffd8efdf)
private val gold = Color(0xffffcb79)
private val rust = Color(0xffa5351b)
private val card = RoundedCornerShape(20.dp)

@Composable
private fun Label(text: String, size: Int = 15, color: Color = ink, bold: Boolean = false,
                  serif: Boolean = false, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = TextStyle(
        color = color, fontSize = size.sp, lineHeight = (size * 1.28f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontFamily = if (serif) FontFamily.Serif else FontFamily.SansSerif
    ))
}

@Composable
private fun Action(title: String, enabled: Boolean = true, click: () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(card).background(if (enabled) ink else muted)
        .clickable(enabled = enabled, role = Role.Button, onClick = click)
        .padding(16.dp), contentAlignment = Alignment.Center) {
        Label(title, 17, Color.White, true)
    }
}

@Composable
private fun Link(title: String, click: () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = click)
        .padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        Label(title, 15, ink, true)
    }
}

// A small overhead thali illustration drawn at the available density.
@Composable
private fun Thali(seed: Int, side: Int) {
    val palette = listOf(gold, mint, Color(0xffffd9c8), Color(0xffe6def8))
    Canvas(Modifier.size(side.dp).background(palette[seed % 4], card)) {
        val u = size.width / 100
        fun dot(x: Int, y: Int, r: Float, c: Color) =
            drawCircle(c, r * u, Offset(x * u, y * u))
        dot(51, 54, 41f, Color(0x25000000))
        dot(50, 50, 41f, ink)
        dot(50, 50, 38f, Color(0xfffdf6dc))
        dot(50, 50, 35f, Color(0xffe8d6a8))
        dot(55, 60, 22f, Color.White)
        dot(37, 35, 16f, ink)
        dot(37, 35, 14f, if (seed % 2 == 0) Color(0xffcb4824) else Color(0xffe78d1c))
        dot(66, 34, 12f, ink)
        dot(66, 34, 10f, Color(0xff6a932c))
        for (i in 0..8) {
            dot(30 + i * 7 % 15, 28 + i * 11 % 14, 2f, gold)
            dot(51 + i * 5 % 18, 51 + i * 7 % 20, 1.4f, Color(0xff8a9845))
        }
        dot(33, 61, 14f, Color(0xffaa5820))
        dot(33, 60, 13f, gold)
        for (i in 0..5) dot(26 + i * 5 % 14, 55 + i * 7 % 13, 1.5f, Color(0xffc17a36))
        dot(74, 51, 5f, Color(0xffd84925))
        dot(73, 60, 5f, Color(0xff78a642))
    }
}

@Composable
fun Tiffin(screen: Screen, actions: Presenter) {
    val scroll = rememberLazyListState()
    Box(Modifier.fillMaxSize().background(cream), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 580.dp).fillMaxSize().padding(horizontal = 18.dp)) {
            when {
                screen.offer != null && screen.account != null -> Paywall(screen, actions)
                screen.loading -> Label("Finding nearby kitchens…", modifier = Modifier.padding(top = 48.dp))
                screen.failed || screen.kitchens.isEmpty() -> {
                    Spacer(Modifier.height(56.dp))
                    Label(if (screen.failed) "Couldn’t load kitchens" else "No kitchens nearby", 26, bold = true)
                    Spacer(Modifier.height(20.dp))
                    Action("Try again", click = actions::retry)
                }
                screen.detail != null -> Detail(screen.detail!!, screen.kitchens.indexOfFirst { it.id == screen.selected }, screen.paid, actions)
                else -> KitchenList(screen, scroll, actions::open)
            }
        }
    }
}

@Composable
private fun KitchenList(screen: Screen, scroll: LazyListState, open: (String) -> Unit) {
    LazyColumn(state = scroll, verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 18.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label("Tiffin", 25, rust, true, true, Modifier.weight(1f))
                Label(if (screen.paid) "PLUS ACTIVE" else "BENGALURU", 12, ink, true)
            }
            Spacer(Modifier.height(22.dp))
            Label("Kitchens near you", 32, ink, true, true)
            Label("${screen.kitchens.size} home kitchens  ·  Daily lunches", 15, muted)
            Spacer(Modifier.height(6.dp))
        }
        itemsIndexed(screen.kitchens, key = { _, k -> k.id }) { i, kitchen ->
            Row(Modifier.fillMaxWidth().clip(card).background(Color.White)
                .clickable(role = Role.Button) { open(kitchen.id) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Thali(i, 82)
                Column(Modifier.padding(start = 13.dp).weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Label(kitchen.name, 18, bold = true)
                    Label("${kitchen.cuisine}  ·  ${if (kitchen.veg) "Veg" else "Non-veg"}", 14, muted)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Label("₹${kitchen.price} / tiffin", 14, ink, true, modifier = Modifier.weight(1f))
                        Label("★ ${kitchen.rating}", 13, ink, true, modifier = Modifier
                            .background(mint, card).padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Detail(k: Kitchen, indexInList: Int, paid: Boolean, actions: Presenter) {
    Link("‹  All kitchens", actions::back)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().background(ink, card).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Label(k.name, 25, Color.White, true, true)
                Label("${k.cuisine} · ★ ${k.rating}", 14, mint)
                Label("₹${k.price} per tiffin", 15, gold, true)
            }
            Thali(indexInList, 76)
        }
        Label("Weekly menu", 25, ink, true, true)
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        k.menu.forEachIndexed { index, meal ->
            Row(Modifier.fillMaxWidth().background(Color.White, card).padding(15.dp)) {
                Label(days[index], 15, muted, true, modifier = Modifier.width(56.dp))
                val locked = !paid && index > 0
                Label(if (locked) "With Tiffin Plus" else meal, 16, if (locked) muted else ink, !locked)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (paid) Label("Tiffin Plus active  ·  Full menu unlocked", 16, ink, true)
        else {
            Label("Unlock all seven days with Tiffin Plus.", 14, muted)
            Action("Subscribe", click = actions::subscribe)
        }
    }
}

@Composable
private fun Paywall(screen: Screen, actions: Presenter) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            now = System.currentTimeMillis()
        }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Thali(0, 104)
        Label("Tiffin Plus", 36, ink, true, true)
        Label("See the full weekly menu from every home kitchen.", 17, muted)
        Column(Modifier.fillMaxWidth().background(mint, card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Label("₹1 today", 25, ink, true)
            Label("You’ll be charged ₹1 now for a 24-hour trial.", 16)
            Label("₹249 a month", 23, ink, true)
            Label("24 hours later, on ${renewal(now)}, you’ll be charged ₹249. Your plan then renews monthly at ₹249.", 16)
        }
        Label("Demo purchase only. No money will be taken. Meals cost extra.", 14, muted)
        if (screen.saveError) Label("Couldn’t save your trial. Please try again.", 15, rust, true)
        Action(if (screen.saving) "Saving…" else "Start trial for ₹1", !screen.saving, actions::buy)
        if (!screen.saving) Link("Maybe later", actions::back)
    }
}
