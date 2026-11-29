package com.gothmi.tameed.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.ui.screens.HomeScreen
import com.gothmi.tameed.ui.screens.LoginScreen
import com.gothmi.tameed.ui.screens.MoreScreen
import com.gothmi.tameed.ui.screens.OpenRepliesScreen
import com.gothmi.tameed.ui.screens.OrderSuppliersScreen
import com.gothmi.tameed.ui.screens.OrdersScreen
import com.gothmi.tameed.ui.screens.PricesScreen
import com.gothmi.tameed.ui.screens.QuoteReplyScreen
import com.gothmi.tameed.ui.screens.RepliesScreen
import com.gothmi.tameed.ui.screens.SplashScreen
import com.gothmi.tameed.ui.screens.SupplierEditScreen
import com.gothmi.tameed.ui.screens.SuppliersScreen
import com.gothmi.tameed.ui.theme.Tm
import kotlinx.coroutines.delay

@Composable
fun AppRoot(vm: MainViewModel) {
    Box(Modifier.fillMaxSize().background(Tm.bg)) {
        when (vm.phase) {
            Phase.Splash -> SplashScreen(vm)
            Phase.Login -> LoginScreen(vm)
            Phase.Main -> MainShell(vm)
        }
        ToastHost(vm, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun MainShell(vm: MainViewModel) {
    val top = vm.stack.lastOrNull()
    BackHandler(enabled = top != null || vm.tab != Tab.Home) {
        if (!vm.pop()) vm.go(Tab.Home)
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = top ?: vm.tab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen",
            ) { target ->
                when (target) {
                    Tab.Home -> HomeScreen(vm)
                    Tab.Prices -> PricesScreen(vm)
                    Tab.Orders -> OrdersScreen(vm)
                    Tab.Suppliers -> SuppliersScreen(vm)
                    Tab.More -> MoreScreen(vm)
                    is Route.Replies -> RepliesScreen(vm)
                    is Route.QuoteReply -> QuoteReplyScreen(vm, target.supplier, target.order)
                    is Route.OpenReplies -> OpenRepliesScreen(vm, target.order)
                    is Route.SupplierCard -> SupplierEditScreen(vm, target.code)
                    is Route.NewSupplier -> SupplierEditScreen(vm, null, target.toOrder)
                    is Route.OrderSuppliers -> OrderSuppliersScreen(vm)
                    else -> {}
                }
            }
            if (vm.busy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    color = Tm.gold, trackColor = Color.Transparent,
                )
            }
        }
        if (top == null) BottomBar(vm)
    }
}

@Composable
private fun BottomBar(vm: MainViewModel) {
    Column {
        HorizontalDivider(color = Tm.lineSoft)
        NavigationBar(containerColor = Tm.panel, tonalElevation = 0.dp) {
            for (t in Tab.entries) {
                val icon = when (t) {
                    Tab.Home -> Icons.Outlined.Home
                    Tab.Prices -> Icons.Outlined.Balance
                    Tab.Orders -> Icons.AutoMirrored.Outlined.FormatListBulleted
                    Tab.Suppliers -> Icons.Outlined.Storefront
                    Tab.More -> Icons.Outlined.MoreHoriz
                }
                NavigationBarItem(
                    selected = vm.tab == t,
                    onClick = { if (vm.tab == t) vm.go(t) else vm.go(t) },
                    icon = { Icon(icon, contentDescription = t.title) },
                    label = { Text(t.title, style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Tm.navy, selectedTextColor = Tm.navy,
                        indicatorColor = Tm.navySoft,
                        unselectedIconColor = Tm.inkSoft, unselectedTextColor = Tm.inkSoft,
                    ),
                )
            }
        }
    }
}

/** رسالة بيضاء بحافة ملونة كما في البرنامج */
@Composable
private fun ToastHost(vm: MainViewModel, modifier: Modifier) {
    val t = vm.toast ?: return
    LaunchedEffect(t.id) {
        delay(if (t.error) 5000 else 2600)
        if (vm.toast?.id == t.id) vm.toast = null
    }
    Row(
        modifier
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 90.dp)
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Tm.panel)
            .padding(end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Box(Modifier.size(width = 5.dp, height = 48.dp).background(if (t.error) Tm.danger else Tm.good))
        Spacer(Modifier.width(12.dp))
        Text(t.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 12.dp).weight(1f))
    }
}
