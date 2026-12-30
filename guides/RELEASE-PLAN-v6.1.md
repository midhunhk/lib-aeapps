# lib-aeapps 6.1 — Status and Plan

Status: **planning on `orangeberry`** · Written 2026-12-30, right after 6.0.0 · Version on the
branch: `6.1.0-alpha.01` · Milestone: [Orangeberry](https://github.com/midhunhk/lib-aeapps/milestone/12)

This page is the hand-over point for 6.1: where 6.0 ended, what is still open around it, and what
6.1 is planned to contain. Read it first when picking 6.1 up again. The 6.0 analysis, decisions
(D1–D15) and history are in [RELEASE-PLAN-v6.md](RELEASE-PLAN-v6.md).

---

## 1. Where things stand

### 1.1 lib-aeapps 6.0.0 (Nannyberry) — released

| | |
|---|---|
| Release | [v6.0.0](https://github.com/midhunhk/lib-aeapps/releases/tag/v6.0.0), 30 Dec 2026, marked Latest |
| How | `nannyberry` merged into `main` with a merge commit (#110), then `v6.0.0` tagged on `main` |
| Distribution | JitPack, all 14 modules built from the tag; docs site shows 6.0.0 |
| Pre-releases | alpha.01 (15 Dec), beta.01 (24 Dec), rc.01 (27 Dec) |
| Validation | rc.01 checked in Random Contact on a phone (28 Dec); the two problems it found were fixed in 6.0.0 (#107, #109) |
| Tracking | #78 and #74 closed; Nannyberry milestone closed (28 issues) |
| Maintenance | 5.x: critical and security fixes only, from `mulberry` (D14) |

### 1.2 Branches

| Branch | Role |
|---|---|
| `main` | Stable: 6.0.0 plus the Orangeberry switch (#121). Dependabot reads its config here |
| `orangeberry` | **6.1 development.** Cut feature branches (`claude/...`) from it and open PRs against it |
| `nannyberry` | Finished 6.0 line. Two commits ahead of `main` since the release: `setup-java` 6.3.0 (#115), CI only. Use it only if a 6.0.x patch is ever needed |
| `mulberry` | 5.1.x critical fixes |

Releases follow DEVELOPMENT.md section 5.3. Pushing a `v*` tag runs the Release workflow (#75):
it checks the tag against `aeapps.version` and the dated `VersionHistory.md` entry, builds the tag
on JitPack and publishes the GitHub release. Do not create releases by hand. For a stable release,
merge the codename branch into `main` with a merge commit first, then tag `main`.

### 1.3 Dependencies and Dependabot

- Dependabot targets `orangeberry` for Gradle and GitHub Actions (weekly, Mondays).
- Merged into `orangeberry` after 6.0.0, all checked as non-breaking (same minSdk, compileSdk
  and AGP requirements; public API unchanged): `upload-pages-artifact` 5.0.1 (#111), AndroidX
  core 1.20.0 and fragment 1.9.2 (#117), Play Billing 9.2.1 (#118), Mockito 5.25.0 (#119).
- Closed without merging: `setup-gradle` 6, `upload-artifact` 7 and `checkout` 7 (#112–#114, major
  versions, to review later); Gradle wrapper 9.9.4 (#120, asked to retarget `orangeberry`).
- `setup-java` 6.3.0 went into `nannyberry` only (#115); expect it again for `orangeberry`.
- **Kotlin stays on 2.4.21.** Kotlin 2.5.x is ignored in Dependabot until #122 is unblocked
  (section 2.2). The `org.jetbrains.kotlin.android` plugin marker may still be offered; close it
  the same way.

### 1.4 Apps that use the library

| App | lib-aeapps | State | Next |
|---|---|---|---|
| Random Contact (Comet) | `v6.0.0-rc.01` | App 6.0.0-beta.02 on GitHub (29 Dec) with labels and the tip jar | Move to `v6.0.0` (random-contact#60); Comet beta on a Play testing track ~17 Jan, production ~31 Jan. Its 25 device tests have not been run on lib 6.0.0 (they passed on rc.01) |
| Message Counter | `v5.1.0` | App 6.0.0 "Zaratan" on GitHub Releases (9 Dec), outside Play | Its 6.1 moves to lib-aeapps 6.0 (message-counter `guides/v6.1-plan.md`, merged in message-counter#89); needs minSdk 24 → 26 |
| Keep in Touch (new) | — | Not started | Can start now that 6.0.0 is out; 1.0 aimed at the end of February. Its Supporter purchase needs non-consumables (#81) |
| Trip O Meter | `v5.1.0` | 4.0 Kotlin rewrite on `feather-mountain` | Stays on 5.x until converted (D12) |

---

## 2. What 6.1 contains

6.1 is a minor release: **no breaking API changes.** New APIs are added next to the 6.0 ones;
`apiCheck` must show only additions.

### 2.1 Billing: subscriptions, verification, non-consumables (#81)

The second half of the billing rework that decision D15 split from 6.0 (#71 covered consumable
tips).

- Subscriptions and offer tokens.
- An optional `PurchaseVerifier`: a built-in local signature check with the app's Base64 public
  key, and an interface for server-side verification. Only verified purchases reach the
  "grant entitlement" event. Support `obfuscatedAccountId`.
- Non-consumable (entitlement) products: acknowledge, restore on reinstall.
- `testing`: extend `FakeBillingClient` for the new product types.
- `tipjar`: a one-time Supporter purchase once non-consumables exist (wanted by Keep in Touch and
  mentioned for Random Contact).
- Sample: extend the Tips and donations screen.

Done when unverified purchases never reach the grant event when a verifier is set, subscriptions
can be queried and bought, and non-consumables are acknowledged and restored.

### 2.2 Build: AGP built-in Kotlin and Kotlin 2.5 (#122) — blocked

Kotlin 2.5.0 rejects the current setup (the `kotlin.android` plugin with
`android.builtInKotlin=false` and `android.newDsl=false`). Findings from 30 Dec 2026:

- With the current setup, the error comes from **Dokka 2.3.1** (latest), which reads
  `kotlin.sourceSets`. It cannot be suppressed with `kotlin.suppressGradlePluginErrors`.
- With AGP built-in Kotlin, Kotlin 2.5, Dokka, ktlint and Kover work, but **the public API check
  is lost**: the binary-compatibility validator registers no tasks, and Kotlin's `abiValidation`
  dumps nothing (a deliberately added public function passed).

Unblocked by a Dokka release that stops reading `kotlin.sourceSets`, or ABI validation that sees
AGP built-in Kotlin. Check for either before starting; the full plan and "done when" list are in
#122.

### 2.3 Smaller items to consider

| Item | Notes |
|---|---|
| GitHub Actions majors | `checkout` 7, `setup-gradle` 6, `upload-artifact` 7, `setup-java` 6: read each release's breaking changes, update together, confirm with a green CI run |
| Sample: billing with static test products | Left out of the 6.0 sample; check whether Play Billing 9 still supports `android.test.purchased`. Fits with #81 |
| Docs site screenshots | `docs/resources` still shows the 4.x/5.x sample (including the removed SMS screen); replace with the Kotlin sample from #73 |
| Library gaps found by Keep in Touch or Message Counter | File them in Orangeberry; additions only |
| Maven Central (#76) | Not scheduled (D4). Revisit only if the library gains users outside these apps |

---

## 3. Timeline

No date is fixed for 6.1. Proposal, to confirm when work starts:

| Target | lib-aeapps | Apps |
|---|---|---|
| January | 6.1.0-alpha.01 with the #81 APIs | Random Contact on 6.0.0, Comet beta (~17 Jan) and production (~31 Jan) |
| Early February | 6.1.0-beta / rc, validated by the first app that needs it | Keep in Touch development; Message Counter 6.1 migration |
| Mid to late February | **6.1.0** | Keep in Touch 1.0 with the Supporter purchase (end of February) |

#122 lands whenever its tooling is unblocked; it does not gate 6.1.0.

---

## 4. Loose ends outside the code

- Wiki: the Migration Guide page is updated; check Distribution (6.0.0 coordinates) and
  Codenames (Nannyberry released, Orangeberry next).
- Random Contact's beta.02 release is tagged `v6.0.0.0-beta.02` (four numbers); use the
  three-number form for the next tag.
- Release plan (RELEASE-PLAN-v6.md section 10) still says Keep in Touch starts "~11 Jan"; this page
  supersedes it.

## 5. Picking this up in a new session

1. `git fetch` and check out `orangeberry`; read this page, then the Orangeberry milestone.
2. Check Dependabot's open PRs against `orangeberry`.
3. For #122, look for a newer Dokka or Kotlin ABI validation first; otherwise start with #81.
4. Work on `claude/...` branches from `orangeberry`, one PR per issue, and close the issue by hand
   with a note after merging (PRs into a codename branch do not close issues).
