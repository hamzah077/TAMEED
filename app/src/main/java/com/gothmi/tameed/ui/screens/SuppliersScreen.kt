package com.gothmi.tameed.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.data.DirSupplier
import com.gothmi.tameed.data.Fmt
import com.gothmi.tameed.ui.Chip
import com.gothmi.tameed.ui.CodeChip
import com.gothmi.tameed.ui.EmptyState
import com.gothmi.tameed.ui.Field
import com.gothmi.tameed.ui.GhostButton
import com.gothmi.tameed.ui.Header
import com.gothmi.tameed.ui.HeaderIcon
import com.gothmi.tameed.ui.Loading
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.PrimaryButton
import com.gothmi.tameed.ui.Route
import com.gothmi.tameed.ui.SearchField
import com.gothmi.tameed.ui.Share
import com.gothmi.tameed.ui.TmCard
import com.gothmi.tameed.ui.theme.Tm

@Composable
fun SuppliersScreen(vm: MainViewModel) {
    val me = vm.me
    var q by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { if (vm.directory == null) vm.refreshDirectory() }
    Column(Modifier.fillMaxSize()) {
        Header("الموردين", subtitle = vm.directory?.let { "${it.size} مورد" }) {
            HeaderIcon(Icons.Outlined.Refresh, "تحديث") { vm.refreshDirectory() }
            if (me?.can("add_supplier") == true) HeaderIcon(Icons.Outlined.Add, "مورد جديد") { vm.push(Route.NewSupplier()) }
        }
        val list = vm.directory
        if (list == null) {
            Loading()
        } else {
            SearchField(q, { q = it }, "بحث بالرقم أو الاسم أو الجوال", Modifier.padding(12.dp))
            val needle = q.trim().lowercase()
            val shown = if (needle.isEmpty()) list else list.filter {
                it.name.lowercase().contains(needle) || it.code.toString().contains(needle) ||
                    it.phone.contains(needle) || it.city.lowercase().contains(needle)
            }
            if (shown.isEmpty()) {
                EmptyState(Icons.Outlined.Storefront, if (list.isEmpty()) "لا موردين في الدليل" else "لا نتائج",
                    if (list.isEmpty()) "أضف أول مورد ليصبح متاحا في الطلبات" else null) {
                    if (list.isEmpty() && me?.can("add_supplier") == true)
                        PrimaryButton("مورد جديد", icon = Icons.Outlined.Add) { vm.push(Route.NewSupplier()) }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shown, key = { it.code }) { s ->
                        TmCard(onClick = { vm.push(Route.SupplierCard(s.code)) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CodeChip(s.code)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, style = MaterialTheme.typography.titleSmall, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis)
                                    Text(listOf(s.phone, s.city, if (s.orders > 0) "${s.orders} طلب" else "")
                                        .filter { it.isNotBlank() }.joinToString(" · "),
                                        color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                                if (!s.active) Chip("موقوف", Tm.inkSoft, Tm.bg)
                                else if (s.inOrder) Chip("في الطلب", Tm.good, Tm.goodSoft)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** بطاقة المورد: عرض وتعديل، أو مورد جديد (code = null) */
@Composable
fun SupplierEditScreen(vm: MainViewModel, code: Int?, toOrder: Boolean = false) {
    val me = vm.me
    val ctx = LocalContext.current
    val entry: DirSupplier? = code?.let { c -> vm.directory?.firstOrNull { it.code == c } }
    val isNew = code == null
    val canEdit = if (isNew) me?.can("add_supplier") == true else me?.can("rename_supplier") == true
    var editing by remember { mutableStateOf(isNew) }

    var name by remember(entry) { mutableStateOf(entry?.name ?: "") }
    var contact by remember(entry) { mutableStateOf(entry?.contact ?: "") }
    var phone by remember(entry) { mutableStateOf(entry?.phone ?: "") }
    var email by remember(entry) { mutableStateOf(entry?.email ?: "") }
    var city by remember(entry) { mutableStateOf(entry?.city ?: "") }
    var address by remember(entry) { mutableStateOf(entry?.address ?: "") }
    var vat by remember(entry) { mutableStateOf(entry?.vatNo ?: "") }
    var cr by remember(entry) { mutableStateOf(entry?.crNo ?: "") }
    var terms by remember(entry) { mutableStateOf(entry?.paymentTerms ?: "") }
    var notes by remember(entry) { mutableStateOf(entry?.notes ?: "") }
    var nameError by remember { mutableStateOf<String?>(null) }

    fun fields() = mapOf(
        "name" to name.trim(), "contact" to contact.trim(), "phone" to phone.trim(), "email" to email.trim(),
        "city" to city.trim(), "address" to address.trim(), "vat_no" to vat.trim(), "cr_no" to cr.trim(),
        "payment_terms" to terms.trim(), "notes" to notes.trim(),
    )

    fun save() {
        if (name.isBlank()) { nameError = "اسم المورد مطلوب."; return }
        vm.act(if (isNew) "أضيف المورد" else "حفظ بطاقة المورد") {
            if (isNew) {
                val (newCode, newName) = vm.repo.directoryAdd(fields())
                if (toOrder && vm.grid?.hasOrder == true) {
                    vm.repo.addSupplierToOrder(newCode, newName)
                    vm.refreshGrid(quiet = true)
                }
            } else if (entry != null) {
                vm.repo.directoryUpdate(entry, fields())
            }
            vm.directoryChanged()
            if (isNew) vm.pop() else editing = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        Header(
            if (isNew) "مورد جديد" else (entry?.name ?: "بطاقة المورد"),
            subtitle = entry?.let { "رقم ${it.code}" },
            onBack = { vm.pop() },
        )
        if (!isNew && entry == null) {
            Loading()
        } else Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (editing) {
                TmCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field(name, { name = it; nameError = null }, "اسم المورد / المؤسسة", error = nameError)
                        Field(contact, { contact = it }, "المسؤول")
                        Field(phone, { phone = it }, "الجوال", number = true)
                        Field(email, { email = it }, "البريد")
                        Field(city, { city = it }, "المدينة")
                        Field(address, { address = it }, "العنوان")
                        Field(vat, { vat = it }, "الرقم الضريبي", number = true)
                        Field(cr, { cr = it }, "السجل التجاري", number = true)
                        Field(terms, { terms = it }, "شروط الدفع")
                        Field(notes, { notes = it }, "ملاحظات", singleLine = false)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(if (isNew) "إضافة" else "حفظ", modifier = Modifier.weight(1f)) { save() }
                    GhostButton("إلغاء", color = Tm.inkSoft) { if (isNew) vm.pop() else editing = false }
                }
            } else if (entry != null) {
                TmCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CodeChip(entry.code)
                        Spacer(Modifier.width(8.dp))
                        Text(entry.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (!entry.active) Chip("موقوف", Tm.inkSoft, Tm.bg)
                    }
                    Spacer(Modifier.size(8.dp))
                    com.gothmi.tameed.ui.KeyValue("المسؤول", entry.contact)
                    com.gothmi.tameed.ui.KeyValue("الجوال", entry.phone)
                    com.gothmi.tameed.ui.KeyValue("البريد", entry.email)
                    com.gothmi.tameed.ui.KeyValue("المدينة", entry.city)
                    com.gothmi.tameed.ui.KeyValue("العنوان", entry.address)
                    com.gothmi.tameed.ui.KeyValue("الرقم الضريبي", entry.vatNo)
                    com.gothmi.tameed.ui.KeyValue("السجل التجاري", entry.crNo)
                    com.gothmi.tameed.ui.KeyValue("شروط الدفع", entry.paymentTerms)
                    com.gothmi.tameed.ui.KeyValue("ملاحظات", entry.notes)
                    com.gothmi.tameed.ui.KeyValue("الطلبات", if (entry.orders > 0) "${entry.orders}" else "")
                }
                if (entry.phone.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (Fmt.waNumber(entry.phone).isNotEmpty()) {
                            PrimaryButton("واتساب", icon = Icons.AutoMirrored.Outlined.Chat, color = Tm.whatsapp, modifier = Modifier.weight(1f)) {
                                Share.whatsapp(ctx, entry.phone, "")
                            }
                        }
                        GhostButton("اتصال", icon = Icons.Outlined.Call, modifier = Modifier.weight(1f)) {
                            Share.open(ctx, "tel:" + entry.phone)
                        }
                    }
                }
                if (canEdit) {
                    GhostButton("تعديل البطاقة", modifier = Modifier.fillMaxWidth()) { editing = true }
                }
                if (vm.grid?.hasOrder == true && me?.can("add_supplier") == true && entry.active &&
                    vm.grid?.suppliers?.contains(entry.name) != true
                ) {
                    PrimaryButton("إضافة إلى الطلب المفتوح", icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth()) {
                        vm.addSuppliers(listOf(entry))
                        vm.directoryChanged()
                    }
                }
            }
        }
    }
}
