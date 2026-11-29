package com.gothmi.tameed.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.BuildConfig
import com.gothmi.tameed.ui.ConfirmDialog
import com.gothmi.tameed.ui.Header
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.Route
import com.gothmi.tameed.ui.Share
import com.gothmi.tameed.ui.TmCard
import com.gothmi.tameed.ui.theme.Tm

@Composable
fun MoreScreen(vm: MainViewModel) {
    val me = vm.me
    val ctx = LocalContext.current
    var askLogout by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Header("المزيد")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TmCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Tm.navySoft), contentAlignment = Alignment.Center) {
                        Text((me?.display ?: "?").take(1), style = MaterialTheme.typography.titleLarge, color = Tm.navy)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(me?.display ?: "", style = MaterialTheme.typography.titleMedium)
                        Text(listOf(me?.user ?: "", me?.role ?: "").filter { it.isNotBlank() }.joinToString(" · "),
                            color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
                        Text(me?.companyName ?: "", color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            TmCard(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                if (me?.can("print_quote") == true) {
                    MoreRow(Icons.Outlined.MarkEmailUnread, "ردود الموردين",
                        if (vm.repliesCount > 0) "${vm.repliesCount}" else "") {
                        vm.push(Route.Replies); vm.refreshReplies()
                    }
                    HorizontalDivider(color = Tm.lineSoft)
                }
                MoreRow(Icons.Outlined.Settings, "الإعدادات والتقارير (في الموقع)") {
                    Share.open(ctx, vm.repo.api.site + "/dashboard")
                }
                HorizontalDivider(color = Tm.lineSoft)
                MoreRow(Icons.Outlined.Language, "فتح الموقع") { Share.open(ctx, vm.repo.api.site) }
            }
            TmCard(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                MoreRow(Icons.Outlined.Info, "حول التطبيق", "نسخة ${BuildConfig.VERSION_NAME}") { }
                HorizontalDivider(color = Tm.lineSoft)
                MoreRow(Icons.AutoMirrored.Outlined.Logout, "تسجيل خروج", tint = Tm.danger) { askLogout = true }
            }
            Text("تعميد · إدارة المشتريات ومقارنة أسعار الموردين", color = Tm.muted,
                style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(8.dp))
        }
    }
    if (askLogout) {
        ConfirmDialog("تسجيل خروج", "تخرج من حسابك على هذا الجهاز.", "خروج", danger = true,
            onDismiss = { askLogout = false }) { vm.logout() }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, trailing: String = "", tint: Color = Tm.ink, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (tint == Tm.ink) Tm.inkSoft else tint)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint, modifier = Modifier.weight(1f))
        if (trailing.isNotEmpty()) Text(trailing, color = Tm.inkSoft, style = MaterialTheme.typography.bodySmall)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null, tint = Tm.line)
    }
}
