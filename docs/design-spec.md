# SyncHela mobile: design spec (matching synchela-web)

Source of truth: `synchela-web/css/tokens.css`, `components.css`, `layout.css`, `polish.css`,
`assets/icons.svg`, and the 22 screenshots in `synchela/What we want/`.
Web CSS px map 1:1 to dp (1rem = 16).

## 1. Theme

- Follows the phone's light/dark setting. A choice in Settings ("Dark Appearance") overrides it
  and is remembered on the device. Same rule as the web.
- Font: **Manrope** (the web's own font file, OFL licence), weights 500–800.

### Colours

| Token | Light | Dark | Used for |
|---|---|---|---|
| bg | #FFFFFF | #0C120F | screen background |
| surface | #FFFFFF | #141D18 | cards, nav bar, sheets |
| surface-2 | #EDF4EF | #1C2721 | soft buttons, chips, tiles, inactive nav icons |
| line | #DCE9E1 | #27362E | dividers, tile borders |
| ink | #121A16 | #EEF5F1 | main text, primary button background |
| on-ink | #FFFFFF | #0F1713 | text on primary button |
| ink-2 | #43544B | #B8C9BF | secondary text |
| ink-3 | #64756C | #8FA398 | muted text, eyebrows |
| accent | #139F72 | #2CC793 | links, active tab, focus ring |
| accent-wash | #DCF3EA | #163328 | |
| hero | gradient 145° #16A87A → #108A63 | #158F68 → #0E684B | hero cards |
| hero-foot | #083627 @34% | #052017 @48% | hero bottom strip |
| hero-tile / ink | #FFFFFF / #108A63 | #141D18 / #34D399 | hero action buttons |
| pos / pos-ink / pos-wash | #16A34A / #0B7A3C / #DCF3E6 | #34D07A / #5FE39A / #12301F | money in, good change |
| neg / neg-ink / neg-wash | #E5484D / #C42B31 / #FDEAEA | #F0686D / #FF8C90 / #3A1A1C | money out (red), bad change |
| warn / warn-ink / warn-wash | #D99A1B / #7A5200 / #FFF3D6 | #E8B13C / #F0C668 / #33290F | savings accounts, 80% budget |
| track | #CFE0D6 | #26352D | progress bar background |

Category badge tones (background / icon), light, then dark:
olive #EEF4D4/#4C5C16 · #3F4A19/#D8EF7A; green #DCF3DE/#1B5E20 · #1E4620/#9BE79D;
emerald #D8F2E0/#165B2B · #1A4326/#8BE3A1; amber #F9F2CF/#6D5E0E · #4A4314/#F2DE6D;
teal #D9F3E8/#155C3E · #1B4332/#8CE4B8; brown #F8EAD8/#754612 · #4F3212/#F3BD79;
coral #FAE2DF/#822C24 · #542824/#F4A49C; cyan #D9F0F5/#135867 · #16444E/#8AD8EA;
purple #EBE4F9/#4C317D · #3E2D5C/#CBB6F7.
Which tone and icon a category gets uses the web's name rules (`category-badge.js`), already ported.

A soft accent glow (13% accent, radial) sits behind the top of every screen.

### Type (sp)

xs 12 · sm 13 · base 15 · lg 18 · xl 24 · 2xl 36.
Money figures use tabular digits and weight 800 with slight negative letter-spacing.
Titles 700–800; labels 600.

### Shape and depth

- Cards: radius 24, padding 16, white with a soft shadow in light; a 1px faint outline in dark.
- Tiles (icon squares): radius 14 (category tiles 11); circles for category badges (40).
- Pills: fully round. Buttons 44 high; primary = ink background, soft = surface-2.
- Bottom sheets: top corners 28, padding 24, dimmed and blurred backdrop.

## 2. Icons

All 39 icons in `icons.svg` become Compose vector icons: 24×24, 1.75 stroke, round caps.
This replaces every dot. List: home, list, camera, chart, gauge, plus, contrast, arrow-up,
arrow-down, income, expense, wallet, transfer, message, bank, cash, phone, logout, chevron-left,
chevron-right, tag, edit, trash, close, utensils, car, bolt, sim, piggy, card, cart, health, film,
repeat, briefcase, gift, education, settings, user.

## 3. Shell (every main screen)

- **Header**, 3 columns:
  - Left: avatar circle (accent, initial). On Home it becomes the pill
    "Good afternoon / Brian" on surface-2.
  - Centre: on Home, the SyncHela logo in a white circle; elsewhere, the screen title (18, 800).
  - Right: sync status dot in a white circle (green = synced, amber = pending), then a gear
    button that opens Settings.
- **Bottom bar**: floating white pill, 12 from the screen edges, with the nav shadow and 8 padding.
  - Five 48-high round buttons: Home, Ledger, Insights, Budgets, Categories.
  - Inactive: icon only, on surface-2.
  - Active: icon plus label, accent text on a 16% accent wash.
  - It slides away while scrolling down and returns on scroll up, as on the web.
- **Period control**, placed per screen as on the web rather than in one top bar:
  - "Month ▾" granularity pill (30 high, white, small shadow).
  - "‹ December ›" month stepper (28×30 buttons, ink-2 arrows; forward disabled at today).
- Screens open with the web's short fade-and-rise animation.

## 4. Screens

### Home
1. Header with the greeting pill.
2. Hero card:
   - "Available balance", 36 figure, "2 liquid wallets" pill top-right.
   - 4 action buttons on white pills (48 high): Add, Transfer, Scan, Insights.
   - Foot strip: "Total saved (5 accounts)" with the amount.
3. "Accounts" with "See all":
   - 2×2 grid of account tiles: radius 20, 1px line, icon circle 28 coloured by type
     (M-Pesa green, bank blue, savings amber, cash purple), name, pencil.
   - Amount 15/800 with a trend arrow (green up, red down).
4. Period row: "Month ▾" left, "‹ December ›" right.
5. Net Pay and Deductions pills (white, rounded, icon tile).
6. 2×2 stat cards: Income, Expenses, Saved this month, Fees.
   - Each has an icon tile, label, value 18/800.
   - Change chip ("↓ 29.3%" on a red or green wash; the colour means good or bad, the arrow
     means direction), then "vs 1–10 Nov" or "Nothing to compare yet".
7. "Recent activity" card with "View all": transaction rows.

### Transaction row (Home, Ledger, Category)
- 40 circle category badge (tone plus icon; transfers show ⇄ on the emerald wash).
- Title 700, one line; meta "M-Pesa to Ziidi · 10 Dec" in ink-2.
- Amount right-aligned: "KES 292.00" for a transfer, red "-KES 60.00" out, green "+KES 65.00" in.
- 1px line between rows.

### Ledger
- Title "Ledger", then the "Month ▾" pill.
- One card holds:
  - "Transactions / 53 entries" with "‹ December ›" on the right;
  - a search field on surface-2 ("Search Spotify, Kenya Power, Nai…"), green outline when
    focused, ✕ to clear;
  - side-scrolling chips All / Spending / Income / Transfers (active = ink);
  - rows grouped by day: header "THU, 10 DEC" (ink-3, caps) with the day's net on the right.
- While searching, a "spotlight" card shows money sent and received for that name, all time.

### Budgets
1. Title, "Month ▾", then the row "Monthly view (2026-12)" with "‹ December ›".
2. Hero:
   - "Monthly budget (2026-12)", big figure, "1 budgeted category" pill.
   - Foot strip "Spent: KES 0 · Remaining: KES 1,500".
3. "Monthly Net Pay & Deductions" card:
   - Heading with "Gross KES 60,000/mo · 24.1% deducted" and an Edit button.
   - Inset box on surface-2: net take-home in green with "/day · /hr"; total deductions in red.
   - PAYE / SHIF / NSSF / Housing Levy lines with their rates.
   - "Allocated to month budgets" line, an unallocated amount, and a progress bar.
4. "Expense categories" card ("Monthly caps · 80% & 100% alerts", "+ Add"):
   - 2-column tiles: badge, name, "KES spent", chevron.
   - Under each: a meter with "% used", or "No limit".
   - Tap opens the limit sheet: Save monthly budget, Remove budget limit.

### Insights
No web screenshot was sent. I'll follow the web's Insights CSS with the same cards, colours and
type as above.

### Categories
- Subtitle "Tap a category to view entries" with the "Auto-categorize past" soft pill.
- "Expense 23" and "Income 7" cards, each with "+ Add":
  - 2-column category tiles (surface-2, 1px line, radius 16, badge 36);
  - "See all (23)" soft button.
- "+ Add" opens a bottom sheet: name field, optional monthly budget (expense only),
  "Create category" primary button, ✕ to close.

### Category detail
- ← back, name (lg), "Expense category · 4 Aug – 18 Nov".
- Edit and delete round buttons (delete in red on red wash).
- Stats card in 2×2: total in, total out, different accounts (with names), number of entries.
- "Transactions" card: "100 shown", ＋, and day-grouped rows.

### Transaction detail
- ← "Transaction"; an ↗ share/open button on the right.
- Centre:
  - 64 circle icon;
  - title with ›;
  - amount 36/800;
  - "Moved to Ziidi";
  - "10 Dec 2026 · 11:32 am · M-Pesa → Ziidi".
- "Details" card, rows with a 40 tile icon each: Account, Reference code (copy button),
  Transaction fee, Balance after.
- "Your notes" card: Name ✎, Note ✎, "Count in totals" switch. These are Phase 3; until then
  they're shown read-only.

### Settings and Account (Phase 4, layout fixed now)
- Grouped white cards of "hub rows": 48 circle tinted icon, title 700, subtitle ink-2 cut to one
  line, chevron, toggle or badge on the right.
- Section eyebrows: "Plan & Billing", "Account & Preferences", "Security & Account".
- Danger rows in red.

### Sign-in screens
Already restyled to match. Not touched in this phase.

## 5. Open points (my assumptions; correct me)

1. The account-tile **trend arrows** and the **% change chips** need last period's numbers.
   I'll use what the overview API already returns. If it doesn't have per-wallet trends, the
   arrows are left out rather than guessed.
2. **Insights**: no web screenshot, so as described above.
3. **Add / Transfer / Scan** buttons appear now; they open "coming soon" until Phase 3–5.
4. **Dialogs become bottom sheets** everywhere (new category, budget limit, rename, salary),
   matching the web.
5. The **avatar** shows the initial only. Photos come with Account in Phase 4.
