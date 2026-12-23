# Garbie Web PWA

Static PWA for Kealy's iPhone. Reads live `pickups` (visibility PUBLIC) from
Firebase with anonymous auth, so hourly-watch listings appear automatically.

## Remaining Firebase console steps (rtnewbold2)
1. AI Studio Garbie > Database > Manage in Firebase console; confirm project.
2. Add Web app (</>) nickname "Garbie Web"; copy firebaseConfig into
   `firebase-config.js` (public config, rules protect data).
3. Authentication > Sign-in method > enable Anonymous.
4. Firestore rules: current signed-in-read rules work with anonymous auth.
   Claim-by-other may need the narrow update clause in
   ~/workspace/garbie-app/WEB-PWA-PLAN.md — merge, don't replace blindly.
5. Hosting > Get started; deploy `web/` (firebase.json hosting public=web)
   or GitHub Pages. Verify iPhone Safari > Share > Add to Home Screen.

Hero image is embedded in hero.js (original Garbie Kealy Edition art).
PNG icons generated locally at web/icons/*.png were not pushed (binary);
SVG icon is used until PNGs are added via a normal git checkout.

## Scan AI (v8)
Web uses Firebase JS SDK 13.5.1 (all modules; firebase-ai.js did not exist
in the old 11.0.2 pin, which broke Scan before any model call). Model chain:
gemini-3.8-flash -> gemini-3.5-flash-lite -> gemini-4-hydrogen (stable per
firebase.google.com/docs/ai-logic/models, Dec 2026; gemini-2.5-flash is
deprecated/auto-routed, gemini-2.0-flash shut down). Same service via
`firebase/ai` + `GoogleAIBackend` (Gemini Developer API) — available on the
no-cost Spark plan, no Gemini API key in the page, no Cloud Functions needed.
Console steps if live scan errors:
1. Firebase console > AI Services > AI Logic > Get started >
   Gemini Developer API (billing optional / Spark).
2. Authentication > enable Google provider (for shared stash) and add the
   hosting domain (gen-lang-client-0394086119.web.app) to Authorized domains.
3. If App Check enforcement blocks AI Logic, register the web app with
   reCAPTCHA Enterprise and set `window.GARBIE_RECAPTCHA_SITE_KEY` before
   app.js loads (site key is public; never add a Gemini API key).
Sample pile falls back to a labelled demo appraisal if live AI is unavailable.
`../functions/` holds an OPTIONAL callable scan proxy — deploying Cloud
Functions requires Blaze (pay-as-you-go); Spark cannot deploy functions.
Do not enable billing for it unless Richard decides to.
