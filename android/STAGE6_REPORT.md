# Android stage 6: Sunset Gold redesign

Branch `android-redesign-v2` (the name `android-redesign` was already taken by an earlier attempt of 30 Nov, which is untouched), built in a temporary worktree from origin/master. Only files under `android/` changed. No repository, parser, model, network, token-store or view-model class changed; `MainActivity` only gained the construction of the swipe-preference store.

## What was built
The designer's 2 Dec design system and prototype skin 3b, dark and light: theme (Color, Type, Shape, Motion), splash, top bar (logo, SAMPLE DATA tag, refresh, avatar), floating dock with gold blob, five screens (Today signal day with slide-to-reveal, deck and list; Today quiet day; Account with scrubbable chart, gauge, milestones; Positions; Trades with filters; Job), the risk and reward bar and ticket cards, detail sheets (suggestion, blocked, position, trade), profile sheet, Connection page (full page), loading skeleton, error, empty and stale states, count-up and foil numbers, staggered entry, press feedback. The designer's `DeckSpec` and `decideRelease` are used unchanged. Swipe, arrows and accessibility actions (next, previous, show list, reveal) are all there; all motion is off when the system animation scale is 0.

## Font decision
No font library is in the offline Gradle cache and the Google-Fonts provider needs Play services, so the two open fonts (SIL OFL 1.1, licences in `android/FONT_LICENSE_*.txt`) are bundled as variable TTFs in `res/font`. **Deviation:** on the Android 12 emulator, Figtree drawn at wght 700 (or 800) came out at the lightest weight, whatever I tried (several probes). Bold is therefore drawn at **wght 680**, with a distinct axis value per entry, which renders correctly. Unbounded is declared 800 at wght 800 (design: 700). The Figtree file is bundled four times (one per weight) because of this. Not verified on the Pixel 7.

## Needs data (no existing field, shown as a neutral value)
- Profile name and avatar initial: shows "StockBot" and "S". Needs an owner display name.
- Today quiet day "Next signal" date and "Days to go": show "—". Need `nextSignalDate` and `daysToNextSignal` on `/v1/today`.
- Connection summary in the profile ("Using sample data" / "Connected to your laptop" / "Can't reach your laptop") comes from the sample switch and the offline state, not from a live test.
- Ticket detail "Equity" comes from the Account data (a dash until it has loaded); `/v1/today` has no equity.
Computed in the UI from existing fields: net after costs (sum of trades), open P&L (sum), allocation shares (value at last close plus cash), held days, R levels, "pts vs Nifty".

## Relocated
- Light/dark: from the top-bar "Theme" menu into the profile sheet as Dark / Light pills. The old "System" option is no longer offered (a stored SYSTEM still follows the phone until a pill is tapped).
- Connection: from the top-bar link into the profile sheet's Connection row; it opens as a full page with a back button (the old "Done" button).
- Debug menu: long-press now on the "StockBot" logo text (it was the old title). adb extras unchanged.
- New UI-only state: swipe direction (DataStore key `swipe_next_is_left`), cards or list, card position, trades filter, chart range, revealed state (rememberSaveable).

## Tests and results
`gradlew test assembleDebug lintDebug --no-daemon --offline`: BUILD SUCCESSFUL. **127 JVM tests, 0 failures** (97 before, 30 new: both themes' token hex values against the design, the 78% slide threshold, every `decideRelease` branch incl. both swipe directions, fast fling and vertical vs horizontal, card stack poses, R-level arithmetic, reduced-motion switch, design formatting). Two old tests changed only for the moved palette constants (`Palette` to `SunsetLight/SunsetDark`, `warning` to `warn`). Lint: 0 errors, 11 warnings (5 dependency notices, backup rules, and 5 "offset lambda" notices in my animated dock/buttons).
Screenshots: `android/docs/screens/stage6/` (41 images, dark and light, emulator Nexus 5X API 31): sealed and revealed Today, deck scrolled, list, suggestion detail, quiet day, Account (hero, chart, gauge, milestones, empty chart, stale, deep drawdown), Positions and Trades (deck/list, empty), Job Done and Retrying, profile sheet, Connection, error. The loading skeleton, blocked/position/trade detail sheets and the light Connection page were built but not captured.
APK: `F:\Projects\Ravi\StockBotData\android\stockbot-paper-debug.apk`. The existing `-stage5.apk` (the real stage 5 build, 25 Nov) was kept as is; the previous `stockbot-paper-debug.apk` (an earlier redesign build of 30 Nov) was saved as `-redesign-v1-nov30.apk`.

## Remaining visible differences / uncertain
- Bold weight 680 and Unbounded 800 (above). Entry animation has no 6-degree skew (Compose layers cannot skew). No backdrop blur on the top bar and dock.
- Monograms are 14dp rounded squares (design system); the prototype draws circles.
- Money keeps the app's formatter (paise shown when not whole); the prototype rounds to rupees.
- Stale and offline wording kept as today ("Updated N days ago", "Can't reach your laptop. Showing data from ..."), not the prototype's sentence. Drawdown gauge turns warn/loss near the review mark (existing behaviour).
- The Connection test shows its single result line, not the prototype's animated steps. "No trades here / Nothing matches this filter." is my own wording for an empty filter.
- Soft shadows use a blur filter: heavy on the software emulator (cold start 18 s there); not measured on a phone.
- Nothing was installed on the Pixel; screenshots are from the emulator.

## Diff stat against origin/master (screenshots omitted)
```
android/FONT_LICENSE_Figtree.txt                   |  93 +++
android/FONT_LICENSE_Unbounded.txt                 |  93 +++
.../main/java/com/stockbot/paper/MainActivity.kt   |   5 +-
.../java/com/stockbot/paper/format/DesignFormat.kt |  40 ++
.../main/java/com/stockbot/paper/theme/Color.kt    | 129 +++++
.../main/java/com/stockbot/paper/theme/Motion.kt   |  69 +++
.../main/java/com/stockbot/paper/theme/Shape.kt    |  24 +
.../main/java/com/stockbot/paper/theme/Theme.kt    | 119 +---
.../src/main/java/com/stockbot/paper/theme/Type.kt |  53 ++
.../java/com/stockbot/paper/ui/AccountScreen.kt    | 235 ++++----
.../src/main/java/com/stockbot/paper/ui/AppRoot.kt | 278 ++++-----
.../main/java/com/stockbot/paper/ui/Components.kt  | 199 -------
.../java/com/stockbot/paper/ui/ConnectionScreen.kt | 193 +++---
.../src/main/java/com/stockbot/paper/ui/Details.kt | 262 +++++++++
.../main/java/com/stockbot/paper/ui/JobScreen.kt   | 283 +++++----
.../java/com/stockbot/paper/ui/PositionsScreen.kt  | 155 +++--
.../java/com/stockbot/paper/ui/ProfileSheet.kt     | 148 +++++
.../main/java/com/stockbot/paper/ui/ScreenKit.kt   | 219 +++++++
.../java/com/stockbot/paper/ui/SwipePreference.kt  |  25 +
.../main/java/com/stockbot/paper/ui/TodayScreen.kt | 212 +++++--
.../java/com/stockbot/paper/ui/TradesScreen.kt     | 162 ++++--
.../com/stockbot/paper/ui/components/Basics.kt     | 644 +++++++++++++++++++++
.../com/stockbot/paper/ui/components/Chrome.kt     | 400 +++++++++++++
.../java/com/stockbot/paper/ui/components/Deck.kt  | 594 +++++++++++++++++++
.../stockbot/paper/ui/components/DeckGestures.kt   |  56 ++
.../java/com/stockbot/paper/ui/components/Icons.kt |  73 +++
.../com/stockbot/paper/ui/components/Layers.kt     | 180 ++++++
.../com/stockbot/paper/ui/components/Visuals.kt    | 588 +++++++++++++++++++
android/app/src/main/res/font/figtree_w400.ttf     | Bin 0 -> 62712 bytes
android/app/src/main/res/font/figtree_w500.ttf     | Bin 0 -> 62712 bytes
android/app/src/main/res/font/figtree_w600.ttf     | Bin 0 -> 62712 bytes
android/app/src/main/res/font/figtree_w700.ttf     | Bin 0 -> 62712 bytes
android/app/src/main/res/font/unbounded.ttf        | Bin 0 -> 778272 bytes
android/app/src/main/res/values-night/themes.xml   |   4 +-
android/app/src/main/res/values/themes.xml         |   4 +-
.../java/com/stockbot/paper/DeckAndLogicTest.kt    | 226 ++++++++
.../java/com/stockbot/paper/DesignTokensTest.kt    | 109 ++++
.../test/java/com/stockbot/paper/JobStatusTest.kt  |   7 +-
.../java/com/stockbot/paper/ScenarioStateTest.kt   |  13 +-
.../screens/stage6/account-chart-gauge-dark.png    | Bin 0 -> 436471 bytes
.../screens/stage6/account-chart-gauge-light.png   | Bin 0 -> 342649 bytes
.../screens/stage6/account-deep-drawdown-dark.png  | Bin 0 -> 637709 bytes
.../screens/stage6/account-milestones-dark.png     | Bin 0 -> 287456 bytes
.../screens/stage6/account-milestones-light.png    | Bin 0 -> 306736 bytes
.../screens/stage6/profile-sheet-scrolled-dark.png | Bin 0 -> 202230 bytes
.../screens/stage6/today-signal-deck-light.png     | Bin 0 -> 763482 bytes
.../stage6/today-signal-deck-scrolled-dark.png     | Bin 0 -> 500634 bytes
.../stage6/today-signal-deck-scrolled-light.png    | Bin 0 -> 522711 bytes
.../screens/stage6/today-signal-list-light.png     | Bin 0 -> 239584 bytes
.../screens/stage6/today-signal-sealed-dark.png    | Bin 0 -> 618149 bytes
.../screens/stage6/today-signal-sealed-light.png   | Bin 0 -> 625701 bytes
80 files changed, 4975 insertions(+), 919 deletions(-)
```
