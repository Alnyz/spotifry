@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.spotifry.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.desktop.bot.BotMember
import com.spotifry.desktop.bot.BotPlace
import com.spotifry.desktop.bot.BotServer
import com.spotifry.desktop.bot.BotStatus
import com.spotifry.desktop.bot.DiscordBot
import com.spotifry.desktop.bot.Named
import com.spotifry.desktop.bot.ServerRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ali's "Music Bot" setup notes for the Discord server; the Setup guide row stays hidden while this is empty. */
const val SETUP_GUIDE_URL = ""

/** Your Discord bot, run from the app: who's listening, who may change the music, where it answers, and its setup. */
@Composable
fun MusicBotPage(services: Services, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val bot = services.discordBot ?: return
    val lib = services.library
    val on by lib.discordBot.collectAsState()
    val status by bot.status.collectAsState()
    val servers by bot.servers.collectAsState()
    // the rules are read here and handed down: a part that read them itself wouldn't redraw when they change
    bot.rules.changes.collectAsState().value
    val rulesOf = servers.associate { it.id to bot.rules.get(it.id) }
    // the place changes only with the status, so the status is what redraws it
    val place = remember(status) { bot.place }
    var picked by remember { mutableStateOf<String?>(null) }
    val server = servers.firstOrNull { it.id == picked } ?: servers.firstOrNull { it.id == place?.serverId } ?: servers.firstOrNull()
    var problem by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun voice(run: () -> String?) { scope.launch(Dispatchers.IO) { problem = run() } }

    val top: @Composable ColumnScope.() -> Unit = {
        Text("‹ Settings", color = Palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).press(onClick = onBack).padding(vertical = 6.dp, horizontal = 4.dp))
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Music bot", fontFamily = Heading, fontSize = 30.sp, letterSpacing = (-0.5).sp, color = Palette.ink, modifier = Modifier.weight(1f))
            Box(Modifier.press() { lib.setDiscordBot(!on) }) { OnOffSwitch(on) }
        }
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val dot = when (status) { is BotStatus.Online, is BotStatus.InVoice -> Color(0xFF3BA55C); is BotStatus.Failed -> Palette.danger; else -> Palette.ink2.copy(alpha = 0.5f) }
            Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
            Text(status.text, color = if (status is BotStatus.Failed) Palette.danger else Palette.ink2, fontSize = 14.sp)
        }
        problem?.let { Text(it, color = Palette.danger, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }

        if (place == null && status is BotStatus.Online && servers.isNotEmpty()) Section("Join a voice channel") {
            servers.forEach { s ->
                joinable(s, rulesOf[s.id] ?: ServerRules()).forEach { ch ->
                    Item(ch.name, if (servers.size > 1) s.name else null, onClick = { voice { bot.joinQuietly(s.id, ch.id) } }) { Action("Join") }
                }
            }
        }
        if (place != null) InVoice(services, bot, place, servers.firstOrNull { it.id == place.serverId }, rulesOf[place.serverId] ?: ServerRules()) { voice(it) }
    }
    val rules: @Composable ColumnScope.() -> Unit = {
        if (server != null) {
            if (servers.size >= 2) FlowRow(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                servers.forEach { s -> Chip(s.name, s.id == server.id) { picked = s.id } }
            }
            key(server.id) {
                val r = rulesOf[server.id] ?: ServerRules()
                WhoCanDoWhat(bot, server, r, status)
                WhereItAnswers(bot, server, r)
            }
        }
    }
    val bottom = Modifier.padding(bottom = 24.dp + LocalBottomInset.current)
    BoxWithConstraints(modifier) {
        // a wide window: the bot and its setup on the left, its rules on the right
        if (maxWidth >= 1180.dp) Row(Modifier.verticalScroll(rememberScrollState()).then(bottom)) {
            Column(Modifier.weight(1f)) { top(); Setup(bot, lib) }
            Spacer(Modifier.width(56.dp))
            Column(Modifier.weight(1f).padding(top = 40.dp)) { rules() }
        } else Column(Modifier.widthIn(max = 760.dp).verticalScroll(rememberScrollState()).then(bottom)) { top(); rules(); Setup(bot, lib) }
    }
}

/** The voice channels the bot may be brought into: with "Only these" voice channels, only those. */
private fun joinable(s: BotServer, rules: ServerRules): List<Named> {
    val only = rules.onlyChannels?.map { it.id }?.toSet() ?: return s.voice
    return s.voice.filter { it.id in only }.ifEmpty { s.voice }
}

@Composable
private fun InVoice(services: Services, bot: DiscordBot, place: BotPlace, server: BotServer?, rules: ServerRules, voice: (() -> String?) -> Unit) {
    val status by bot.status.collectAsState()
    val listeners by produceState(emptyList<BotMember>(), status) { value = withContext(Dispatchers.IO) { runCatching { bot.listeners() }.getOrDefault(emptyList()) } }
    val ps by services.player.state.collectAsState()
    Section("In voice now") {
        CardRow {
            Icon(Icons.Volume, null, Modifier.size(20.dp), tint = Palette.ink)
            Text(place.channelName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Palette.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) { listeners.take(4).forEach { Face(it, 28.dp) } }
            Text(names(listeners.map { it.name }), color = Palette.ink2, fontSize = 13.sp)
        }
        ps.current?.let { song ->
            CardRow {
                Cover(song.thumbnailUrl, 48.dp, RoundedCornerShape(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(song.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist + (bot.botCommands.addedBy(song.id)?.let { " · added by $it" } ?: ""), color = Palette.ink2, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        // narrow (a column of the wide layout): Move to drops under the buttons
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Pill(if (ps.isPlaying) "Pause" else "Play", if (ps.isPlaying) Icons.Pause else Icons.Play) { services.player.toggle() }
            Pill("Skip", Icons.Next) { services.player.next() }
            Box(Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).border(1.dp, Palette.danger.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .press { bot.leaveVoice() }.padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                Text("Leave channel", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Palette.danger)
            }
            val others = server?.let { joinable(it, rules) }.orEmpty().filter { it.id != place.channelId }
            if (others.isNotEmpty()) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                Text("Move to", color = Palette.ink2, fontSize = 13.sp)
                var open by remember { mutableStateOf(false) }
                Box {
                    Row(Modifier.height(40.dp).clip(RoundedCornerShape(10.dp)).background(Palette.high).press { open = true }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Another channel", color = Palette.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, softWrap = false)
                        Icon(Icons.Chevron, null, Modifier.size(18.dp), tint = Palette.ink2)
                    }
                    DropdownMenu(open, { open = false }, containerColor = Palette.surface) {
                        others.forEach { ch -> DropdownMenuItem({ Text(ch.name, color = Palette.ink) }, onClick = { open = false; voice { bot.moveTo(ch.id) } }) }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))
    }
}

/** "Ali", "Ali and Rina", "Ali, Rina and Dimas", "Ali, Rina and 3 more". */
private fun names(all: List<String>): String = when (all.size) {
    0 -> "Nobody listening"
    1 -> all[0]
    2, 3 -> all.dropLast(1).joinToString(", ") + " and " + all.last()
    else -> all.take(2).joinToString(", ") + " and ${all.size - 2} more"
}

private val faceColours = listOf(Color(0xFFC2562B), Color(0xFF3C6DB5), Color(0xFF5E8A47), Color(0xFF8A4FB0), Color(0xFFB0475E))

@Composable
private fun Face(m: BotMember, size: androidx.compose.ui.unit.Dp) {
    if (m.avatar != null) Cover(m.avatar, size, CircleShape, modifier = Modifier.border(2.dp, Palette.surface, CircleShape))
    else Box(Modifier.size(size).clip(CircleShape).background(faceColours[Math.floorMod(m.id.hashCode(), faceColours.size)]).border(2.dp, Palette.surface, CircleShape), contentAlignment = Alignment.Center) {
        Text(m.name.take(1).uppercase(), color = Color.White, fontSize = (size.value * 0.45f).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CardRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color.Transparent).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
    Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))
}

@Composable
private fun WhoCanDoWhat(bot: DiscordBot, server: BotServer, rules: ServerRules, status: BotStatus) {
    fun save(r: ServerRules) = bot.rules.set(server.id, r)
    var picking by remember { mutableStateOf(false) }
    val links = androidx.compose.ui.platform.LocalUriHandler.current
    Section("Who can do what") {
        val everyone = @Composable { m: Modifier -> Rights(m, Icons.Headphones, "Everyone in the voice channel", "Friends can still pick the music.",
                listOf("Add songs" to "/play", "See the queue" to "/queue", "See what's playing" to "/nowplaying")) }
        val djs = @Composable { m: Modifier -> Rights(m, Icons.Star, "DJs only", "What could ruin it for everyone.",
                listOf("Skip" to "/skip", "Pause and resume" to "/pause", "Play a playlist · replaces the queue" to "/playlist", "Make the bot leave" to "/leave")) }
        // side by side when there's room, else one over the other (a column of the wide layout)
        BoxWithConstraints {
            if (maxWidth >= 640.dp) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                everyone(Modifier.weight(1f))
                Box(Modifier.width(1.dp).fillMaxHeight().background(Palette.line))
                djs(Modifier.weight(1f))
            } else Column {
                everyone(Modifier.fillMaxWidth())
                Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))
                djs(Modifier.fillMaxWidth())
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text("DJs", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Palette.ink)
            Text("You're always a DJ, so nobody can lock you out.", color = Palette.ink2, fontSize = 13.sp)
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RuleChip("You (owner)", icon = Icons.Star, fixed = true)
                val roleIds = server.roles.map { it.id }.toSet()
                rules.djRoles.forEach { r -> RuleChip("@" + r.name, gone = r.id !in roleIds) { save(rules.copy(djRoles = rules.djRoles - r)) } }
                rules.djPeople.forEach { p -> RuleChip(p.name, person = p) { save(rules.copy(djPeople = rules.djPeople - p)) } }
                AddChip("Add a role or person") { picking = !picking }
            }
            if (!bot.membersIntent) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("To pick anyone in the server, turn on Server Members Intent for your bot.", color = Palette.ink2, fontSize = 13.sp, modifier = Modifier.weight(1f, fill = false))
                if (SETUP_GUIDE_URL.isNotEmpty()) Text("Setup guide", color = Palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.press { runCatching { links.openUri(SETUP_GUIDE_URL) } })
            }
            if (picking) DjPicker(bot, server, rules, bot.membersIntent, ::save) { picking = false }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))
        RefusalPreview((status as? BotStatus.Online)?.name ?: (status as? BotStatus.InVoice)?.name ?: "Your bot")
    }
}

@Composable
private fun Rights(modifier: Modifier, icon: ImageVector, title: String, subtitle: String, rows: List<Pair<String, String>>) {
    Column(modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, Modifier.size(18.dp), tint = Palette.ink)
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Palette.ink)
        }
        Text(subtitle, color = Palette.ink2, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
        rows.forEach { (what, cmd) ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.line))
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                val (main, note) = what.split(" · ").let { it[0] to it.getOrNull(1) }
                Text(main, color = Palette.ink, fontSize = 14.sp)
                // the note gives way first; the command never wraps
                Text(note?.let { "  · $it" } ?: "", color = Palette.ink2, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(cmd, color = Palette.ink2, fontSize = 12.sp, softWrap = false, modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Palette.high).padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
    }
}

/** A DJ or channel: removable with ×, greyed with "gone" when the server no longer has it. */
@Composable
private fun RuleChip(text: String, icon: ImageVector? = null, person: Named? = null, fixed: Boolean = false, gone: Boolean = false, onRemove: () -> Unit = {}) {
    val ink = when { fixed -> Palette.accent; gone -> Palette.ink2.copy(alpha = 0.6f); else -> Palette.ink }
    Row(Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(if (fixed) Palette.accent.copy(alpha = 0.16f) else Palette.high).padding(start = if (person != null) 4.dp else 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (icon != null) Icon(icon, null, Modifier.size(16.dp), tint = ink)
        if (person != null) Face(BotMember(person.id, person.name, null), 26.dp)
        Text(text, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (gone) Text("gone", color = Palette.ink2.copy(alpha = 0.6f), fontSize = 12.sp)
        if (!fixed) Box(Modifier.size(24.dp).clip(CircleShape).press(onClick = onRemove), contentAlignment = Alignment.Center) {
            Text("×", color = Palette.ink2, fontSize = 16.sp)
        } else Spacer(Modifier.width(6.dp))
    }
}

@Composable
private fun AddChip(text: String, onClick: () -> Unit) {
    Row(Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).border(1.dp, Palette.ink.copy(alpha = 0.25f), RoundedCornerShape(17.dp)).press(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Plus, null, Modifier.size(16.dp), tint = Palette.ink2)
        Text(text, color = Palette.ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SearchBox(text: String, hint: String, onChange: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp)).background(Palette.ink.copy(alpha = 0.06f)).border(1.dp, Palette.line, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart) {
        if (text.isEmpty()) Text(hint, color = Palette.ink2, fontSize = 14.sp)
        BasicTextField(text, onChange, singleLine = true, textStyle = TextStyle(color = Palette.ink, fontSize = 14.sp), cursorBrush = SolidColor(Palette.accent), modifier = Modifier.fillMaxWidth())
    }
}

/** Search, then the server's roles, then people: a click makes them a DJ. */
@Composable
private fun DjPicker(bot: DiscordBot, server: BotServer, rules: ServerRules, everyone: Boolean, save: (ServerRules) -> Unit, close: () -> Unit) {
    var q by remember { mutableStateOf("") }
    val people by produceState(emptyList<BotMember>(), q, server.id) {
        delay(250)
        value = withContext(Dispatchers.IO) { runCatching { bot.members(server.id, q) }.getOrDefault(emptyList()) }
    }
    val roles = server.roles.filter { r -> r.name.contains(q.trim(), ignoreCase = true) && rules.djRoles.none { it.id == r.id } }
    val folks = people.filter { p -> rules.djPeople.none { it.id == p.id } }
    Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Palette.high).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SearchBox(q, "Search roles and people") { q = it }
        if (roles.isNotEmpty()) Kicker("Roles", Modifier.padding(top = 8.dp, bottom = 2.dp))
        roles.forEach { r -> PickRow("@" + r.name) { save(rules.copy(djRoles = rules.djRoles + r)); close() } }
        if (folks.isNotEmpty()) Kicker("People", Modifier.padding(top = 8.dp, bottom = 2.dp))
        folks.forEach { p -> PickRow(p.name, p) { save(rules.copy(djPeople = rules.djPeople + Named(p.id, p.name))); close() } }
        // without the intent Discord only shows who's in voice now, so an empty list needs saying why
        if (folks.isEmpty() && !everyone) Text("Without Server Members Intent, only people in a voice channel right now show up here.", color = Palette.ink2, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
        else if (roles.isEmpty() && folks.isEmpty()) Text("Nobody found.", color = Palette.ink2, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
    }
}

@Composable
private fun PickRow(text: String, who: BotMember? = null, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).press(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (who != null) Face(who, 26.dp)
        if (icon != null) Icon(icon, null, Modifier.size(18.dp), tint = Palette.ink2)
        Text(text, color = Palette.ink, fontSize = 14.sp)
    }
}

/** What a friend who isn't a DJ sees after /skip, so the rule explains itself. */
@Composable
private fun RefusalPreview(botName: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("What a friend sees", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Palette.ink)
            Text("They aren't a DJ, so the bot says no and the song keeps playing.", color = Palette.ink2, fontSize = 13.sp)
        }
        Column(Modifier.weight(1.2f).clip(RoundedCornerShape(10.dp)).background(Color(0xFF313338)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ChatLine(BotMember("friend", "Dimas", null), "Dimas") { Text("/skip", color = Color(0xFFDBDEE1), fontSize = 13.sp) }
            ChatLine(BotMember("bot", botName, null), botName, bot = true) {
                Text("You don't have permission to skip.", color = Color(0xFFDBDEE1), fontSize = 13.sp)
                Text("Only you can see this", color = Color(0xFF949BA4), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ChatLine(who: BotMember, name: String, bot: Boolean = false, body: @Composable ColumnScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Face(who, 30.dp)
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, color = if (bot) Color(0xFFC9CDFB) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                if (bot) Text("BOT", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(Color(0xFF5865F2)).padding(horizontal = 4.dp, vertical = 1.dp))
            }
            body()
        }
    }
}

@Composable
private fun WhereItAnswers(bot: DiscordBot, server: BotServer, rules: ServerRules) {
    fun save(r: ServerRules) = bot.rules.set(server.id, r)
    val only = rules.onlyChannels
    var picking by remember { mutableStateOf(false) }
    val all = server.text + server.voice
    val ids = all.map { it.id }.toSet()
    Section("Where it answers") {
        CardRow {
            Column(Modifier.weight(1f)) {
                Text("Channels", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Palette.ink)
                Text("The bot only takes commands typed here. Anywhere else, it stays quiet.", color = Palette.ink2, fontSize = 13.sp)
            }
            Row(Modifier.clip(RoundedCornerShape(10.dp)).background(Palette.high).padding(3.dp)) {
                Segment("Any channel", only == null) { save(rules.copy(onlyChannels = null)); picking = false }
                Segment("Only these", only != null) { if (only == null) save(rules.copy(onlyChannels = emptyList())) }
            }
        }
        if (only != null) Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                only.forEach { c ->
                    val isVoice = server.voice.any { it.id == c.id }
                    RuleChip(if (isVoice) c.name else "#" + c.name, icon = if (isVoice) Icons.Volume else null, gone = c.id !in ids) { save(rules.copy(onlyChannels = only - c)) }
                }
                AddChip("Add a channel") { picking = !picking }
            }
            if (only.isNotEmpty() && only.none { it.id in ids })
                Text("None of these channels exist any more, so I answer anywhere.", color = Palette.ink2, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            if (picking) {
                val left = all.filter { c -> only.none { it.id == c.id } }
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Palette.high).padding(12.dp)) {
                    left.forEach { c -> PickRow(if (c in server.voice) c.name else "#" + c.name, icon = if (c in server.voice) Icons.Volume else null) { save(rules.copy(onlyChannels = only + c)); picking = false } }
                    if (left.isEmpty()) Text("Every channel is in the list.", color = Palette.ink2, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
                }
            }
        }
    }
}

@Composable
private fun Segment(text: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) Palette.surface else Color.Transparent).press(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(text, color = if (on) Palette.ink else Palette.ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** The token, the invite link, the guide and the YouTube warning. */
@Composable
private fun Setup(bot: DiscordBot, lib: Library) {
    var token by remember { mutableStateOf(bot.tokens.read()) }
    var paste by remember { mutableStateOf("") }
    val links = androidx.compose.ui.platform.LocalUriHandler.current
    fun save() { if (paste.isNotBlank()) { bot.tokens.write(paste); token = bot.tokens.read(); paste = "" } }
    Section("Setup") {
        val saved = token
        if (saved == null) Item("Bot token", "1. Go to discord.com/developers/applications and click New Application.\n2. Open Bot, click Reset Token and copy it.\n3. Paste it here.\n4. Click Add the bot to a server.", below = {
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(Palette.ink.copy(alpha = 0.06f)).border(1.dp, Palette.line, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (paste.isEmpty()) Text("Paste the token here", color = Palette.ink2, fontSize = 14.sp)
                    BasicTextField(paste, { paste = it }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        textStyle = TextStyle(color = Palette.ink, fontSize = 14.sp), cursorBrush = SolidColor(Palette.accent),
                        modifier = Modifier.fillMaxWidth().onEnter(::save))
                }
                Box(Modifier.clip(RoundedCornerShape(8.dp)).press(onClick = ::save).padding(horizontal = 6.dp, vertical = 8.dp)) { Action("Save") }
            }
        }) else {
            Item("Bot token", "Kept on this computer only, never in backups.") {
                Box(Modifier.clip(RoundedCornerShape(8.dp)).press { lib.setDiscordBot(false); bot.tokens.clear(); token = null }.padding(horizontal = 6.dp, vertical = 8.dp)) { Action("Remove", danger = true) }
            }
            Item("Add the bot to a server", "Opens Discord in your browser, where you pick the server.", onClick = { com.spotifry.desktop.bot.inviteLink(saved)?.let { runCatching { links.openUri(it) } } }) { Action("Open") }
        }
        if (SETUP_GUIDE_URL.isNotEmpty()) Item("Setup guide", "Making the bot, step by step.", onClick = { runCatching { links.openUri(SETUP_GUIDE_URL) } }) { Action("Open") }
        Text("YouTube's rules don't allow playing its music to others. This is for you and your friends, on your own server, at your own risk.",
            color = Palette.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
    }
}
