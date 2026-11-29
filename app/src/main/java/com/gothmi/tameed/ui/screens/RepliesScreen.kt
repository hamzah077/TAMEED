package com.gothmi.tameed.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.data.DirMatch
import com.gothmi.tameed.data.Fmt
import com.gothmi.tameed.data.OpenLinkInfo
import com.gothmi.tameed.data.OpenReply
import com.gothmi.tameed.data.QuoteInfo
import com.gothmi.tameed.data.ReplyRow
import com.gothmi.tameed.ui.Chip
import com.gothmi.tameed.ui.CodeChip
import com.gothmi.tameed.ui.ConfirmDialog
import com.gothmi.tameed.ui.EmptyState
import com.gothmi.tameed.ui.GhostButton
import com.gothmi.tameed.ui.Header
import com.gothmi.tameed.ui.HeaderIcon
import com.gothmi.tameed.ui.Loading
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.Money
import com.gothmi.tameed.ui.PickItem
import com.gothmi.tameed.ui.PickerDialog
import com.gothmi.tameed.ui.PrimaryButton
import com.gothmi.tameed.ui.Route
import com.gothmi.tameed.ui.TmCard
import com.gothmi.tameed.ui.theme.Tm

@Composable
fun RepliesScreen(vm: MainViewModel) {
    LaunchedEffect(Unit) { vm.loadReplies() }
    Column(Modifier.fillMaxSize()) {
        Header("ردود الموردين", subtitle = "تنتظر الاعتماد", onBack = { vm.pop() }) {
            HeaderIcon(Icons.Outlined.Refresh, "تحديث") { vm.refreshReplies() }
        }
        val list = vm.replies
        if (list.isEmpty()) {
            EmptyState(Icons.Outlined.MarkEmailUnread, "لا ردود تنتظر", "حين يرسل مورد أسعاره من الرابط تظهر هنا")
        } else {
            LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list) { r ->
                    TmCard(onClick = {
                        if (r.open) vm.push(Route.OpenReplies(r.order)) else vm.push(Route.QuoteReply(r.supplier, r.order))
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Tm.goldSoft),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.MarkEmailUnread, contentDescription = null, tint = Tm.warn)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.supplier, style = MaterialTheme.typography.titleSmall, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(listOf("الطلب ${r.order}", "${r.count} سعر", Fmt.dateTime(r.at)).joinToString(" · "),
                                    color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
                                val via = if (r.rep.isNotBlank()) "عن طريق المندوب ${r.rep}" else if (r.open) "تسعيرة عامة" else ""
                                if (via.isNotBlank()) Text(via, color = Tm.muted, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** يتأكد أن الطلب المفتوح هو طلب الرد، وإلا يعرض زر فتحه */
@Composable
private fun NeedOrder(vm: MainViewModel, order: Int, onOpened: () -> Unit): Boolean {
    val g = vm.grid
    if (g != null && g.hasOrder && g.order == order) return true
    TmCard {
        Text("هذا الرد للطلب $order", style = MaterialTheme.typography.titleSmall)
        Text("اعتماد الأسعار يكون في طلبها، فافتحه أولا.", color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.size(8.dp))
        PrimaryButton("فتح الطلب $order", icon = Icons.Outlined.FolderOpen) {
            vm.act {
                vm.repo.openOrder(order)
                vm.reloadMe()
                vm.refreshGrid(quiet = true)
                onOpened()
            }
        }
    }
    return false
}

@Composable
private fun ReplyRowView(r: ReplyRow, showCurrent: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(r.item, style = MaterialTheme.typography.labelLarge)
            val sub = listOf(r.name, "× " + Fmt.qty(r.qty)).filter { it.isNotBlank() }.joinToString(" ")
            Text(sub, color = Tm.inkSoft, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (r.note.isNotBlank()) Text("ملاحظة: ${r.note}", color = Tm.warn, style = MaterialTheme.typography.labelSmall)
            if (!r.inOrder) Text("ليس في الطلب الآن", color = Tm.danger, style = MaterialTheme.typography.labelSmall)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (r.reply.isNotEmpty()) Money(Fmt.money(r.reply), style = MaterialTheme.typography.labelLarge, color = Tm.navy)
            else Text("بلا سعر", color = Tm.muted, style = MaterialTheme.typography.labelSmall)
            if (r.replyQty.isNotEmpty()) Text("كمية ${Fmt.qty(r.replyQty)}", color = Tm.warn, style = MaterialTheme.typography.labelSmall)
            if (showCurrent && r.current.isNotEmpty() && r.current != r.reply) {
                Text("الحالي ${Fmt.money(r.current)}", color = Tm.muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun QuoteReplyScreen(vm: MainViewModel, supplier: String, order: Int) {
    var info by remember { mutableStateOf<QuoteInfo?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var askReject by remember { mutableStateOf(false) }
    LaunchedEffect(reload) {
        try { info = vm.repo.quoteInfo(supplier); error = null } catch (e: Exception) { error = e.message }
    }
    Column(Modifier.fillMaxSize()) {
        Header(supplier, subtitle = "رد على الطلب $order", onBack = { vm.pop() })
        val inf = info
        val link = inf?.link
        when {
            error != null -> EmptyState(Icons.Outlined.Storefront, "تعذر التحميل", error)
            inf == null -> Loading()
            link == null || link.submittedAt.isEmpty() -> EmptyState(Icons.Outlined.MarkEmailUnread, "لم تصل أسعار من المورد بعد")
            else -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    if (NeedOrder(vm, link.order) { reload++ }) {
                        TmCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CodeChip(inf.code)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(supplier, style = MaterialTheme.typography.titleSmall)
                                    Text("أرسل ${link.rows.count { it.reply.isNotEmpty() }} سعر من ${link.rows.size} · ${Fmt.dateTime(link.submittedAt)}",
                                        color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
                                }
                                when {
                                    link.pending -> Chip("ينتظر الاعتماد", Tm.warn, Tm.warnSoft)
                                    link.rejected -> Chip("مرفوض", Tm.danger, Tm.dangerSoft)
                                    link.appliedAt.isNotEmpty() -> Chip("معتمد", Tm.good, Tm.goodSoft)
                                }
                            }
                            if (link.note.isNotBlank()) {
                                Spacer(Modifier.size(6.dp))
                                Text("ملاحظة المورد: ${link.note}", color = Tm.warn, style = MaterialTheme.typography.bodySmall)
                            }
                            if (vm.me?.can("edit_price") == true) {
                                Spacer(Modifier.size(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PrimaryButton(if (link.pending) "إدخال الأسعار" else "إدخال مرة أخرى", icon = Icons.Outlined.Check,
                                        color = Tm.good, modifier = Modifier.weight(1f)) {
                                        vm.act("أدخلت أسعار $supplier") {
                                            vm.repo.applyQuoteReply(supplier, link.submittedAt, link.pending)
                                            vm.refreshGrid(quiet = true)
                                            vm.loadReplies()
                                            vm.pop()
                                        }
                                    }
                                    if (link.pending) {
                                        GhostButton("رفض", icon = Icons.Outlined.Close, color = Tm.danger) { askReject = true }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    TmCard {
                        link.rows.forEachIndexed { n, r ->
                            if (n > 0) HorizontalDivider(color = Tm.lineSoft)
                            ReplyRowView(r, showCurrent = true)
                        }
                    }
                }
            }
        }
    }
    if (askReject) {
        val l = info?.link
        ConfirmDialog("رفض التسعيرة", "ترفض أسعار $supplier فلا تدخل الطلب.", "رفض", danger = true,
            onDismiss = { askReject = false }) {
            if (l != null) vm.act("رفضت التسعيرة") {
                vm.repo.rejectQuoteReply(supplier, l.submittedAt)
                vm.loadReplies()
                vm.pop()
            }
        }
    }
}

@Composable
fun OpenRepliesScreen(vm: MainViewModel, order: Int) {
    var info by remember { mutableStateOf<OpenLinkInfo?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val chosen = remember { mutableStateMapOf<Int, DirMatch>() }
    var picking by remember { mutableStateOf<OpenReply?>(null) }
    var rejecting by remember { mutableStateOf<OpenReply?>(null) }
    LaunchedEffect(reload) {
        try { info = vm.repo.openLink(); error = null } catch (e: Exception) { error = e.message }
        if (vm.directory == null) vm.refreshDirectory()
    }
    Column(Modifier.fillMaxSize()) {
        Header("ردود التسعيرة العامة", subtitle = "الطلب $order", onBack = { vm.pop() }) {
            HeaderIcon(Icons.Outlined.Refresh, "تحديث") { reload++ }
        }
        val inf = info
        when {
            error != null -> EmptyState(Icons.Outlined.Storefront, "تعذر التحميل", error)
            inf == null -> Loading()
            inf.replies.isEmpty() -> EmptyState(Icons.Outlined.MarkEmailUnread, "لا ردود بعد",
                "أرسل رابط التسعيرة العامة من «موردو الطلب»")
            else -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { NeedOrder(vm, order) { reload++ } }
                items(inf.replies, key = { it.id }) { rep ->
                    val pick = chosen[rep.id] ?: rep.matches.firstOrNull()
                    TmCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(rep.name, style = MaterialTheme.typography.titleSmall)
                                Text(listOf(rep.phone, "${rep.rows.count { it.reply.isNotEmpty() }} سعر", Fmt.dateTime(rep.submittedAt))
                                    .filter { it.isNotBlank() }.joinToString(" · "),
                                    color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
                            }
                            when {
                                rep.pending -> Chip("ينتظر", Tm.warn, Tm.warnSoft)
                                rep.rejected -> Chip("مرفوض", Tm.danger, Tm.dangerSoft)
                                rep.appliedSupplier.isNotEmpty() -> Chip("معتمد", Tm.good, Tm.goodSoft)
                            }
                        }
                        if (rep.note.isNotBlank()) Text("ملاحظة: ${rep.note}", color = Tm.warn, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.size(6.dp))
                        rep.rows.forEachIndexed { n, r ->
                            if (n > 0) HorizontalDivider(color = Tm.lineSoft)
                            ReplyRowView(r, showCurrent = false)
                        }
                        if (rep.pending && vm.me?.can("edit_price") == true) {
                            Spacer(Modifier.size(8.dp))
                            Text("المورد في الدليل", color = Tm.inkSoft, style = MaterialTheme.typography.labelMedium)
                            GhostButton(pick?.let { "${it.code} — ${it.name}" } ?: "اختر المورد من الدليل",
                                modifier = Modifier.fillMaxWidth()) { picking = rep }
                            Spacer(Modifier.size(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryButton("إدخال الأسعار", icon = Icons.Outlined.Check, color = Tm.good,
                                    enabled = pick != null, modifier = Modifier.weight(1f)) {
                                    if (pick != null) vm.act("أدخلت الأسعار باسم ${pick.name}") {
                                        vm.repo.applyOpenReply(rep, pick.code, pick.name)
                                        vm.refreshGrid(quiet = true)
                                        vm.loadReplies()
                                        reload++
                                    }
                                }
                                GhostButton("رفض", icon = Icons.Outlined.Close, color = Tm.danger) { rejecting = rep }
                            }
                        }
                    }
                }
            }
        }
    }
    val p = picking
    if (p != null) {
        val list = (vm.directory ?: emptyList()).filter { it.active }
        val suggested = p.matches.map { it.code }.toSet()
        PickerDialog(
            title = "المورد في الدليل",
            items = list.sortedBy { if (it.code in suggested) 0 else 1 }.map {
                PickItem(DirMatch(it.code, it.name, "", it.inOrder), it.name, subtitle = it.phone, code = it.code,
                    note = if (it.code in suggested) "مقترح" else "")
            },
            onDismiss = { picking = null },
        ) { sel ->
            chosen[p.id] = sel.first()
            picking = null
        }
    }
    val rj = rejecting
    if (rj != null) {
        ConfirmDialog("رفض التسعيرة", "ترفض أسعار ${rj.name} فلا تدخل الطلب.", "رفض", danger = true,
            onDismiss = { rejecting = null }) {
            vm.act("رفضت التسعيرة") {
                vm.repo.rejectOpenReply(rj)
                vm.loadReplies()
                reload++
            }
        }
    }
}
