package com.gothmi.tameed.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TableRows
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.data.Fmt
import com.gothmi.tameed.data.Grid
import com.gothmi.tameed.data.GridRow
import com.gothmi.tameed.data.Me
import com.gothmi.tameed.ui.Chip
import com.gothmi.tameed.ui.CodeChip
import com.gothmi.tameed.ui.ConfirmDialog
import com.gothmi.tameed.ui.EmptyState
import com.gothmi.tameed.ui.Field
import com.gothmi.tameed.ui.GhostButton
import com.gothmi.tameed.ui.Header
import com.gothmi.tameed.ui.HeaderIcon
import com.gothmi.tameed.ui.Loading
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.Money
import com.gothmi.tameed.ui.MoneyCents
import com.gothmi.tameed.ui.PickItem
import com.gothmi.tameed.ui.PickerDialog
import com.gothmi.tameed.ui.PrimaryButton
import com.gothmi.tameed.ui.Route
import com.gothmi.tameed.ui.SearchField
import com.gothmi.tameed.ui.StatusChip
import com.gothmi.tameed.ui.Tab
import com.gothmi.tameed.ui.TmDialog
import com.gothmi.tameed.ui.theme.Tm

private data class PriceEdit(val row: GridRow, val supplier: String)

@Composable
fun PricesScreen(vm: MainViewModel) {
    val me = vm.me
    val g = vm.grid
    var menu by remember { mutableStateOf(false) }
    var asCards by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var editPrice by remember { mutableStateOf<PriceEdit?>(null) }
    var editItem by remember { mutableStateOf<GridRow?>(null) }
    var newItem by remember { mutableStateOf(false) }
    var pickStatus by remember { mutableStateOf(false) }
    var editNote by remember { mutableStateOf(false) }
    var confirmClose by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Header(
            title = if (g?.hasOrder == true) "الطلب ${g.order}" else "مقارنة الأسعار",
            subtitle = g?.orderNote,
        ) {
            if (g?.hasOrder == true) {
                HeaderIcon(Icons.Outlined.Search, "بحث") { showSearch = !showSearch; if (!showSearch) search = "" }
            }
            HeaderIcon(if (asCards) Icons.Outlined.TableRows else Icons.Outlined.GridView,
                if (asCards) "عرض الجدول" else "عرض البطاقات") { asCards = !asCards }
            Box {
                HeaderIcon(Icons.Outlined.MoreVert, "المزيد") { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Tm.panel) {
                    MenuRow("تحديث", Icons.Outlined.Refresh) { menu = false; vm.refreshGrid() }
                    if (me?.can("new_order") == true) {
                        MenuRow("طلب جديد", Icons.Outlined.Add) { menu = false; vm.newOrder() }
                        if (g?.hasOrder == true) {
                            MenuRow("حفظ الطلب", Icons.Outlined.Save) { menu = false; vm.saveOrder() }
                            MenuRow("وصف الطلب", Icons.Outlined.Description) { menu = false; editNote = true }
                            MenuRow("إغلاق الطلب", Icons.Outlined.Lock) { menu = false; confirmClose = true }
                        }
                    }
                    if (g?.hasOrder == true && me?.can("set_order_status") == true && me.showOrderStatus) {
                        MenuRow("حالة الطلب", Icons.Outlined.Flag) { menu = false; pickStatus = true }
                    }
                    MenuRow("سجل الطلبات", Icons.AutoMirrored.Outlined.FormatListBulleted) { menu = false; vm.go(Tab.Orders) }
                }
            }
        }

        when {
            g == null && vm.gridLoading -> Loading()
            g == null -> EmptyState(Icons.Outlined.Inventory2, "تعذر تحميل الأسعار") {
                PrimaryButton("إعادة المحاولة") { vm.refreshGrid() }
            }
            !g.hasOrder -> NoOrder(vm, me)
            else -> {
                OrderBar(vm, g, me)
                if (showSearch) {
                    SearchField(search, { search = it }, "بحث برقم الصنف أو البيان",
                        Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                SupplierStrip(vm, g)
                val needle = search.trim().lowercase()
                val rows = if (needle.isEmpty()) g.rows else g.rows.filter {
                    it.item.lowercase().contains(needle) || it.name.lowercase().contains(needle)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        g.rows.isEmpty() -> EmptyState(Icons.Outlined.Inventory2, "لا أصناف في الطلب",
                            "أضف أول صنف ثم أدخل أسعار الموردين") {
                            if (me?.can("edit_qty") == true) PrimaryButton("إضافة صنف", icon = Icons.Outlined.Add) { newItem = true }
                        }
                        rows.isEmpty() -> EmptyState(Icons.Outlined.Search, "لا نتائج", "لا صنف يطابق البحث")
                        g.suppliers.isEmpty() -> ItemsOnly(rows) { editItem = it }
                        asCards -> PriceCards(g, rows, onItem = { editItem = it }) { r, s -> editPrice = PriceEdit(r, s) }
                        else -> PriceTable(g, rows, onItem = { editItem = it }) { r, s -> editPrice = PriceEdit(r, s) }
                    }
                    if (me?.can("edit_qty") == true && g.rows.isNotEmpty()) {
                        FloatingActionButton(
                            onClick = { newItem = true },
                            containerColor = Tm.navy, contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                        ) { Icon(Icons.Outlined.Add, contentDescription = "إضافة صنف") }
                    }
                }
            }
        }
    }

    // ===== النوافذ =====
    val pe = editPrice
    if (pe != null) {
        PriceDialog(vm, me, pe.row, pe.supplier, g?.codeOf(pe.supplier)) { editPrice = null }
    }
    val ei = editItem
    if (ei != null || newItem) {
        ItemDialog(vm, me, ei) { editItem = null; newItem = false }
    }
    if (pickStatus && me != null) {
        PickerDialog(
            title = "حالة الطلب",
            items = listOf(PickItem("", "حسب الحساب (تلقائي)")) + me.statuses.map { PickItem(it.key, it.label) },
            onDismiss = { pickStatus = false },
        ) { pickStatus = false; vm.setStatus(it.first()) }
    }
    if (editNote && g != null) {
        var text by remember { mutableStateOf(g.orderNote) }
        TmDialog("وصف الطلب", onDismiss = { editNote = false }, confirm = "حفظ",
            onConfirm = { editNote = false; vm.setDescription(text.trim()) }) {
            Field(text, { text = it }, "الوصف", singleLine = false)
        }
    }
    if (confirmClose) {
        ConfirmDialog("إغلاق الطلب", "يحفظ الطلب في السجل ويغلق. تستطيع فتحه لاحقا من سجل الطلبات.", "إغلاق",
            onDismiss = { confirmClose = false }) { vm.closeOrder() }
    }
}

@Composable
private fun MenuRow(text: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = Tm.inkSoft) },
        onClick = onClick,
    )
}

@Composable
private fun NoOrder(vm: MainViewModel, me: Me?) {
    EmptyState(Icons.Outlined.Inventory2, "لا يوجد طلب مفتوح", "افتح طلبا جديدا أو اختر طلبا من السجل") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (me?.can("new_order") == true) PrimaryButton("طلب جديد", icon = Icons.Outlined.Add) { vm.newOrder() }
            GhostButton("سجل الطلبات", icon = Icons.AutoMirrored.Outlined.FormatListBulleted) { vm.go(Tab.Orders) }
        }
    }
}

/** شريط الطلب: الحالة، عدد الأصناف والموردين، الإجمالي، والتنقل بين الطلبات */
@Composable
private fun OrderBar(vm: MainViewModel, g: Grid, me: Me?) {
    Row(
        Modifier.fillMaxWidth().background(Tm.panel).padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // السهم الأيمن للتالي والأيسر للسابق (كما في البرنامج)
        ArrowBtn(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "التالي", g.orderNext > 0) { vm.openOrder(g.orderNext, false) }
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val st = me?.statusOf(g.orderStatus)
            if (st != null && me.showOrderStatus) StatusChip(st.label, st.tone)
            Chip("${g.rows.size} صنف", Tm.inkSoft, Tm.bg)
            Chip("${g.suppliers.size} مورد", Tm.inkSoft, Tm.bg)
            if (!g.orderSaved) Chip("غير محفوظ", Tm.warn, Tm.warnSoft)
            val total = g.bestTotalCents
            if (total > 0) {
                Row(Modifier.clip(RoundedCornerShape(50)).background(Tm.goodSoft).padding(horizontal = 10.dp, vertical = 3.dp)) {
                    Text("الأرخص: ", color = Tm.good, style = MaterialTheme.typography.labelMedium)
                    MoneyCents(total, style = MaterialTheme.typography.labelMedium, color = Tm.good)
                }
            }
        }
        ArrowBtn(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "السابق", g.orderPrev > 0) { vm.openOrder(g.orderPrev, false) }
    }
    HorizontalDivider(color = Tm.lineSoft)
}

@Composable
private fun ArrowBtn(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = label, tint = if (enabled) Tm.navy else Tm.line) }
}

/** موردو الطلب: شرائح أفقية، والنقر يفتح صفحة الموردين والروابط */
@Composable
private fun SupplierStrip(vm: MainViewModel, g: Grid) {
    Row(
        Modifier.fillMaxWidth().background(Tm.panel).horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(Tm.navy)
                .clickable { vm.push(Route.OrderSuppliers) }.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("الموردين وطلب التسعيرة", color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
        for (s in g.suppliers) {
            val pending = g.links[s]?.state == "pending"
            Row(
                Modifier.clip(RoundedCornerShape(50)).border(1.dp, Tm.line, RoundedCornerShape(50))
                    .clickable { vm.push(Route.OrderSuppliers) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CodeChip(g.codeOf(s))
                Spacer(Modifier.width(6.dp))
                Text(s, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                if (pending) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFE8892B)))
                }
            }
        }
    }
    HorizontalDivider(color = Tm.lineSoft)
}

private val ITEM_W = 132.dp
private val CELL_W = 104.dp
private val ROW_H = 60.dp

/** جدول المقارنة: عمود الصنف ثابت، وأعمدة الموردين تتحرك أفقيا معا */
@Composable
private fun PriceTable(g: Grid, rows: List<GridRow>, onItem: (GridRow) -> Unit, onCell: (GridRow, String) -> Unit) {
    val hs: ScrollState = rememberScrollState()
    Column(Modifier.fillMaxSize().background(Tm.panel)) {
        // رأس الجدول
        Row(Modifier.fillMaxWidth().background(Tm.thBg).height(50.dp)) {
            HeadCell("الصنف", ITEM_W)
            Row(Modifier.horizontalScroll(hs)) {
                for (s in g.suppliers) {
                    Column(
                        Modifier.width(CELL_W).fillMaxHeight().padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CodeChip(g.codeOf(s))
                        Text(s, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = Tm.inkSoft)
                    }
                }
            }
        }
        HorizontalDivider(color = Tm.line)
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            items(rows, key = { it.item }) { r ->
                Row(Modifier.fillMaxWidth().height(ROW_H)) {
                    Column(
                        Modifier.width(ITEM_W).fillMaxHeight().clickable { onItem(r) }
                            .background(if (r.excluded) Tm.bg else Tm.panel)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(r.item, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(r.name, "× " + Fmt.qty(r.qty)).filter { it.isNotBlank() }.joinToString(" "),
                            style = MaterialTheme.typography.labelSmall, color = Tm.inkSoft, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                    Row(Modifier.horizontalScroll(hs)) {
                        for (s in g.suppliers) {
                            PriceCell(r, s, Modifier.width(CELL_W)) { onCell(r, s) }
                        }
                    }
                }
                HorizontalDivider(color = Tm.lineSoft)
            }
        }
    }
}

@Composable
private fun HeadCell(text: String, w: androidx.compose.ui.unit.Dp) {
    Box(Modifier.width(w).fillMaxHeight().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = Tm.inkSoft)
    }
}

@Composable
private fun PriceCell(r: GridRow, s: String, modifier: Modifier, onClick: () -> Unit) {
    val c = r.priceOf(s)
    val best = r.best == s && (c?.cents ?: 0L) > 0L
    val awarded = r.awarded == s
    val bg = when {
        r.excluded -> Tm.bg
        best -> Tm.goodSoft
        else -> Tm.panel
    }
    Box(
        modifier.fillMaxHeight().background(bg).clickable(onClick = onClick).padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            c == null || (c.text.isEmpty() && !c.notSupplied) -> Text("—", color = Tm.muted)
            c.notSupplied -> Text("لم يورد", color = Tm.muted, style = MaterialTheme.typography.labelSmall)
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (best) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Tm.good))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(Fmt.money(c.text), style = MaterialTheme.typography.labelLarge,
                        color = if (best) Tm.good else Tm.ink,
                        fontWeight = if (best || awarded) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                }
                if (c.qty.isNotEmpty()) Text("كمية ${Fmt.qty(c.qty)}", style = MaterialTheme.typography.labelSmall, color = Tm.warn)
                if (c.suggested.isNotEmpty()) Text("مقترح ${Fmt.money(c.suggested)}", style = MaterialTheme.typography.labelSmall,
                    color = Tm.inkSoft)
            }
        }
    }
}

/** عرض البطاقات: كل صنف بطاقة، وأسعار الموردين فيها من الأرخص */
@Composable
private fun PriceCards(g: Grid, rows: List<GridRow>, onItem: (GridRow) -> Unit, onCell: (GridRow, String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(rows, key = { it.item }) { r ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Tm.panel)
                    .border(1.dp, Tm.lineSoft, RoundedCornerShape(14.dp)),
            ) {
                Row(Modifier.fillMaxWidth().clickable { onItem(r) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.item, style = MaterialTheme.typography.titleSmall)
                        if (r.name.isNotBlank()) Text(r.name, style = MaterialTheme.typography.bodySmall, color = Tm.inkSoft,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Chip("الكمية ${Fmt.qty(r.qty)}", Tm.inkSoft, Tm.bg)
                }
                HorizontalDivider(color = Tm.lineSoft)
                val sorted = g.suppliers.sortedBy { r.priceOf(it)?.cents?.takeIf { c -> c > 0 } ?: Long.MAX_VALUE }
                for (s in sorted) {
                    val c = r.priceOf(s)
                    val best = r.best == s && (c?.cents ?: 0L) > 0L
                    Row(
                        Modifier.fillMaxWidth().clickable { onCell(r, s) }
                            .background(if (best) Tm.goodSoft else Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CodeChip(g.codeOf(s))
                        Spacer(Modifier.width(8.dp))
                        Text(s, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        when {
                            c == null || (c.text.isEmpty() && !c.notSupplied) -> Text("—", color = Tm.muted)
                            c.notSupplied -> Text("لم يورد", color = Tm.muted, style = MaterialTheme.typography.labelSmall)
                            else -> Money(Fmt.money(c.text), style = MaterialTheme.typography.labelLarge,
                                color = if (best) Tm.good else Tm.ink)
                        }
                    }
                }
            }
        }
    }
}

/** أصناف بلا موردين بعد */
@Composable
private fun ItemsOnly(rows: List<GridRow>, onItem: (GridRow) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Text("أضف الموردين من «الموردين وطلب التسعيرة» أعلاه", color = Tm.inkSoft,
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(12.dp))
        }
        items(rows, key = { it.item }) { r ->
            Row(Modifier.fillMaxWidth().background(Tm.panel).clickable { onItem(r) }.padding(14.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(r.item, style = MaterialTheme.typography.titleSmall)
                    if (r.name.isNotBlank()) Text(r.name, style = MaterialTheme.typography.bodySmall, color = Tm.inkSoft)
                }
                Text("× ${Fmt.qty(r.qty)}", color = Tm.inkSoft)
            }
            HorizontalDivider(color = Tm.lineSoft)
        }
    }
}

@Composable
private fun PriceDialog(vm: MainViewModel, me: Me?, row: GridRow, supplier: String, code: Int?, onClose: () -> Unit) {
    val cell = row.priceOf(supplier)
    val can = me?.can("edit_price") == true
    var text by remember { mutableStateOf(cell?.text ?: "") }
    TmDialog(
        title = "سعر المورد",
        onDismiss = onClose,
        confirm = if (can) "حفظ" else null,
        onConfirm = if (can) ({
            onClose()
            vm.setPrice(row.item, supplier, text.replace(",", "").trim(), cell?.text ?: "")
        }) else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CodeChip(code)
            Spacer(Modifier.width(8.dp))
            Text(supplier, style = MaterialTheme.typography.titleSmall)
        }
        Text("${row.item}" + if (row.name.isNotBlank()) " — ${row.name}" else "", color = Tm.inkSoft,
            style = MaterialTheme.typography.bodyMedium)
        Text("الكمية: ${Fmt.qty(row.qty)}", color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
        if (can) {
            Field(text, { text = it }, "السعر (للوحدة)", decimal = true)
            if (!cell?.text.isNullOrEmpty()) {
                GhostButton("مسح السعر", icon = Icons.Outlined.Delete, color = Tm.danger, modifier = Modifier.fillMaxWidth()) {
                    onClose()
                    vm.setPrice(row.item, supplier, "", cell?.text ?: "")
                }
            }
        } else {
            Money(Fmt.money(cell?.text ?: ""), style = MaterialTheme.typography.titleLarge)
            Text("ليست لديك صلاحية تعديل الأسعار", color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
        }
        val best = row.best
        if (best.isNotEmpty() && best != supplier && row.bestPrice.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Tm.goodSoft).padding(10.dp)) {
                Text("الأرخص: $best  ", color = Tm.good, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Money(Fmt.money(row.bestPrice), style = MaterialTheme.typography.labelLarge, color = Tm.good)
            }
        }
    }
}

@Composable
private fun ItemDialog(vm: MainViewModel, me: Me?, row: GridRow?, onClose: () -> Unit) {
    val isNew = row == null
    var item by remember { mutableStateOf(row?.item ?: "") }
    var name by remember { mutableStateOf(row?.name ?: "") }
    var qty by remember { mutableStateOf(row?.let { Fmt.qty(it.qty) } ?: "") }
    var askDelete by remember { mutableStateOf(false) }
    val canQty = me?.can("edit_qty") == true
    TmDialog(
        title = if (isNew) "إضافة صنف" else "بيانات الصنف",
        onDismiss = onClose,
        confirm = if (canQty) (if (isNew) "إضافة" else "حفظ") else null,
        confirmEnabled = item.isNotBlank(),
        onConfirm = if (canQty) ({ onClose(); vm.saveItem(item, name, qty, isNew) }) else null,
    ) {
        Field(item, { item = it }, "رقم الصنف", enabled = isNew)
        Field(name, { name = it }, "البيان", enabled = canQty)
        Field(qty, { qty = it }, "الكمية", decimal = true, enabled = canQty)
        if (!isNew && me?.can("delete_item") == true) {
            GhostButton("حذف الصنف", icon = Icons.Outlined.Delete, color = Tm.danger, modifier = Modifier.fillMaxWidth()) {
                askDelete = true
            }
        }
    }
    if (askDelete && row != null) {
        ConfirmDialog("حذف الصنف", "يحذف الصنف ${row.item} وأسعاره من هذا الطلب.", "حذف", danger = true,
            onDismiss = { askDelete = false }) { onClose(); vm.deleteItem(row.item) }
    }
}
