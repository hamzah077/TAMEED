package com.gothmi.tameed.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.gothmi.tameed.data.ApiException
import com.gothmi.tameed.data.Fmt
import com.gothmi.tameed.data.Repo

object Share {

    /** يفتح واتساب برسالة جاهزة (وإلى رقم المورد إن وجد). */
    fun whatsapp(ctx: Context, phone: String, text: String) {
        val num = Fmt.waNumber(phone)
        val url = "https://wa.me/" + num + "?text=" + Uri.encode(text)
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            shareText(ctx, text)
        }
    }

    /** مشاركة نص بأي تطبيق */
    fun shareText(ctx: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        ctx.startActivity(Intent.createChooser(send, "مشاركة").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun open(ctx: Context, url: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
        }
    }

    /**
     * رابط طلب تسعيرة المورد ورسالته: يستعمل الرابط الساري إن وجد، وإلا ينشئ رابطا جديدا.
     * يرجع (رقم الجوال، نص الرسالة).
     */
    suspend fun quoteMessage(repo: Repo, vm: MainViewModel, supplier: String, renew: Boolean = false): Pair<String, String> {
        var info = repo.quoteInfo(supplier)
        var link = info.link
        if (renew || link == null || !link.active || link.expired) {
            link = repo.createQuoteLink(supplier)
            info = repo.quoteInfo(supplier)
            link = info.link ?: link
        }
        val l = link ?: throw ApiException(400, "تعذر إنشاء رابط التسعير.")
        val me = vm.me
        val template = info.template.ifBlank { me?.waTemplates?.get("quote") ?: "" }.ifBlank { Fmt.QUOTE_TEMPLATE }
        val vars = mapOf(
            "هاتف_المنشأة" to info.companyPhone.ifBlank { me?.companyPhone ?: "" },
            "المورد" to l.supplier,
            "رقم_المورد" to (if (info.code > 0) info.code.toString() else ""),
            "المسؤول" to info.contact,
            "رقم_الطلب" to l.order.toString(),
            "عدد_الأصناف" to (if (l.count > 0) l.count else l.rows.size).toString(),
            "رابط_التسعير" to l.url,
            "رابط_طلب_الشراء" to l.pdf,
            "الصلاحية" to Fmt.date(l.expiresAt),
            "المنشأة" to info.company.ifBlank { me?.companyName ?: "" },
        )
        return Pair(info.phone, Fmt.fillTemplate(template, vars))
    }

    /** رسالة طلب التسعيرة العامة (يكتب المورد اسمه بنفسه). */
    suspend fun openMessage(repo: Repo, vm: MainViewModel): String {
        var info = repo.openLink()
        if (info.url.isEmpty() || !info.active) info = repo.createOpenLink()
        val me = vm.me
        val template = info.template.ifBlank { me?.waTemplates?.get("general") ?: "" }.ifBlank { Fmt.GENERAL_TEMPLATE }
        val vars = mapOf(
            "هاتف_المنشأة" to info.companyPhone.ifBlank { me?.companyPhone ?: "" },
            "رقم_الطلب" to info.order.toString(),
            "عدد_الأصناف" to info.count.toString(),
            "رابط_التسعير" to info.url,
            "رابط_طلب_الشراء" to info.pdf,
            "الصلاحية" to Fmt.date(info.expiresAt),
            "المنشأة" to info.company.ifBlank { me?.companyName ?: "" },
        )
        return Fmt.fillTemplate(template, vars)
    }
}
