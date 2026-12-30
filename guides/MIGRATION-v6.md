# Migrating from lib-aeapps 5.x to 6.0

This guide is for apps that use **5.x (Lingonberry, Mulberry)** and are moving to **6.0
(Nannyberry)**. If you are on a 6.0 pre-release, see [section 16](#16-from-a-60-pre-release).

6.0 is the first release written for Kotlin and coroutines. The data and Play modules have new
APIs built on `suspend` functions and `Flow`, the picker and permissions use the Activity Result
API instead of base classes, and four artifacts are renamed. Almost every app needs code changes:

| Area | Impact | Section |
|---|---|---|
| Build requirements (minSdk 26, compileSdk 37, Kotlin) | Every app | [1](#1-build-requirements) |
| Artifact names, the `core` split | Every app | [2](#2-artifacts) |
| Resource `R` classes | Apps that use library resources from code | [3](#3-resource-r-classes) |
| `models`, `utilities` in Kotlin; web pages, contact actions | Call-site changes | [4](#4-models-and-utilities-in-kotlin-61) |
| Contact photos | Apps that show contact photos | [5](#5-contact-photos-as-links-68) |
| `contacts`: `ContactsRepository` | Rewrite of contact reading | [6](#6-contacts-repository-62) |
| `permissions`: `PermissionRequester` | Rewrite of permission handling | [7](#7-permissions-63) |
| `contacts-picker`: `PickContacts`; `ToolBarBaseActivity` removed | Rewrite of the picker screen | [8](#8-contact-picker-64) |
| `billing`: `AeBillingClient` and `PurchaseResult` | Rewrite of your billing handler | [9](#9-billing-71) |
| `preferences`, `app-update` | New, optional | [10](#10-preferences-69), [11](#11-app-updates-70) |
| `review` | Small changes if you subclassed `AppReviewImpl` | [12](#12-in-app-review-67) |
| `mocks` → `testing` | Test code | [13](#13-tests-59) |
| `tipjar`, `support` | New, optional | [14](#14-tips-and-donations-84) |
| Removed without replacement | Only if you used them | [15](#15-removed) |

Every change, with its issue, is listed in [VersionHistory.md](../VersionHistory.md). The 5.x
line gets critical and security fixes only; see [section 17](#17-5x-maintenance).

---

## 1. Build requirements

| | 5.x | 6.0 |
|---|---|---|
| Minimum Android version (`minSdk`) | 21 | **26** (Android 8.0) |
| Library compiled against | 37 | 37 |
| Java bytecode | Java 17 | Java 17 |
| Built with | AGP 9.4 | AGP 9.5, Kotlin 2.4 |
| Written in | Java, some Kotlin | Kotlin, with coroutines in the API |

What this means for your app:

- **`minSdk` must be 26 or higher.** Code paths for Android 5 and earlier permission handling
  are gone.
- **`compileSdk` 37 and AGP 9.1 or newer** when you use `utilities`, `support` or the `aeapps`
  umbrella, because they bring in AndroidX Core 1.19. The other modules need at most `compileSdk` 36 and
  AGP 8.9. If yours is too low, the `check…AarMetadata` task fails the build and names the
  library that needs more.
- **Kotlin 2.3 or newer** to read the library's Kotlin 2.4 metadata.
- **Coroutines.** `contacts`, `billing`, `preferences` and `app-update` have `suspend` functions
  and `Flow`s in their API and bring in `kotlinx-coroutines-core`. Call them from
  `lifecycleScope` or `viewModelScope`. Apps written in Java can use the other modules, but these
  four are meant for Kotlin callers; Java apps such as Trip O Meter stay on 5.x for now
  (decision D12).
- Use the release tag, including the leading `v`, as the version, as before.

## 2. Artifacts

6.0 renames four artifacts and splits `core` in two. The group stays
`com.github.midhunhk.lib-aeapps`; only the artifact ID changes.

| 5.x artifact | 6.0 artifact | What changed |
|---|---|---|
| `core` | `models` | `ContactInfo`, `PhoneNumber` (was `PhoneNumberInfo`), now immutable Kotlin data classes; `MessageInfo` is removed. No AndroidX UI or Google Play dependencies |
| `core` | `ui` | `EmptyRecyclerView`, `RoundedImageView`, `applySystemBarInsets`, and the shared drawables, colours, dimensions and animators. `ToolBarBaseActivity` is removed (section 8) |
| `core` (in-app review) | `review` | `AppReview`, `AppReviewImpl` (section 12) |
| `utilities` | `utilities` | Same artifact; helpers rewritten as Kotlin functions (section 4) |
| `contacts-api` | `contacts` | Renamed; `ContactsRepository` (section 6) |
| `multi-contact` | `contacts-picker` | Renamed; `PickContacts` contract (section 8) |
| `runtime-permissions` | `permissions` | Renamed; `PermissionRequester` (section 7) |
| `billing-client` | `billing` | Renamed; `AeBillingClient` with `PurchaseResult` (section 9) |
| `sms-api` | — | Removed (decision D10): no app uses it, and Google Play restricts `READ_SMS`. v5.1.0 stays on JitPack; copy what you need into your app if you read SMS |
| `mocks` | `testing` | Replaced; add `testing` with `testImplementation` only (section 13) |
| `database-helpers` | — | Removed; use Room |
| `aeapps` | `aeapps` | Same umbrella; now brings in every 6.0 artifact except `testing` |

New in 6.0:

| Artifact | What it is | Google Play dependency |
|---|---|---|
| `preferences` | Typed preferences on Jetpack DataStore (section 10) | No |
| `app-update` | Google Play in-app updates (section 11) | Yes |
| `tipjar` | A ready-made tip jar on `billing` (section 14) | Yes |
| `support` | A donation link card for builds outside Google Play (section 14) | No |

Only `billing`, `tipjar`, `app-update` and `review` depend on Google Play libraries, so apps
distributed elsewhere, for example on F-Droid, can use the rest without excluding anything.

Modules bring in what they depend on: `contacts` adds `models`, and `contacts-picker` adds
`contacts`, `models` and `ui`. If your app used `core` for the models only, depend on `models`;
if it used the views or resources, add `ui`.

```kotlin
// 5.x
implementation("com.github.midhunhk.lib-aeapps:core:v5.1.0")
implementation("com.github.midhunhk.lib-aeapps:contacts-api:v5.1.0")

// 6.0
implementation("com.github.midhunhk.lib-aeapps:models:v6.0.0")
implementation("com.github.midhunhk.lib-aeapps:ui:v6.0.0")      // only if you use the views or resources
implementation("com.github.midhunhk.lib-aeapps:contacts:v6.0.0")
```

## 3. Resource `R` classes

The namespaces follow the new artifact names, so code that refers to a library's `R` class
directly needs a new import. Java and Kotlin packages of the classes themselves are unchanged.

| 5.x `R` class | 6.0 `R` class |
|---|---|
| `com.ae.apps.lib.core.R` | `com.ae.apps.lib.ui.R` |
| `com.ae.apps.lib.contacts_api.R` | `com.ae.apps.lib.contacts.R` |
| `com.ae.apps.lib.multi_contact.R` | `com.ae.apps.lib.contacts_picker.R` |
| `com.ae.apps.lib.runtime_permissions.R` | `com.ae.apps.lib.permissions.R` |
| `com.ae.apps.lib.billing_client.R` | `com.ae.apps.lib.billing.R` |

The library modules no longer have an `app_name` string. If your app relied on one, define its own.
It was the only resource of `contacts`, `permissions`, `billing` and `utilities`.

For example, Random Contact's `com.ae.apps.lib.core.R.drawable.profile_icon_3` becomes
`com.ae.apps.lib.ui.R.drawable.profile_icon_3`. Resources referenced from XML
(`@drawable/profile_icon_3`) need no change.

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

### Web pages, contact actions and email (#65, #66)

The helpers that opened links and contact screens built their intents from joined strings and
could open any link, including `intent:` and `file:` ones. Their replacements accept only what
they are for and return a result instead of throwing or failing silently.

| 5.x | 6.0 |
|---|---|
| `CommonUtils.launchWebPage(context, url)`, `MobileNetworkUtils.launchWebPage(…)` | `context.openWebPage(url, useCustomTabs = false)` (`WebPages.openWebPage` from Java); returns `OPENED`, `NOT_A_WEB_ADDRESS` or `NO_BROWSER` |
| `IntentUtils.getUriIntent(uri)` | Removed; use `openWebPage` for web pages, or build the intent yourself |
| `MobileNetworkUtils` dial, call and message helpers | `context.dialNumber(number)` (no permission needed), `callNumber(number)` (needs `CALL_PHONE`), `textNumber(number)` |
| `ContactUtils.showContactInAddressBook(context, id)` | `context.showContact(id: Long)` |
| `ContactUtils.openWhatsAppContact(…)` | `context.openContactData(dataId: Long)`, with the numeric id of the contact's data row (for example a WhatsApp row) |
| Email intents with a type and one recipient | `Intents.emailIntent(to, subject, body)`: `ACTION_SENDTO` with `mailto:`, several recipients allowed |

The contact actions are in `ContactActions` from Java and return a `ContactActionResult`:
`STARTED`, `INVALID`, `NO_APP` or `NOT_PERMITTED`.

```kotlin
when (context.openWebPage(url)) {
    OpenWebPageResult.OPENED -> Unit
    OpenWebPageResult.NO_BROWSER -> showMessage(R.string.no_browser)
    OpenWebPageResult.NOT_A_WEB_ADDRESS -> Log.w(TAG, "Not a web address: $url")
}
```

`utilities` now depends on `androidx.browser`, for the optional Custom Tab.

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

## 12. In-app review (#67)

`review` is its own artifact (it was part of `core`), so `core` users who call `AppReviewImpl`
add `review`; `aeapps` users need nothing. The package `com.ae.apps.lib.review` is unchanged.

| 5.x | 6.0 |
|---|---|
| Subclass `AppReviewImpl` and override `getReviewRequestThreshold()` | `AppReviewImpl(threshold)`; the class is final |
| `AppReviewImpl.getInstance()` | Unchanged; uses a threshold of 5 |
| Protected `preferences` and `conditionsMetForShowingReview()` | Removed |
| Counters in the app's default `SharedPreferences` | Counters in the library's own file, `com.ae.apps.lib.review.xml`; counters saved by 5.x move there once |
| A review could be asked for before the first interaction | It is not |

If your app backs up its preferences with Auto Backup rules, add the new file to them, or leave it
out to start counting again after a restore. `review` no longer depends on
`androidx.preference`.

## 13. Tests (#59)

`mocks` is replaced by `testing`, which is meant for `testImplementation` only, so test data no
longer ships in release builds. It is not part of `aeapps`.

```kotlin
testImplementation("com.github.midhunhk.lib-aeapps:testing:v6.0.0")
```

| 5.x (`mocks`) | 6.0 (`testing`) |
|---|---|
| `MockContactDataUtils.getMockContact(context)`, with random names from resources | `testContact(id, name, phoneNumbers, …)` and `testPhoneNumber(number, type)`, which need no `Context` and give the same result every time |
| `MockSmsApiUtils` | Removed with `sms-api` |
| — | `FakeContactsRepository`, `FakeBillingClient` with `testProduct`, `FakePreferenceStore`, `FakeAppUpdater` |

## 14. Tips and donations (#84)

New in 6.0, for apps that ask for support instead of showing ads:

- **`tipjar`**, for Play builds: `TipJar` reads consumable tip products through `AeBillingClient`
  and holds the tips with their prices and a thank-you, pending or failure message; `TipJarView`
  shows it with one button per tip. Create the `TipJar` in a `ViewModel` and call
  `tipJarView.bind(tipJar, lifecycleOwner)`.
- **`support`**, for builds outside Google Play: `DonationLinkView`, a card whose button opens
  your donation page, set with `app:donationUrl` (only `https` addresses). It has no Google Play
  dependency.

Use one or the other, depending on where the build is distributed.

## 15. Removed

| Removed | Replacement |
|---|---|
| `sms-api` (`SmsApiGateway`, `MessageInfo`, `MockSmsApiUtils`) | None (decision D10); 5.1.0 stays on JitPack |
| `database-helpers` (`DataBaseHelper`, `CopiedDataBaseHelper`) | Room |
| `SimpleGraphView`, `ColorThemes` (`core`) | None; no app used them |
| The LG hardware menu-key workaround in `ToolBarBaseActivity` | None; `ToolBarBaseActivity` itself is removed (section 8) |
| `CommonUtils.checkIfPackageIsInstalled`, `isPackageInstalled2` | `context.isPackageInstalled(name)` (section 4) |
| `MultiContactBaseActivity`, `MultiContactPickerConstants`, `ContactPickerFragment` | `PickContacts`, or `ActivityResultContracts.PickContact` (section 8) |
| `AbstractPermissionsAwareActivity`, `PermissionCheckingActivity`, `PermissionCheckingFragment`, `RuntimePermissionChecker` and their interfaces | `PermissionRequester` (section 7) |
| `ContactsApiGateway` and its options, factory, constants and utilities | `ContactsRepository` (section 6) |
| `BillingClientHandler` | `AeBillingClient.purchaseResults` (section 9) |
| `PictureCache`, `DefaultPictureCache` | `ContactInfo.photoUri` (section 5) |

## 16. From a 6.0 pre-release

- **From 6.0.0-alpha.01:** the contacts repository, labels and lookup keys (sections 6), the
  permission requester (7), the picker contract and the removal of `ToolBarBaseActivity` (8), the
  billing client (9), and the new `tipjar`, `support`, `preferences` and `app-update` modules came
  later. Sections 1 to 5 and 12 to 13 already apply to you.
- **From 6.0.0-beta.01:** only `preferences` (section 10) and `app-update` (section 11) are new,
  and neither changes an existing API.
- **From 6.0.0-rc.01:** nothing to change, unless your app relied on a library's `app_name` string
  ([section 3](#3-resource-r-classes)).

## 17. 5.x maintenance

5.x is maintained with **critical and security fixes only** (decision D14), released as `5.1.x`
patch versions from the `mulberry` branch, for as long as Trip O Meter depends on it. It gets no
new features. Report a problem in 5.x as an issue that names the version.
