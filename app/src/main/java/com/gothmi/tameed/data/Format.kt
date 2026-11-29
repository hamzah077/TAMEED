package com.gothmi.tameed.data

import java.util.Locale

object Fmt {
    /** 1234567 هللة ← "12,345.67" */
    fun cents(c: Long?): String {
        if (c == null) return ""
        val neg = c < 0
        val a = Math.abs(c)
        val whole = a / 100
        val frac = a % 100
        val s = String.format(Locale.US, "%,d.%02d", whole, frac)
        return if (neg) "-$s" else s
    }

    /** نص سعر من الخادم "1298.77" ← "1,298.77" */
    fun money(text: String): String {
        val t = text.trim()
        if (t.isEmpty()) return ""
        val d = t.replace(",", "").toDoubleOrNull() ?: return t
        return cents(Math.round(d * 100))
    }

    /** المبلغ مختصرا للبطاقات: 173861.63 ← "173.9 ألف" */
    fun short(c: Long): String {
        val v = c / 100.0
        return when {
            Math.abs(v) >= 1_000_000 -> String.format(Locale.US, "%.1f مليون", v / 1_000_000)
            Math.abs(v) >= 10_000 -> String.format(Locale.US, "%.1f ألف", v / 1_000)
            else -> cents(c)
        }
    }

    fun date(at: String): String = at.trim().take(10)
    fun dateTime(at: String): String = at.trim().take(16)

    fun qty(q: String): String {
        val d = q.toDoubleOrNull() ?: return q
        return if (d == Math.floor(d)) d.toLong().toString() else q
    }

    /** نسبة التغير عن الفترة السابقة، أو null إن لم تكن سابقة */
    fun change(now: Long, before: Long): Int? {
        if (before <= 0L) return null
        return Math.round((now - before) * 100.0 / before).toInt()
    }

    private fun digits(s: String): String {
        val sb = StringBuilder()
        for (ch in s) {
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
                in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
            }
        }
        return sb.toString()
    }

    /** رقم واتساب كما في البرنامج: 05xxxxxxxx أو 5xxxxxxxx أو +9665… */
    fun waNumber(phone: String): String {
        var d = digits(phone)
        if (d.startsWith("00")) d = d.substring(2)
        if (d.length == 10 && d.startsWith("05")) d = "966" + d.substring(1)
        else if (d.length == 9 && d.startsWith("5")) d = "966$d"
        return if (d.length >= 11) d else ""
    }

    /** تعبئة قالب رسالة الواتساب: {المورد} ... وسطر فيه متغير فارغ يحذف (كما في البرنامج). */
    fun fillTemplate(template: String, vars: Map<String, String>): String {
        val out = mutableListOf<String>()
        val rx = Regex("\\{([^{}\\n]+)\\}")
        for (line in template.replace("\r\n", "\n").replace('\r', '\n').split("\n")) {
            var empty = false
            val text = rx.replace(line) { m ->
                val key = m.groupValues[1].trim()
                if (!vars.containsKey(key)) {
                    m.value
                } else {
                    val v = (vars[key] ?: "").trim()
                    if (v.isEmpty()) empty = true
                    v
                }
            }
            if (empty) continue
            if (text.isBlank() && (out.isEmpty() || out.last().isBlank())) continue
            out.add(text.trimEnd())
        }
        while (out.isNotEmpty() && out.last().isBlank()) out.removeAt(out.size - 1)
        return out.joinToString("\n")
    }

    const val QUOTE_TEMPLATE = "السلام عليكم ورحمة الله وبركاته،\n\nالسادة / *{المورد}* المحترمين\nعناية: {المسؤول}\n\nنرجو التكرم بتزويدنا بعرض سعر للطلب رقم *{رقم_الطلب}*\nعدد الأصناف المطلوبة: *{عدد_الأصناف}*\n\nلإدخال الأسعار مباشرة، تفضلوا بفتح الرابط:\n{رابط_التسعير}\n\nلتحميل طلب الشراء (PDF):\n{رابط_طلب_الشراء}\n\nالرابط صالح حتى: *{الصلاحية}*\n\nشاكرين لكم حسن تعاونكم،\n*{المنشأة}*"
    const val GENERAL_TEMPLATE = "السلام عليكم ورحمة الله وبركاته،\n\nنرجو التكرم بتزويدنا بعرض سعر للطلب رقم *{رقم_الطلب}*\nعدد الأصناف المطلوبة: *{عدد_الأصناف}*\n\nلإدخال أسعاركم مباشرة (اكتبوا اسم المؤسسة في أعلى الصفحة):\n{رابط_التسعير}\n\nلتحميل طلب الشراء (PDF):\n{رابط_طلب_الشراء}\n\nالرابط صالح حتى: *{الصلاحية}*\n\nشاكرين لكم حسن تعاونكم،\n*{المنشأة}*"
}
