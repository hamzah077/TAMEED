package com.gothmi.tameed.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.data.Fmt
import com.gothmi.tameed.ui.Chip
import com.gothmi.tameed.ui.EmptyState
import com.gothmi.tameed.ui.Header
import com.gothmi.tameed.ui.HeaderIcon
import com.gothmi.tameed.ui.Loading
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.SearchField
import com.gothmi.tameed.ui.StatusChip
import com.gothmi.tameed.ui.TmCard
import com.gothmi.tameed.ui.theme.Tm

@Composable
fun OrdersScreen(vm: MainViewModel) {
    val me = vm.me
    var q by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { if (vm.orders == null) vm.refreshOrders() }
    Column(Modifier.fillMaxSize()) {
        Header("سجل الطلبات") {
            HeaderIcon(Icons.Outlined.Refresh, "تحديث") { vm.refreshOrders() }
            if (me?.can("new_order") == true) HeaderIcon(Icons.Outlined.Add, "طلب جديد") { vm.newOrder() }
        }
        val list = vm.orders
        if (list == null) {
            Loading()
        } else {
            SearchField(q, { q = it }, "بحث برقم الطلب أو الوصف", Modifier.padding(12.dp))
            val needle = q.trim()
            val shown = if (needle.isEmpty()) list else list.filter {
                it.number.toString().contains(needle) || it.note.contains(needle, ignoreCase = true)
            }
            if (shown.isEmpty()) {
                EmptyState(Icons.Outlined.Inbox, if (list.isEmpty()) "لا طلبات بعد" else "لا نتائج")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shown, key = { it.number }) { o ->
                        TmCard(onClick = { vm.openOrder(o.number) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${o.number}", style = MaterialTheme.typography.titleMedium)
                                        if (o.isCurrent) Chip("مفتوح", Tm.good, Tm.goodSoft)
                                    }
                                    if (o.note.isNotBlank()) Text(o.note, color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(listOf(Fmt.date(o.closedAt), "${o.items} صنف").filter { it.isNotBlank() }.joinToString(" · "),
                                        color = Tm.muted, style = MaterialTheme.typography.labelSmall)
                                    if (o.openBy.isNotEmpty()) Text("يعمل عليه: " + o.openBy.joinToString("، "),
                                        color = Tm.muted, style = MaterialTheme.typography.labelSmall)
                                }
                                val st = me?.statusOf(o.status)
                                if (st != null && me.showOrderStatus) StatusChip(st.label, st.tone)
                            }
                        }
                    }
                }
            }
        }
    }
}
