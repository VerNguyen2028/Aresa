# Aresa company/admin UI audit

Scope: employer and administrator interfaces only. Existing ocean-blue brand, Inter, demo content, role routing and company approval policy are preserved. No backend connection or real browser profile was used.

## Method

- Fully read Taste Skill and `references/app-screens.md`, project `AGENTS.md` and installed Next.js CSS guide.
- Existing-brand direction: Accent ladder, seed `1297073108`, `--keep palette,type`; product face is the existing blue Aresa identity and company-specific verification state.
- Captured 1440×900, 768×900 and 390×900 for `/admin`, `/admin/accounts`, `/admin/requests`, `/company/jobs`, `/company/verification`, `/company/posts`, `/company/posts/new`.
- Company captures include pending approval and approved states. Approval was made using the real demo admin review form in a separate browser context, followed by logout and company login. User browser storage was not touched.
- Official Taste `probe`, `frame`, `layout`, `app`, `colourShare`, `judge`, `judgeLayout`, `judgeApp` and `APP_SKIP` were imported unchanged and evaluated on the authenticated pages. Raw measurements and findings are in each capture phase's `taste.json`.

## Questions and changes

- Admin overview: which reports and business requests require action? At 768px the persistent 195px sidebar plus desktop navigation left two ~238px-wide cards, wrapping identities and headings excessively. The workspace now uses the existing menu drawer through 1100px; under 800px paired overview panels stack.
- Company jobs: which listings and applications need attention? The same tablet navigation collision is removed. On phones the three KPIs are label/value rows rather than squeezed columns; counts remain tabular and unchanged.
- Company verification: has verification been approved and what is next? At 768px the three-line company header was taller than the bar and its top text was clipped. The compact company/status header now applies to tablets too. Completed step circles use neutral surfaces and green checks, retaining semantic completion while avoiding competing tinted icon boxes.
- Company posts/editor: what has the company shared and how will the new post appear? Content and live preview work; no functional change was required.
- Resting workspace cards/nav no longer cast overlay-like shadows. The active sidebar item uses a pale blue selection with dark brand text.

## Verification

- At 768 and 390px for admin and approved company: menu opens; selecting a destination navigates and closes it (`aria-expanded=false`).
- Admin requests and company jobs show their empty state after a nonmatching search.
- Entering company post content updates the live preview and enables publish; no post was published.
- All captured routes keep document width equal to viewport width. Tables, tabs and multi-image posts intentionally scroll inside their own containers.
- Prettier check and `git diff --check` pass for both edited files.
- Static Taste lint: 0 FAIL; 3 lexical shadow WARNs are `box-shadow: none` declarations, not actual shadows. Browser panel measurements report no heavy/soft shadows after the change.

## Deliberate limits and accepted findings

- `placeholder-data` on admin accounts comes from reserved `example.com` addresses in intentional demo accounts. A real person's email must not be invented to satisfy that rule.
- A verification instruction aside is independently sized to its content. Stretching it to the form would add blank space; its differing bottom edge is intentional.
- The live preview remains shorter than its editing form while empty; it grows with actual input. Matching those heights would create a large empty preview.
- A short requests queue leaves empty canvas rather than inventing requests.
- Existing role/status sublabels produce up to 11 text sizes on certain company screens. Kept to retain existing legible company-status hierarchy; no text is below 11px.
- This audit does not claim full data-state coverage or backend/security testing. Parent task handles shared styles, candidate/landing views and production-build validation.

## Owned source changes

- `src/components/workspace-shell.css`
- `src/features/company-verification.css` (only compact-header breakpoint and completed-step surface; other existing modifications predate this audit)
