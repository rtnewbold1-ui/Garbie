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
