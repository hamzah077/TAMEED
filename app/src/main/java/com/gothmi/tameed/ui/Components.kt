package com.gothmi.tameed.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gothmi.tameed.data.Fmt
import com.gothmi.tameed.ui.theme.Riyal
import com.gothmi.tameed.ui.theme.Tm

/** شريط علوي كحلي يمتد خلف شريط الحالة. */
@Composable
fun Header(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(color = Tm.navy, contentColor = Color.White) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 60.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            actions()
        }
    }
}

@Composable
fun HeaderIcon(icon: ImageVector, label: String, badge: Int = 0, onClick: () -> Unit) {
    Box {
        IconButton(onClick = onClick) { Icon(icon, contentDescription = label, tint = Color.White) }
        if (badge > 0) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp, top = 6.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Tm.gold),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (badge > 9) "9+" else badge.toString(), fontSize = 10.sp, color = Tm.ink,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** بطاقة بيضاء بحواف ناعمة كما في البرنامج */
@Composable
fun TmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    var m = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(Tm.panel)
        .border(1.dp, Tm.lineSoft, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(padding), content = content)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true,
                  color: Color = Tm.navy, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true,
                color: Color = Tm.navy, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Tm.line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Tm.panel, contentColor = color),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
fun Chip(text: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        color = fg, style = MaterialTheme.typography.labelMedium, maxLines = 1,
    )
}

@Composable
fun StatusChip(label: String, tone: String, modifier: Modifier = Modifier) {
    val (fg, bg) = Tm.tone(tone)
    Chip(label, fg, bg, modifier)
}

/** رقم المورد بلون البرنامج */
@Composable
fun CodeChip(code: Int?) {
    if (code == null || code == 0) return
    Text(
        code.toString(),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Tm.navySoft)
            .padding(horizontal = 6.dp, vertical = 1.dp),
        color = Tm.navy, style = MaterialTheme.typography.labelMedium,
    )
}

/** مبلغ برمز الريال السعودي (خط الريال الخاص) */
@Composable
fun Money(amount: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyMedium,
          color: Color = Tm.ink) {
    if (amount.isEmpty()) {
        Text("—", modifier = modifier, style = style, color = Tm.muted)
        return
    }
    val text = buildAnnotatedString {
        append(amount)
        append(" ")
        withStyle(SpanStyle(fontFamily = Riyal, fontWeight = FontWeight.Normal)) { append("⃁") }
    }
    Text(text, modifier = modifier, style = style, color = color, maxLines = 1)
}

@Composable
fun MoneyCents(cents: Long, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyMedium,
               color: Color = Tm.ink, short: Boolean = false) {
    Money(if (short) Fmt.short(cents) else Fmt.cents(cents), modifier, style, color)
}

@Composable
fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Tm.navy, strokeWidth = 3.dp)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, reason: String? = null, modifier: Modifier = Modifier,
               action: (@Composable () -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(Tm.navySoft),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = Tm.navy, modifier = Modifier.size(30.dp)) }
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (!reason.isNullOrBlank()) Text(reason, style = MaterialTheme.typography.bodyMedium, color = Tm.inkSoft)
        if (action != null) { Spacer(Modifier.size(4.dp)); action() }
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = Tm.muted) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = Tm.inkSoft) },
        trailingIcon = {
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) {
                Icon(Icons.Outlined.Close, contentDescription = "مسح البحث", tint = Tm.inkSoft)
            }
        },
        shape = RoundedCornerShape(12.dp),
        colors = fieldColors(),
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Tm.navy, unfocusedBorderColor = Tm.line,
    focusedContainerColor = Tm.panel, unfocusedContainerColor = Tm.panel,
    cursorColor = Tm.navy, focusedLabelColor = Tm.navy,
)

@Composable
fun Field(
    value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    number: Boolean = false, decimal: Boolean = false, enabled: Boolean = true, singleLine: Boolean = true,
    error: String? = null,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, enabled = enabled,
        singleLine = singleLine, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                decimal -> KeyboardType.Decimal
                number -> KeyboardType.Number
                else -> KeyboardType.Text
            }
        ),
        isError = error != null,
        supportingText = if (error != null) ({ Text(error, color = Tm.danger) }) else null,
        colors = fieldColors(),
    )
}

/** نافذة بتذييل ثابت: الأزرار يسارا والأساسي آخرها (كما في البرنامج) */
@Composable
fun TmDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: String? = null,
    confirmColor: Color = Tm.navy,
    confirmEnabled: Boolean = true,
    onConfirm: (() -> Unit)? = null,
    dismissText: String = "إلغاء",
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Tm.panel,
        shape = RoundedCornerShape(18.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content) },
        confirmButton = {
            if (confirm != null && onConfirm != null) {
                Button(
                    onClick = onConfirm, enabled = confirmEnabled, shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = confirmColor),
                ) { Text(confirm, color = Color.White) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText, color = Tm.inkSoft) } },
    )
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String, danger: Boolean = false,
                  onDismiss: () -> Unit, onConfirm: () -> Unit) {
    TmDialog(title, onDismiss, confirm = confirm, confirmColor = if (danger) Tm.danger else Tm.navy,
        onConfirm = { onDismiss(); onConfirm() }) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = Tm.inkSoft)
    }
}

class PickItem<T>(val value: T, val title: String, val subtitle: String = "", val code: Int? = null,
                  val disabled: Boolean = false, val note: String = "")

/** قائمة منسدلة فيها بحث (كل القوائم في البرنامج فيها بحث). */
@Composable
fun <T> PickerDialog(
    title: String,
    items: List<PickItem<T>>,
    multi: Boolean = false,
    confirm: String = "إضافة",
    onDismiss: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    onPick: (List<T>) -> Unit,
) {
    var q by remember { mutableStateOf("") }
    val chosen = remember { mutableStateListOf<T>() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(18.dp), color = Tm.panel,
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 620.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.size(10.dp))
                SearchField(q, { q = it }, "بحث بالرقم أو الاسم")
                Spacer(Modifier.size(8.dp))
                val needle = q.trim().lowercase()
                val shown = if (needle.isEmpty()) items else items.filter {
                    it.title.lowercase().contains(needle) || it.subtitle.lowercase().contains(needle) ||
                        (it.code?.toString()?.contains(needle) == true)
                }
                if (shown.isEmpty()) {
                    Text("لا نتائج", color = Tm.inkSoft, modifier = Modifier.padding(16.dp))
                }
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(shown) { p ->
                        val on = chosen.contains(p.value)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !p.disabled) {
                                    if (multi) {
                                        if (on) chosen.remove(p.value) else chosen.add(p.value)
                                    } else {
                                        onPick(listOf(p.value))
                                    }
                                }
                                .background(if (on) Tm.navySoft else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (multi) {
                                Icon(
                                    if (on) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                    contentDescription = null, tint = if (p.disabled) Tm.line else Tm.navy,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            CodeChip(p.code)
                            if (p.code != null) Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.title, style = MaterialTheme.typography.bodyLarge,
                                    color = if (p.disabled) Tm.muted else Tm.ink, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                if (p.subtitle.isNotEmpty()) Text(p.subtitle, style = MaterialTheme.typography.bodySmall,
                                    color = Tm.inkSoft, maxLines = 1)
                            }
                            if (p.note.isNotEmpty()) Text(p.note, style = MaterialTheme.typography.labelSmall, color = Tm.inkSoft)
                        }
                        HorizontalDivider(color = Tm.lineSoft)
                    }
                }
                if (footer != null) { Spacer(Modifier.size(8.dp)); footer() }
                Spacer(Modifier.size(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically) {
                    if (multi && chosen.isNotEmpty()) {
                        Text("المحدد: ${chosen.size}", color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f))
                    }
                    TextButton(onClick = onDismiss) { Text("إلغاء", color = Tm.inkSoft) }
                    if (multi) {
                        Spacer(Modifier.width(6.dp))
                        PrimaryButton(confirm, enabled = chosen.isNotEmpty()) { onPick(chosen.toList()) }
                    }
                }
            }
        }
    }
}

@Composable
fun KeyValue(key: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(key, color = Tm.inkSoft, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(120.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
