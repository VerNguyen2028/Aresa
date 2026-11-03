# CV match demo UI

The user explicitly chose a UI demo and deferred backend integration. The panel previews a score of **82/100**, example matched/missing skills taken from the selected job, and improvement suggestions. It does not read CV contents or calculate a hiring score. The visible illustration labels and explanatory note are part of the product UI.

Taste Skill was applied to this existing app screen: preserve ocean blue/Inter/house Card and Button components; add a clear score hierarchy beside the upload form; stack below the form on compact viewports. Question answered: what would a CV/job match result look like before applying? The filename and score ring are the panel's face; there are no new assets or dependencies.

States: no CV, selected CV, loading, result and repeat analysis. Changing a valid CV (including the same filename) or changing jobs remounts the panel and cancels its old timer. Invalid uploads preserve the last valid choice. Analysis remains optional and its result is retained while moving through the application steps. No score is persisted in an application or used by recruitment logic.

Validation:

- Production webpack build and TypeScript pass using an isolated source copy, avoiding the existing Windows cache permission problem.
- Actual Chrome screenshots reviewed before/after analysis at 1440, 768 and 390px; no horizontal page overflow or browser runtime errors.
- Unmodified official Taste probe/layout/app and judge functions were evaluated on the production page. `results.json` records **0 FAIL** at every width. The desktop `ragged-row` warning is accepted: the form and result are independently sized functional blocks, not peer data cards. Stretching either would add blank filler.
- Four new behavior cases cover on-demand analysis, valid PDF/DOCX changes, same filename replacement, no CV/invalid extension, optional analysis, pending-result cancellation and an in-place job change. The existing application wizard regression is also included.
- Prettier and diff whitespace checks pass.

Only the frontend demo was changed. No parser, AI inference, API, database or external upload was added. A real backend must replace the fixture before the score can be presented as an assessment of a document. Full-suite and physical-device testing are outside this change.
