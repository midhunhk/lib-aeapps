# Version History

## Version 6.0 (Unreleased)
#### Version 6.0.0 [Unreleased]
- review: new module with the in-app review classes (`AppReview`, `AppReviewImpl`), moved out of `core`. Package `com.ae.apps.lib.review` is unchanged
  - `core` (and every module that depends on it) no longer brings in Google Play In-App Review, Play services or `androidx.preference`, so apps without proprietary dependencies (e.g. for F-Droid) no longer need to exclude `com.google.android.play`
  - Apps that use `AppReviewImpl` through `core` must add `com.github.midhunhk.lib-aeapps:review`. Apps that use the `aeapps` artifact are not affected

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
