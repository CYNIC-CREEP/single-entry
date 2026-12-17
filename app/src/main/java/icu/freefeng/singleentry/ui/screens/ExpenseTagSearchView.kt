package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.ExpenseTagChoice
import icu.freefeng.singleentry.data.ExpenseTagSearch
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.glassDialogFieldColors

@Composable
private fun TagSearchLens(modifier: Modifier) {
    val ink = categoryMarkerInk()
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        withTransform({ scale(unit, unit, Offset.Zero) }) {
            val handleStart = Offset(15.5f, 15.5f)
            val handleEnd = Offset(20.1f, 20.1f)
            drawLine(ink, handleStart, handleEnd, 5.9f, StrokeCap.Round)
            drawLine(Color(0xFFF4B16B), handleStart, handleEnd, 2.9f, StrokeCap.Round)
            drawLine(Color(0xFFFFDF9D), Offset(17.4f, 16.8f), Offset(20.4f, 19.8f), 0.85f, StrokeCap.Round)
            drawMarkerDisc(Color(0xFF91D1D3), 7.5f, Offset(10f, 10f), ink, categoryMarkerStroke(1f, 1.6f))
            drawCircle(Color(0xFFC2EBE5), 5.8f, Offset(9.6f, 9.4f))
            drawArc(Color.White, 186f, 81f, false, Offset(5.2f, 5.2f), Size(9.6f, 9.6f),
                style = categoryMarkerStroke(1f, 1.6f))
            drawCircle(Color.White, 0.85f, Offset(12.7f, 6.2f))
        }
    }
}

@Composable
internal fun TagSearchButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        // The dialog has 18 dp above its title and 12 dp between title and grid.
        modifier = Modifier.offset(y = (-3).dp).size(48.dp)
            .semantics { contentDescription = "搜索标签" }
    ) {
        TagSearchLens(Modifier.size(25.dp))
    }
}

@Composable
internal fun TagSearchField(query: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = { onChange(it.take(80)) },
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        colors = glassDialogFieldColors(),
        shape = LedgerControlShape,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        leadingIcon = { TagSearchLens(Modifier.size(25.dp)) },
        placeholder = { Text("搜索一级、二级标签", style = MaterialTheme.typography.bodyMedium) },
        trailingIcon = if (query.isEmpty()) null else {
            {
                IconButton(onClick = {
                    onChange("")
                    focus.requestFocus()
                    keyboard?.show()
                }) { Icon(Icons.Rounded.Close, "清空搜索") }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() })
    )
    LaunchedEffect(focus) { focus.requestFocus() }
}

@Composable
internal fun TagSearchResults(
    catalog: ExpenseTagSearch,
    query: String,
    selectedLeafIds: List<String>,
    onSelect: (ExpenseTagChoice) -> Unit
) {
    val results = remember(catalog, query) { catalog.find(query) }
    // Keep the field in place while the number of matches changes, including zero.
    val contentSize = Modifier.fillMaxWidth().height(320.dp)
    if (results.isEmpty()) {
        Box(contentSize, contentAlignment = Alignment.Center) {
            Text("没有找到匹配的标签喔。", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    key(query) {
        LazyColumn(contentSize, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(results, key = ExpenseTagChoice::id) { option ->
                val isSelected = option.id in selectedLeafIds
                Surface(
                    onClick = { onSelect(option) },
                    modifier = Modifier.fillMaxWidth().semantics { selected = isSelected },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MultiLevelMarkerIcon(option.id, Modifier.size(30.dp))
                        Column(Modifier.weight(1f)) {
                            Text(option.label, fontWeight = FontWeight.SemiBold)
                            val detail = if (option.item == null) "一级标签" else option.group.label
                            Text(
                                if (option.hidden) "$detail · 已隐藏" else detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (option.item == null) Icon(Icons.Rounded.ChevronRight, "查看二级标签")
                        else if (isSelected) Icon(Icons.Rounded.CheckCircle, null)
                    }
                }
            }
        }
    }
}
