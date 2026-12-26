# Future Me Design Tokens

## Color Palette
- **Night (`#14213D`):** Primary dark canvas background.
- **Obsidian (`#07090C`):** Dark Alter Ego backdrop surface only.
- **Panel (`#1F2F54`):** Elevated card/sheet surface (use subtle `1dp` low-opacity border, no heavy drop shadows).
- **Paper (`#EEF1F7`):** Primary text on dark; primary light-mode background.
- **Signal (`#FFC857`):** Solid current trajectory line, meaningful milestones, high-signal accents.
- **Promise (`#8EC5FF`):** Dashed intended trajectory line, Ideal Future Self rim accent.
- **Rest (`#B8A4E3`):** Planned rest, recovery mode, gentle comeback states.
- **Crimson (`#B3263E`):** Strictly scoped to Dark Alter Ego active focus accents—never used to mark missed days or guilt states.

## Typography
- **Fraunces (`res/font/fraunces_*.ttf`):** Editorial headings, trajectory reflections, milestone titles.
- **Inter (`res/font/inter_*.ttf`):** UI controls, labels, and all numeric metrics with `fontFeatureSettings = "tnum"`.

## Motion & Layout
- `8dp` base grid; `16dp` horizontal screen margins; `48dp` minimum touch target.
- All subtle breathing/particle motion must pause outside `Lifecycle.State.STARTED` and disable completely when `LocalReducedMotion.current == true`.
