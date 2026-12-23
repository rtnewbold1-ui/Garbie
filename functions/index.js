/* OPTIONAL scan proxy — NOT needed for the web PWA.
   Android + web use Firebase AI Logic (Gemini Developer API, Spark no-cost
   tier), which keeps the Gemini key server-side without Cloud Functions.
   Deploy this only if you later want a custom backend. Cloud Functions
   require the Blaze (pay-as-you-go) plan — Spark cannot deploy functions.
   Setup if ever used:
     firebase functions:secrets:set GEMINI_API_KEY
     firebase deploy --only functions   (Blaze required, do not enable billing casually)
*/
const {onCall, HttpsError} = require('firebase-functions/v2/https');
const {defineSecret} = require('firebase-functions/params');
const GEMINI_API_KEY = defineSecret('GEMINI_API_KEY');

exports.scanPile = onCall({secrets:[GEMINI_API_KEY], timeoutSeconds:120, memory:'512MiB'}, async (req) => {
  if (!req.auth) throw new HttpsError('unauthenticated', 'Sign in required.');
  const {imageBase64, mimeType='image/jpeg'} = req.data || {};
  if (!imageBase64 || imageBase64.length > 8_000_000) {
    throw new HttpsError('invalid-argument', 'imageBase64 required (max ~6MB image).');
  }
  const {GoogleGenAI} = require('@google/genai');
  const ai = new GoogleGenAI({apiKey: GEMINI_API_KEY.value()});
  const prompt = 'You are Garbie, an expert urban salvage appraiser. Identify up to 8 treasures worth grabbing in this curbside/dumpster photo. Return JSON only: {pileHeadline,summary,verdict:STOP_NOW|WORTH_CHECKING|SKIP_IT,safetyWarnings:[],skipItemsNote,treasures:[{name,category,estimatedMinUsd,estimatedMaxUsd,rarity,condition,confidencePercent,whyValuable,flipTip,brandClue,safetyNote,boxTop,boxLeft,boxBottom,boxRight}]} with boxes normalized 0-1000 and realistic used USD prices.';
  for (const model of ['gemini-4-hydrogen','gemini-3.5-flash-lite']) {
    try {
      const res = await ai.models.generateContent({model, contents:[
        {inlineData:{data:imageBase64, mimeType}}, {text:prompt}],
        config:{responseMimeType:'application/json'}});
      return JSON.parse(res.text);
    } catch (e) { console.warn(model, e.message); }
  }
  throw new HttpsError('unavailable', 'AI scan unavailable.');
});
