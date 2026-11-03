# Aresa UI audit

Scope: existing frontend, ocean blue brand, Inter, demo data and current role boundaries. No API integration. Preserve the user's compact hero, job-market section, horizontal photographs, and hidden feed/jobs greetings. The existing-design exception takes precedence over replacing the layout with a newly drawn template. The `quiet-instrument` deal supplies restraint only; its narrow-column layout and different imagery conflict with the approved reference.

Inventory: job/city search with work/hire intent, a keyboard-controlled opportunity chart, industry/location demand, CV and network entry points, and separate verified-company/admin workspaces. On this page, Aresa's career search and market demonstration become the starting point for choosing a next step. The live controls are search intent, keyword/location and the two charts; avoid decorative interaction.

## Round 0

Seen in one second: a career network with a large photo and a job search form.
Idea: a clear route from career exploration to an account; blue market demonstration supports it.
Live thing: search routes preserve the visitor's keyword, location and recruiting intent through login.
Layout words: photo hero, dashboard fragment, category links, three horizontal photographs, employer CTA, footer.

Scores: design 25/40, usability 20/30, creativity 10/20, content 8/10 = 6.3/10, capped at 6 because the baseline inspector has FAIL findings. This is a subjective visual assessment, not a product benchmark.

Top three:

1. `before/landing/mobile-fold.jpg`: the eyebrow and vertical spacing push search low on the screen. Delete redundant labels and tighten the mobile lead-in while retaining readable type.
2. `before/landing/tablet-page-01.jpg`: chart labels shrink to 7–8 rendered pixels. Use readable chart geometry and responsive KPI layout without changing data or keyboard controls.
3. `before/landing/desktop-page-01.jpg`: repeated outlined icon cards, gradients, shadows and tiny mock-CV text compete with photographs. Flatten surfaces, remove decorative labels/rings, and reuse the credited real planning photograph.

Additional audit: member and company/admin screens at 1440, 768 and 390 pixels using isolated demo sessions. Fix concrete clipping, crowded navigation and spacing; retain user-approved behavior.

## Final round

Seen in one second: a readable career search with real people, followed by a clear blue market demonstration.
Idea and layout: retained from the approved design; less decorative framing and a consistent dark text hierarchy.
Live thing: work/hire search preserves drafts through login; market charts retain keyboard exploration and group selection. The hero photograph drifts slowly without delaying text; reduced motion stops it.

Scores after viewing every final landing fold and page sheet: design 31/40, usability 26/30, creativity 12/20, content 8/10 = 7.7/10. Subjective score; this audit does not claim an award-level redesign.

Resolved priorities: mobile search appears higher, chart labels are readable, tiny mock-CV copy is replaced by a credited real photograph, and repeated icon cards/ornamental labels/gradients/shadows are removed. `final/landing/report.json` has 0 FAIL and 5 WARN, without rule allowances.

Accepted warnings: existing brand typography has responsive sizes for chart data, form controls and editorial headings; the mobile line/outline belongs to an actual search form. The page uses photographs and restrained existing robot/hero motion rather than adding a video or more animation to an established layout.

Member pages: 24 production measurements, no overflow, broken image or page error. The six raw `no-title` findings are the deliberately hidden visual headings on `/feed` and `/jobs` at three widths, as explicitly requested by the user. Both retain an accessible h1. Other warnings concern genuine avatars/logos/dismiss controls, independent feed/profile columns, scrolling content, brand job borders and empty chat/data states; they are not reasons to invent data or equal-height filler.

Company/admin: 33 authenticated captures, including pending/approved company states. See `workspace-audit/README.md`. The three raw placeholder failures are intentional reserved `example.com` demo emails. No real identity was invented to clear that check.

Verification: production build and TypeScript pass in an isolated identical source copy with webpack; the original `.next` cache has a Windows EPERM unlink issue. The 27 selected test cases pass after updating one obsolete greeting assertion to check account identity. All three auth scene tests pass again after aligning the 1000px CSS/renderer breakpoint; seven extra auth/CV viewport and file-validation checks pass. Backend integration remains deferred.
