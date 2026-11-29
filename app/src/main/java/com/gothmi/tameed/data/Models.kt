package com.gothmi.tameed.data

import org.json.JSONArray
import org.json.JSONObject

// ===== قراءة JSON بأمان: null يصير فراغا لا "null" =====

fun JSONObject.s(key: String): String = if (!has(key) || isNull(key)) "" else optString(key, "")
fun JSONObject.i(key: String): Int = if (!has(key) || isNull(key)) 0 else optInt(key, 0)
fun JSONObject.l(key: String): Long = if (!has(key) || isNull(key)) 0L else optLong(key, 0L)
fun JSONObject.b(key: String): Boolean = if (!has(key) || isNull(key)) false else optBoolean(key, false)
fun JSONObject.lOrNull(key: String): Long? = if (!has(key) || isNull(key)) null else optLong(key)
fun JSONObject.obj(key: String): JSONObject = optJSONObject(key) ?: JSONObject()
fun JSONObject.arr(key: String): JSONArray = optJSONArray(key) ?: JSONArray()

inline fun <T> JSONArray.mapObjects(f: (JSONObject) -> T): List<T> {
    val out = ArrayList<T>(length())
    for (n in 0 until length()) {
        val o = optJSONObject(n) ?: continue
        out.add(f(o))
    }
    return out
}

fun JSONArray.strings(): List<String> {
    val out = ArrayList<String>(length())
    for (n in 0 until length()) {
        if (!isNull(n)) out.add(optString(n))
    }
    return out
}

fun JSONObject.keyList(): List<String> {
    val out = mutableListOf<String>()
    val it = keys()
    while (it.hasNext()) out.add(it.next())
    return out
}

// ===== الجلسة =====

data class StatusDef(val key: String, val label: String, val tone: String)

data class Me(
    val user: String,
    val display: String,
    val role: String,
    val isAdmin: Boolean,
    val permissions: Map<String, Boolean>,
    val companyId: String,
    val companyName: String,
    val companyPhone: String,
    val order: Int,
    val hasOrder: Boolean,
    val nextOrder: Int,
    val orderNote: String,
    val orderStatus: String,
    val showOrderStatus: Boolean,
    val statuses: List<StatusDef>,
    val waTemplates: Map<String, String>,
    val offFeatures: Set<String>,
    val appVersion: String,
    val webBuild: String,
) {
    fun can(perm: String): Boolean = isAdmin || permissions[perm] == true
    fun statusOf(key: String): StatusDef? = statuses.firstOrNull { it.key == key }

    companion object {
        fun from(o: JSONObject): Me {
            val perms = mutableMapOf<String, Boolean>()
            val p = o.obj("permissions")
            for (k in p.keyList()) perms[k] = p.optBoolean(k, false)
            val company = o.obj("company")
            val tpl = mutableMapOf<String, String>()
            val t = o.obj("wa_templates")
            for (k in t.keyList()) {
                val v = t.opt(k)
                if (v is String) tpl[k] = v
            }
            val defaults = t.optJSONObject("defaults")
            if (defaults != null) {
                for (k in defaults.keyList()) if (tpl[k].isNullOrBlank()) tpl[k] = defaults.s(k)
            }
            return Me(
                user = o.s("user"),
                display = o.s("display").ifEmpty { o.s("user") },
                role = o.s("role"),
                isAdmin = o.b("is_admin"),
                permissions = perms,
                companyId = o.s("company_id"),
                companyName = company.s("name"),
                companyPhone = company.s("mobile").ifEmpty { company.s("phone") },
                order = o.i("order"),
                hasOrder = o.b("has_order"),
                nextOrder = o.i("next_order"),
                orderNote = o.s("order_note"),
                orderStatus = o.s("order_status"),
                showOrderStatus = !o.has("show_order_status") || o.b("show_order_status"),
                statuses = o.arr("statuses").mapObjects { StatusDef(it.s("key"), it.s("label"), it.s("tone")) },
                waTemplates = tpl,
                offFeatures = o.arr("off_features").strings().toSet(),
                appVersion = o.s("app"),
                webBuild = o.s("web_build"),
            )
        }
    }
}

// ===== شبكة الأسعار =====

data class Cell(
    val text: String,
    val cents: Long?,
    val qty: String,
    val suggested: String,
    val notSupplied: Boolean,
) {
    companion object {
        fun from(o: JSONObject) = Cell(
            text = o.s("text"),
            cents = o.lOrNull("cents"),
            qty = o.s("qty"),
            suggested = o.s("suggested"),
            notSupplied = o.b("not_supplied"),
        )
    }
}

data class GridRow(
    val item: String,
    val name: String,
    val qty: String,
    val prices: Map<String, Cell>,
    val best: String,
    val bestPrice: String,
    val tie: Int,
    val awarded: String,
    val excluded: Boolean,
) {
    fun priceOf(supplier: String): Cell? = prices[supplier]
    val pricedCount: Int get() = prices.values.count { it.cents != null && it.cents > 0 }

    companion object {
        fun from(o: JSONObject): GridRow {
            val pr = mutableMapOf<String, Cell>()
            val p = o.obj("prices")
            for (k in p.keyList()) {
                val c = p.optJSONObject(k)
                if (c != null) pr[k] = Cell.from(c)
            }
            return GridRow(
                item = o.s("item"),
                name = o.s("name"),
                qty = o.s("qty"),
                prices = pr,
                best = o.s("best"),
                bestPrice = o.s("best_price"),
                tie = o.i("tie"),
                awarded = o.s("awarded"),
                excluded = o.b("excluded"),
            )
        }
    }
}

data class LinkState(val state: String, val submittedAt: String)

data class Grid(
    val suppliers: List<String>,
    val codes: Map<String, Int>,
    val links: Map<String, LinkState>,
    val rows: List<GridRow>,
    val order: Int,
    val hasOrder: Boolean,
    val orderNote: String,
    val orderStatus: String,
    val orderSaved: Boolean,
    val orderPrev: Int,
    val orderNext: Int,
    val nextOrder: Int,
) {
    fun codeOf(supplier: String): Int? = codes[supplier]

    /** مجموع أرخص الأسعار في الطلب (سعر × كمية) بالهللات. */
    val bestTotalCents: Long
        get() = rows.filter { !it.excluded }.sumOf { r ->
            val c = r.prices[r.awarded.ifEmpty { r.best }]?.cents ?: 0L
            val q = r.qty.toDoubleOrNull() ?: 1.0
            Math.round(c * q)
        }

    companion object {
        fun from(o: JSONObject): Grid {
            val codes = mutableMapOf<String, Int>()
            val c = o.obj("codes")
            for (k in c.keyList()) codes[k] = c.optInt(k)
            val links = mutableMapOf<String, LinkState>()
            val l = o.obj("links")
            for (k in l.keyList()) {
                val x = l.optJSONObject(k) ?: continue
                links[k] = LinkState(x.s("state"), x.s("submitted_at"))
            }
            return Grid(
                suppliers = o.arr("suppliers").strings(),
                codes = codes,
                links = links,
                rows = o.arr("rows").mapObjects { GridRow.from(it) },
                order = o.i("order"),
                hasOrder = o.b("has_order"),
                orderNote = o.s("order_note"),
                orderStatus = o.s("order_status"),
                orderSaved = !o.has("order_saved") || o.b("order_saved"),
                orderPrev = o.i("order_prev"),
                orderNext = o.i("order_next"),
                nextOrder = o.i("next_order"),
            )
        }
    }
}

// ===== الطلبات =====

data class OrderSummary(
    val number: Int,
    val note: String,
    val items: Int,
    val isCurrent: Boolean,
    val status: String,
    val closedAt: String,
    val openBy: List<String>,
) {
    companion object {
        fun from(o: JSONObject) = OrderSummary(
            number = o.i("number"),
            note = o.s("note"),
            items = o.i("items"),
            isCurrent = o.b("is_current"),
            status = o.s("status"),
            closedAt = o.s("closed_at"),
            openBy = o.arr("open_by").strings(),
        )
    }
}

// ===== دليل الموردين =====

data class DirSupplier(
    val code: Int,
    val name: String,
    val contact: String,
    val phone: String,
    val email: String,
    val city: String,
    val address: String,
    val vatNo: String,
    val crNo: String,
    val paymentTerms: String,
    val notes: String,
    val active: Boolean,
    val orders: Int,
    val inOrder: Boolean,
) {
    val label: String get() = "$code — $name"

    companion object {
        fun from(o: JSONObject) = DirSupplier(
            code = o.i("code"),
            name = o.s("name"),
            contact = o.s("contact"),
            phone = o.s("phone"),
            email = o.s("email"),
            city = o.s("city"),
            address = o.s("address"),
            vatNo = o.s("vat_no"),
            crNo = o.s("cr_no"),
            paymentTerms = o.s("payment_terms"),
            notes = o.s("notes"),
            active = !o.has("active") || o.b("active"),
            orders = o.i("orders"),
            inOrder = o.b("in_order"),
        )
    }
}

// ===== ردود الموردين =====

data class ReplySummary(
    val order: Int,
    val supplier: String,
    val open: Boolean,
    val at: String,
    val count: Int,
    val rep: String,
    val via: String,
) {
    companion object {
        fun from(o: JSONObject) = ReplySummary(
            order = o.i("order"),
            supplier = o.s("supplier"),
            open = o.b("open"),
            at = o.s("at"),
            count = o.i("count"),
            rep = o.s("rep"),
            via = o.s("via"),
        )
    }
}

data class ReplyRow(
    val item: String,
    val name: String,
    val qty: String,
    val current: String,
    val reply: String,
    val replyQty: String,
    val note: String,
    val inOrder: Boolean,
) {
    companion object {
        fun from(o: JSONObject) = ReplyRow(
            item = o.s("item"),
            name = o.s("name"),
            qty = o.s("qty"),
            current = o.s("current"),
            reply = o.s("reply"),
            replyQty = o.s("reply_qty"),
            note = o.s("note"),
            inOrder = o.b("in_order"),
        )
    }
}

/** رابط طلب تسعيرة مورد معين، وما رد به. */
data class QuoteLink(
    val url: String,
    val pdf: String,
    val supplier: String,
    val order: Int,
    val expiresAt: String,
    val submittedAt: String,
    val appliedAt: String,
    val active: Boolean,
    val expired: Boolean,
    val pending: Boolean,
    val rejected: Boolean,
    val note: String,
    val count: Int,
    val rows: List<ReplyRow>,
) {
    companion object {
        fun from(o: JSONObject) = QuoteLink(
            url = o.s("url"),
            pdf = o.s("pdf"),
            supplier = o.s("supplier"),
            order = o.i("order"),
            expiresAt = o.s("expires_at"),
            submittedAt = o.s("submitted_at"),
            appliedAt = o.s("applied_at"),
            active = o.b("active"),
            expired = o.b("expired"),
            pending = o.b("pending"),
            rejected = o.b("rejected"),
            note = o.s("note"),
            count = o.i("count"),
            rows = o.arr("rows").mapObjects { ReplyRow.from(it) },
        )
    }
}

data class QuoteInfo(
    val link: QuoteLink?,
    val phone: String,
    val contact: String,
    val code: Int,
    val template: String,
    val company: String,
    val companyPhone: String,
    val all: Int,
) {
    companion object {
        fun from(o: JSONObject) = QuoteInfo(
            link = o.optJSONObject("link")?.let { QuoteLink.from(it) },
            phone = o.s("phone"),
            contact = o.s("contact"),
            code = o.i("code"),
            template = o.s("template"),
            company = o.s("company"),
            companyPhone = o.s("company_phone"),
            all = o.i("all"),
        )
    }
}

data class DirMatch(val code: Int, val name: String, val why: String, val inOrder: Boolean)

/** رد من الرابط العام (يكتب المورد اسمه بنفسه). */
data class OpenReply(
    val id: Int,
    val name: String,
    val phone: String,
    val note: String,
    val submittedAt: String,
    val pending: Boolean,
    val rejected: Boolean,
    val appliedSupplier: String,
    val rows: List<ReplyRow>,
    val matches: List<DirMatch>,
) {
    companion object {
        fun from(o: JSONObject) = OpenReply(
            id = o.i("id"),
            name = o.s("name"),
            phone = o.s("phone"),
            note = o.s("note"),
            submittedAt = o.s("submitted_at"),
            pending = o.b("pending"),
            rejected = o.b("rejected"),
            appliedSupplier = o.s("applied_supplier"),
            rows = o.arr("rows").mapObjects { ReplyRow.from(it) },
            matches = o.arr("matches").mapObjects { DirMatch(it.i("code"), it.s("name"), it.s("why"), it.b("in_order")) },
        )
    }
}

data class OpenLinkInfo(
    val url: String,
    val pdf: String,
    val order: Int,
    val count: Int,
    val expiresAt: String,
    val active: Boolean,
    val replies: List<OpenReply>,
    val template: String,
    val company: String,
    val companyPhone: String,
) {
    companion object {
        fun from(o: JSONObject): OpenLinkInfo {
            val link = o.optJSONObject("link")
            return OpenLinkInfo(
                url = link?.s("url") ?: "",
                pdf = link?.s("pdf") ?: "",
                order = link?.i("order") ?: 0,
                count = link?.i("count") ?: 0,
                expiresAt = link?.s("expires_at") ?: "",
                active = link?.b("active") ?: false,
                replies = o.arr("replies").mapObjects { OpenReply.from(it) },
                template = o.s("template"),
                company = o.s("company"),
                companyPhone = o.s("company_phone"),
            )
        }
    }
}

// ===== الرئيسية =====

data class RecentOrder(val number: Int, val at: String, val note: String, val items: Int,
                       val status: String, val tone: String, val current: Boolean, val totalCents: Long)

data class TopSupplier(val supplier: String, val won: Int, val valueCents: Long)

data class PriceRise(val item: String, val supplier: String, val order: Int, val pct: Double,
                     val old: String, val new: String)

data class Dashboard(
    val companyName: String,
    val spentCents: Long,
    val savedCents: Long,
    val orders: Int,
    val prevSpentCents: Long,
    val prevSavedCents: Long,
    val prevOrders: Int,
    val recent: List<RecentOrder>,
    val top: List<TopSupplier>,
    val rises: List<PriceRise>,
    val statuses: List<Pair<StatusDef, Int>>,
) {
    companion object {
        fun from(o: JSONObject): Dashboard {
            val prev = o.obj("prev")
            return Dashboard(
                companyName = o.obj("company").s("name"),
                spentCents = o.l("spent_cents"),
                savedCents = o.l("saved_cents"),
                orders = o.i("orders"),
                prevSpentCents = prev.l("spent_cents"),
                prevSavedCents = prev.l("saved_cents"),
                prevOrders = prev.i("orders"),
                recent = o.arr("recent").mapObjects {
                    RecentOrder(it.i("number"), it.s("at"), it.s("note"), it.i("items"), it.s("status"),
                        it.s("tone"), it.b("current"), it.l("total_cents"))
                },
                top = o.arr("top").mapObjects { TopSupplier(it.s("supplier"), it.i("won"), it.l("value_cents")) },
                rises = o.arr("rises").mapObjects {
                    PriceRise(it.s("item"), it.s("supplier"), it.i("order"), it.optDouble("pct", 0.0),
                        it.s("old"), it.s("new"))
                },
                statuses = o.arr("statuses").mapObjects {
                    Pair(StatusDef(it.s("key"), it.s("label"), it.s("tone")), it.i("count"))
                },
            )
        }
    }
}

data class Pulse(val repliesCount: Int, val repliesLast: String, val revision: Long, val order: Int, val hasOrder: Boolean) {
    companion object {
        fun from(o: JSONObject): Pulse {
            val r = o.obj("replies")
            return Pulse(r.i("count"), r.s("last"), o.l("revision"), o.i("order"), o.b("has_order"))
        }
    }
}
