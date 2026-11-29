package com.gothmi.tameed.data

import org.json.JSONObject

/** كل نداءات الموقع التي يستعملها التطبيق، بأسماء واضحة. */
class Repo(val api: Api) {

    // ===== الدخول والجلسة =====

    suspend fun login(username: String, password: String, remember: Boolean) {
        api.clearSession()
        api.post("/login", json("username" to username, "password" to password, "remember" to remember))
    }

    suspend fun logout() {
        try { api.post("/logout") } catch (_: Exception) { }
        api.clearSession()
    }

    suspend fun me(): Me {
        val me = Me.from(api.get("/me"))
        api.companyHeader = me.companyId.ifEmpty { null }
        api.orderHeader = if (me.hasOrder) me.order.toString() else "0"
        return me
    }

    suspend fun pulse(): Pulse = Pulse.from(api.get("/pulse"))

    // ===== الرئيسية =====

    suspend fun dashboard(days: Int = 30): Dashboard = Dashboard.from(api.get("/dashboard?days=$days"))

    // ===== الطلبات =====

    suspend fun orders(): List<OrderSummary> = api.get("/orders").arr("orders").mapObjects { OrderSummary.from(it) }

    suspend fun openOrder(number: Int) { api.post("/order/open", json("number" to number)) }
    suspend fun newOrder() { api.post("/order/new") }
    suspend fun saveOrder() { api.post("/order/save") }
    suspend fun closeOrder() { api.post("/order/close") }
    suspend fun setOrderStatus(status: String) { api.post("/order/status", json("status" to status)) }
    suspend fun setOrderDescription(text: String) { api.post("/order/description", json("description" to text, "note" to text)) }

    // ===== شبكة الأسعار =====

    suspend fun grid(): Grid {
        val g = Grid.from(api.get("/grid"))
        api.orderHeader = if (g.hasOrder) g.order.toString() else "0"
        return g
    }

    /** يرجع الصف بعد التعديل كما يحسبه الخادم (الأرخص وغيره). */
    suspend fun setPrice(item: String, supplier: String, price: String, seen: String): GridRow? {
        val res = api.post("/price", json("item" to item, "supplier" to supplier, "price" to price, "seen" to seen))
        return res.optJSONObject("row")?.let { GridRow.from(it) }
    }

    suspend fun setQty(item: String, qty: String, name: String? = null) {
        val body = json("item" to item, "qty" to qty)
        if (name != null) body.put("name", name)
        api.post("/qty", body)
    }

    suspend fun deleteItems(items: List<String>) { api.post("/item/delete", json("items" to items)) }

    // ===== موردو الطلب =====

    suspend fun addSupplierToOrder(code: Int, name: String) {
        api.post("/supplier/add", json("code" to code, "name" to name))
    }

    suspend fun removeSupplierFromOrder(name: String) {
        api.post("/supplier/delete", json("names" to listOf(name)))
    }

    // ===== دليل الموردين =====

    suspend fun directory(): List<DirSupplier> = api.get("/directory").arr("suppliers").mapObjects { DirSupplier.from(it) }

    suspend fun directoryAdd(fields: Map<String, String>): Pair<Int, String> {
        val body = JSONObject()
        for ((k, v) in fields) body.put(k, v)
        val res = api.post("/directory/add", body)
        return Pair(res.i("code"), res.s("name"))
    }

    suspend fun directoryUpdate(old: DirSupplier, fields: Map<String, String>) {
        val body = JSONObject()
        body.put("code", old.code)
        body.put("expect_name", old.name)
        body.put("new_code", old.code)
        for ((k, v) in fields) body.put(k, v)
        api.post("/directory/update", body)
    }

    // ===== طلب التسعيرة والردود =====

    suspend fun quoteInfo(supplier: String): QuoteInfo = QuoteInfo.from(api.get("/quote-link?supplier=" + Api.enc(supplier)))

    suspend fun createQuoteLink(supplier: String, scope: String = "all", force: Boolean = false): QuoteLink? {
        val body = json("supplier" to supplier, "scope" to scope)
        if (force) body.put("force", true)
        return api.post("/quote-link", body).optJSONObject("link")?.let { QuoteLink.from(it) }
    }

    suspend fun applyQuoteReply(supplier: String, seen: String, pending: Boolean) {
        api.post("/quote-link/apply", json("supplier" to supplier, "seen" to seen, "pending" to pending))
    }

    suspend fun rejectQuoteReply(supplier: String, seen: String) {
        api.post("/quote-link/reject", json("supplier" to supplier, "seen" to seen))
    }

    suspend fun openLink(): OpenLinkInfo = OpenLinkInfo.from(api.get("/open-link"))

    suspend fun createOpenLink(): OpenLinkInfo {
        api.post("/open-link", json())
        return openLink()
    }

    suspend fun applyOpenReply(reply: OpenReply, code: Int, name: String) {
        api.post("/open-link/apply", json("reply_id" to reply.id, "code" to code, "name" to name,
            "seen" to reply.submittedAt, "pending" to reply.pending))
    }

    suspend fun rejectOpenReply(reply: OpenReply) {
        api.post("/open-link/reject", json("reply_id" to reply.id, "seen" to reply.submittedAt))
    }

    suspend fun replies(): List<ReplySummary> = api.get("/replies").arr("replies").mapObjects { ReplySummary.from(it) }
}
