# Tiffin

## What I cut and why

I cut delivery-slot booking, ordering and location lookup. The three-screen flow works with a fixed Bengaluru catalogue, and there is no fulfilment service to reserve a slot. I used drawn illustrations to keep the app offline. The trial is a local simulation with no card collection, renewal job or real charge.

## Build and run

Use JDK 17, Android SDK platform 35, Build Tools 35.0.0 and a device or emulator on API 24 or later. Open the folder containing settings.gradle in Android Studio. Set ANDROID_HOME to your SDK or let Studio create local.properties. The first Gradle sync needs Google Maven, Maven Central and the Gradle distribution. On macOS or Linux run the following from this folder. On Windows use gradlew.bat.

```sh
chmod +x gradlew
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:installDebug
adb shell am start -n dev.tiffin.app/.MainActivity
adb logcat -s Tiffin
```

The debug APK goes to `app/build/outputs/apk/debug/app-debug.apk`. See [TESTING.md](TESTING.md) for verification status and device checks.

## Behaviour and assumptions

- A fresh task counts once. Rotation, restoring a saved task and resuming from Home keep the existing launch. A fresh start after force-stop counts again. The third start prompts once. Dismissal returns to browsing. Each unpaid Subscribe tap opens the same offer.
- To reconcile menu discovery with paid access, everyone sees Monday’s meal and the weekly layout. Plus unlocks all seven meals across kitchens. A successful trial hides Subscribe and suppresses any saved offer. Clearing app data resets this device-only simulation.
- The date uses the device clock and time zone, formatted to the minute. The calculation adds exactly 86,400,000 milliseconds, including across daylight-saving changes. The display refreshes at minute boundaries.

## Architecture

The single app module uses Kotlin and Compose Foundation. The domain defines Kitchen, Catalogue, AccountStore, Membership and the renewal rule without Android dependencies. The data layer parses and validates the asset on an IO dispatcher. It syncs account changes to a sibling file and renames it before reporting success. The presentation layer exposes immutable Screen values through StateFlow. KitchenViewModel supplies dependencies, retains the presenter and saves the selected ID and offer trigger in SavedStateHandle. On recreation, persisted membership takes precedence over stale navigation.

The four Logcat events in analytics.kt measure catalogue health (ready, empty or error), interest in a kitchen (ID), paywall exposure (third launch or Subscribe), and a trial successfully written to disk. They help distinguish discovery, intent and completion without logging user details.

## Task 2 · Review and correction

1. Each recomposition creates a new empty list. The previous results disappear, and using that mutable list as the effect key can also restart the request.
2. Mutating a plain list does not notify Compose, so even a successful fetch can leave users looking at an empty page.
3. Blocking URL reads run on the main dispatcher and failures escape the effect. The screen can freeze or crash on a slow or missing connection.
4. A live credential in the APK and query string can be extracted or logged, letting others run up the account bill. Revoke it, audit usage and keep replacement credentials server-side.

The corrected pattern below uses the app’s injected local catalogue. For a network version the repository would call an authenticated service that owns the secret. The ViewModel starts loading once and exposes retry through its presenter. The list receives observable immutable data and stable keys.

```kotlin
@Composable
fun KitchenList(vm: KitchenViewModel) {
    val actions = vm.presenter
    val screen by actions.screens.collectAsStateWithLifecycle()
    when {
        screen.loading -> BasicText("Loading…")
        screen.failed -> BasicText("Couldn’t load. Retry",
            Modifier.clickable { actions.retry() })
        screen.kitchens.isEmpty() -> BasicText("No kitchens nearby")
        else -> LazyColumn {
            items(screen.kitchens, key = { it.id }) { kitchen ->
                BasicText(kitchen.name, Modifier.clickable { actions.open(kitchen.id) })
            }
        }
    }
}
```

The full implementation in Presenter.kt wraps `withContext(io) { catalogue.load() }` in error handling, propagates cancellation and publishes a new screen value. Screens.kt renders the rows inline.

## Task 3 · Release note

**Before publishing** I’d try a small API 24 emulator, a mid-range Samsung on Android 13 and a Pixel on Android 15. I’d browse offline, rotate on every screen, try large text and TalkBack, then background and kill the process. I’d check that launch three prompts once, dismissal returns to the right screen, and both amounts and tomorrow’s date remain visible near midnight. I’d double-tap purchase, force-stop immediately after success and verify the full menu on reopening. I’d also test a failed disk write. This demo must stay on a test track until billing is real.

**Biggest risk** A paying customer could see the trial again after restart. Before rollout I’d run a synthetic purchase and cold restart on each release and alert if the offer returns. With real billing I’d monitor paywall impressions for verified active subscribers and page on any confirmed case. Local Logcat alone cannot detect production incidents.

**11 pm rollback** Halt the staged rollout, preserve entitlement records and compare the failing version against the last good build. Ship the last good code with a higher version code after rerunning purchase and restart checks. Halting rollout leaves already updated users on the affected version.

**Next three changes** First add verified Play Billing with restore and cancellation. Then add remote monitoring for entitlement failures. Third, connect delivery slots to actual kitchen capacity.

## Task 4 · AI use

I used OpenAI Codex for approximately 100% of the implementation and tests, as well as the build configuration and documentation. My most useful prompt was the one that put architecture and verification in the same request.

> now make this assingme as given requirements and use clean architeture and after making this test all things by yourself

The first version chose illustration colours by list position on the browse screen and by ID length on the detail screen. Comparing rendered screens exposed the mismatch for Meera’s Rasoi. The fix passes the same catalogue position to both illustrations. The tap-through check was rerun after the change.

**What I wrote by hand** I wrote the brief for Codex, including the decision to use clean architecture and the request to test the result. I didn’t hand-code a feature. In hindsight, I’d write the two price sentences myself next time. Checking the exact amounts and the 24-hour wording takes about as long as writing them. I’d still automate the date calculation tests, especially the year boundary and daylight-saving cases.
