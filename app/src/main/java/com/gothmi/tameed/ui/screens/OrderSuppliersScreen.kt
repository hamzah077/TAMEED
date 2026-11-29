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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.ui.Chip
import com.gothmi.tameed.ui.CodeChip
import com.gothmi.tameed.ui.ConfirmDialog
import com.gothmi.tameed.ui.EmptyState
import com.gothmi.tameed.ui.GhostButton
import com.gothmi.tameed.ui.Header
import com.gothmi.tameed.ui.HeaderIcon
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.PickItem
import com.gothmi.tameed.ui.PickerDialog
import com.gothmi.tameed.ui.PrimaryButton
import com.gothmi.tameed.ui.Route
import com.gothmi.tameed.ui.Share
import com.gothmi.tameed.ui.TmCard
import com.gothmi.tameed.ui.theme.Tm

/** حال رابط المورد بكلمات البرنامج */
fun linkLabel(state: String): Pair<String, Pair<Color, Color>> = when (state) {
    "pending" -> Pair("رد ينتظر الاعتماد", Pair(Color(0xFFA06111), Color(0xFFFDF3E2)))
    "opened" -> Pair("فتح الرابط", Pair(Color(0xFF0F3D6B), Color(0xFFE2E9F0)))
    "sent" -> Pair("أرسل له رابط", Pair(Color(0xFF0F3D6B), Color(0xFFE2E9F0)))
    "applied" -> Pair("اعتمد رده", Pair(Color(0xFF15683C), Color(0xFFE3F1E8)))
    "rejected" -> Pair("رفض رده", Pair(Color(0xFFA52A2A), Color(0xFFFBECEC)))
    "expired" -> Pair("انتهى الرابط", Pair(Color(0xFF5A6B7B), Color(0xFFEEF1F4)))
    else -> Pair("لم يرسل له رابط", Pair(Color(0xFF5A6B7B), Color(0xFFEEF1F4)))
}

@Composable
fun OrderSuppliersScreen(vm: MainViewModel) {
    val g = vm.grid
    val me = vm.me
    val ctx = LocalContext.current
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { if (vm.directory == null) vm.refreshDirectory() }

    fun sendQuote(s: String) = vm.act {
        val (phone, text) = Share.quoteMessage(vm.repo, vm, s)
        Share.whatsapp(ctx, phone, text)
        vm.refreshGrid(quiet = true)
    }

    Column(Modifier.fillMaxSize()) {
        Header("موردو الطلب", subtitle = g?.let { "الطلب ${it.order}" }, onBack = { vm.pop() }) {
            if (me?.can("add_supplier") == true) HeaderIcon(Icons.Outlined.Add, "إضافة مورد") { adding = true }
        }
        if (g == null || !g.hasOrder) {
            EmptyState(Icons.Outlined.Storefront, "لا يوجد طلب مفتوح")
        } else LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (me?.can("print_quote") == true) {
                item {
                    TmCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("طلب تسعيرة عامة", style = MaterialTheme.typography.titleSmall)
                                Text("رابط واحد لكل الموردين، يكتب المورد اسمه بنفسه", color = Tm.inkSoft,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            PrimaryButton("واتساب", icon = Icons.Outlined.Campaign, color = Tm.whatsapp) {
                                vm.act {
                                    val text = Share.openMessage(vm.repo, vm)
                                    Share.whatsapp(ctx, "", text)
                                }
                            }
                        }
                        GhostButton("ردود التسعيرة العامة", modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            vm.push(Route.OpenReplies(g.order))
                        }
                    }
                }
            }
            if (g.suppliers.isEmpty()) {
                item {
                    EmptyState(Icons.Outlined.Storefront, "لا موردين في الطلب", "أضف الموردين من الدليل") {
                        if (me?.can("add_supplier") == true) PrimaryButton("إضافة مورد", icon = Icons.Outlined.Add) { adding = true }
                    }
                }
            }
            items(g.suppliers, key = { it }) { s ->
                val link = g.links[s]
                val state = link?.state ?: "none"
                val (label, colors) = linkLabel(state)
                val priced = g.rows.count { (it.priceOf(s)?.cents ?: 0L) > 0L }
                val wins = g.rows.count { it.best == s && (it.priceOf(s)?.cents ?: 0L) > 0L }
                TmCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CodeChip(g.codeOf(s))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s, style = MaterialTheme.typography.titleSmall)
                            Text("أسعار $priced من ${g.rows.size} · الأرخص في $wins", color = Tm.inkSoft,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        if (state == "pending") Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFE8892B)))
                    }
                    Spacer(Modifier.size(8.dp))
                    Chip(label, colors.first, colors.second)
                    Spacer(Modifier.size(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state == "pending" && me?.can("edit_price") == true) {
                            PrimaryButton("مراجعة الرد", icon = Icons.Outlined.MarkEmailUnread, modifier = Modifier.weight(1f)) {
                                vm.push(Route.QuoteReply(s, g.order))
                            }
                        } else if (me?.can("print_quote") == true) {
                            PrimaryButton("طلب تسعيرة", icon = Icons.AutoMirrored.Outlined.Send, color = Tm.whatsapp,
                                modifier = Modifier.weight(1f)) { sendQuote(s) }
                        }
                        if (me?.can("delete_supplier") == true) {
                            GhostButton("حذف", icon = Icons.Outlined.Delete, color = Tm.danger) { removing = s }
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        val inOrder = g?.suppliers?.toSet() ?: emptySet()
        val list = (vm.directory ?: emptyList()).filter { it.active }
        PickerDialog(
            title = "إضافة موردين إلى الطلب",
            items = list.map {
                PickItem(it, it.name, subtitle = it.phone, code = it.code, disabled = it.name in inOrder,
                    note = if (it.name in inOrder) "في الطلب" else "")
            },
            multi = true,
            onDismiss = { adding = false },
            footer = {
                GhostButton("مورد جديد", icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth()) {
                    adding = false
                    vm.push(Route.NewSupplier(toOrder = true))
                }
            },
        ) { picked ->
            adding = false
            vm.addSuppliers(picked)
        }
    }
    val r = removing
    if (r != null) {
        ConfirmDialog("حذف المورد من الطلب", "يحذف «$r» وأسعاره من هذا الطلب فقط، ويبقى في دليل الموردين.", "حذف",
            danger = true, onDismiss = { removing = null }) { vm.removeSupplier(r) }
    }
}
