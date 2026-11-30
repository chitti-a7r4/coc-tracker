# Clash Ledger 1.5.0

Changes since the 1.4.0 release.

## All-villages widget & per-widget switching

- **Next Upgrades Across All Villages.** Added a standalone widget showing your five soonest active timers across all saved villages, with item artwork, village names, countdowns, and tap-to-open links directly into that village’s upgrade editor. Available from **Add widget** and the Android home-screen / lock-screen widget picker.
- **Per-widget `All 5 ▸` / `Village ▸` toggle.** When 2+ villages are saved, tap **All 5 ▸** directly on any village widget (compact or detailed) to flip that individual widget between your selected village and the next five completions across all accounts—without losing your widget layout or affecting other widgets.
- **Separate Home Village and Builder Base.** Enable **Settings → Appearance & widget layout → Separate Home Village and Builder Base in widgets** for extra spacing between bases in single-village widgets and a divider line in all-villages lists.

## Compact widget & crafted defense polish

- **Centered icon framing.** Compact widget icons center on the item artwork inside the progress ring without cropping heroes or buildings, with progressive downsampling for high-resolution sprites and clean margins inside the ring.
- **Inline compact header.** Restored the compact header button layout with tighter spacing so village names remain readable on narrow widgets.
- **Crafted defenses.** Module upgrades for **Hot Candle**, **Hero Hunter**, **Cake-A-Pult**, and **Crafting Station** show the defense artwork (with trimmed ground shadows so compact icons sit centered) and module name. Existing imported timers with generated labels update automatically while preserving custom labels.

## Helper availability & Star Bonus tracking

- **Linked helper availability.** Reads helper cooldowns across the JSON `helpers` list and shows one live **Helpers** status header (`Available now`, `Ready in …`, or `Active · … left`) on the **Potions & Helpers** card and in **Boosts & helpers**.
- **Helper availability notification.** Enable **Helper availability** under **Settings → Alarms & notifications** to receive an alert when your linked helpers finish cooling down.
- **Star Bonus tracker.** Added a manual **Star Bonus** card (for Home Village’s 24-hour cycle, stacking up to **2/2**, since game exports omit Star Bonus). Includes a one-tap **Claim 1** button that starts a 24h cycle from `2/2` or preserves the running second timer from `1/2`, per-village persistence across JSON re-imports, and an optional **Star bonus** notification for `1/2` ready and `2/2` stack full.

## Testing and compatibility

- Requires Android 8.0 or newer (targets Android 16).
- Automated JVM suite includes **114 unit tests** covering Star Bonus stacking, linked helper availability and reminders, cross-village upcoming queues, crafted-defense labeling, TH1–19 imports, loot planning, and countdown formatting. [Validation details](VALIDATION.md)
