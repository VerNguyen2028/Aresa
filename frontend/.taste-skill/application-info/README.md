# Application information form QA

Added basic contact information, up to three work locations, experience, editable language rows, a 500-character cover letter, and required consent in the existing application wizard. The review, saved applicant view, and recruiter view read the same application details snapshot. This remains a browser-only demo.

Validation:
- Isolated Next.js production build passed.
- Nine relevant Playwright cases passed across the initial run and targeted reruns: four new form cases, four CV match demo cases, and the existing application/duplicate guard flow. Initial failures were test selectors (native select label text, option disabled assertion, and the header search form); those selectors were corrected.
- Screenshots inspected at 1440, 768, and 390 pixels for information and review steps. No horizontal overflow or browser runtime errors.
- The data terms dialog opens and closes at all three widths.
- The running web interface on port 3000 responds with HTTP 200.

Taste Skill inspector results are in `results.json`. There are no FAIL findings. Two desktop warnings are intentional: the long application form and short sticky CV panel keep independent heights; the existing CV status region reserves space for its changing result. Tablet and phone checks have no warnings. No unrelated screen layout was changed.

No API, real CV parsing, or external submission was added. The agreement dialog is clearly labelled as illustrative content.
