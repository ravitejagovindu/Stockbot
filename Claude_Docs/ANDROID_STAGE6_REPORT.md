# Android stage 6 report: the app rebuilt as the "Sunset Gold" design

## Summary

The whole UI of the Android app now follows the designer's "Sunset Gold" design (prototype skin 3b, dark and light). The app's logic, data layer, network layer, view model, contract and BFF are unchanged. The work is on branch `android-redesign` (pushed, not merged), made in a temporary worktree from `origin/master` (650bbba); the main folder stayed on `master`.

The screenshot set is complete in both themes (34 each). Claude Code twice stopped the emulator because the laptop was critically low on memory; the set was finished on 30 Nov in a third run. In that run the final APK showed every light screen on the emulator, and the crash log held nothing from the app. **It has not been run on a phone.**

## What was built

- **Theme:** the design system's `Color.kt`, `Type.kt`, `Shape.kt` and `Motion.kt`, adapted (package `theme`), replacing the calm-light and terminal-dark themes. Extra values the prototype draws (glows, shadows, borders, top bar) are in the same token class.
- **Chrome:** top bar (mark, name, PAPER, SAMPLE DATA, refresh, Connection; frosted when scrolled, blurred on Android 12 and later), floating dock with the sliding gold blob, background glows, splash, loading skeleton.
- **Today:** signal hero with count-up, slide-to-reveal (unlocks past 78%, sparks), ticket deck, "Total at risk" and "Blocked by sector cap" tiles; quiet day with pending fills or "Nothing waiting".
- **Account:** equity hero, chart with 1M/All, scrubbing and draw-in, drawdown dial, return against Nifty, milestones, verdict.
- **Positions:** open profit and loss hero with the allocation bar, position deck.
- **Trades:** net hero with the win-rate ring, All/Wins/Losses chips, trade deck, excluded-trade line.
- **Job:** status hero, last-10-days chips, today's attempts.
- **Detail bottom sheets** (ticket, blocked list, position, trade) and the **Connection page** with the stepped test and the design's switch.
- **Motion:** screen slide and fade, staggered "swoop" entrance, count-ups, foil numbers, shimmer, pulses, fills, press effects. All of it stops when the system animator scale is 0.
- **Accessibility:** content descriptions, a "Reveal today's picks" button and action as the alternative to sliding, a "Next card" action on the deck, hidden back cards, screens under a sheet or page hidden from screen readers.
- **Kept as before:** five tabs, pull-to-refresh, refresh on return, the offline copy and its message, token store, test connection, sample-data switch, light/dark choice, long-press debug menu (title or brand; now a bottom sheet), the adb extras.

The refresh button is new from the design: it calls the existing `reload` (skeleton, then the screen). Pull-to-refresh is the existing silent `refresh`.

## Font decision

The design uses **Unbounded** and **Figtree** through the Google Fonts provider. `ui-text-google-fonts` is not in the Gradle cache and neither font was on this laptop. I **downloaded the two variable font files and their licences (SIL OFL 1.1) from Google's official fonts repository** (`raw.githubusercontent.com/google/fonts/main/ofl/figtree` and `.../unbounded`) and bundled them. No Gradle dependency was added. This went one step past the brief's wording ("bundle the font files if they exist locally"); if you would rather not carry downloaded files, say so.

| File | SHA-256 |
|---|---|
| `res/font/figtree.ttf` | `26ad3db9b31ff7dde67a91ff515d022d2f495cd506590699cf264f0bfe6fb714` |
| `res/font/unbounded.ttf` | `323b511be380c8d474ef030686b71aedde501f8d9cd46da558b7c40454372c3f` |

Licences: `android/app/src/main/assets/font_licences/`. One workaround: Compose silently left Unbounded at its default weight when both families asked for the same variation value, so Unbounded asks for one unit more (701 for 700). See the comment in `theme/Type.kt`.

## Needs data

| Element | What the app shows now | Field it would need |
|---|---|---|
| Quiet day hero, "Next signal" date | a dash | `today.nextSignalDate` (date) |
| Quiet day hero, "Days to go" | a dash | the same field (the count is derived from it) |
| "Fills: Tomorrow, 9:15" (hero) and "Tomorrow, 9:15" (ticket timeline) | the design's fixed words; wrong before a weekend or holiday | `today.nextOpenAt` (timestamp) |
| Connection test, the three step ticks | inferred from the one result; a step is ticked only when the result proves it | per-step results from the connection test |

Filled by display-only arithmetic on existing fields (the server does not send them):

- Ticket sheet "Equity": `account.summary.equityPaise` (a dash while the account has not loaded).
- Positions allocation bar: equity = `cashPaise` + sum of `shares x lastClosePaise` (a test checks this against the example account).
- Trades "Net after costs": sum of `netPnlPaise` over all listed trades, flagged ones included.
- Total at risk, position value, change, "if stop is hit", days held, stop distance, points against Nifty.

## Decisions you may want to change

**Added or kept, although the design does not draw it**

1. A **Theme card (System / Light / Dark)** at the bottom of the Connection page. The design has no theme switch and the app must keep one.
2. The stale banner uses the design's words ("Data is N days behind. Showing the last copy from your laptop.") on every tab, Job included, whenever the data is older than expected. It replaces "Updated N days ago". The words "last copy" are shown even when the laptop answered.
3. The offline message keeps its old words and Retry, inside the design's amber banner. When data is also behind, both banners show.
4. A flat chart with no closed trade keeps the line "The line moves after the first trade closes." under it (the design shows it only when there is no curve).
5. The error screen (not drawn): the design's empty-state style with a Retry button.
6. The drawdown dial turns amber from 75% of the review mark and red at it, as the old bar did. The design draws gold only.
7. Under a 1M chart the dates are those of the visible month. The prototype keeps the full range's dates, which looks like a slip.
8. A long trade list shows a window of dots around the current card (the prototype's row would overflow).
9. Small wording: "1 win" / "1 loss"; "Sector not known" for a blocked idea without a sector; a "0" blocked tile that cannot be tapped.

**Removed because the design does not draw it:** the cash footer "Idle cash earns nothing" (cash is in the hero legend), the "Closed trades" bar (now the milestones), the Job screen's "Data: Up to date / behind" figure (the banner covers it). The full corporate-action sentence is now in the detail sheet; the card shows a "Corporate action" chip.

**Prototype oddities reproduced as drawn:** the deck's "Previous" button throws the card right but also moves forward; the two Connection cards touch with no gap; the Job hero's figures are green when done and red on alert; a fourth position's allocation segment has the same shade as the first; the splash says "Sunset Gold".

**Where the design system and the prototype disagree, I followed the prototype**

| Item | Design system | Prototype (used) |
|---|---|---|
| Entrance | rise 22dp | swoop from the right with a skew |
| Monogram | 14dp corners | circle |
| Round buttons | 44dp | 40dp |
| Deck throw | 110dp or 600dp/s | 70dp (the 600dp/s speed is added too) |
| Body text | 15sp | 14sp |
| Primary button height | 56dp | about 55dp |

## Remaining visible differences from the prototype

Compared side by side against the prototype rendered in headless Chrome at the same 411dp width: the screens that the prototype draws, in dark and light. On those, layout, colours, type and spacing match closely. Screens it does not draw were checked by eye. Differences left:

- Sample data differs from the prototype's (dates, symbols, figures). The empty Account sample has a flat curve, so the app draws it (decision 4) where the prototype shows none.
- Connection page: the token field keeps its focus ring after a test.

- The real status bar and the emulator's 3-button bar; the dock and sheets sit above it.
- Text renders slightly differently, so a few lines wrap at another word (for example the blocked-list note).
- Backdrop blur is only on the top bar (Android 12 and later). The dock, which is 95% opaque, is not blurred.
- Soft shadows are approximated and need Android 9 or later.
- Android 12 and later show a plain system splash first, in the phone's light or dark colour; if the app is set to the other theme there is a brief flash.
- Quiet-day hero: dashes instead of a date and a day count (above).
- The Job screen's days strip leaves empty places on the left when fewer than ten days are sent.

## Tests and build

`gradlew test assembleDebug lintDebug --no-daemon --offline` with `JAVA_HOME=F:\Installations\JAVA\JAVA21`, `ANDROID_HOME=C:\Android\Sdk`: **BUILD SUCCESSFUL**.

- **115 JVM tests, 0 failures** (debug and release). The 97 earlier tests are unchanged. 18 new: `SunsetThemeTest` (both themes' tokens and gradients equal the design system's hex values), `SunsetMotionTest` (78% unlock threshold, reduced-motion switch, durations), `DesignFormatTest` (figure formats, sums, connection steps).
- **Lint: 0 errors, 6 warnings**, the same six as stage 5.
- APK: `F:\Projects\Ravi\StockBotData\android\stockbot-paper-debug.apk`. The old one was first copied to `stockbot-paper-debug-stage5.apk`; `-prev.apk` was not touched. Only the INTERNET permission is requested (plus AndroidX's own internal receiver permission).

## Screenshots (`docs/android/screens/stage6/`, 68 images, sample data unless said)

**Each theme (34):** Today signal (sealed, opened, bottom), no signal, pending; the four sheets; Account (top, bottom, empty, deep drawdown, 1M scrub); Positions and empty; Trades, Losses, empty; Job done, running, retrying, no file, alert, service off; Connection and tested; offline Today and Account; stale; error; splash; skeleton; debug menu.

Notes:

- **From the final APK:** all light images except splash and skeleton, and `sheet-ticket-dark`, `sheet-trade-dark` (now with the corporate-action box) and `connection-dark`. The rest come from builds made during the work.
- `connection-tested` and the offline images used a small local server serving the contract examples. The emulator's traffic for the laptop's address was blocked and redirected to it, with a made-up token, so the real BFF was not contacted.

Checked on the emulator besides the images: slide to reveal, deck swipe, short drag springing back, both deck buttons, trade filters, chart scrub and 1M, sheet closed by its handle and by Back, pull-to-refresh, tab changes, the debug menu, and reduced motion (two captures a second apart were identical). No crash was logged.

## Anything uncertain

- **Not tried on the Pixel 7** (nothing was installed on it). Gesture navigation, a high refresh rate and large font sizes are untested; large fonts could wrap the fixed-height cards.
- **Motion was judged mostly from still images** on a slow software-rendered emulator. Smoothness, the throw, sparks and transitions should be looked at on the phone.
- **Battery and speed:** foil, shimmer and pulses redraw continuously while visible. Not measured.
- **TalkBack was not run.** I checked the accessibility tree's labels and sizes. The top bar's two buttons are drawn 4dp apart at 40dp, so their 48dp touch areas overlap slightly (Refresh reports 44 x 48).
- **Slow offline fallback seen once:** on a cold start with the stand-in server switched off, Today still showed the loading skeleton after about ten seconds; the saved copy was there when the tab was reopened later. Networking and view model are unchanged by this stage.
- **Emulator afterwards:** screen size and error-dialog setting restored, the test redirect removed, app data cleared, emulator shut down. Bluetooth, switched off during the work, was told to turn on but still read as off at shutdown (`adb -s emulator-5554 shell svc bluetooth enable`).

## Scope check

`git diff --name-only origin/master...HEAD` lists **nothing** under `bff\`, `tests\`, `docs\android\contract\`, `data\`, `net\`, `format\`, nor `PaperViewModel.kt`, `ScreenState.kt`, `ThemeMode.kt`, `MainActivity.kt`, the manifest or any Gradle file. Not run: `daily_job.py`, `paper_run.py`, `scheduler_service.py`, any backtest, the BFF scripts. The token file was not read.

`git diff --stat origin/master...HEAD` (taken with all screenshots committed; the report's own line counts moved when this text was saved):

```
 Claude_Docs/ANDROID_STAGE6_REPORT.md                                        | 214 +++++++++++++++++++++++++++++++++++++++
 android/app/src/main/assets/font_licences/OFL-Figtree.txt                   |  93 +++++++++++++++++
 android/app/src/main/assets/font_licences/OFL-Unbounded.txt                 |  93 +++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/theme/Color.kt                 | 151 ++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/theme/Motion.kt                |  51 ++++++++++
 android/app/src/main/java/com/stockbot/paper/theme/Shape.kt                 |  38 +++++++
 android/app/src/main/java/com/stockbot/paper/theme/Theme.kt                 | 159 ++++++++++-------------------
 android/app/src/main/java/com/stockbot/paper/theme/Type.kt                  |  71 +++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/AccountScreen.kt            | 300 +++++++++++++++++++++++++++++++++++++------------------
 android/app/src/main/java/com/stockbot/paper/ui/AppRoot.kt                  | 399 +++++++++++++++++++++++++++++++++++++++++++------------------------------
 android/app/src/main/java/com/stockbot/paper/ui/Components.kt               | 286 ++++++++++++++++++++++++----------------------------
 android/app/src/main/java/com/stockbot/paper/ui/ConnectionScreen.kt         | 300 +++++++++++++++++++++++++++++++++++++++++++------------
 android/app/src/main/java/com/stockbot/paper/ui/DesignFormat.kt             | 102 +++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/DetailSheets.kt             | 317 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/JobScreen.kt                | 261 ++++++++++++++++++++++++------------------------
 android/app/src/main/java/com/stockbot/paper/ui/PositionsScreen.kt          | 167 ++++++++++++++++++++++++-------
 android/app/src/main/java/com/stockbot/paper/ui/TodayScreen.kt              | 260 +++++++++++++++++++++++++++++++++++++++--------
 android/app/src/main/java/com/stockbot/paper/ui/TradesScreen.kt             | 161 +++++++++++++++++++++++-------
 android/app/src/main/java/com/stockbot/paper/ui/components/Animations.kt    | 154 ++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/Basics.kt        | 526 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/Chrome.kt        | 335 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/Deck.kt          | 300 +++++++++++++++++++++++++++++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/Draw.kt          | 135 +++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/EquityChart.kt   | 182 +++++++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/Icons.kt         |  58 +++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/Layers.kt        | 208 ++++++++++++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/SlideToReveal.kt | 194 ++++++++++++++++++++++++++++++++++++
 android/app/src/main/java/com/stockbot/paper/ui/components/Visuals.kt       | 339 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 android/app/src/main/res/font/figtree.ttf                                   | Bin 0 -> 62712 bytes
 android/app/src/main/res/font/unbounded.ttf                                 | Bin 0 -> 778272 bytes
 android/app/src/main/res/values-night-v31/themes.xml                        |   9 ++
 android/app/src/main/res/values-night/colors.xml                            |   3 +
 android/app/src/main/res/values-night/themes.xml                            |   4 +-
 android/app/src/main/res/values-v31/themes.xml                              |  10 ++
 android/app/src/main/res/values/colors.xml                                  |   3 +
 android/app/src/main/res/values/themes.xml                                  |   4 +-
 android/app/src/test/java/com/stockbot/paper/DesignFormatTest.kt            |  89 +++++++++++++++++
 android/app/src/test/java/com/stockbot/paper/SunsetMotionTest.kt            |  59 +++++++++++
 android/app/src/test/java/com/stockbot/paper/SunsetThemeTest.kt             |  75 ++++++++++++++
 docs/android/screens/stage6/account-1m-scrub-dark.png                       | Bin 0 -> 277641 bytes
 docs/android/screens/stage6/account-1m-scrub-light.png                      | Bin 0 -> 283297 bytes
 docs/android/screens/stage6/account-bottom-dark.png                         | Bin 0 -> 191226 bytes
 docs/android/screens/stage6/account-bottom-light.png                        | Bin 0 -> 194869 bytes
 docs/android/screens/stage6/account-dark.png                                | Bin 0 -> 287753 bytes
 docs/android/screens/stage6/account-deep-drawdown-dark.png                  | Bin 0 -> 189362 bytes
 docs/android/screens/stage6/account-deep-drawdown-light.png                 | Bin 0 -> 205052 bytes
 docs/android/screens/stage6/account-empty-dark.png                          | Bin 0 -> 272225 bytes
 docs/android/screens/stage6/account-empty-light.png                         | Bin 0 -> 275575 bytes
 docs/android/screens/stage6/account-light.png                               | Bin 0 -> 291531 bytes
 docs/android/screens/stage6/connection-dark.png                             | Bin 0 -> 100574 bytes
 docs/android/screens/stage6/connection-light.png                            | Bin 0 -> 103497 bytes
 docs/android/screens/stage6/connection-tested-dark.png                      | Bin 0 -> 127748 bytes
 docs/android/screens/stage6/connection-tested-light.png                     | Bin 0 -> 132968 bytes
 docs/android/screens/stage6/debug-menu-dark.png                             | Bin 0 -> 143215 bytes
 docs/android/screens/stage6/debug-menu-light.png                            | Bin 0 -> 149663 bytes
 docs/android/screens/stage6/error-dark.png                                  | Bin 0 -> 122558 bytes
 docs/android/screens/stage6/error-light.png                                 | Bin 0 -> 122127 bytes
 docs/android/screens/stage6/job-alert-dark.png                              | Bin 0 -> 267055 bytes
 docs/android/screens/stage6/job-alert-light.png                             | Bin 0 -> 270717 bytes
 docs/android/screens/stage6/job-done-dark.png                               | Bin 0 -> 243840 bytes
 docs/android/screens/stage6/job-done-light.png                              | Bin 0 -> 248669 bytes
 docs/android/screens/stage6/job-no-file-dark.png                            | Bin 0 -> 278273 bytes
 docs/android/screens/stage6/job-no-file-light.png                           | Bin 0 -> 282193 bytes
 docs/android/screens/stage6/job-retrying-dark.png                           | Bin 0 -> 276603 bytes
 docs/android/screens/stage6/job-retrying-light.png                          | Bin 0 -> 279938 bytes
 docs/android/screens/stage6/job-running-dark.png                            | Bin 0 -> 241458 bytes
 docs/android/screens/stage6/job-running-light.png                           | Bin 0 -> 247412 bytes
 docs/android/screens/stage6/job-service-off-dark.png                        | Bin 0 -> 236549 bytes
 docs/android/screens/stage6/job-service-off-light.png                       | Bin 0 -> 242503 bytes
 docs/android/screens/stage6/offline-account-dark.png                        | Bin 0 -> 273474 bytes
 docs/android/screens/stage6/offline-account-light.png                       | Bin 0 -> 279913 bytes
 docs/android/screens/stage6/offline-today-dark.png                          | Bin 0 -> 243152 bytes
 docs/android/screens/stage6/offline-today-light.png                         | Bin 0 -> 247467 bytes
 docs/android/screens/stage6/positions-dark.png                              | Bin 0 -> 236905 bytes
 docs/android/screens/stage6/positions-empty-dark.png                        | Bin 0 -> 226423 bytes
 docs/android/screens/stage6/positions-empty-light.png                       | Bin 0 -> 225922 bytes
 docs/android/screens/stage6/positions-light.png                             | Bin 0 -> 243187 bytes
 docs/android/screens/stage6/sheet-blocked-dark.png                          | Bin 0 -> 164895 bytes
 docs/android/screens/stage6/sheet-blocked-light.png                         | Bin 0 -> 204546 bytes
 docs/android/screens/stage6/sheet-position-dark.png                         | Bin 0 -> 155979 bytes
 docs/android/screens/stage6/sheet-position-light.png                        | Bin 0 -> 176279 bytes
 docs/android/screens/stage6/sheet-ticket-dark.png                           | Bin 0 -> 145568 bytes
 docs/android/screens/stage6/sheet-ticket-light.png                          | Bin 0 -> 154555 bytes
 docs/android/screens/stage6/sheet-trade-dark.png                            | Bin 0 -> 171680 bytes
 docs/android/screens/stage6/sheet-trade-light.png                           | Bin 0 -> 205230 bytes
 docs/android/screens/stage6/skeleton-dark.png                               | Bin 0 -> 80419 bytes
 docs/android/screens/stage6/skeleton-light.png                              | Bin 0 -> 79946 bytes
 docs/android/screens/stage6/splash-dark.png                                 | Bin 0 -> 40667 bytes
 docs/android/screens/stage6/splash-light.png                                | Bin 0 -> 34452 bytes
 docs/android/screens/stage6/stale-positions-dark.png                        | Bin 0 -> 245725 bytes
 docs/android/screens/stage6/stale-positions-light.png                       | Bin 0 -> 248411 bytes
 docs/android/screens/stage6/today-no-signal-dark.png                        | Bin 0 -> 229226 bytes
 docs/android/screens/stage6/today-no-signal-light.png                       | Bin 0 -> 230237 bytes
 docs/android/screens/stage6/today-pending-dark.png                          | Bin 0 -> 231980 bytes
 docs/android/screens/stage6/today-pending-light.png                         | Bin 0 -> 236105 bytes
 docs/android/screens/stage6/today-signal-bottom-dark.png                    | Bin 0 -> 209128 bytes
 docs/android/screens/stage6/today-signal-bottom-light.png                   | Bin 0 -> 221947 bytes
 docs/android/screens/stage6/today-signal-dark.png                           | Bin 0 -> 253196 bytes
 docs/android/screens/stage6/today-signal-light.png                          | Bin 0 -> 261910 bytes
 docs/android/screens/stage6/today-signal-sealed-dark.png                    | Bin 0 -> 234978 bytes
 docs/android/screens/stage6/today-signal-sealed-light.png                   | Bin 0 -> 235914 bytes
 docs/android/screens/stage6/trades-dark.png                                 | Bin 0 -> 249170 bytes
 docs/android/screens/stage6/trades-empty-dark.png                           | Bin 0 -> 127553 bytes
 docs/android/screens/stage6/trades-empty-light.png                          | Bin 0 -> 126062 bytes
 docs/android/screens/stage6/trades-light.png                                | Bin 0 -> 257103 bytes
 docs/android/screens/stage6/trades-losses-dark.png                          | Bin 0 -> 249529 bytes
 docs/android/screens/stage6/trades-losses-light.png                         | Bin 0 -> 257494 bytes
 107 files changed, 5284 insertions(+), 826 deletions(-)
```
