package com.gothmi.tameed.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gothmi.tameed.TameedApp
import com.gothmi.tameed.data.ApiException
import com.gothmi.tameed.data.Dashboard
import com.gothmi.tameed.data.DirSupplier
import com.gothmi.tameed.data.Grid
import com.gothmi.tameed.data.GridRow
import com.gothmi.tameed.data.Me
import com.gothmi.tameed.data.OrderSummary
import com.gothmi.tameed.data.ReplySummary
import com.gothmi.tameed.data.Repo
import com.gothmi.tameed.work.RepliesWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Tab(val title: String) {
    Home("الرئيسية"), Prices("الأسعار"), Orders("الطلبات"), Suppliers("الموردين"), More("المزيد")
}

/** شاشات تفتح فوق التبويب (ولها زر رجوع). */
sealed class Route {
    data object Replies : Route()
    data class QuoteReply(val supplier: String, val order: Int) : Route()
    data class OpenReplies(val order: Int) : Route()
    data class SupplierCard(val code: Int) : Route()
    data class NewSupplier(val toOrder: Boolean = false) : Route()
    data object OrderSuppliers : Route()
}

enum class Phase { Splash, Login, Main }

class MainViewModel(app: Application) : AndroidViewModel(app) {

    val repo: Repo = (app as TameedApp).repo

    var phase by mutableStateOf(Phase.Splash); private set
    var me by mutableStateOf<Me?>(null); private set
    var tab by mutableStateOf(Tab.Home)
    val stack = mutableStateListOf<Route>()

    var grid by mutableStateOf<Grid?>(null); private set
    var gridLoading by mutableStateOf(false); private set
    var dashboard by mutableStateOf<Dashboard?>(null); private set
    var orders by mutableStateOf<List<OrderSummary>?>(null); private set
    var directory by mutableStateOf<List<DirSupplier>?>(null); private set
    var replies by mutableStateOf<List<ReplySummary>>(emptyList()); private set
    var repliesCount by mutableIntStateOf(0); private set

    /** رسالة قصيرة أسفل الشاشة */
    var toast by mutableStateOf<Toast?>(null)
    var busy by mutableStateOf(false); private set

    private var revision = -1L
    private var pulseJob: Job? = null
    var foreground = false

    data class Toast(val text: String, val error: Boolean = false, val id: Long = System.nanoTime())

    /** رسالة شاشة البداية إن تعذر الاتصال (مع زر إعادة المحاولة) */
    var splashError by mutableStateOf<String?>(null); private set

    init {
        repo.api.onUnauthorized = {
            viewModelScope.launch {
                me = null
                phase = Phase.Login
            }
        }
        start()
    }

    fun start() {
        splashError = null
        viewModelScope.launch {
            if (!repo.api.hasSession) {
                phase = Phase.Login
                return@launch
            }
            try {
                me = repo.me()
                phase = Phase.Main
                afterLogin()
            } catch (e: ApiException) {
                if (e.status == 0) splashError = e.message else phase = Phase.Login
            } catch (e: Exception) {
                phase = Phase.Login
            }
        }
    }

    fun say(text: String) { toast = Toast(text) }
    fun fail(e: Throwable) { toast = Toast(e.message ?: "حدث خطأ.", true) }

    /** ينفذ عملا مع مؤشر الانتظار ورسالة الخطأ. */
    fun act(done: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            busy = true
            try {
                block()
                if (done != null) say(done)
            } catch (e: Exception) {
                fail(e)
            } finally {
                busy = false
            }
        }
    }

    // ===== الدخول =====

    suspend fun login(user: String, pass: String, remember: Boolean) {
        repo.login(user.trim(), pass, remember)
        me = repo.me()
        tab = Tab.Home
        stack.clear()
        phase = Phase.Main
        afterLogin()
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            me = null
            grid = null; dashboard = null; orders = null; directory = null
            replies = emptyList(); repliesCount = 0
            stack.clear()
            phase = Phase.Login
        }
    }

    private fun afterLogin() {
        refreshHome()
        refreshGrid()
        startPulse()
    }

    suspend fun reloadMe() {
        me = repo.me()
    }

    // ===== التنقل =====

    fun push(r: Route) { stack.add(r) }
    fun pop(): Boolean {
        if (stack.isEmpty()) return false
        stack.removeAt(stack.size - 1)
        return true
    }

    fun go(t: Tab) {
        stack.clear()
        tab = t
        when (t) {
            Tab.Home -> refreshHome()
            Tab.Prices -> refreshGrid()
            Tab.Orders -> refreshOrders()
            Tab.Suppliers -> refreshDirectory()
            Tab.More -> {}
        }
    }

    // ===== التحميل =====

    fun refreshHome() {
        viewModelScope.launch {
            try { dashboard = repo.dashboard(30) } catch (e: Exception) { if (dashboard == null) fail(e) }
            loadReplies()
        }
    }

    fun refreshGrid(quiet: Boolean = false) {
        viewModelScope.launch {
            if (!quiet) gridLoading = true
            try {
                grid = repo.grid()
            } catch (e: Exception) {
                if (!quiet) fail(e)
            } finally {
                gridLoading = false
            }
        }
    }

    fun refreshOrders() {
        viewModelScope.launch {
            try { orders = repo.orders() } catch (e: Exception) { fail(e) }
        }
    }

    fun refreshDirectory() {
        viewModelScope.launch {
            try { directory = repo.directory() } catch (e: Exception) { fail(e) }
        }
    }

    suspend fun loadReplies() {
        val m = me ?: return
        if (!m.can("print_quote")) return
        try {
            replies = repo.replies()
            repliesCount = replies.size
        } catch (_: Exception) {
        }
    }

    fun refreshReplies() { viewModelScope.launch { loadReplies() } }

    /** نبضة كل ١٥ ثانية والتطبيق ظاهر: تحدث الأسعار إن كتب زميل، وعداد الردود. */
    private fun startPulse() {
        pulseJob?.cancel()
        pulseJob = viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                if (!foreground || phase != Phase.Main) continue
                try {
                    val p = repo.pulse()
                    val ctx = getApplication<Application>()
                    if (p.repliesCount != repliesCount) loadReplies()
                    RepliesWorker.markSeen(ctx, p.repliesCount, p.repliesLast)
                    val g = grid
                    val orderChanged = g != null && (p.order != g.order || p.hasOrder != g.hasOrder)
                    if (revision >= 0 && (p.revision != revision || orderChanged) && stack.isEmpty() && !busy) {
                        if (orderChanged) me = repo.me()
                        if (tab == Tab.Prices) refreshGrid(quiet = true)
                    }
                    revision = p.revision
                } catch (_: Exception) {
                }
            }
        }
    }

    // ===== الطلب =====

    fun openOrder(number: Int, thenPrices: Boolean = true) = act {
        repo.openOrder(number)
        me = repo.me()
        grid = repo.grid()
        if (thenPrices) { stack.clear(); tab = Tab.Prices }
    }

    fun newOrder() = act("فتح طلب جديد") {
        repo.newOrder()
        me = repo.me()
        grid = repo.grid()
        stack.clear(); tab = Tab.Prices
    }

    fun saveOrder() = act("حفظ الطلب") {
        repo.saveOrder()
        grid = repo.grid()
    }

    fun closeOrder() = act("أغلق الطلب") {
        repo.closeOrder()
        me = repo.me()
        grid = repo.grid()
    }

    fun setStatus(key: String) = act("تغيرت حالة الطلب") {
        repo.setOrderStatus(key)
        me = repo.me()
        grid = repo.grid()
    }

    fun setDescription(text: String) = act("حفظ الوصف") {
        repo.setOrderDescription(text)
        grid = repo.grid()
    }

    // ===== الأسعار =====

    private fun replaceRow(row: GridRow) {
        val g = grid ?: return
        grid = g.copy(rows = g.rows.map { if (it.item == row.item) row else it })
    }

    fun setPrice(item: String, supplier: String, price: String, seen: String) = act {
        val row = repo.setPrice(item, supplier, price.trim(), seen)
        if (row != null) replaceRow(row) else grid = repo.grid()
    }

    fun saveItem(item: String, name: String, qty: String, isNew: Boolean) = act(if (isNew) "أضيف الصنف" else "حفظ الصنف") {
        repo.setQty(item.trim(), qty.trim().ifEmpty { "1" }, name.trim())
        grid = repo.grid()
    }

    fun deleteItem(item: String) = act("حذف الصنف") {
        repo.deleteItems(listOf(item))
        grid = repo.grid()
    }

    fun addSuppliers(list: List<DirSupplier>) = act(if (list.size == 1) "أضيف المورد إلى الطلب" else "أضيف الموردين إلى الطلب") {
        for (s in list) repo.addSupplierToOrder(s.code, s.name)
        grid = repo.grid()
    }

    fun removeSupplier(name: String) = act("حذف المورد من الطلب") {
        repo.removeSupplierFromOrder(name)
        grid = repo.grid()
    }

    fun directoryChanged() {
        refreshDirectory()
    }
}
