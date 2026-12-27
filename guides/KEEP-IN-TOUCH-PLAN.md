# Keep in Touch — App Plan

Status: **Planned; starts after lib-aeapps 6.0.0 is released (~11 Jan 2027), 1.0 aimed at the end of
February 2027** · Written 2026-12-08 · Dates added 2026-12-27

A new Android app that reminds you to stay in touch with the people who matter to you. It is the
second app built on lib-aeapps 6.0, after Random Contact, and the first designed for it from the
start. This page lives in lib-aeapps because most of what the app needs first is library work
(section 5). Move it to the app's own repository when that is created.

---

## 1. The idea

You pick the people you want to keep in touch with and how often (every week, every month, every
three months). The app reminds you when someone is due, gives you one tap to call or message them,
and you mark it done. That's it.

| | |
|---|---|
| **Who it is for** | People who mean to call their parents, old friends or relatives more often and then don't |
| **Why another one** | Similar apps exist, but many want an account, sync contacts to a server or show ads. This one is **offline, private, no account, no ads, no trackers** |
| **What it is not** | A CRM, a messenger, or a social network. No contact data leaves the phone |
| **Why it fits the portfolio** | It uses the same contacts, picker and permissions modules as Random Contact, and the same audience: people who open an app about their contacts |

## 2. Principles

1. **Contacts stay on the phone.** The app has no server and makes no network calls of its own.
   The Play Data safety form should say "no data collected, no data shared".
2. **No restricted permissions.** Detecting calls and messages automatically would need
   `READ_CALL_LOG` or `READ_SMS`, which Google Play allows only for default phone and SMS apps
   (the same policy that took Message Counter off Play). The user marks a check-in by hand: one
   tap, from the notification or the list.
3. **Gentle, not nagging.** At most one notification a day, listing who is due. Snooze is one tap.
4. **Free core.** Every feature needed to keep in touch is free. Money comes from tips and an
   optional Supporter purchase (section 7).

## 3. Version 1 scope

### In

| Feature | Notes |
|---|---|
| **People list** | Sorted by who is most overdue. Shows name, photo, how long since the last check-in, and when the next one is due |
| **Add people** | From the contact picker (one or several), or **import a Google Contacts label** (lib-aeapps #40) |
| **Check-in frequency** | Per person: weekly, every 2 weeks, monthly, every 3 months, every 6 months, yearly, or a custom number of days |
| **Daily reminder** | One notification at a time the user chooses, listing who is due. Actions: *Call*, *Message*, *Done*, *Snooze* |
| **Mark as done** | From the notification, the list (swipe), or the person's page. Optional short note ("talked about her new job") |
| **Snooze** | Tomorrow, in 3 days, next week |
| **Person page** | Check-in history with notes, quick actions (call, SMS, WhatsApp if installed, email), change frequency, remove |
| **Backup** | Android Auto Backup of the app's database, plus a manual export/import file (JSON) |
| **Settings** | Reminder time, quiet days (for example no reminders at weekends), theme (system/light/dark) |

### Out of version 1

| Not now | Why |
|---|---|
| Automatic detection of calls and messages | Needs `READ_CALL_LOG` / `READ_SMS`; not allowed on Play (principle 2) |
| Birthdays and anniversaries | Good follow-up (2.0), and a natural fit for the "contact birthdays" idea. Needs `contacts-api` to read contact events |
| Sync between devices, accounts, web | Contradicts principle 1 |
| Groups ("circles") with shared frequencies | Useful, but labels cover most of it in version 1 |
| Wear OS, tablets layouts | Later, if there is demand |

## 4. Technical design

| Area | Choice |
|---|---|
| Language and UI | Kotlin, Jetpack Compose with Material 3, single activity |
| minSdk / targetSdk | 26 (same as lib-aeapps 6.0, D8) / latest |
| Architecture | ViewModel + `StateFlow`, repository layer, coroutines. Hilt is optional; manual DI is enough at this size |
| Storage | Room for people and check-ins; DataStore for settings (lib-aeapps `preferences`) |
| Reminders | WorkManager periodic work (once a day) that posts the notification. No exact alarms, so no `SCHEDULE_EXACT_ALARM` |
| Build | The same setup as lib-aeapps: version catalog, convention plugin, ktlint, lint with baseline, JUnit 6, Kover, CI with pinned actions |

### Data model

```
Person(id, contactLookupKey, cachedName, cachedPhotoUri, frequencyDays,
       lastCheckInAt, snoozedUntil, createdAt)
CheckIn(id, personId, at, note)
```

**People are stored by the contact's `LOOKUP_KEY`, not its `_ID`.** Contact IDs change when the
contacts provider re-aggregates (after a sync or a merge); lookup keys survive that. The name and
photo are cached so the list still works if the contact is deleted or the permission is revoked;
such people are shown as "contact not found" with an option to relink or remove them.

### Permissions

| Permission | When it is asked | Without it |
|---|---|---|
| `READ_CONTACTS` | When the user first adds people, with an explanation screen first | The system contact picker still works for one contact at a time (it grants access to the picked contact only); label import and photos do not |
| `POST_NOTIFICATIONS` (Android 13+) | After the first person is added | The app works, but shows due people only when opened; a banner explains how to turn reminders on |

No other runtime permissions.

## 5. What lib-aeapps 6.0 must provide

These decide when the app can start. Items marked **gap** are not yet planned in lib-aeapps.

| Need | lib-aeapps | Status |
|---|---|---|
| Contact data as `suspend`/`Flow` | `contacts` (`ContactsRepository`) | In the 6.0 plan (Phase 2) |
| Google Contacts labels: list labels, members of a label | `contacts` | #40, in 6.0 |
| **Look up a contact by lookup key**, and get its lookup key | `contacts` | #83 (was a gap: `ContactsApiGateway` works with contact IDs only) |
| Picking several contacts with an Activity Result contract | `multi-contact` → picker contract | In the 6.0 plan |
| Permission requests without a base class | `permissions` | In the 6.0 plan (A3) |
| Settings on DataStore | `preferences` | In the 6.0 plan (Phase 4) |
| Safe dial / SMS / web intents | `utilities` | In the 6.0 plan (S1, S5) |
| In-app review prompt | `review` | In the 6.0 plan (module split) |
| Tip jar and Supporter purchase | `billing` + a support helper | Tips: #71 (6.0). Supporter purchase: non-consumables in #81 (6.1). Shared support screen: #84 |
| Contact events (birthdays) | `contacts` | **Gap**, needed only for 2.0 |

## 6. Play Store and privacy

- **Data safety:** no data collected or shared. Contacts are read on the device and never sent
  anywhere. Billing is handled by Google Play.
- **Prominent disclosure** before the contacts permission, as Play requires for personal data.
- **Store listing angle:** "Private by design — no account, no ads, no tracking."
- **Name:** "Keep in Touch" is a working title. Several apps already use it; check Play for a
  distinct name before creating the listing (for example "Touchbase", "Check In", "Reach Out").
- **Testing track:** if the Play developer account counts as new for this app, production access
  may need a closed test with a minimum number of testers first. Check the current Play Console
  requirement when creating the app.

## 7. Monetization

Same approach as the rest of the portfolio (see section 8.1 of the 6.0 plan):

| | Type | Price (guide) | What it gives |
|---|---|---|---|
| Tip: small / medium / large | Consumable in-app products | about the price of a coffee, a lunch, a dinner | A thank-you; can be bought again |
| **Supporter** | One-time (non-consumable) | a little more than the medium tip | Home-screen widget showing who is due, extra themes and app icons, a supporter badge in About |

Nothing needed to keep in touch is behind the Supporter purchase, and backup/export is always
free: people should never feel their own data is held hostage. No ads, no subscriptions.

## 8. Phases

| Phase | Content | Depends on |
|---|---|---|
| 0. Prerequisites | lib-aeapps 6.0.0 released, with lookup keys (#83) and labels (#40) in it | lib-aeapps |
| 1. Skeleton | Repository, build setup copied from lib-aeapps, Room schema, empty Compose screens, CI | Phase 0 |
| 2. Core loop | Add people (picker, labels), frequency, list, mark done, person page | Phase 1 |
| 3. Reminders | WorkManager daily check, notification with actions, snooze, quiet days | Phase 2 |
| 4. Polish | Backup/export, empty states, onboarding with permission explanations, accessibility, tests | Phase 3 |
| 5. Release 1.0 | Play listing, Data safety form, closed test, production | Phase 4 |
| 6. Supporter | Tip jar and Supporter purchase, widget, themes | #71 for tips; #81 (lib-aeapps 6.1) for the Supporter purchase; #84 optional |
| 2.0 | Birthdays and anniversaries from contact events | `contacts` events |

Phases 1–4 are roughly the size of one lib-aeapps phase each.

**Dates** (set 2026-12-27): phase 1 starts about 11 Jan 2027, once 6.0.0 is out, and 1.0 is aimed at
the end of February. To make that date, label import and the manual backup file can move to an
update after 1.0; adding people, frequencies, the daily reminder, mark done and snooze cannot.

## 9. Open questions

| Question | Leaning |
|---|---|
| Final name | Decide before the Play listing (section 6) |
| Compose or Views? | Compose: no legacy to keep, and it is where Android UI is going. Random Contact stays on Views |
| Should a check-in also be added when the user taps *Call* or *Message* in the app? | Yes, after asking once ("Mark as done when I call from here?"), since the app cannot see whether the call happened |
| Repository name and codename | Follow the usual codename scheme when the repository is created |
