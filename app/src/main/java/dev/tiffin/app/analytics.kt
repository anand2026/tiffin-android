package dev.tiffin.app

import android.util.Log

enum class Event { CATALOGUE_RESULT, KITCHEN_OPENED, PAYWALL_SHOWN, PURCHASE_SAVED }

fun interface Analytics {
    fun track(event: Event, value: String)
}

object LogcatAnalytics : Analytics {
    override fun track(event: Event, value: String) {
        Log.i("Tiffin", "${event.name} value=$value")
    }
}
