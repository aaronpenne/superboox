# Performance audit: switching apps and notes from the panel

This is a static audit. No device was attached, so nothing here was measured on a tablet. Every finding comes from reading the code. The timing lines listed under "How to measure" put real numbers in the debug report.

## Fixed in this branch

| # | Where | Problem | Fix |
|---|---|---|---|
| P | `NoteOpener.tick` | **Locked notes.** BOOX answers the open with a small PIN pop-up. The opener didn't recognize it. It waited for the editor (`DIRECT_WAIT_MS` 3.5 s), then fell back to walking the library with Back and taps. The still of the old screen (`OpeningCover`) sat over the prompt the whole time, for up to 12 s. | `PinPrompt.find` checks each tick for a password field, a number-password input, or a full 0–9 keypad in any non-keyboard window. When it finds one, it lifts the still and ends the job, and logs `PIN prompt … after N ms (why)`. |
| A | `NotesDb.query` | Opening a pinned note scanned BOOX's whole notes table 3–5 times in a row: `titleForId`, `findNoteId`, `folderPath`, `uniqueNames`. Building the panel scanned it again for each expanded folder pin and for Last Opened. | `Snapshot` reuses one read for 2 s. `forgetTitles()` clears it, and that runs whenever a Notes editor appears or a note is created. |
| B | `QuickAccessService.openBooxNote(pin)` | The steps ran in order: database lookup, then a 150 ms settle, then the screenshot (up to 1 s), then the open. | The lookup and the screen hold now run side by side. Logs `ready to open after N ms`. |
| C | `QuickAccessService.onAccessibilityEvent` | Every window-state event called `windows` (a cross-process call) before checking whether anything had changed. BOOX apps send these often. | If the app and activity are unchanged, it returns early. Exceptions: Notes and reading apps, and while a new note is armed, because they still need tracking. |
| D | `Launcher.appIcon` / `appLabel` | No cache. Icons for every dock and app pin were loaded from the package manager on each panel build. Reader window events looked up the label and compiled a regex each time. | A cache that's cleared on `PACKAGE_ADDED/REPLACED/REMOVED/CHANGED`. Icons are cached as `ConstantState`, so each view gets its own drawable. |
| F | `showPanel`, `NoteOpener.succeed` | There was no way to measure any of this. | Log lines: `built in N ms` and `opened "…" in N ms`. |

## Found, not fixed (needs a device to tune safely)

- **Fixed waits in the opener** (`NoteOpener` companion): `FIRST_DELAY_MS` 250, a `POLL_MS` 300 loop, and `REVEAL_DELAY_MS` 400 before the still lifts. That adds up to at least about 1 s even when BOOX opens a note instantly. The author tuned these for e-ink. Use the new timings to see how much of each open is waiting.
- **`refreshPanel()`** removes and re-adds the whole window, which on e-ink means a full redraw. Updating views in place would be a large refactor of `QuickAccessPanel`.
- **Panel build still queries the database on the main thread** (`QuickAccessPanel.kt` Last Opened folder, folder pins). With A these mostly hit the snapshot. Moving them off the main thread means restructuring the render.
- **`prefs.pins`, `Recents.list`, and the dock parse JSON** from SharedPreferences on every access. This is cheap per call but repeated across the panel build.
- **Accessibility config** (`accessibility_service_config.xml`): the `typeViewClicked` and `flagIncludeNotImportantViews` flags make Android deliver more events and build larger node trees for every app. This could explain the whole tablet feeling slow. Narrowing them could break clipboard capture or the opener, so it needs a device.

## How to measure

1. Install the build.
2. Open a few pinned notes (a locked one too) and apps from the panel.
3. Go to Settings → Help → Troubleshooting → Copy debug report.
4. Look for these lines:
   - `panel: shown over … (built in N ms)`
   - `note: ready to open after N ms`
   - `note: opened "…" in N ms`
   - `note: PIN prompt for "…" after N ms (…)`. If a locked note doesn't log this line, the report's screen dump shows what the pop-up contains, so the detection can be adjusted.
