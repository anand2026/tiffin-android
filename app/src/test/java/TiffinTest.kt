import dev.tiffin.app.*
import dev.tiffin.app.data.*
import dev.tiffin.app.domain.*
import dev.tiffin.app.ui.*
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder
import java.io.*
import java.util.*

class TiffinTest {
    @get:Rule val temp = TemporaryFolder()
    private val file get() = File(temp.root, "account")
    private val catalogue = JsonCatalogue { File("src/main/assets/kitchens.json").reader() }
    private val events = mutableListOf<Event>()
    private fun app(restored: Screen? = null, data: Catalogue = catalogue,
                    store: AccountStore = FileAccountStore(file),
                    dispatcher: CoroutineDispatcher = Dispatchers.Unconfined) =
        Presenter(CoroutineScope(Dispatchers.Unconfined), data, Membership(store),
            Analytics { event, _ -> events.add(event) }, dispatcher, restored != null,
            restored?.selected, restored?.offer, {}, { 42L })
    private val Presenter.ui get() = screens.value

    @Test fun bundledMenus() {
        val kitchens = catalogue.load()
        assertEquals(12, kitchens.size)
        assertTrue(kitchens.all { it.menu.size == 7 })
        assertTrue(kitchens.any { it.veg } && kitchens.any { !it.veg })
    }

    @Test fun freshStartsOnly() {
        val first = app()
        assertNull(first.ui.offer)
        assertEquals(1, app(first.ui).ui.account!!.launches)
        assertNull(app().ui.offer)
        val third = app()
        assertEquals(Trigger.THIRD_LAUNCH, third.ui.offer)
        val restored = app(third.ui)
        assertEquals(Trigger.THIRD_LAUNCH, restored.ui.offer)
        restored.back()
        assertNull(app(restored.ui).ui.offer)
        assertNull(app().ui.offer)
        assertEquals(1, events.count { it == Event.PAYWALL_SHOWN })
    }

    @Test fun navigationAndRestore() {
        val p = app()
        p.open("missing")
        assertNull(p.ui.detail)
        p.open("north-indian")
        p.subscribe()
        val q = app(p.ui)
        assertEquals(Trigger.SUBSCRIBE, q.ui.offer)
        q.back()
        assertEquals("north-indian", q.ui.detail!!.id)
        q.back()
        assertNull(q.ui.detail)
    }

    @Test fun paymentWinsOverStaleNavigationAndThirdLaunch() {
        val p = app()
        p.open("north-indian")
        p.subscribe()
        val stale = p.ui
        p.buy()
        p.buy()
        assertEquals(Event.values().toList(), events)
        val q = app(stale)
        q.subscribe()
        assertTrue(q.ui.paid)
        assertNull(q.ui.offer)
        repeat(4) {
            val next = app()
            assertNull(next.ui.offer)
            assertEquals(42L, next.ui.account!!.paidAt)
        }
    }

    @Test fun subscriptionAfterAutomaticDismissal() {
        app(); app()
        val p = app()
        p.back()
        p.open("kerala")
        p.subscribe()
        assertEquals(Trigger.SUBSCRIBE, p.ui.offer)
        p.buy()
        assertTrue(p.ui.paid)
        assertEquals("kerala", p.ui.detail!!.id)
    }

    @Test fun errorEmptyAndRecoveryDoNotCountExtraStarts() {
        var text = "{"
        val p = app(data = JsonCatalogue { text.reader() })
        assertTrue(p.ui.failed)
        text = "[]"
        p.retry()
        assertFalse(p.ui.failed || p.ui.loading)
        assertTrue(p.ui.kitchens.isEmpty())
        text = File("src/main/assets/kitchens.json").readText()
        p.retry()
        assertEquals(12, p.ui.kitchens.size)
        assertEquals(1, FileAccountStore(file).read().launches)
    }

    @Test fun duplicateKeysAndIncompleteWeeksRejected() {
        val row = """{"name":"N","id":"x","price":1,"veg":true,"rating":4,"cuisine":"C","menu":["a","b","c","d","e","f","g"]}"""
        for (bad in listOf("[$row,$row]", "[$row]".replace(",\"g\"", ""))) {
            assertThrows(IllegalArgumentException::class.java) { JsonCatalogue { bad.reader() }.load() }
        }
    }

    @Test fun failedPaymentCanRetry() {
        val disk = FileAccountStore(file)
        var fail = true
        val p = app(store = object : AccountStore by disk {
            override fun write(account: Account) {
                if (account.paid && fail) throw IOException()
                disk.write(account)
            }
        })
        p.open("kerala")
        p.subscribe()
        p.buy()
        assertTrue(p.ui.saveError && !p.ui.paid && !disk.read().paid)
        assertFalse(events.contains(Event.PURCHASE_SAVED))
        fail = false
        p.buy()
        assertTrue(p.ui.paid && !p.ui.saveError)
    }

    @Test fun corruptAccountNeverGrantsAccess() {
        file.writeText("launches=bad")
        val p = app()
        assertTrue(p.ui.failed && !p.ui.paid)
        assertEquals("launches=bad", file.readText())
    }

    @Test fun loadingAndDoubleTap() {
        val jobs = ArrayDeque<Runnable>()
        val p = app(dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) {
                jobs.add(block)
            }
        })
        assertTrue(p.ui.loading)
        while (jobs.isNotEmpty()) jobs.remove().run()
        p.open("kerala")
        p.subscribe()
        p.buy()
        p.buy()
        p.back()
        assertTrue(p.ui.saving)
        assertEquals(1, jobs.size)
        jobs.remove().run()
        assertTrue(p.ui.paid)
    }

    @Test fun dateRollsOverYearInIndia() {
        val time = java.time.Instant.parse("2026-12-31T17:45:00Z").toEpochMilli()
        assertTrue(renewal(time, TimeZone.getTimeZone("Asia/Kolkata"))
            .startsWith("Friday, 1 January 2027 at 11:15 PM"))
    }

    @Test fun springForwardStillChargesAfter24Hours() {
        val time = java.time.Instant.parse("2026-03-07T17:00:00Z").toEpochMilli()
        assertTrue(renewal(time, TimeZone.getTimeZone("America/New_York"))
            .startsWith("Sunday, 8 March 2026 at 1:00 PM"))
    }
}
