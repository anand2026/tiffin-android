package dev.tiffin.app.ui

import dev.tiffin.app.*
import dev.tiffin.app.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class Screen(
    val kitchens: List<Kitchen> = emptyList(),
    val selected: String? = null,
    val offer: Trigger? = null,
    val account: Account? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
    val saving: Boolean = false,
    val saveError: Boolean = false
) {
    val detail get() = kitchens.find { it.id == selected }
    val paid get() = account?.paid == true
}

class Presenter(
    private val scope: CoroutineScope,
    private val catalogue: Catalogue,
    private val membership: Membership,
    private val analytics: Analytics,
    private val io: CoroutineDispatcher,
    private val restored: Boolean,
    selected: String?,
    offer: Trigger?,
    private val checkpoint: (Screen) -> Unit,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val state = MutableStateFlow(Screen(selected = selected, offer = offer))
    val screens = state.asStateFlow()
    private val current get() = state.value

    init { load() }

    private fun show(next: Screen) {
        state.value = next
        if (next.account != null) checkpoint(next)
    }

    fun retry() {
        if (!current.loading && !current.saving) load()
    }

    private fun load() {
        show(current.copy(loading = true, failed = false))
        scope.launch {
            try {
                if (current.account == null) {
                    val start = withContext(io) { membership.start(restored, current.offer) }
                    show(current.copy(account = start.account, offer = start.offer))
                    if (!restored && start.offer != null)
                        analytics.track(Event.PAYWALL_SHOWN, start.offer.name)
                }
                val rows = withContext(io) { catalogue.load() }
                show(current.copy(kitchens = rows, loading = false,
                    selected = current.selected?.takeIf { id -> rows.any { it.id == id } }))
                analytics.track(Event.CATALOGUE_RESULT, if (rows.isEmpty()) "empty" else "ready")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                show(current.copy(loading = false, failed = true))
                analytics.track(Event.CATALOGUE_RESULT, "error")
            }
        }
    }

    fun open(id: String) {
        if (current.offer != null || current.kitchens.none { it.id == id }) return
        show(current.copy(selected = id))
        analytics.track(Event.KITCHEN_OPENED, id)
    }

    fun subscribe() {
        if (current.paid || current.offer != null || current.detail == null) return
        show(current.copy(offer = Trigger.SUBSCRIBE))
        analytics.track(Event.PAYWALL_SHOWN, Trigger.SUBSCRIBE.name)
    }

    fun back() {
        if (current.saving) return
        show(if (current.offer != null) current.copy(offer = null, saveError = false)
            else current.copy(selected = null))
    }

    fun buy() {
        if (current.offer == null || current.saving || current.paid || current.account == null) return
        show(current.copy(saving = true, saveError = false))
        scope.launch {
            try {
                val account = withContext(io) { membership.purchase(clock()) }
                show(current.copy(account = account, offer = null, saving = false))
                analytics.track(Event.PURCHASE_SAVED, "trial")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                show(current.copy(saving = false, saveError = true))
            }
        }
    }
}
