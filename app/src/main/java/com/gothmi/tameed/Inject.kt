package com.gothmi.tameed

/**
 * سكربت يحقن في صفحات البرنامج داخل التطبيق: يوصل ما لا يقدر عليه WebView وحده إلى الجوال.
 * - الملفات التي تصنعها الصفحة (blob:) مثل النسخة الاحتياطية وتصدير بيانات الشركة: تحفظ في «التنزيلات».
 * - عرض ملف PDF اختير للاستيراد: يفتح في عارض PDF على الجوال.
 * - نسخ الروابط: إلى حافظة الجوال.
 * - لون شريط الحالة يتبع لون الصفحة (فاتح أو داكن).
 */
object Inject {
    const val BRIDGE = "TameedAndroid"

    val SCRIPT = """
(function () {
  if (window.__tameedApp) return;
  window.__tameedApp = true;
  var A = window.$BRIDGE;
  if (!A) return;
  var blobs = new Map();
  var makeUrl = URL.createObjectURL;
  URL.createObjectURL = function (o) {
    var u = makeUrl.call(URL, o);
    try { if (o instanceof Blob) blobs.set(u, o); } catch (e) {}
    return u;
  };
  function send(blob, name, open) {
    var r = new FileReader();
    r.onload = function () {
      var s = String(r.result || "");
      var i = s.indexOf(",");
      A.saveFile(s.slice(i + 1), name || "", blob.type || "", !!open);
    };
    r.onerror = function () { A.toast("تعذر حفظ الملف"); };
    r.readAsDataURL(blob);
  }
  var click = HTMLAnchorElement.prototype.click;
  HTMLAnchorElement.prototype.click = function () {
    var h = this.href || "";
    if (h.indexOf("blob:") === 0 && blobs.has(h)) {
      send(blobs.get(h), this.getAttribute("download") || "", false);
      return;
    }
    return click.apply(this, arguments);
  };
  document.addEventListener("click", function (e) {
    var a = e.target && e.target.closest ? e.target.closest('a[href^="blob:"]') : null;
    if (a && blobs.has(a.href)) {
      e.preventDefault();
      e.stopPropagation();
      send(blobs.get(a.href), a.getAttribute("download") || "", false);
    }
  }, true);
  var openWin = window.open;
  window.open = function (u) {
    if (typeof u === "string" && u.indexOf("blob:") === 0 && blobs.has(u)) {
      send(blobs.get(u), "", true);
      return null;
    }
    return openWin.apply(window, arguments);
  };
  try {
    if (navigator.clipboard) {
      navigator.clipboard.writeText = function (t) { A.copy(String(t)); return Promise.resolve(); };
    }
  } catch (e) {}
  function bars() {
    try {
      if (!document.body) return;
      var c = getComputedStyle(document.body).backgroundColor;
      A.bars(c || "");
    } catch (e) {}
  }
  function watch() {
    bars();
    try {
      new MutationObserver(bars).observe(document.documentElement, { attributes: true });
      if (document.body) new MutationObserver(bars).observe(document.body, { attributes: true, attributeFilter: ["class", "style"] });
    } catch (e) {}
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", watch);
  else watch();
  window.addEventListener("load", bars);
})();
"""

    /** زر الرجوع: يغلق أعلى نافذة أو قائمة مفتوحة في الصفحة إن وجدت (1)، وإلا (0) */
    const val BACK = """
(function () {
  var d = Array.prototype.slice.call(document.querySelectorAll("dialog[open]"));
  if (d.length) {
    var top = d[d.length - 1];
    var ev = new Event("cancel", { cancelable: true });
    if (top.dispatchEvent(ev)) top.close();
    return 1;
  }
  return 0;
})()
"""
}
