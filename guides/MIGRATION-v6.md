# Migrating from lib-aeapps 5.x to 6.0

> **In progress.** 6.0 (Nannyberry) is still being built on the `nannyberry` branch. This guide
> grows with each change; the full version, with API before/after for every module, is tracked in
> [#72](https://github.com/midhunhk/lib-aeapps/issues/72). See
> [RELEASE-PLAN-v6.md](RELEASE-PLAN-v6.md) for the whole plan.

## 1. Artifacts

6.0 renames four artifacts and splits `core` in two. The group stays
`com.github.midhunhk.lib-aeapps`; only the artifact ID changes.

| 5.x artifact | 6.0 artifact | What changed |
|---|---|---|
| `core` | `models` | `ContactInfo`, `PhoneNumber` (was `PhoneNumberInfo`), now immutable Kotlin data classes; `MessageInfo` is removed. No AndroidX UI or Google Play dependencies |
| `core` | `ui` | `EmptyRecyclerView`, `RoundedImageView`, `ToolBarBaseActivity`, and the shared drawables, colours, dimensions and animators |
| `core` (in-app review) | `review` | `AppReview`, `AppReviewImpl` |
| `utilities` | `utilities` | Same artifact; some helpers replaced (see the changelog) |
| `contacts-api` | `contacts` | Renamed |
| `multi-contact` | `contacts-picker` | Renamed |
| `runtime-permissions` | `permissions` | Renamed |
| `billing-client` | `billing` | Renamed |
| `sms-api` | — | Removed (decision D10): no app uses it, and Google Play restricts `READ_SMS`. v5.1.0 stays on JitPack; copy what you need into your app if you read SMS |
| `mocks` | `testing` | Replaced; add `testing` with `testImplementation` only |
| `database-helpers` | — | Removed; use Room |
| `aeapps` | `aeapps` | Same umbrella; now brings in the 6.0 artifacts above, except `testing` |

Modules bring in what they depend on: `contacts` adds `models`, and `contacts-picker` adds
`models` and `ui`. If your app used `core` for the models only, depend on `models`; if it used the
views or resources, add `ui`.

```kotlin
// 5.x
implementation("com.github.midhunhk.lib-aeapps:core:v5.1.0")
implementation("com.github.midhunhk.lib-aeapps:contacts-api:v5.1.0")

// 6.0
implementation("com.github.midhunhk.lib-aeapps:models:<6.0 version>")
implementation("com.github.midhunhk.lib-aeapps:ui:<6.0 version>")      // only if you use the views or resources
implementation("com.github.midhunhk.lib-aeapps:contacts:<6.0 version>")
```

## 2. Resource `R` classes

The namespaces follow the new artifact names, so code that refers to a library's `R` class
directly needs a new import. Java and Kotlin packages of the classes themselves are unchanged.

| 5.x `R` class | 6.0 `R` class |
|---|---|
| `com.ae.apps.lib.core.R` | `com.ae.apps.lib.ui.R` |
| `com.ae.apps.lib.contacts_api.R` | `com.ae.apps.lib.contacts.R` |
| `com.ae.apps.lib.multi_contact.R` | `com.ae.apps.lib.contacts_picker.R` |
| `com.ae.apps.lib.runtime_permissions.R` | `com.ae.apps.lib.permissions.R` |
| `com.ae.apps.lib.billing_client.R` | `com.ae.apps.lib.billing.R` |

For example, Random Contact's `com.ae.apps.lib.core.R.drawable.profile_icon_3` becomes
`com.ae.apps.lib.ui.R.drawable.profile_icon_3`. Resources referenced from XML
(`@drawable/profile_icon_3`) need no change.

## 3. API changes so far

Listed in [VersionHistory.md](../VersionHistory.md) under 6.0.0, with the issue for each. The ones
that need code changes in apps:

- `utilities`: `CommonUtils.launchWebPage` and `IntentUtils.getUriIntent` → `openWebPage` (#65);
  `MobileNetworkUtils` and `ContactUtils.showContactInAddressBook` / `openWhatsAppContact` →
  `dialNumber`, `callNumber`, `textNumber`, `showContact(Long)`, `openContactData(Long)` (#66);
  the rest of the helpers → Kotlin functions (#61, section 4)
- `models`: immutable data classes (#61, section 4)
- `review`: `AppReviewImpl(threshold)` instead of subclassing (#67)
- `mocks` → `testing` builders (#59)
- `contacts`: `ContactsApiGateway` → `ContactsRepository` (#62, section 6)
- `permissions`: base classes and `RuntimePermissionChecker` → `PermissionRequester` (#63, section 7)
- `contacts-picker`: `MultiContactBaseActivity` → the `PickContacts` contract; `ui`:
  `ToolBarBaseActivity` removed (#64, section 8)
- `billing`: `BillingClientHandler` → `AeBillingClient` with `purchaseResults` (#71, section 9)

## 4. Models and utilities in Kotlin (#61)

### Models

`ContactInfo` and `PhoneNumber` are immutable data classes. Build them with their constructors
and add details with `copy`; there are no setters.

| 5.x | 6.0 |
|---|---|
| `new ContactInfo()` then `setId`, `setName`, `setHasPhoneNumber` | `ContactInfo(id, name, hasPhoneNumber)`; `id` cannot be null |
| `getPhoneNumbersList()` / `setPhoneNumbersList(list)` | `phoneNumbers` (`getPhoneNumbers()`), `null` until read; `copy(phoneNumbers = list)` |
| `getPicture()` / `setPicture(bitmap)` | `photoUri` and `photoThumbnailUri` (`content://` links, `null` when there is no photo); see section 5 |
| `hasPhoneNumber()` | `hasPhoneNumber` (still `hasPhoneNumber()` from Java) |
| `PhoneNumberInfo` | `PhoneNumber` |
| `getPhoneNumber()`, `getPhoneType()`, `getUnformattedPhoneNumber()` | `number`, `type`, `unformattedNumber` (digits only) |
| `getLastTimeContacted()` | Removed; the library never set it |
| `MessageInfo` | Removed with `sms-api` |
| `equals` compares identity | `equals` compares values |

### Utilities

Each file of functions has a class name for Java callers, shown before the dot. In Kotlin, call
them as extension functions, for example `context.showInfoDialog(title, message)`.

| 5.x | 6.0 |
|---|---|
| `CommonUtils.isFirstInstall(context)` | `Packages.isFirstInstall(context)` / `context.isFirstInstall()` |
| `CommonUtils.isPackageInstalled(name, context)` | `Packages.isPackageInstalled(context, name)` / `context.isPackageInstalled(name)` |
| `ContactUtils.cleanupPhoneNumber(number)` | `PhoneNumbers.normalizePhoneNumber(number)` / `number.normalizePhoneNumber()` |
| `ContactUtils.checkIfPhoneNumberExists(list, number)` | `PhoneNumbers.containsPhoneNumber(list, number)` / `list.containsPhoneNumber(number)` |
| `ContactUtils.sendWhatsAppMethod(context, number)` | `ContactActions.openWhatsAppChat(context, number)`; returns a `ContactActionResult`, shows no toast, and needs `READ_CONTACTS` |
| `CommonUtils.formatTimeStamp(String, pattern)` | `TextFormatting.formatTimestamp(Long, pattern)` |
| `CommonUtils.truncateString(text)` | `TextFormatting.truncate(text)` / `text.truncate()` |
| `CommonUtils.createAnimation(context, res, offset)` | `Views.loadAnimation(context, res, offset)` |
| `CommonUtils.createParentLayout(context)` | `Views.createCenteredFrameLayout(context)` |
| `DialogUtils.showMaterialInfoDialog(context, title, message, button)` | `Dialogs.showInfoDialog(context, title, message, button)` |
| `DialogUtils.showWithMessageAndOkButton(…)` | `Dialogs.showInfoDialog(…)` (AppCompat dialog) |
| `DialogUtils.showCustomViewDialog(context, inflater, view, title)` | `Dialogs.showCustomViewDialog(context, view, title)` |
| `new EmailIntentBuilder().to(…).subject(…).body(…).get()` | `Intents.emailIntent(to, subject, body)` |
| `IntentUtils.getShareIntent(context, textRes, titleRes, subjectRes)` | `Intents.shareTextIntent(text, subject, title)`; pass strings |
| `ValueComparator` | Unchanged; in Kotlin, `map.keys.sortedByDescending { map[it] }` |

## 5. Contact photos as links (#68)

`ContactInfo` no longer carries a decoded `Bitmap`. It has `photoUri` (the full photo) and
`photoThumbnailUri` (a small version, for lists): `content://` links read with the contact, so
every contact from the gateway has them, without asking. Load the photo only when you show it,
and keep your own placeholder for contacts without one.

| 5.x | 6.0 |
|---|---|
| `ContactInfoOptions.Builder().includeContactPicture(true)` | Remove; the links are always there |
| `.defaultContactPicture(R.drawable.placeholder)` | Remove; show the placeholder yourself when `photoUri` is `null` |
| `imageView.setImageBitmap(contact.getPicture())` | `imageView.setImageURI(contact.getPhotoUri())`, or your image loader |
| `PictureCache`, `DefaultPictureCache` | Removed |

```kotlin
val photo = contact.photoUri
if (photo != null) imageView.setImageURI(photo) else imageView.setImageResource(R.drawable.placeholder)
```

`setImageURI` decodes on the main thread. That is fine for one photo; in a list, use
`photoThumbnailUri` with an image loader such as Coil or Glide. Reading the links needs the
`READ_CONTACTS` permission, which your app already holds to read contacts.

## 6. Contacts repository (#62)

`ContactsApiGateway` is replaced by `ContactsRepository`. There is no `initialize` step: every
call queries the address book, so results are always current and the "not initialized" crash
cannot happen. Functions are `suspend` and run on the IO dispatcher, so call them from a
coroutine (`lifecycleScope`, `viewModelScope`). Without `READ_CONTACTS` they throw
`SecurityException` instead of returning nothing. `contacts` now depends on
`kotlinx-coroutines-core`.

| 5.x | 6.0 |
|---|---|
| `ContactsApiGatewayImpl.Builder(context).build()` | `ContactsRepository(context)`; one instance can be shared |
| `initialize(options)`, `initializeAsync(options, consumer)`, `ContactsDataConsumer` | Removed; call the functions below directly |
| `ContactInfoFilterOptions.of(true)` | `withPhoneNumbersOnly = true` |
| `getAllContacts()` | `getContacts()` |
| `getReadContactsCount()` | `getContacts().size` |
| Re-reading after the user edits contacts | `observeContacts()`, a `Flow` that emits again when the address book changes |
| `getRandomContact()` | `getRandomContact()`; picks from contacts with a phone number by default and takes a `Random` |
| `getContactInfo(id)`, `getContactInfo(id, options)` | `getContact(id)`, always with phone numbers; `null` if the contact was deleted |
| `ContactInfoOptions.filterDuplicatePhoneNumbers(true)` | Always on: numbers with the same digits are returned once |
| `getContactIdFromAddress(number)` | `findContactIdByPhoneNumber(number)` |
| `getContactIdFromRawContact(id)` (returned `"0"` when not found) | `findContactIdByRawContactId(id)` (returns `null`) |
| `ContactsApiGatewayFactory`, `ContactsApiConstants`, `ContactsApiUtils` | Removed (the constants are internal) |

```kotlin
private val contacts = ContactsRepository(context)

lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        contacts.observeContacts(withPhoneNumbersOnly = true).collect { adapter.submitList(it) }
    }
}

lifecycleScope.launch {
    contacts.getRandomContact()?.let(::show)
}
```

Lists carry no phone numbers (`phoneNumbers` is `null`), which keeps large address books fast;
`getContact`, `getRandomContact` and `getPhoneNumbers` load them.

In tests, use `FakeContactsRepository` from `testing`: set `contacts` to change the address book
and `error` to act out a missing permission.

### Labels (#40)

New in 6.0, with no 5.x equivalent: the repository reads Google Contacts labels, which are
contact groups on the device. They need only `READ_CONTACTS`.

```kotlin
val labels = contacts.getLabels()          // title, accountName, memberCount
val friends = contacts.getContactsInLabel(labels.first().id)
val pick = contacts.getRandomContact(labelId = labels.first().id)
```

System groups ("My Contacts", "Starred in Android") and deleted labels are left out. A label with
the same title in two accounts is two labels; show `accountName` to tell them apart.
`ContactInfo.labelIds` is filled by `getContact` and `getRandomContact`, and is `null` in lists.

### Storing contacts for later (#83)

A contact's `id` changes when the provider merges or splits contacts, for example after a sync,
so a saved id can point at the wrong person or no one. Save `ContactInfo.lookupKey` with the id
and find the contact again with `getContactByLookupKey`:

```kotlin
val contact = contacts.getContactByLookupKey(saved.lookupKey, contactIdHint = saved.id)
if (contact == null) {
    // Deleted: drop it from your list
} else if (contact.id != saved.id) {
    // Merged or split: save the new id (and lookup key)
}
```

## 7. Permissions (#63)

The base classes are replaced by `PermissionRequester`, which works from any `ComponentActivity`
or `Fragment` without inheritance and uses the Activity Result API. Create it as a property (or in
`onCreate`), because Activity Result launchers must exist before the screen starts.
`permissions` no longer brings in AppCompat.

| 5.x | 6.0 |
|---|---|
| `extends AbstractPermissionsAwareActivity`, `PermissionCheckingActivity` or `PermissionCheckingFragment` | Your own base class, plus a `permissionRequester(...)` property |
| `PermissionsAwareComponent.requiredPermissions()` | The arguments of `permissionRequester(...)` |
| `RuntimePermissionChecker.checkPermissions()` | `requester.isGranted()`, or `requester.request()`, which reports `Granted` at once when nothing is missing |
| `requestPermissions(...)` and `onRequestPermissionsResult(...)` | `requester.request()`; the result arrives in the callback |
| `onPermissionsGranted()` / `onPermissionsDenied()` | `PermissionResult.Granted` / `PermissionResult.Denied` |
| — | `Denied.permanentlyDenied` and `canAskAgain`, with `openAppSettings()` to let the user grant them there |
| — | `request(onRationale = ...)` to explain before asking again |

```kotlin
private val contactsPermission = permissionRequester(Manifest.permission.READ_CONTACTS) { result ->
    when (result) {
        PermissionResult.Granted -> showContacts()
        is PermissionResult.Denied -> showPermissionNeeded(openSettings = !result.canAskAgain)
    }
}

button.setOnClickListener {
    contactsPermission.request(onRationale = { proceed -> explainThen(proceed) })
}
```

From Java: `PermissionRequesters.permissionRequester(this, new String[]{...}, result -> {...})`.


## 8. Contact picker (#64)

The picker is no longer a base Activity that each app subclasses and declares. The library ships
the screen, reads the contacts itself with `ContactsRepository`, and is launched with the
`PickContacts` Activity Result contract, which returns the selected ids as a list.

| 5.x | 6.0 |
|---|---|
| `class MyPicker extends MultiContactBaseActivity`, declared in the app's manifest | Nothing to write or declare; the library's manifest declares the screen |
| `contactsList()` | The picker reads the contacts; `PickContactsRequest(withPhoneNumbersOnly = …)` chooses which |
| `getLayoutResourceId()` | The library's layout; give it your look by redefining the `Theme.AeApps.ContactPicker` style (it must have no action bar) |
| `startActivityForResult` with `PRESELECTED_CONTACT_IDS`, a comma-joined string | `launch(PickContactsRequest(preselectedContactIds = ids))` |
| `RESULT_CONTACT_IDS`, a comma-joined string, read in `onActivityResult` | A `List<String>` in the callback; empty when the user goes back |
| `MultiContactPickerConstants` | Internal |
| `ContactPickerFragment` (single contact through `ACTION_PICK`) | `ActivityResultContracts.PickContact` from AndroidX |

```kotlin
private val pickContacts = registerForActivityResult(PickContacts()) { ids ->
    if (ids.isNotEmpty()) saveGroup(ids)
}

pickContacts.launch(PickContactsRequest(preselectedContactIds = group.memberIds))
```

The app must hold `READ_CONTACTS` before launching; without it the picker closes with an empty
result. Selections survive rotation and process death, the screen is drawn edge-to-edge with the
toolbar and button kept clear of the system bars, and back clears a search before it closes the
picker, through `OnBackPressedDispatcher` so predictive back works.

To match your app, add to your themes:

```xml
<style name="Theme.AeApps.ContactPicker" parent="Theme.Material3.DayNight.NoActionBar" />
```

### `ToolBarBaseActivity`

Removed from `ui`. Call `setSupportActionBar(toolbar)` in your activity. For screens drawn
edge-to-edge, `ui` adds `View.applySystemBarInsets(top, bottom, sides)` (`Insets.applySystemBarInsets`
from Java), which pads a view for the system bars, cutout and keyboard on top of its own padding:

```kotlin
enableEdgeToEdge()
setContentView(R.layout.activity_main)
toolbar.applySystemBarInsets(top = true)
bottomBar.applySystemBarInsets(bottom = true)
```


## 9. Billing (#71)

`AeBillingClient` is now an interface for consumable products, such as tips, created with
`AeBillingClient(context)`. The 13-method `BillingClientHandler` is gone: each purchase ends in
one `PurchaseResult` on the `purchaseResults` flow, and the calls are `suspend` functions.
Subscriptions, non-consumable products and purchase verification come in 6.1 (#81); apps that
need them stay on 5.x or use Play Billing directly until then.

| 5.x | 6.0 |
|---|---|
| `AeBillingClient().initialize(activity, handler)` | `AeBillingClient(context)`, for example in a `ViewModel`; `endConnection()` in `onCleared` |
| `getProductIds()` and `productDetailsResponse(...)` | `queryProducts(ids)`, which returns `ProductsResult.Success` with `Product`s (localized `formattedPrice`) or `ProductsResult.Failed` |
| `launchBillingFlowForProductId(activity, id)`, returning a response code | `launchPurchase(activity, id)`; every outcome, including a failure to open the purchase screen, arrives on `purchaseResults` |
| `handlePurchase(purchase)` then `consumePurchase(purchase)` and `onPurchaseConsumed(...)` | `PurchaseResult.Completed`, sent after the client has consumed the purchase |
| Pending purchases passed to `handlePurchase` | `PurchaseResult.Pending`, once; it completes later with `Completed` |
| `handleUserCancelled(...)` | `PurchaseResult.Cancelled` |
| `handlePurchaseError(...)`, `onConsumePurchaseError(...)` | `PurchaseResult.Failed` with a `BillingError` (`SERVICE_UNAVAILABLE`, `BILLING_UNAVAILABLE`, `NETWORK_ERROR`, `ITEM_UNAVAILABLE`, `DEVELOPER_ERROR`, `ERROR`) |
| `queryPurchasesAsync()` and `onQueryPurchasesResponse(...)` | `completePendingPurchases()` when the screen starts |
| `handleItemAlreadyOwned(...)` | Handled: the client consumes the earlier purchase and reports it as `Completed` |
| `acknowledgePurchase(...)` | Not needed for consumables; non-consumables come in 6.1 (#81) |
| Reconnect by hand after `onBillingServiceDisconnected` | Automatic |

```kotlin
class TipJarViewModel(app: Application) : AndroidViewModel(app) {
    val billing = AeBillingClient(app)
    override fun onCleared() = billing.endConnection()
}

// In the screen
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        billing.completePendingPurchases()
        billing.purchaseResults.collect { result ->
            when (result) {
                is PurchaseResult.Completed -> showThanks()
                is PurchaseResult.Pending -> showPendingNote()
                PurchaseResult.Cancelled -> Unit
                is PurchaseResult.Failed -> showError(result.error)
            }
        }
    }
}
```

Results are kept until collected and each is delivered once, so collect `purchaseResults` in one
place. `billing` no longer brings in AppCompat, and Play Billing is no longer part of its API.

In tests, use `FakeBillingClient` from `testing`, with `testProduct(...)` for products: set
`purchaseOutcome` to choose how purchases end, `error` to make calls fail, and
`pendingCompletions` for purchases that settle on `completePendingPurchases()`.

## 10. Preferences (#69)

The new `preferences` module replaces the preferences wrappers apps write themselves around
`SharedPreferences` or `PreferenceManager`. Values are declared once as typed `PreferenceKey`s and
kept with Jetpack DataStore in a file of the app's own: reads are `Flow`s that follow every change,
and writes are `suspend` functions, so nothing touches the disk on the main thread.

| Before | 6.0 |
|---|---|
| `PreferenceManager.getDefaultSharedPreferences(context)` in a singleton | `PreferenceStore(context, "settings")`, one instance per name; keep it in the `Application` or DI graph |
| String constants for keys, with the type and default repeated at each read | `PreferenceKey.stringKey("name", default)`, `booleanKey`, `intKey`, `longKey`, `floatKey`, `stringSetKey` |
| `getString(key, default)` | `store.get(key)` once, or `store.observe(key)` to follow changes |
| `edit { putString(key, value) }` | `store.set(key, value)`; several changes at once with `store.edit { this[a] = 1; this[b] = "x" }` |
| `OnSharedPreferenceChangeListener` | `store.observe(key)` |

Existing values move into the store the first time it is read. List the keys to move, so values
that a settings screen or another library keeps in the same file stay where they are:

```kotlin
object AppKeys {
    val selectedGroup = PreferenceKey.stringKey("pref_key_selected_contact_group", DEFAULT_CONTACT_GROUP)
    val redesignMessageShown = PreferenceKey.booleanKey("pref_key_version_4_redesign_msg_shown")
}

val store = PreferenceStore(
    context,
    "settings",
    importFrom = listOf(
        LegacyPreferences.defaultPreferences(AppKeys.selectedGroup, AppKeys.redesignMessageShown),
    ),
)

// Was: appPreferences.selectedContactGroup()
val groupId = store.get(AppKeys.selectedGroup)
// Was: appPreferences.setSelectedContactGroup(groupId)
store.set(AppKeys.selectedGroup, groupId)
```

The values keep their names and types. Moved values are removed from `SharedPreferences`, and the
file is deleted once it is empty, so the import runs once. For another file, use
`LegacyPreferences.file("name", keys...)`; with no keys it moves the whole file.

In tests, use `FakePreferenceStore` from `testing`, started with values by key name.

## 11. App updates (#70)

The new `app-update` module wraps Google Play in-app updates. 5.x had no update support (its
build declared Play's library without using it), so there is nothing to replace; apps that call
`AppUpdateManager` themselves can move to it.

```kotlin
class MainActivity : AppCompatActivity() {
    // Before onCreate: it registers for an activity result
    private val updater = appUpdater(UpdatePolicy(immediatePriority = 4, remindAfterDays = 3))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                updater.state.collect { state ->
                    if (state is UpdateState.Downloaded) showRestartSnackbar { updater.completeUpdate() }
                }
            }
        }
        if (savedInstanceState == null) lifecycleScope.launch { updater.checkAndStartUpdate() }
    }
}
```

| Play API | `app-update` |
|---|---|
| `appUpdateInfo` and `updateAvailability()` | `checkForUpdate()`, which returns `UpdateState.Available` with the version, staleness, priority and allowed types |
| `startUpdateFlowForResult(...)` with a launcher | `startUpdate(UpdateType.FLEXIBLE)` or `IMMEDIATE`; the launcher is registered for you |
| Choosing the type by priority or staleness | `UpdatePolicy`, whose choice is `Available.recommended`; `checkAndStartUpdate()` starts it |
| `InstallStateUpdatedListener` | `state`: `Downloading` with progress, then `Downloaded`; registered while the activity is started |
| Checking `DOWNLOADED` and `DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS` in `onResume` | Done for you once the app has checked |
| Remembering that the user declined | A declined flexible update waits `remindAfterDays` (by default 3) for the same version |

Updates are offered only to apps installed from Google Play, such as builds from an internal
test track. Elsewhere the check ends in `UpdateState.Failed`, usually with
`UpdateError.NOT_FROM_PLAY`; some devices and emulators report `NOT_ALLOWED` instead. In tests, use
`FakeAppUpdater` from `testing`.
