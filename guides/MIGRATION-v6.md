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
| `core` | `models` | `ContactInfo`, `MessageInfo`, `PhoneNumberInfo`. No AndroidX UI or Google Play dependencies |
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
  `dialNumber`, `callNumber`, `textNumber`, `showContact(Long)`, `openContactData(Long)` (#66)
- `review`: `AppReviewImpl(threshold)` instead of subclassing (#67)
- `mocks` → `testing` builders (#59)
