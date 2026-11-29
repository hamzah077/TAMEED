package com.gothmi.tameed.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.data.Fmt
import com.gothmi.tameed.ui.EmptyState
import com.gothmi.tameed.ui.HeaderIcon
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.MoneyCents
import com.gothmi.tameed.ui.PrimaryButton
import com.gothmi.tameed.ui.Route
import com.gothmi.tameed.ui.SectionTitle
import com.gothmi.tameed.ui.StatusChip
import com.gothmi.tameed.ui.Tab
import com.gothmi.tameed.ui.TmCard
import com.gothmi.tameed.ui.theme.Tm
import java.util.Calendar

private fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return if (h < 12) "صباح الخير" else "مساء الخير"
}

@Composable
fun HomeScreen(vm: MainViewModel) {
    val me = vm.me
    val d = vm.dashboard
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // الشريط الكحلي: الترحيب والأرقام
        Column(
            Modifier
                .fillMaxWidth()
                .background(Tm.navy)
                .statusBarsPadding()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${greeting()}، ${me?.display ?: ""}", color = Color.White,
                        style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(d?.companyName?.ifEmpty { null } ?: me?.companyName ?: "", color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
                HeaderIcon(Icons.Outlined.Refresh, "تحديث") { vm.refreshHome() }
                if (me?.can("print_quote") == true) {
                    HeaderIcon(Icons.Outlined.NotificationsNone, "ردود الموردين", badge = vm.repliesCount) {
                        vm.push(Route.Replies); vm.refreshReplies()
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kpi("المشتريات", d?.spentCents, d?.prevSpentCents, money = true, modifier = Modifier.weight(1f))
                Kpi("التوفير", d?.savedCents, d?.prevSavedCents, money = true, modifier = Modifier.weight(1f))
                Kpi("الطلبات", d?.orders?.toLong(), d?.prevOrders?.toLong(), money = false, modifier = Modifier.weight(1f))
            }
            Text("آخر 30 يوما", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 6.dp))
            if (me?.can("new_order") == true) {
                Spacer(Modifier.height(12.dp))
                PrimaryButton("طلب جديد", icon = Icons.Outlined.Add, color = Color(0xFFC9932E),
                    modifier = Modifier.padding(end = 8.dp)) { vm.newOrder() }
            }
        }

        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // الطلب المفتوح
            if (me != null && me.hasOrder) {
                TmCard(onClick = { vm.go(Tab.Prices) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("الطلب المفتوح", color = Tm.inkSoft, style = MaterialTheme.typography.labelMedium)
                            Text("رقم ${me.order}", style = MaterialTheme.typography.titleLarge)
                            if (me.orderNote.isNotBlank()) Text(me.orderNote, color = Tm.inkSoft,
                                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val st = me.statusOf(me.orderStatus)
                        if (st != null && me.showOrderStatus) StatusChip(st.label, st.tone)
                    }
                }
            }

            // ردود تنتظر الاعتماد
            if (vm.repliesCount > 0) {
                TmCard(onClick = { vm.push(Route.Replies); vm.refreshReplies() }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Tm.goldSoft),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.MarkEmailUnread, contentDescription = null, tint = Tm.warn)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("ردود موردين تنتظر الاعتماد", style = MaterialTheme.typography.titleSmall)
                            Text("${vm.repliesCount} رد", color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (d == null) {
                TmCard { Box(Modifier.fillMaxWidth().height(120.dp)) { com.gothmi.tameed.ui.Loading() } }
            } else {
                DashboardCards(d)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DashboardCards(d: com.gothmi.tameed.data.Dashboard) {

            // آخر الطلبات
            TmCard {
                SectionTitle("آخر الطلبات")
                if (d.recent.isEmpty()) {
                    EmptyState(Icons.Outlined.Inbox, "لا طلبات بعد")
                }
                d.recent.take(6).forEachIndexed { n, r ->
                    if (n > 0) HorizontalDivider(color = Tm.lineSoft)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${r.number}" + if (r.current) "  · مفتوح" else "", style = MaterialTheme.typography.titleSmall)
                            Text(listOf(Fmt.date(r.at), r.note).filter { it.isNotBlank() }.joinToString(" · "),
                                color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (r.totalCents > 0) MoneyCents(r.totalCents, style = MaterialTheme.typography.labelLarge)
                            if (r.status.isNotBlank()) StatusChip(r.status, r.tone)
                        }
                    }
                }
            }

            // أكثر الموردين فوزا
            if (d.top.isNotEmpty()) {
                TmCard {
                    SectionTitle("أكثر الموردين فوزا")
                    val total = d.top.sumOf { it.won }.coerceAtLeast(1)
                    d.top.take(5).forEach { t ->
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(t.supplier, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${t.won} صنف", color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Tm.lineSoft)) {
                                Box(Modifier.fillMaxWidth(t.won.toFloat() / total).fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp)).background(Tm.navy))
                            }
                        }
                    }
                }
            }

            // ارتفاع الأسعار
            if (d.rises.isNotEmpty()) {
                TmCard {
                    SectionTitle("ارتفاع الأسعار")
                    d.rises.take(5).forEachIndexed { n, r ->
                        if (n > 0) HorizontalDivider(color = Tm.lineSoft)
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Outlined.TrendingUp, contentDescription = null, tint = Tm.danger,
                                modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.item, style = MaterialTheme.typography.titleSmall)
                                Text(r.supplier, color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                            Text("+${r.pct}%", color = Tm.danger, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
}

@Composable
private fun Kpi(title: String, now: Long?, before: Long?, money: Boolean, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(title, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(2.dp))
        if (now == null) {
            Text("…", color = Color.White, style = MaterialTheme.typography.titleMedium)
        } else if (money) {
            MoneyCents(now, style = MaterialTheme.typography.titleMedium, color = Color.White, short = true)
        } else {
            Text(now.toString(), color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
        val ch = if (now != null && before != null) Fmt.change(now, before) else null
        if (ch != null) {
            Text((if (ch >= 0) "▲ " else "▼ ") + "${Math.abs(ch)}%", style = MaterialTheme.typography.labelSmall,
                color = if (ch >= 0) Color(0xFF9FE3BF) else Color(0xFFF4B4AC))
        }
    }
}
