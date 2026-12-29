package dev.tiffin.app.domain

import java.text.SimpleDateFormat
import java.util.*

data class Kitchen(
    val id: String, val name: String, val cuisine: String, val price: Int,
    val veg: Boolean, val rating: Double, val menu: List<String>
)

fun interface Catalogue { fun load(): List<Kitchen> }

data class Account(val launches: Int = 0, val paidAt: Long? = null) {
    val paid get() = paidAt != null
}

interface AccountStore {
    fun read(): Account
    fun write(account: Account)
}

enum class Trigger { THIRD_LAUNCH, SUBSCRIBE }
data class Start(val account: Account, val offer: Trigger?)

// Calls are serialized by the owner. A restored task continues the same launch.
class Membership(private val store: AccountStore) {
    fun start(restored: Boolean, pending: Trigger?): Start {
        val old = store.read()
        val current = if (restored) old else old.copy(launches = old.launches + 1).also(store::write)
        val trigger = when {
            current.paid -> null
            restored -> pending
            current.launches == 3 -> Trigger.THIRD_LAUNCH
            else -> null
        }
        return Start(current, trigger)
    }

    fun purchase(now: Long): Account {
        val old = store.read()
        if (old.paid) return old
        return old.copy(paidAt = now).also(store::write)
    }
}

fun renewal(now: Long, zone: TimeZone = TimeZone.getDefault()): String =
    SimpleDateFormat("EEEE, d MMMM yyyy 'at' h:mm a z", Locale.ENGLISH).apply {
        timeZone = zone
    }.format(Date(now + 86_400_000L))
