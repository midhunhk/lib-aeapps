# Version History

## Version 6.1 (Orangeberry)
#### Version 6.1.0 [Unreleased]
- lib: development of 6.1 starts on the `orangeberry` branch. Planned: billing subscriptions, purchase verification and non-consumable products (#81)

## Version 6.0 (Nannyberry)
#### Version 6.0.0 [Dec 2026]
- lib: first stable 6.0 release. The library is written for Kotlin and coroutines, has new APIs for contacts, permissions, the contact picker and billing, and new modules for preferences, app updates, tips, donation links and tests. Artifacts are renamed; see `guides/MIGRATION-v6.md` to upgrade from 5.x. Everything that changed since 5.1 is listed under the pre-releases below. Since rc.01 there are only the two fixes that follow, both found while moving Random Contact to it (#74)
- billing, contacts, contacts-picker, permissions, utilities: no longer ship an `app_name` string. It was left over from when the modules were created, and an app that did not define its own `app_name` could show a module's name, such as "multicontact", instead of failing to build
- tipjar: the tip jar says that tips are not available when Google Play has none of the products, for example because they are not active yet or not sold in the user's country. Before, it showed its title and text without any buttons. `TipJarState.unavailable` is `ITEM_UNAVAILABLE` in that case

#### Version 6.0.0-rc.01 [Dec 2026]
- lib: first 6.0 release candidate. All the work planned for 6.0 is in, with the new `preferences` and `app-update` modules since beta.01. Until 6.0.0, only fixes for problems found in the release candidate go in; 6.0.0 follows once Random Contact runs on it (#74). See issue #78
- preferences: new module with typed preferences on Jetpack DataStore. Declare values once as `PreferenceKey`s (`booleanKey`, `intKey`, `longKey`, `floatKey`, `stringKey`, `stringSetKey`, each with a default) and keep them in a `PreferenceStore(context, name)`: `observe` is a `Flow` that follows every change, `get`, `set`, `remove`, `edit` (several changes at once) and `clear` are `suspend` functions. `LegacyPreferences` moves existing values from `SharedPreferences` into the store the first time it is read, keeping their names and types, and removes them from the old file. DataStore is not part of the API; see `guides/MIGRATION-v6.md` section 10 (#69)
- testing: `FakePreferenceStore`, an in-memory `PreferenceStore` for tests (#69)
- app-update: new module for Google Play in-app updates. Create an `AppUpdater` with `appUpdater(policy)` on a `ComponentActivity`; `state` is a `StateFlow` of `UpdateState` (`NotChecked`, `Checking`, `UpToDate`, `Available`, `Downloading`, `Downloaded`, `Installing`, `Failed` with an `UpdateError`). `checkForUpdate()`, `startUpdate(type)` and `checkAndStartUpdate()` run flexible or immediate updates, and `completeUpdate()` installs a downloaded flexible update. It follows the activity: download progress while started, and on resume a finished download is reported and an immediate update the user left is brought back. `UpdatePolicy` suggests immediate updates by priority or age and waits `remindAfterDays` after the user postpones a flexible update, remembered in the library's own preferences file. Play App Update is not part of the API; see `guides/MIGRATION-v6.md` section 11 (#70)
- testing: `FakeAppUpdater` for tests of update code (#70)
- sample: a Preferences screen (#69) and an App updates screen (#70)
- sample: rewritten in Kotlin with Material 3, edge-to-edge, dynamic colour and a splash screen (core-splashscreen), with a demo screen for every module: contacts (with lookup keys), labels, the contact picker, permissions, preferences, utilities, tips and donations, app updates and in-app review. A Robolectric smoke test starts every screen in CI and fails if a library module has no demo (#73)
- ci: a Release workflow runs when a version tag is pushed. It fails if the tag is not `v` + `aeapps.version` or `VersionHistory.md` has no dated entry for it, builds the tag on JitPack and checks every module was built, then creates the GitHub release from the changelog entry and the merged pull requests, marked pre-release for alpha, beta and rc. The docs site is no longer published for a mismatched tag (#75)

#### Version 6.0.0-beta.01 [Dec 2026]
- lib: first 6.0 beta. The modern APIs (Phase 2) are in: `ContactsRepository` with labels and lookup keys, `PermissionRequester`, the `PickContacts` contract, the `PurchaseResult` billing client, and the new `tipjar` and `support` modules. The preferences and app-update modules (#69, #70) follow before the release candidate; see issue #78
- tipjar: new module with a ready-made tip jar for Play builds. `TipJar` (create it in a `ViewModel`) reads consumable tip products from Google Play through `AeBillingClient` and holds a `StateFlow<TipJarState>`: the tips with their Play prices, whether they could be loaded, and a thank-you, pending or failure message. `TipJarView` shows it with one button per tip and completes pending tips when the screen starts. Product ids come from the app. A one-time Supporter purchase waits for non-consumables in 6.1 (#81) (#84)
- support: new module with `DonationLinkView`, a card that opens a donation page (only `https` addresses) for builds distributed outside Google Play. It has no Google Play dependency (#84)
- sample: a Support screen showing both (#84)
- billing: `AeBillingClient` is rewritten for consumable products such as tips. Create it with `AeBillingClient(context)`; the 13-method `BillingClientHandler` is replaced by `purchaseResults`, a `Flow` of `PurchaseResult` (`Completed`, `Pending`, `Cancelled`, `Failed` with a `BillingError`). `queryProducts` returns products with localized prices, `launchPurchase` opens the purchase screen, and a successful purchase is consumed before it is reported. Pending purchases are reported once and complete when they settle; `completePendingPurchases()` finishes those that settled while the app was closed. The client reconnects to Google Play by itself. Subscriptions, non-consumables and purchase verification come in 6.1 (#81). `billing` no longer depends on AppCompat, and Play Billing is no longer part of its API; see `guides/MIGRATION-v6.md` section 9 (#71)
- testing: `FakeBillingClient` and `testProduct` for tests of billing code (#71)
- contacts-picker: the picker is launched with the `PickContacts` Activity Result contract and returns the selected contact ids as a `List<String>`, empty when the user goes back. `PickContactsRequest` sets the preselected ids, whether to list only contacts with a phone number, and the title. The library now ships the screen and reads the contacts with `ContactsRepository`, so apps no longer subclass or declare an activity; they can restyle it by redefining `Theme.AeApps.ContactPicker`. Selections survive rotation and process death, the screen is drawn edge-to-edge, and back clears a search before closing, through `OnBackPressedDispatcher` for predictive back. Contacts are sorted by name for the user's language. Removed: `MultiContactBaseActivity`, `MultiContactPickerConstants` and `ContactPickerFragment` (use `ActivityResultContracts.PickContact`). `contacts-picker` depends on `contacts`; AppCompat, RecyclerView and `ui` are no longer part of its API; see `guides/MIGRATION-v6.md` section 8 (#64)
- ui: `ToolBarBaseActivity` is removed; `View.applySystemBarInsets(top, bottom, sides)` pads a view for the system bars, cutout and keyboard on screens drawn edge-to-edge (#64)
- permissions: `PermissionRequester` replaces the base classes. Create it with `permissionRequester(...)` on any `ComponentActivity` or `Fragment`; it uses the Activity Result API instead of the deprecated `requestPermissions`. `request()` reports `PermissionResult.Granted` or `PermissionResult.Denied`, which lists the denied permissions and those denied permanently (`canAskAgain`), and can show a rationale before asking. `openAppSettings()` opens the app's settings page for permanently denied permissions. Removed: `AbstractPermissionsAwareActivity`, `PermissionCheckingActivity`, `PermissionCheckingFragment`, `PermissionsAwareComponent`, `PermissionsRequestableComponent` and `RuntimePermissionChecker`. `permissions` now depends on `androidx.activity` and `androidx.fragment` instead of AppCompat; see `guides/MIGRATION-v6.md` section 7 (#63)
- contacts: `ContactsApiGateway` is replaced by `ContactsRepository`, written in Kotlin. There is no `initialize` step, so the "not initialized" crash of 5.0 cannot happen: `suspend` functions query the address book when called (`getContacts`, `getContact`, `getRandomContact`, `getPhoneNumbers`, `findContactIdByPhoneNumber`, `findContactIdByRawContactId`), and `observeContacts` is a `Flow` that emits again when contacts change in the Contacts app. A missing permission throws `SecurityException` instead of returning nothing. Removed: `ContactsApiGateway`, `ContactsApiGatewayImpl`, `ContactsDataConsumer`, `ContactsApiGatewayFactory`, `ContactInfoOptions`, `ContactInfoFilterOptions`, `ContactsApiConstants` and `ContactsApiUtils`. `contacts` now depends on `kotlinx-coroutines-core` (decision D13); see `guides/MIGRATION-v6.md` section 6 (#62)
- contacts: Google Contacts labels (contact groups). `getLabels()` lists the labels the user made with their member counts, sorted by title, and `observeLabels()` emits again when labels or their members change; `getContactsInLabel(labelId)` returns a label's contacts, and `getRandomContact(labelId = …)` picks from one label. `getContact` and `getRandomContact` fill the new `ContactInfo.labelIds`. System groups ("My Contacts", "Starred in Android") and deleted labels are left out; a label with the same title in two accounts stays two labels, told apart by `accountName`. New model: `ContactLabel` in `models` (#40)
- contacts: contacts can be stored and found again by lookup key. `ContactInfo.lookupKey` is read with every contact, and `getContactByLookupKey(lookupKey, contactIdHint)` finds the contact through the provider's lookup URI, which follows it when the provider merges or splits contacts and gives it a new id; it returns `null` for a deleted contact. Store the lookup key with the id, and update the id from the result (#83)
- testing: `FakeContactsRepository`, an in-memory `ContactsRepository` for tests (#62), with labels taken from each contact's `labelIds` and a `testLabel` builder (#40)
- sample: the contacts screens use `ContactsRepository` and are written in Kotlin (#62)

#### Version 6.0.0-alpha.01 [Dec 2026]
- lib: first 6.0 pre-release. Artifacts are renamed and several APIs change; see `guides/MIGRATION-v6.md`. The remaining work is in `guides/RELEASE-PLAN-v6.md` and issue #78
- lib: `core` is split into `models` (the data classes, with no AndroidX UI or Google Play dependencies) and `ui` (`EmptyRecyclerView`, `RoundedImageView`, `ToolBarBaseActivity` and the shared resources). Four artifacts are renamed: `contacts-api` → `contacts`, `multi-contact` → `contacts-picker`, `runtime-permissions` → `permissions`, `billing-client` → `billing`. Namespaces follow, so the `R` classes move (`com.ae.apps.lib.core.R` → `com.ae.apps.lib.ui.R`, and so on); Java packages are unchanged. Each module now depends only on what it uses: `contacts` no longer brings in AppCompat or RecyclerView. See `guides/MIGRATION-v6.md` for the old → new table (#58)
- sms-api: removed (decision D10). No app uses it, and Google Play allows `READ_SMS` only for default SMS apps. v5.1.0 stays available on JitPack; the sample's SMS screen is removed too
- models, contacts: `ContactInfo` no longer holds the contact's decoded photo, which stayed in memory for as long as the gateway did. It has `photoUri` and `photoThumbnailUri` instead, `content://` links that the contacts gateway reads with the contact at no extra cost; apps load them with their image loader or `ImageView.setImageURI` and show their own placeholder when they are `null`. `ContactInfoOptions.includeContactPicture` and `defaultContactPicture` are removed, along with `PictureCache` and `DefaultPictureCache` (#68)
- models: `ContactInfo` and `PhoneNumber` (was `PhoneNumberInfo`) are immutable Kotlin data classes with stated nullability. Build them with their constructors and add details with `copy`; two contacts with the same values are now equal. `ContactInfo.id` is never null, `phoneNumbersList` is `phoneNumbers` (`null` until read), and `PhoneNumber` has `number`, `type` and `unformattedNumber`, which keeps only digits. `lastTimeContacted`, which nothing set, is removed. `MessageInfo` is removed with `sms-api` (D10). The contacts gateway now skips rows without an id or number and keeps phone numbers in address-book order when it removes duplicates (#61)
- utilities: rewritten in Kotlin as functions grouped by topic, callable from Java through the file classes shown. `CommonUtils.isFirstInstall`/`isPackageInstalled` → `Packages`; `ContactUtils.cleanupPhoneNumber`/`checkIfPhoneNumberExists` → `PhoneNumbers.normalizePhoneNumber`/`containsPhoneNumber`; `ContactUtils.sendWhatsAppMethod` → `ContactActions.openWhatsAppChat`, which returns a result instead of showing English toasts; `CommonUtils.formatTimeStamp`/`truncateString` → `TextFormatting.formatTimestamp(Long, …)`/`truncate`; `CommonUtils.createAnimation`/`createParentLayout` → `Views.loadAnimation`/`createCenteredFrameLayout`; `DialogUtils.showMaterialInfoDialog` and `showWithMessageAndOkButton` → `Dialogs.showInfoDialog`, and `showCustomViewDialog` no longer takes a `LayoutInflater`; `EmailIntentBuilder` and `IntentUtils.getShareIntent` → `Intents.emailIntent`/`shareTextIntent`, which take strings (#61)
- testing: new test-only module that replaces `mocks`. It provides test data builders (`testContact`, `testPhoneNumber`) that give the same result every time; fakes for each repository are added with the repositories. Add it with `testImplementation`. `mocks` is removed, along with `MockContactDataUtils` and `MockSmsApiUtils`, and the `aeapps` umbrella no longer ships mock names and fake data in apps' release builds (#59)
- review: `AppReviewImpl` is rewritten in Kotlin. Its counters live in the library's own preferences file (`com.ae.apps.lib.review.xml`) instead of the app's default preferences; counters saved by earlier versions move there once and are removed from the app's preferences. The threshold is a constructor parameter (`AppReviewImpl(threshold)`; `getInstance()` still uses 5), so subclassing is no longer needed and the class is final; the protected `preferences`, `getReviewRequestThreshold` and `conditionsMetForShowingReview` members are removed. It no longer asks for a review before the first interaction. `review` no longer depends on `androidx.preference`. The class documentation explains backup (#67)
- utilities: new contact actions in `ContactActions` (Kotlin extension functions on `Context`): `dialNumber`, `callNumber`, `textNumber`, `showContact(id: Long)` and `openContactData(id: Long)`. They build links from parts and numeric ids instead of joining strings, and return `STARTED`, `INVALID`, `NO_APP` or `NOT_PERMITTED` instead of throwing or failing silently. `dialNumber` opens the dialer and needs no permission; `callNumber` calls directly and returns `NOT_PERMITTED` without `CALL_PHONE`. Removed: `MobileNetworkUtils` (use `dialNumber`, `callNumber`, `textNumber`) and `ContactUtils.showContactInAddressBook` and `openWhatsAppContact` (use `showContact` and `openContactData`). `ContactUtils.sendWhatsAppMethod` builds its link from the numeric row id (#66)
- utilities: email intents use `ACTION_SENDTO` with `mailto:` and no type, and pass recipients in `EXTRA_EMAIL` as an array, with several addresses allowed. Before, the type cleared the address and no mail app accepted the intent (#66; now `emailIntent`, #61)
- utilities: new `openWebPage(context, url)` (`WebPages.openWebPage` from Java) opens only `http` and `https` addresses, only in apps that accept web links from other apps, and returns `OPENED`, `NOT_A_WEB_ADDRESS` or `NO_BROWSER` instead of crashing when no browser is installed. It can open the page in a Custom Tab. `CommonUtils.launchWebPage` and `IntentUtils.getUriIntent`, which opened any link including `intent:`, `file:` and `content:`, are removed. `utilities` now depends on `androidx.browser` (#65)
- review: new module with the in-app review classes (`AppReview`, `AppReviewImpl`), moved out of `core`; the package `com.ae.apps.lib.review` is unchanged. `core`, and every module that depends on it, no longer brings in Google Play In-App Review, Play services or `androidx.preference`, so apps without proprietary dependencies (for example on F-Droid) no longer need to exclude `com.google.android.play`. Apps that use `AppReviewImpl` through `core` must add the `review` artifact; apps that use `aeapps` are not affected
- agp: upgrade to 9.5.3
- core: removed `SimpleGraphView` and `ColorThemes`, which no app uses, and the LG hardware menu-key workaround (`onKeyDown`/`onKeyUp`) in `ToolBarBaseActivity` (#60)
- utilities: removed duplicate helpers; `checkIfPackageIsInstalled`, `isPackageInstalled2` and `MobileNetworkUtils.launchWebPage` are gone (#60; see #61 and #65 for their replacements)
- lib: Android lint fails on any warning not recorded in the module's `lint-baseline.xml`; ktlint checks Kotlin style in CI (#77)
- lib: minSdk raised from 21 to 26 (Android 8.0); pre-Android 6 permission code paths removed (#56)
- ci: GitHub Actions pinned to commit SHAs; Dependabot opens weekly update pull requests for Gradle dependencies and Actions (#54)
- database-helpers: module removed, including `DataBaseHelper` (deprecated since 5.0) and `CopiedDataBaseHelper`; use Room instead (#57)
- lib: public API of every module recorded in `api/<module>.api` and checked in CI; Kotlin explicit API mode enabled (#53)
- lib: build configuration moved to a version catalog (`gradle/libs.versions.toml`) and a convention plugin (`build-logic`); `buildSrc` removed, and the library version is now `aeapps.version` in `gradle.properties` (#52)
- lib: all unit tests use JUnit 6 (Jupiter) and Mockito on the JUnit Platform; test coverage is reported by Kover in CI (#55)
- lib: `contacts-api`, `sms-api`, `runtime-permissions` and `multi-contact` now apply the Kotlin plugin, so their POMs list `kotlin-stdlib` like the other modules

## Version 5.1 (Mulberry)
#### Version 5.1.0 [Nov 2026]
- lib: remove module dependencies that the code does not use: 
  - `contacts-api` and `multi-contact` no longer depend on `utilities`
  - `runtime-permissions` no longer depends on `core` or `utilities`
  - `database-helpers` no longer depends on `core`. 
  - Apps that used `core` or `utilities` classes only through these modules must now add them as dependencies

## Version 5.0 (Lingonberry)
#### Version 5.0.1 [Nov 2026]
- contacts-api: fix `IllegalStateException` ("ContactsApiGateway not initialized") when `initialize`/`initializeAsync` is called again while contacts are still being read; later callers now wait for the read in progress and callbacks are only delivered once the gateway is ready
- contacts-api: a failed read no longer leaves the gateway stuck; it can be retried, and `ContactsDataConsumer.onContactsReadFailed` reports the error for `initializeAsync`
- lib: published artifacts now expose AppCompat, RecyclerView, Fragment and Play Billing as compile dependencies where they are part of the public API
- lib: publish a sources jar for every module
- lib: GitHub Actions CI (unit tests, lint, release build)
- lib: compileSdk 37
- billing-client: Play Billing Library 8; removed unused Guava dependency
- contacts-api: fix cursor and stream leaks, read only the columns needed, return null instead of crashing for an unknown contact id
- contacts-api: `initializeAsync` no longer crashes when called from a thread without a Looper
- sms-api: fix cursor leak on empty results; `MessageInfo` date, type and protocol are now populated
- utilities: `CommonUtils.isPackageInstalled` now checks the package passed in (it always returned true)
- utilities: `IntentUtils.getUriIntent` sets `ACTION_VIEW`
- multi-contact: fix search crash below Android 15 and a threading race while filtering
- runtime-permissions: `PermissionCheckingFragment` requires every requested permission to be granted, not just the first
- database-helpers: `CopiedDataBaseHelper` keeps its path per instance, so two helpers no longer overwrite each other
- core: `SimpleGraphView` no longer drifts on redraw or crashes when inflated from XML; `RoundedImageView` no longer crashes on non-bitmap drawables
- billing-client: migrate billing library #35
- lib: migrate to maven publish plugin #36
- lib: migrate android Gradle plugin version #37
- lib: migrate to kotlin dsl #38
- lib: build structure changes
- lib: use JDK 17
- agp: upgrade to 9.4.1

## Version 4.1 (Kiwiberry)
#### Version 4.1.0 [Feb 2021]
 - runtime-permissions: AbstractPermissionsAwareActivity #32
 - runtime-permissions: Code Cleanup #33
 - billing-client: upgrade android billing library #29
 - core: more color resources
 - utilities: launchWebPage method
 - contacts-api: Option to filter duplicate phone numbers
 - contacts-api: Use an LRU Cache for Default Contact Pictures to improve performance
 - contacts-api: Removed TIMES_CONTACTED and LAST_TIME_CONTACTED since they have been made obsolete by Google
 - core: add an implementation for In-App Reviews

## Version 4.0 (Juneberry)
#### Version 4.0.7 [Apr 2020]
 - core: More resources

#### Version 4.0.6 [Apr 2020]
 - lib: Update proguard for all modules

#### Version 4.0.5 [Sep 2020]
 - core: proguard change to fix critical bug #31 

#### Version 4.0.4 [Apr 2020]
 - lib: Complete rewrite of library and change in architecture
 - multi-contact: Add filter for Multi Contact Picker
 - sample: Sample app to test and showcase the features

## Version 3.0 (Indian Plum)
#### Version 3.0.2 [Aug 2018]
 - Remove permission requests from manifest
 
#### Version 3.0.1 [Aug 2018]
 - Bug Fixes
 
#### Version 3.0.0 [Jul 2018]
 - Remove DonationsActivity
 - Add Runtime Permission Checker
 
## Version 2.3 (Huckleberry)
#### Version 2.3.0 [Jul 2018]
 - More ContactUtil methods
 - Added PermissionCheckingFragment

## Version 2.2 (Grapefruit)
#### Version 2.2.2 [Nov 2017]
 - Reset flagEndAsync before new purchase flow
 - Downgrade support library version for Message Counter
 
#### Version 2.2.1 [Nov 2017]
 - Add MultiContactPicker Activity
 - Add ContactManagerProxy class
 - Add animation resources
 - Add reusable properties
 
#### Version 2.2.0 [Oct 2017]
 - Fix flagStartAsync not getting reset after Donation
 - Generate Java docs for library 
 
## Version 2.1 (Fig)
#### Version 2.1.0 [July 2017]
 - Deploy library to jcenter

## Version 2.0 (Elderberry)
#### Version 2.0.1 [June 2017]
- Refactor ContactManager implementation
- Unit test cases

#### Version 2.0.0 [May 2017]
- Updates to ContactManager
- Add contacts without contact numbers
- Integration with Travis CI

## Version 1.5 (Damson)
#### Version 1.5.3 [Feb 2017]
- Added ContactPickerFragment
- Updated ContactVO

#### Version 1.5.2 [Jan 2017]
- Added delete operation in DatabaseHelper  

## Version 1.5 (Cranberry)
#### Version 1.5.1 [Nov 2016]
- Convert project to Android Studio Gradle format  

#### Version 1.5.0 [Dec 2015]
- Remove duplicate phone numbers for contacts  
- Added come common views, colors and dimensions

## Version 1.4 (Blueberry)
#### Version 1.4.0[May 2015]
- Added ToolBarBaseActivity  
- Added DonationsBaseActivity  
- Added appcompat as dependent library  

## Version 1.3 (Blueberry)
#### Version 1.3.0 [Apr 2015]
- Added In-App billing aidl and utils  

## Version 1.2 (Blueberry)
#### Version 1.2.0 [May 2013]
- Added MockContactDataUtils  
- Initial project added to Git

## Version 1.1 (Apricot)
#### Version 1.1.0 [Apr 2014]
- Initial project added to VCS
