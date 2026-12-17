package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.PlaceKind
import icu.freefeng.singleentry.data.canonicalPlaceKey
import icu.freefeng.singleentry.data.canonicalPlaceAliases
import icu.freefeng.singleentry.ui.GlassDialogWindowEffect
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.glassDialogContainerColor
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import java.nio.charset.Charset

@Composable
fun PlacePickerDialog(
    places: List<Place>,
    selected: Place?,
    onDismiss: () -> Unit,
    onAddPlace: () -> Unit,
    onSelected: (Place?) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf<PlaceKind?>(null) }
    // The places snapshot is part of the key, so a newly persisted custom place
    // is reflected immediately without re-sorting the full list on every frame.
    val filtered = remember(places, query, kind) {
        val term = query.trim()
        places.asSequence()
            .filter { kind == null || it.kind == kind }
            .filter { place ->
                term.isBlank() || place.name.contains(term, ignoreCase = true) ||
                    place.aliases.any { it.contains(term, ignoreCase = true) } ||
                    canonicalPlaceAliases(place.name, place.kind).any { it.contains(term, ignoreCase = true) }
            }
            .distinctBy { canonicalPlaceKey(it.name, it.kind) }
            .sortedWith(compareBy<Place>({ PlaceAlphabet.initial(it.name) }, { it.name.lowercase() }))
            .toList()
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var jumpJob by remember { mutableStateOf<Job?>(null) }
    val firstIndexForLetter = remember(filtered) {
        filtered.mapIndexed { index, place -> PlaceAlphabet.initial(place.name) to index }
            .groupBy({ it.first }, { it.second }).mapValues { it.value.first() }
    }

    fun jumpTo(letter: Char, animated: Boolean) {
        val target = firstIndexForLetter[letter]
            ?: firstIndexForLetter.entries.firstOrNull { it.key > letter }?.value
            ?: return
        jumpJob?.cancel()
        jumpJob = scope.launch {
            if (animated) listState.animateScrollToItem(target)
            else listState.scrollToItem(target)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogWindowEffect(dimBackground = true)
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.86f),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = glassDialogContainerColor())
        ) {
            Column(Modifier.fillMaxSize().padding(start = 18.dp, top = 16.dp, end = 10.dp, bottom = 10.dp)) {
                Row(Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("选择常去地点", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("按字母快速找到餐厅、茶饮和超市", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = query,
                    onValueChange = { query = it.take(30) },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, end = 8.dp),
                    singleLine = true,
                    placeholder = { Text("搜索地点") },
                    shape = LedgerControlShape
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LocationFilter("全部", kind == null) { kind = null }
                    LocationFilter("餐厅", kind == PlaceKind.RESTAURANT) { kind = PlaceKind.RESTAURANT }
                    LocationFilter("茶饮", kind == PlaceKind.TEA_DRINK) { kind = PlaceKind.TEA_DRINK }
                    LocationFilter("超市", kind == PlaceKind.SUPERMARKET) { kind = PlaceKind.SUPERMARKET }
                    LocationFilter("烘焙", kind == PlaceKind.BAKERY) { kind = PlaceKind.BAKERY }
                }
                PlacePickerAction("不标注地点", selected = selected == null) { onSelected(null) }
                PlacePickerAction("添加到常去地点", onClick = onAddPlace)
                Box(Modifier.fillMaxSize().padding(top = 6.dp)) {
                    if (filtered.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(end = 30.dp), contentAlignment = Alignment.Center) {
                            Text("没有找到匹配的地点喔。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(end = 30.dp).elasticVerticalOverscroll(maxTravel = 30.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            itemsIndexed(
                                filtered,
                                key = { _, place -> "${place.id}:${place.kind.value}:${place.name}" }
                            ) { index, place ->
                                val initial = PlaceAlphabet.initial(place.name)
                                if (index == 0 || PlaceAlphabet.initial(filtered[index - 1].name) != initial) {
                                    Text(
                                        initial.toString(),
                                        modifier = Modifier.padding(start = 5.dp, top = 6.dp, bottom = 2.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable { onSelected(place) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected?.id == place.id) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            Modifier.size(36.dp).background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.Center
                                        ) { Text(place.kind.emoji) }
                                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                            Text(place.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(place.kind.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (selected?.id == place.id) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    AlphabetRail(
                        modifier = Modifier.align(Alignment.CenterEnd).width(30.dp).fillMaxHeight(),
                        onDragLetter = { jumpTo(it, animated = false) },
                        onTapLetter = { jumpTo(it, animated = true) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlacePickerAction(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, end = 8.dp),
        shape = LedgerControlShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.46f)
    ) {
        Text(text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LocationFilter(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(text) })
}

@Composable
private fun AlphabetRail(
    modifier: Modifier = Modifier,
    onDragLetter: (Char) -> Unit,
    onTapLetter: (Char) -> Unit
) {
    val letters = ('A'..'Z').toList()
    fun letterAt(y: Float, height: Float): Char {
        val index = ((y / height) * letters.size).toInt().coerceIn(letters.indices)
        return letters[index]
    }
    Box(
        modifier.pointerInput(Unit) {
            var lastLetter: Char? = null
            detectDragGestures(
                onDragStart = {
                    lastLetter = letterAt(it.y, size.height.toFloat())
                    onDragLetter(lastLetter!!)
                },
                onDragEnd = { lastLetter = null },
                onDragCancel = { lastLetter = null },
                onDrag = { change, _ ->
                    change.consume()
                    val letter = letterAt(change.position.y, size.height.toFloat())
                    if (letter != lastLetter) {
                        lastLetter = letter
                        onDragLetter(letter)
                    }
                }
            )
        }
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            letters.forEach { letter ->
                Text(
                    letter.toString(),
                    modifier = Modifier.clickable { onTapLetter(letter) },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

object PlaceAlphabet {
    private val sectionPositions = intArrayOf(
        1601, 1637, 1833, 2078, 2274, 2302, 2433, 2594, 2787, 3106, 3212, 3472,
        3635, 3722, 3730, 3858, 4027, 4086, 4390, 4558, 4684, 4925, 5249, 5600
    )
    private val initials = charArrayOf('A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'J', 'K', 'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T', 'W', 'X', 'Y', 'Z')
    // GB2312's section table does not cover a number of frequently used
    // secondary Chinese characters. Keep verified additions here instead of
    // silently putting them under Z/#. "禧九诚食", for example, belongs to X.
    private val supplementalInitials = mapOf(
        '禧' to 'X',
        '馥' to 'F',
        '馬' to 'M'
    )

    fun initial(name: String): Char {
        val first = name.trim().firstOrNull() ?: return '#'
        if (first in 'A'..'Z') return first
        if (first in 'a'..'z') return first.uppercaseChar()
        supplementalInitials[first]?.let { return it }
        val bytes = runCatching { first.toString().toByteArray(Charset.forName("GB2312")) }.getOrNull() ?: return '#'
        if (bytes.size < 2) return '#'
        val areaCode = (bytes[0].toInt() and 0xFF) - 160
        val positionCode = (bytes[1].toInt() and 0xFF) - 160
        val section = areaCode * 100 + positionCode
        for (index in sectionPositions.indices.reversed()) {
            if (section >= sectionPositions[index]) return initials[index.coerceAtMost(initials.lastIndex)]
        }
        return '#'
    }
}
