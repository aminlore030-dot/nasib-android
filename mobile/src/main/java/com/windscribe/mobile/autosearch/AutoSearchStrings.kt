package com.windscribe.mobile.autosearch

/** Persian copy for the auto-search button; this fork ships Persian only for this feature. */
object AutoSearchStrings {
    const val BUTTON_IDLE = "اتصال خودکار"
    const val BUTTON_SEARCHING = "در حال جستجو… لغو"
    const val BUTTON_CONNECTED = "متصل ✓ قطع"
    const val HERO_IDLE = "اتصال خودکار"
    const val HERO_IDLE_SUB = "برای اتصال لمس کنید"
    const val HERO_SEARCHING = "در حال جستجو…"
    const val HERO_SEARCHING_SUB = "لغو"
    const val HERO_CONNECTED = "متصل ✓"
    const val HERO_CONNECTED_SUB = "برای قطع لمس کنید"
    const val STATUS_IDLE = "برای پیدا کردن سروری که سایت‌ها را باز می‌کند بزنید"
    const val PREPARING = "در حال آماده‌سازی…"
    const val NOT_CONNECTED_NEXT = "وصل نشد، سرور بعدی…"
    const val SITES_FAILED_NEXT = "سایت‌ها باز نشد، سرور بعدی…"
    const val NOTHING_WORKED = "هیچ سروری سایت‌ها را باز نکرد. دوباره امتحان کنید."
    const val NO_LOCATIONS = "سروری برای امتحان پیدا نشد. فهرست سرورها را به‌روز کنید."
    const val ACCOUNT_BLOCKED = "حساب شما اجازه اتصال ندارد."
    const val ERROR = "خطا در جستجوی خودکار"
    const val BUSY = "لطفاً صبر کنید…"
    const val CONNECTED_MANUAL = "متصل هستید. برای قطع اتصال بزنید."
    const val CREDIT = "ساخته امین پارسا — بر پایه Windscribe (GPL-2.0)"

    fun trying(
        location: String,
        index: Int,
        total: Int,
    ) = "در حال امتحان: $location ($index از $total)"

    fun checking(location: String) = "بررسی دسترسی به سایت‌ها از $location…"

    fun connected(location: String) = "وصل شد: $location"
}
