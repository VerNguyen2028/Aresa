# Aresa interface font

`InterVariable.woff2` is the unmodified Inter v4.1 variable Roman font by The Inter Project Authors. It supports weights 100–900, optical sizing, and Vietnamese characters.

- Project: https://rsms.me/inter/
- Pinned binary: https://raw.githubusercontent.com/rsms/inter/v4.1/docs/font-files/InterVariable.woff2
- License source: https://raw.githubusercontent.com/rsms/inter/v4.1/LICENSE.txt
- Retrieved: 2026-10-15
- License: SIL Open Font License 1.1, included in `OFL.txt`.

The font is loaded locally through `next/font/local` in `src/app/layout.tsx`. The production site serves it from its own static assets; it does not request a remote font stylesheet. Display uses `swap` with an adjusted Arial fallback.

Typography weights are defined in `globals.css`: regular 400, medium 500, semibold 600, bold 700, and brand/display 750. Body copy uses 18–19px with comfortable line spacing; headings, navigation, labels and buttons have distinct weights.
