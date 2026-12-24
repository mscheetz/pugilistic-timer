# Publishing artifacts

Ready-to-upload graphics, listing copy, metadata, and privacy policy for all
three stores. Generated assets use the new glove + stopwatch icon (`#A10000`
background with white mark).

| Folder | Contents |
| --- | --- |
| `google-play/` | 512 px app icon, 1024 × 500 feature graphic, 5 phone screenshots (9:16), `store-listing.md`, upload checklist |
| `app-store/` | 1024 px app icon copy, 5 iPhone 6.9-inch screenshots (1320 × 2868), `metadata.md`, review notes, upload checklist |
| `fdroid/` | `com.pugilistic.timer.yml` metadata, `fastlane/` metadata + icon + feature graphic + 5 screenshots, submission notes |
| `privacy-policy.html` | Shared no-data-collection privacy policy page for the Play Console and App Store Connect URLs |

Before submitting, replace `<your-support-email>` wherever it appears and host
`privacy-policy.html` at a public HTTPS URL (for example GitHub Pages from
`/docs`). See `docs/PUBLISHING.md` for build, signing, and submission steps for
each store.
