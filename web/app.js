const $=s=>document.querySelector(s), $$=s=>[...document.querySelectorAll(s)];
const A=window.GARBIE_ASSETS||{};
$('#avatar').src=A.avatar||window.GARBIE_HERO||'';
$('#demoImg').src=A.demo||''; $('#guideHero').src=A.guide||A.avatar||'';
$('#stashThumb').src=A.stash||'';

/* 12 MapStickers — exact Android order/colors from honeycomb screenshot */
const STICKERS=[
 {id:'HOT_BIN',emoji:'🗑️',color:'#0A5C26',label:'Hot Bin'},
 {id:'GEM',emoji:'💎',color:'#D49B00',label:'Gem'},
 {id:'FURNITURE',emoji:'🛋️',color:'#E82C7C',label:'Furniture'},
 {id:'LAMP',emoji:'💡',color:'#E69A00',label:'Lamp'},
 {id:'TECH',emoji:'🎮',color:'#6B4EFF',label:'Tech'},
 {id:'TOOLS',emoji:'🧰',color:'#0A5C26',label:'Tools'},
 {id:'CURB_PILE',emoji:'📦',color:'#C9641B',label:'Curb Pile'},
 {id:'FASHION',emoji:'👜',color:'#FF4D97',label:'Fashion'},
 {id:'BOOKS',emoji:'📚',color:'#1F78D1',label:'Books'},
 {id:'BIKE',emoji:'🚲',color:'#5A9A12',label:'Bike'},
 {id:'NEEDS_TRUCK',emoji:'🚚',color:'#C92A56',label:'Truck'},
 {id:'QUICK_FLIP',emoji:'✨',color:'#B81D78',label:'Flip'},
];
const stickerById=id=>STICKERS.find(s=>s.id===id);
function stickerFor(f){
 if(f.sticker&&stickerById(String(f.sticker).toUpperCase()))return stickerById(String(f.sticker).toUpperCase());
 const c=String(f.category||'OTHER').toUpperCase(),t=String(f.title||'').toLowerCase();
 if(/lamp|light/.test(t))return stickerById('LAMP');
 if(/bike|bicycle/.test(t))return stickerById('BIKE');
 if(/tool|deck|mower|tire/.test(t))return stickerById('TOOLS');
 if(c==='FURNITURE')return stickerById('FURNITURE');
 if(c==='ELECTRONICS'||c==='TOYS')return stickerById('TECH');
 if(c==='BOOKS')return stickerById('BOOKS');
 if(c==='CLOTHING')return stickerById('FASHION');
 return stickerById('GEM'); /* Android cards default Hidden Gem */
}
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const linkify=s=>esc(s).replace(/(https?:\/\/[^\s]+)/g,'<a class="source-link" href="$1" target="_blank" rel="noopener">$1</a>');
const sourceUrl=f=>{const raw=String(f?.sourceUrl||f?.url||f?.notes||'');const m=raw.match(/https?:\/\/[^\s"'<>]+/i);return m?m[0].replace(/[).,;!?]+$/,''):'';};
let toastTimer=null;
function toast(msg,ms=3200){const t=$('#toast');if(!t){$('#status').textContent=msg;return;}t.textContent=msg;t.hidden=false;requestAnimationFrame(()=>t.classList.add('show'));clearTimeout(toastTimer);toastTimer=setTimeout(()=>{t.classList.remove('show');setTimeout(()=>t.hidden=true,250);},ms);}

/* Tabs + FABs */
function showTab(name){
 $$('.bottom-nav button').forEach(b=>b.classList.toggle('active',b.dataset.tab===name));
 ['scan','stash','drops','guide'].forEach(t=>$('#tab-'+t).hidden=t!==name);
 $('#fab').hidden=name!=='drops'; $('#stashFab').hidden=name!=='stash';
 if(name==='drops')setTimeout(()=>map.invalidateSize(),60);
 window.scrollTo({top:0});
}
$$('.bottom-nav button').forEach(b=>b.onclick=()=>showTab(b.dataset.tab));


/* Scan — Firebase AI Logic (same service Android uses; no API key in page).
   v15 speed/reliability rewrite (2026-12-30): Richard reported slow + failing.
   Reproduced: gemini-3.8-flash 429-overloaded after 50s, gemini-3.5-flash-lite
   429, gemini-4-hydrogen OK in 50s, while gemini-flash-lite-latest answered
   the same demo photo in 2.4s. Old chain tried the slowest model first with
   45s timeouts (up to 120s). Now: fast model first, 20s/model, 55s total,
   one 429 retry, smaller image (1152px q.78), fewer output tokens. */
const FIND_CATEGORIES=['FURNITURE','ELECTRONICS','LIGHTING','TOOLS','DECOR','AUDIO_MEDIA','SPORTS','BOOKS','FASHION','OTHER'];
const CAT_LABEL={FURNITURE:'Furniture',ELECTRONICS:'Electronics',LIGHTING:'Lighting',TOOLS:'Tools',DECOR:'Decor',AUDIO_MEDIA:'Audio & Media',SPORTS:'Sports',BOOKS:'Books',FASHION:'Fashion',OTHER:'Other'};
const SCAN_VERDICTS={SELL:'💸 Sell it',KEEP:'🏠 Keep it',DONATE:'🎁 Donate',SCRAP:'♻️ Scrap',SKIP:'⏭ Skip'};
let lastScan=null,scanBusy=false,scanAbort=null,lastScanArgs=null;
const DEMO_SCAN={pileHeadline:'Brass lamp and guitar gold!',summary:'A classic move-out pile with a brass lamp, acoustic guitar, red toolbox and solid crate. Worth a proper dig before someone else spots it.',verdict:'STOP_NOW',safetyWarnings:['Check the toolbox for sharp tools before reaching in.','Inspect upholstery and cardboard for damp or pests.'],skipItemsNote:'Leave soggy cardboard and broken particleboard behind.',demo:true,treasures:[
 {name:'Brass table lamp',category:'LIGHTING',verdict:'SELL',quantity:1,effort:'LOW',estimatedMinUsd:40,estimatedMaxUsd:150,rarity:'RARE',condition:'GOOD',confidencePercent:88,whyValuable:'Solid brass mid-century lamps resell fast.',flipTip:'Test the socket, polish lightly, sell with a warm bulb.',brandClue:'Check base for Stiffel / Laurel stamp.',safetyNote:'Inspect cord for fraying.',boxTop:330,boxLeft:390,boxBottom:680,boxRight:520},
 {name:'Acoustic guitar',category:'AUDIO_MEDIA',verdict:'SELL',quantity:1,effort:'LOW',estimatedMinUsd:50,estimatedMaxUsd:180,rarity:'UNCOMMON',condition:'FAIR',confidencePercent:82,whyValuable:'Playable acoustics move locally even with wear.',flipTip:'New strings and a quick fretboard clean.',brandClue:'Read the label inside the sound hole.',safetyNote:'',boxTop:320,boxLeft:500,boxBottom:820,boxRight:660},
 {name:'Red steel toolbox with tools',category:'TOOLS',verdict:'SELL',quantity:1,effort:'MEDIUM',estimatedMinUsd:30,estimatedMaxUsd:120,rarity:'UNCOMMON',condition:'GOOD',confidencePercent:80,whyValuable:'Vintage steel boxes plus USA hand tools are steady sellers.',flipTip:'Sort, wipe down, photograph stamps.',brandClue:'Look for Craftsman / Snap-on stamps.',safetyNote:'Sharp edges — gloves on.',boxTop:480,boxLeft:590,boxBottom:820,boxRight:800},
 {name:'Wooden shipping crate',category:'DECOR',verdict:'KEEP',quantity:1,effort:'LOW',estimatedMinUsd:20,estimatedMaxUsd:60,rarity:'COMMON',condition:'GOOD',confidencePercent:76,whyValuable:'Stenciled crates sell as rustic storage/decor.',flipTip:'Brush clean, keep the stencil visible.',brandClue:'',safetyNote:'Check for protruding nails.',boxTop:430,boxLeft:100,boxBottom:800,boxRight:370}]};
function verdictLabel(v){return v==='STOP_NOW'?'🛑 Stop Now':v==='SKIP_IT'?'⏭ Skip It':'👀 Worth Checking';}
const clampN=(v,lo,hi,d)=>{v=+v;return isFinite(v)?Math.min(hi,Math.max(lo,v)):d;};
function normalizeScan(r){
 r.treasures=(Array.isArray(r.treasures)?r.treasures:[]).slice(0,6).map(t=>{
  let top=clampN(t.boxTop,0,1000,400),left=clampN(t.boxLeft,0,1000,400),bottom=clampN(t.boxBottom,0,1000,600),right=clampN(t.boxRight,0,1000,600);
  if(bottom<top)[top,bottom]=[bottom,top]; if(right<left)[left,right]=[right,left];
  const lo=Math.max(0,Math.round(+t.estimatedMinUsd||0)),hi=Math.max(lo,Math.round(+t.estimatedMaxUsd||0));
  return {...t,boxTop:top,boxLeft:left,boxBottom:bottom,boxRight:right,
   estimatedMinUsd:lo,estimatedMaxUsd:hi,confidencePercent:Math.round(clampN(t.confidencePercent,0,100,50)),
   quantity:Math.max(1,Math.round(+t.quantity||1)),
   verdict:SCAN_VERDICTS[t.verdict]?t.verdict:'SELL',effort:['LOW','MEDIUM','HIGH'].includes(t.effort)?t.effort:'LOW',
   category:FIND_CATEGORIES.includes(t.category)?t.category:'OTHER'};});
 const seen=new Set();r.treasures=r.treasures.filter(t=>{const k=t.name.toLowerCase().trim();if(seen.has(k))return false;seen.add(k);return true;});
 r.treasures.sort((a,b)=>(b.estimatedMaxUsd*b.quantity)-(a.estimatedMaxUsd*a.quantity));
 return r;
}
function renderScanResult(r){
 r=normalizeScan(r);lastScan=r;
 const worth=r.treasures.filter(t=>t.verdict!=='SKIP'&&t.verdict!=='SCRAP');
 const totalMin=worth.reduce((a,t)=>a+t.estimatedMinUsd*t.quantity,0),totalMax=worth.reduce((a,t)=>a+t.estimatedMaxUsd*t.quantity,0);
 $('#scanPins').innerHTML=r.treasures.map((t,i)=>{
  const l=t.boxLeft/10,tp=t.boxTop/10,w=Math.max(4,(t.boxRight-t.boxLeft)/10),h=Math.max(4,(t.boxBottom-t.boxTop)/10);
  const cx=Math.min(95,Math.max(5,(t.boxLeft+t.boxRight)/20)),cy=Math.min(95,Math.max(5,(t.boxTop+t.boxBottom)/20));
  return `<span class="scan-box" style="left:${l}%;top:${tp}%;width:${w}%;height:${h}%"></span><button class="scan-pin" data-scan-pin="${i}" style="left:${cx}%;top:${cy}%" aria-label="${esc(t.name)}">${i+1}</button>`;}).join('');
 $$('[data-scan-pin]').forEach(b=>b.onclick=()=>document.getElementById('treasure-'+b.dataset.scanPin)?.scrollIntoView({behavior:'smooth',block:'center'}));
 $('#scanResult').innerHTML=`<div class="scan-summary">
  <span class="verdict ${r.verdict==='STOP_NOW'?'stop':r.verdict==='SKIP_IT'?'skip':'worth'}">${verdictLabel(r.verdict)}</span>
  ${r.demo?'<span class="verdict worth">DEMO APPRAISAL</span>':''}
  <h3>${esc(r.pileHeadline)}</h3><p>${esc(r.summary)}</p>
  <p><b>Grab-worthy total: $${totalMin}–$${totalMax}</b> · ${r.treasures.length} item${r.treasures.length===1?'':'s'} spotted${r.treasures[0]?` · grab first: <b>${esc(r.treasures[0].name)}</b>`:''}</p>
  ${(r.safetyWarnings||[]).map(w=>`<p>⚠️ ${esc(w)}</p>`).join('')}
  ${r.skipItemsNote?`<p>🗑 ${esc(r.skipItemsNote)}</p>`:''}
  ${worth.length?'<button id="saveAllScan" class="btn lime wide">💎 Save grab-worthy to stash</button>':''}
 </div>`+r.treasures.map((t,i)=>`<article class="treasure-card" id="treasure-${i}">
  <h3><span class="treasure-num">${i+1}</span>${esc(t.name)}${t.quantity>1?` ×${t.quantity}`:''}</h3>
  <div class="treasure-meta"><span class="pill spotted">$${t.estimatedMinUsd}–$${t.estimatedMaxUsd}${t.quantity>1?' each':''}</span>
  <span class="pill scan-verdict-${t.verdict.toLowerCase()}">${SCAN_VERDICTS[t.verdict]}</span>
  <span class="pill rarity">${esc(t.rarity)}</span><span class="pill rarity">${esc(t.condition)}</span>
  <span class="pill rarity">${esc(CAT_LABEL[t.category]||t.category)}</span><span class="pill rarity">${t.confidencePercent}% sure</span>
  <span class="pill rarity">${t.effort.toLowerCase()} effort</span></div>
  ${t.whyValuable?`<p>✨ ${esc(t.whyValuable)}</p>`:''}
  ${t.brandClue?`<p>🔎 Maker clue: ${esc(t.brandClue)}</p>`:''}
  ${t.flipTip?`<p>💸 Flip tip: ${esc(t.flipTip)}</p>`:''}
  ${t.safetyNote?`<p>⚠️ ${esc(t.safetyNote)}</p>`:''}
  <div class="treasure-actions"><button class="btn primary small" data-save-treasure="${i}">Save to stash</button>
  <button class="btn pale small" data-sell-treasure="${i}">Sell it</button>
  <button class="btn pale small" data-drop-treasure="${i}">📍 Drop pin here</button></div></article>`).join('');
 $$('[data-save-treasure]').forEach(b=>b.onclick=async()=>{b.disabled=true;b.textContent=await saveTreasure(r.treasures[+b.dataset.saveTreasure])?'Saved ✓':'Save failed — tap again';b.disabled=false;});
 $$('[data-sell-treasure]').forEach(b=>b.onclick=()=>openSell(treasureToDraft(r.treasures[+b.dataset.sellTreasure])));
 $$('[data-drop-treasure]').forEach(b=>b.onclick=async()=>{const t=r.treasures[+b.dataset.dropTreasure];
  if(!confirm(`Drop a public pin for "${t.name}" at your current location?`))return;
  b.disabled=true;
  try{if(!await ensureDb())throw new Error('Firebase not ready');
   await addPickup({title:t.name,category:t.category,dropType:'FREE_PICKUP',locationHint:'',
    notes:`Spotted by Garbie scan — est. $${t.estimatedMinUsd}–$${t.estimatedMaxUsd}. ${t.whyValuable||''}`.trim(),
    estimatedMinUsd:t.estimatedMinUsd,estimatedMaxUsd:t.estimatedMaxUsd,latitude:myPos.lat,longitude:myPos.lon});
   b.textContent='Pin dropped ✓';toast('📍 Pin dropped on Drops!');
  }catch(e){b.textContent='Drop failed — tap again';b.disabled=false;toast('⚠️ '+e.message,5000);}});
 const all=$('#saveAllScan');if(all)all.onclick=async()=>{all.disabled=true;let ok=0;for(const t of worth)if(await saveTreasure(t))ok++;all.textContent=`Saved ${ok}/${worth.length} ✓`;};
}
async function imageToInlineData(src){
 /* Orientation-aware (EXIF) decode, 1152px/q.78: ~4x smaller upload than a
    phone original, still enough detail for maker marks. */
 let bmp=null;
 try{const blob=await(await fetch(src)).blob();
  if(typeof createImageBitmap!=='undefined')bmp=await createImageBitmap(blob,{imageOrientation:'from-image'});
 }catch(e){}
 if(!bmp){const img=new Image();img.crossOrigin='anonymous';
  await new Promise((res,rej)=>{const t=setTimeout(()=>rej(new Error('photo load timed out after 10s')),10000);
   img.onload=()=>{clearTimeout(t);res();};img.onerror=e=>{clearTimeout(t);rej(new Error('could not read that photo (HEIC?) — try a JPG/PNG'));};img.src=src;});
  bmp=img;}
 const w=bmp.naturalWidth||bmp.width,h=bmp.naturalHeight||bmp.height;
 const scale=Math.min(1,1152/Math.max(w,h));
 const c=document.createElement('canvas');c.width=Math.max(1,Math.round(w*scale));c.height=Math.max(1,Math.round(h*scale));
 const ctx=c.getContext('2d');ctx.drawImage(bmp,0,0,c.width,c.height);
 let dark=false;
 try{const d=ctx.getImageData(0,0,c.width,c.height).data;let sum=0,n=0;
  for(let i=0;i<d.length;i+=400){sum+=(d[i]+d[i+1]+d[i+2])/3;n++;}
  dark=n&&sum/n<45;}catch(e){}
 return {inline:{data:c.toDataURL('image/jpeg',.78).split(',')[1],mimeType:'image/jpeg'},dark};
}
const SCAN_MODELS=['gemini-flash-lite-latest','gemini-3.5-flash-lite','gemini-4-hydrogen'];
async function aiScan(src,isDemo,onProgress=()=>{}){
 await ensureDb(); if(!firebaseApp)throw new Error('Firebase not ready'+(firebaseError?': '+(firebaseError.message||firebaseError):''));
 const {getAI,getGenerativeModel,GoogleAIBackend,Schema}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-ai.js');
 const item=Schema.object({properties:{
  name:Schema.string(),category:Schema.enumString({enum:FIND_CATEGORIES}),
  verdict:Schema.enumString({enum:Object.keys(SCAN_VERDICTS)}),
  quantity:Schema.integer(),effort:Schema.enumString({enum:['LOW','MEDIUM','HIGH']}),
  estimatedMinUsd:Schema.integer(),estimatedMaxUsd:Schema.integer(),
  rarity:Schema.enumString({enum:['COMMON','UNCOMMON','RARE','GRAIL']}),
  condition:Schema.enumString({enum:['ROUGH','FAIR','GOOD','EXCELLENT']}),
  confidencePercent:Schema.integer(),whyValuable:Schema.string(),flipTip:Schema.string(),
  brandClue:Schema.string(),safetyNote:Schema.string(),
  boxTop:Schema.integer(),boxLeft:Schema.integer(),boxBottom:Schema.integer(),boxRight:Schema.integer()}});
 const schema=Schema.object({properties:{
  pileHeadline:Schema.string(),summary:Schema.string(),
  verdict:Schema.enumString({enum:['STOP_NOW','WORTH_CHECKING','SKIP_IT']}),
  safetyWarnings:Schema.array({items:Schema.string()}),skipItemsNote:Schema.string(),
  treasures:Schema.array({items:item})}});
 const ai=getAI(firebaseApp,{backend:new GoogleAIBackend()});
 const systemInstruction='You are Garbie, an expert urban salvage appraiser and vintage reseller. Analyze photos of dumpster dives, alley finds, move-out piles, and curbside castoffs. Spot genuinely worthwhile, resalable, or collectible treasures while ignoring plain cardboard, trash bags, and worthless debris. Be realistic about used resale prices in USD (do not inflate junk). For each item give a verdict: SELL (flip it), KEEP (worth keeping/using), DONATE, SCRAP (metal/parts value only), or SKIP (leave it). Provide accurate normalized bounding box coordinates [0..1000]: boxTop, boxLeft, boxBottom, boxRight tightly framing each item. Keep every text field under 20 words. Always include concise, practical safety notes when glass, rusty metal, wiring, upholstery, or sharp edges appear. If nothing looks worth taking, return an empty treasures list and verdict SKIP_IT.';
 onProgress('📷 Shrinking photo for a fast upload…',15);
 const {inline,dark}=await imageToInlineData(src);
 if(dark)onProgress('🌙 Photo looks dark — appraising anyway; a brighter shot reads better.',20);
 const prompt=[{inlineData:inline},{text:'Identify up to 6 hidden treasures worth grabbing in this dumpster diving or curbside photo, highest value first. Accurate bounding boxes (0-1000), realistic resale ranges in USD, verdict per item, maker marks to verify in person, quick-flip tips, safety notes.'}];
 const scanErrors=[];let lastErr=null;
 const perModelMs=20000,totalCapMs=55000,startedAt=Date.now();
 scanAbort=new AbortController();
 for(let i=0;i<SCAN_MODELS.length;i++){
  for(let attempt=0;attempt<2;attempt++){
   if(scanAbort.signal.aborted)throw Object.assign(new Error('scan cancelled'),{code:'scan-cancelled'});
   const modelName=SCAN_MODELS[i];
   const remaining=totalCapMs-(Date.now()-startedAt);
   if(remaining<=3000){scanErrors.push('total scan timeout');i=SCAN_MODELS.length;break;}
   const timeoutMs=Math.min(perModelMs,remaining);
   onProgress(`🔍 Appraising (${i+1}/${SCAN_MODELS.length})…`,30+i*20);
   const controller=new AbortController();
   const onAbort=()=>controller.abort();
   scanAbort.signal.addEventListener('abort',onAbort,{once:true});
   let timer=null,timedOut=false;
   try{
    const model=getGenerativeModel(ai,{model:modelName,systemInstruction,
     generationConfig:{responseMimeType:'application/json',responseSchema:schema,maxOutputTokens:4096,temperature:.2}},{timeout:timeoutMs});
    const request=model.generateContent(prompt,{timeout:timeoutMs,signal:controller.signal});
    const timeout=new Promise((_,reject)=>{timer=setTimeout(()=>{
     timedOut=true;try{controller.abort();}catch(_){}
     reject(Object.assign(new Error('timed out after '+Math.round(timeoutMs/1000)+'s'),{name:'TimeoutError',code:'scan-timeout'}));
    },timeoutMs);});
    const result=await Promise.race([request,timeout]);
    onProgress('✨ Sorting the treasures…',92);
    const parsed=JSON.parse(result.response.text());
    return normalizeScan(parsed);
   }catch(e){
    if(scanAbort.signal.aborted)throw Object.assign(new Error('scan cancelled'),{code:'scan-cancelled'});
    lastErr=e;
    const detail=timedOut||e.name==='AbortError'||e.code==='scan-timeout'?'timed out':(e.code?e.code+' ':'')+String(e.message||e).slice(0,140);
    const overloaded=/429|overloaded|resource|quota/i.test(detail);
    scanErrors.push(modelName+': '+detail);console.warn('scan model',modelName,e);
    if(overloaded&&attempt===0&&Date.now()-startedAt<totalCapMs-8000){
     onProgress('⏳ AI is busy — retrying in 3s…',35+i*20);
     await new Promise(r=>setTimeout(r,3000));continue;
    }
    break;
   }finally{clearTimeout(timer);scanAbort.signal.removeEventListener('abort',onAbort);}
  }
 }
 const err=new Error(scanErrors.join(' | ')||'AI scan failed');err.code=lastErr?.code;err.scanErrors=scanErrors;throw err;
}
async function runScan(src,isDemo){
 if(scanBusy)return;scanBusy=true;lastScanArgs={src,isDemo};
 $('#scanImg').src=src;$('#scanStage').hidden=false;$('#scanPins').innerHTML='';$('#scanResult').innerHTML='';
 $('#scanLine').hidden=false;$('#scanProgressWrap').hidden=false;$('#scanCancel').hidden=false;$('#scanRetry').hidden=true;
 const bar=$('#scanProgressBar');bar.style.width='5%';
 const t0=Date.now();
 const tick=setInterval(()=>{const el=Math.round((Date.now()-t0)/1000);
  $('#scanElapsed').textContent=el+'s';},500);
 const progress=(msg,pct)=>{$('#scanStatus').textContent=msg;if(pct)bar.style.width=pct+'%';};
 progress('🔍 Garbie is appraising this pile…',8);
 try{
  const r=await aiScan(src,isDemo,progress);
  bar.style.width='100%';
  renderScanResult(r);
  $('#scanStatus').textContent=`✨ Appraisal done in ${Math.round((Date.now()-t0)/1000)}s — tap a numbered pin!`;
  if(!r.demo)saveScanSummary(r);
 }catch(e){
  console.warn('AI scan unavailable',e);
  if(e.code==='scan-cancelled'){$('#scanStatus').textContent='Scan cancelled.';}
  else{
   const detail=(e.scanErrors?.length?e.scanErrors.join(' · '):(e.code?e.code+': ':'')+(e.message||e));
   const hint=/overloaded|429|quota|resource/i.test(detail)?'Google AI is overloaded right now — tap Retry, it usually clears in a minute.':/timed out|timeout|abort/i.test(detail)?'AI took too long — tap Retry; a closer, brighter photo helps.':/app.?check|403|permission/i.test(detail)?'App Check may be enforcing — register the web app in App Check.':'Tap Retry — if it keeps failing, check AI Logic in Firebase console.';
   if(isDemo){renderScanResult(DEMO_SCAN);$('#scanStatus').textContent='Demo appraisal shown — live AI failed: '+detail+' '+hint;}
   else{$('#scanStatus').textContent='⚠️ Scan failed: '+detail+' '+hint;toast('⚠️ Scan failed — tap Retry under the photo.',6000);}
   $('#scanRetry').hidden=false;
  }
 }finally{clearInterval(tick);$('#scanElapsed').textContent='';$('#scanLine').hidden=true;$('#scanCancel').hidden=true;scanBusy=false;}
}
$('#scanCancel').onclick=()=>{if(scanAbort)scanAbort.abort();};
$('#scanRetry').onclick=()=>{if(lastScanArgs&&!scanBusy)runScan(lastScanArgs.src,lastScanArgs.isDemo);};
[$('#scanFile'),$('#scanTake')].forEach(inp=>inp.onchange=e=>{
 const f=e.target.files[0];e.target.value='';if(!f)return;runScan(URL.createObjectURL(f),false);});
const sample=()=>runScan(A.demo,true);
$('#sampleBtn').onclick=sample; $('#demoCard').onclick=sample;

/* Guide — exact Android Field Kit */
const GEAR=[['headlamp','Headlamp for evening & alley runs'],['gloves','Cut-resistant work gloves on utility belt'],['grabber','Reacher / grabber tool for deep bins'],['flashlight','Bright pocket flashlight for maker stamps'],['tote','Sturdy reusable canvas tote bag'],['respect','Leave every spot cleaner & skip locked gates']];
const gearState=JSON.parse(localStorage.getItem('garbie-gear')||'{}');
function renderGear(){
 $('#gear').innerHTML=GEAR.map(([id,label])=>`<label class="gear-item ${gearState[id]?'done':''}"><input type="checkbox" data-gear="${id}" ${gearState[id]?'checked':''}><span>${esc(label)}</span></label>`).join('');
 $$('[data-gear]').forEach(c=>c.onchange=()=>{gearState[c.dataset.gear]=c.checked;localStorage.setItem('garbie-gear',JSON.stringify(gearState));renderGear();});
}
renderGear();
const TARGETS=[
 ['💡','Mid-Century & Brass Lamps','$40–$250+','Solid brass bases stay cool and resist magnets. Look for Stiffel, Laurel, Hubbell, or heavy ceramic glazes.','Leave cracked glass shades unless the base itself is rare.'],
 ['🔧','Vintage Hand Tools & Toolboxes','$30–$180','USA-stamped Craftsman, Snap-on, Stanley planes, and red steel cantilevered boxes move fast locally.','Surface rust cleans off easily; deeply pitted jaws or cracked housings lose value.'],
 ['🎧','Turntables, Amps & Vinyl','$25–$400+','Silver-face receivers (Pioneer, Marantz, Technics), heavy weighted speakers, and jazz/rock first-press vinyl.','Avoid swollen particleboard speaker cabinets from water exposure.'],
 ['🛋️','Solid Wood & Designer Chairs','$60–$350+','Dovetail drawer joints, walnut/teak grain, bentwood frames, and Danish markings stamped underneath.','Pass immediately on upholstered pieces with damp smells or pest spots.'],
 ['📷','Film Cameras & Retro Games','$35–$300+','Metal-body 35mm SLRs, Polaroid SX-70s, classic handheld consoles, and brass lenses sell even untested for parts.','Check lens glass with a flashlight for heavy fungus or separation.'],
];
let openTarget=0;
function renderTargets(){
 $('#targets').innerHTML=TARGETS.map(([icon,t,v,clues,skip],i)=>`<div class="target ${openTarget===i?'open':''}">
  <button class="target-head" data-target="${i}"><span class="target-icon">${icon}</span>
  <span class="t-main"><h3>${esc(t)}</h3><span class="target-value">${esc(v)}</span></span>
  <span class="target-chev">${openTarget===i?'⌃':'⌄'}</span></button>
  ${openTarget===i?`<div class="target-body"><p>${esc(clues)}</p><p class="skip-box">Skip if: ${esc(skip)}</p></div>`:''}</div>`).join('');
 $$('[data-target]').forEach(b=>b.onclick=()=>{openTarget=openTarget==b.dataset.target?-1:+b.dataset.target;renderTargets();});
}
renderTargets();
const PLATFORMS=[['Local Cash (0%)',0],['Local Ship (10%)',0.10],['Auction App (13.25%)',0.1325],['Vintage Site (15%)',0.15]];
let platform=0;
function renderCalc(){
 $('#calcPlatforms').innerHTML=PLATFORMS.map(([l],i)=>`<button class="${i===platform?'active-lime':''}" data-platform="${i}">${l}</button>`).join('');
 $$('[data-platform]').forEach(b=>b.onclick=()=>{platform=+b.dataset.platform;renderCalc();});
 const price=parseFloat($('#calcPrice').value)||0,prep=parseFloat($('#calcPrep').value)||0;
 const fee=price*PLATFORMS[platform][1],net=Math.round(price-fee-prep);
 $('#calcNet').textContent=(net<0?'-$'+(-net):'$'+net);
 $('#calcDetail').textContent=`Fee: $${Math.round(fee)} • Prep: $${Math.round(prep)}`;
}
$('#calcPrice').oninput=renderCalc;$('#calcPrep').oninput=renderCalc;renderCalc();

/* State */
let finds=[],stashFinds=[],scanHistory=[],db=null,uid=null,firebaseApp=null,auth=null,currentUser=null,stashUnsubs=[],myPos={lat:37.15528,lon:-88.72887,acc:null};
let dropFilter='All',stashFilter='All',selectedSticker='GEM',honeyMode='RETURN_LATER',honeyLatLng=null;

/* GPS card */
function locate(moveMap){
 if(!navigator.geolocation){$('#gpsTitle').textContent='GPS Unavailable';return;}
 navigator.geolocation.getCurrentPosition(p=>{
  myPos={lat:p.coords.latitude,lon:p.coords.longitude,acc:Math.round(p.coords.accuracy)};
  $('#gpsTitle').textContent='GPS Locked';
  $('#gpsCoords').textContent=`${myPos.lat.toFixed(5)}, ${myPos.lon.toFixed(5)} ±${myPos.acc}m`;
  if(moveMap)map.setView([myPos.lat,myPos.lon],16);
  render();
 },()=>{$('#gpsTitle').textContent='GPS Locked';
  $('#gpsCoords').textContent=`${myPos.lat.toFixed(5)}, ${myPos.lon.toFixed(5)}`;},{enableHighAccuracy:true,timeout:8000});
}
$('#gpsCoords').textContent=`${myPos.lat.toFixed(5)}, ${myPos.lon.toFixed(5)}`;
locate(false);
$('#syncBtn').onclick=()=>{locate(true);$('#status').textContent='Synced — live finds update automatically ✨';};


function distLabel(f){
 if(!f.latitude||!f.longitude)return'';
 const R=3958.8,dLat=(f.latitude-myPos.lat)*Math.PI/180,dLon=(f.longitude-myPos.lon)*Math.PI/180;
 const a=Math.sin(dLat/2)**2+Math.cos(myPos.lat*Math.PI/180)*Math.cos(f.latitude*Math.PI/180)*Math.sin(dLon/2)**2;
 const mi=2*R*Math.asin(Math.sqrt(a));
 const y=Math.sin(dLon)*Math.cos(f.latitude*Math.PI/180);
 const x=Math.cos(myPos.lat*Math.PI/180)*Math.sin(f.latitude*Math.PI/180)-Math.sin(myPos.lat*Math.PI/180)*Math.cos(f.latitude*Math.PI/180)*Math.cos(dLon);
 const dirs=['N','NE','E','SE','S','SW','W','NW'];
 const dir=dirs[Math.round(((Math.atan2(y,x)*180/Math.PI)+360)%360/45)%8];
 return `${mi.toFixed(2)} mi ${dir}`;
}
const statusOf=f=>String(f.status||'AVAILABLE').toUpperCase();
const typeOf=f=>String(f.dropType||'FREE_PICKUP').toUpperCase();
const typeLabel=f=>typeOf(f)==='RETURN_LATER'?'🔒 Return Later':'🌐 Free Pickup';
const catLabel=f=>String(f.category||'OTHER').charAt(0)+String(f.category||'OTHER').slice(1).toLowerCase();

function findCard(f,i){
 const st=stickerFor(f),status=statusOf(f);
 const nav=f.latitude&&f.longitude?`https://www.google.com/maps/dir/?api=1&destination=${f.latitude},${f.longitude}`:null;
 const pillCls=status==='AVAILABLE'?'':status==='CLAIMED'?'claimed':'picked';
 const src=sourceUrl(f);
 return `<article class="find-card${src?' has-source':''}"${src?` data-source="${esc(src)}" title="Open original listing"`:''}>
  <div class="find-top">
   <div class="sticker-badge" style="background:${st.color}">${st.emoji}<i>${i+1}</i></div>
   <div class="find-head"><h3>${src?`<a class="source-title" href="${esc(src)}" target="_blank" rel="noopener">${esc(f.title)} <span aria-hidden="true">↗</span></a>`:esc(f.title)}</h3>
    <p class="find-by">${typeLabel(f)} • by ${esc(f.posterLabel||'Garbie')}</p></div>
   <div class="find-status"><span class="avail-pill ${pillCls}">${status.replace('_',' ')}</span>
    <span class="distance">${distLabel(f)}</span></div>
  </div>
  <div class="find-pills"><span class="find-pill gem">💎 Hidden Gem</span>
   <span class="find-pill cat">${st.emoji} ${esc(catLabel(f))}</span>${src?`<a class="find-pill view-listing" href="${esc(src)}" target="_blank" rel="noopener">🔗 View listing ↗</a>`:''}</div>
  ${f.locationHint?`<p class="spot">Spot: ${esc(f.locationHint)}</p>`:''}
  ${f.notes?`<p class="notes">${linkify(f.notes)}</p>`:''}
  ${f.latitude?`<p class="coords-line">${Number(f.latitude).toFixed(5)},&nbsp; ${Number(f.longitude).toFixed(5)}</p>`:''}
  <div class="find-actions">
   ${nav?`<a class="act-nav" href="${nav}" target="_blank" rel="noopener">▲ Navigate</a>`:''}
   ${status==='AVAILABLE'?`<button class="act-claim" data-act="CLAIMED" data-id="${esc(f.id)}">💗 Claim</button>`:''}
   ${status==='CLAIMED'?`<button class="act-claim" data-act="PICKED_UP" data-id="${esc(f.id)}">💗 Picked up</button><button class="act-claim" data-act="AVAILABLE" data-id="${esc(f.id)}">Release</button>`:''}
   ${status==='PICKED_UP'?`<button class="act-claim" data-act="AVAILABLE" data-id="${esc(f.id)}">Reopen</button>`:''}
   <button class="act-ghost" data-share="${esc(f.id)}" aria-label="Share">⎙</button>
   <button class="act-ghost act-trash" data-delete="${esc(f.id)}" aria-label="Trash this pin" title="Trash this pin">🗑</button>
  </div></article>`;
}
async function deletePin(id){
 const f=finds.find(x=>x.id===id);
 const label=f?`${stickerFor(f).emoji} ${f.title||'this pin'}`:'this pin';
 if(!confirm(`Trash ${label}? This removes the sticker/pin for everyone.`))return false;
 if(!await ensureDb()){toast('⚠️ Firebase not ready yet — pin not trashed. Try again in a moment.');return false;}
 toast(`🗑 Trashing ${label}…`);
 try{
  const {doc,deleteDoc}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
  await deleteDoc(doc(db,'pickups',id));
  finds=finds.filter(x=>x.id!==id); /* onSnapshot confirms; remove now so it vanishes instantly */
  map.closePopup();render();
  toast(`🗑 ${label} trashed.`);
  return true;
 }catch(e){
  const denied=/permission|insufficient/i.test(e.code+' '+e.message);
  toast(denied
   ?'🚫 Could not trash this pin — Firestore rules only let its owner delete it. Pins you drop from this phone can be trashed; Sunny (auto) / other people\'s pins need a rules update.'
   :'⚠️ Could not trash pin: '+e.message,6000);
  return false;
 }
}
function bindCards(scope){
 $$(scope+' [data-act]').forEach(b=>b.onclick=()=>updateStatus(b.dataset.id,b.dataset.act));
 $$(scope+' [data-share]').forEach(b=>b.onclick=async()=>{
  const f=finds.find(x=>x.id===b.dataset.share);
  const text=`${stickerFor(f).emoji} ${f.title} — ${f.locationHint||''} (Garbie free find)`;
  if(navigator.share)try{await navigator.share({title:'Garbie find',text,url:location.href});return;}catch(e){}
  try{await navigator.clipboard.writeText(text+' '+location.href);b.textContent='✓';}catch(e){alert(text);}
 });
 $$(scope+' [data-delete]').forEach(b=>b.onclick=()=>deletePin(b.dataset.delete));
 $$(scope+' .find-card[data-source]').forEach(c=>c.onclick=e=>{
  if(e.target.closest('a,button,.find-actions'))return;
  window.open(c.dataset.source,'_blank','noopener');
 });
}

/* Drop filter chips */
const DROP_CHIPS=['All','Return Later','Free Pickups','Available'];
function renderDropChips(){
 $('#dropChips').innerHTML=DROP_CHIPS.map(c=>`<button class="${c===dropFilter?'active':''}" data-drop-chip="${c}">${c}</button>`).join('');
 $$('[data-drop-chip]').forEach(b=>b.onclick=()=>{dropFilter=b.dataset.dropChip;renderDropChips();render();});
}
renderDropChips();
function filteredDrops(){
 return finds.filter(f=>
  dropFilter==='All'||
  (dropFilter==='Return Later'&&typeOf(f)==='RETURN_LATER')||
  (dropFilter==='Free Pickups'&&typeOf(f)==='FREE_PICKUP')||
  (dropFilter==='Available'&&statusOf(f)==='AVAILABLE'));
}
function render(){
 $('#returnCount').textContent=`${finds.filter(f=>typeOf(f)==='RETURN_LATER').length} RETURN LATER`;
 $('#freeCount').textContent=`${finds.filter(f=>typeOf(f)==='FREE_PICKUP').length} FREE PICKUPS`;
 const list=filteredDrops();
 $('#finds').innerHTML=list.map(findCard).join('')||'<div class="card">No pins here yet — long-press the map to drop a sticker. 💎</div>';
 bindCards('#finds');renderPins(list);renderStash();
}


/* Stash — users/{uid}/finds + scans, same schema as Android StashFind/ScanSummary */
const STASH_CHIPS=['All','Spotted','Grabbed','Listed','Sold'];
function renderStashChips(){
 $('#stashChips').innerHTML=STASH_CHIPS.map(c=>`<button class="${c===stashFilter?(c==='All'?'active-lime':'active'):''}" data-stash-chip="${c}">${c}</button>`).join('');
 $$('[data-stash-chip]').forEach(b=>b.onclick=()=>{stashFilter=b.dataset.stashChip;renderStashChips();renderStash();});
}
renderStashChips();$('#stashSearch').oninput=renderStash;
const stashStatusLabel=s=>({SPOTTED:'Spotted',GRABBED:'Grabbed',LISTED:'Listed',SOLD:'Sold'}[String(s||'SPOTTED').toUpperCase()]||'Spotted');
function renderStash(){
 const mid=f=>((+f.estimatedMinUsd||0)+(+f.estimatedMaxUsd||0))/2;
 $('#mStash').textContent='$'+Math.round(stashFinds.filter(f=>stashStatusLabel(f.status)!=='Sold').reduce((a,f)=>a+mid(f),0));
 $('#mSold').textContent='$'+Math.round(stashFinds.filter(f=>stashStatusLabel(f.status)==='Sold').reduce((a,f)=>a+(+f.soldPriceUsd||mid(f)),0));
 $('#mFinds').textContent=stashFinds.length;
 const q=($('#stashSearch').value||'').toLowerCase();
 const list=stashFinds.filter(f=>(stashFilter==='All'||stashStatusLabel(f.status)===stashFilter)&&(!q||JSON.stringify(f).toLowerCase().includes(q)));
 $('#stashList').innerHTML=list.length?list.map(f=>{
  const state=stashStatusLabel(f.status);
  const price=state==='Sold'&&f.soldPriceUsd?'$'+f.soldPriceUsd:(f.estimatedMaxUsd?`$${f.estimatedMinUsd||0}–$${f.estimatedMaxUsd}`:'Free');
  const icon=stickerFor({category:f.category,title:f.name}).emoji;
  return `<article class="stash-card" data-stash-card="${esc(f.id)}"><span class="cat-icon">${icon}</span>
   <div class="stash-main"><h3>${esc(f.name)}</h3>
   <p class="stash-sub">${esc(CAT_LABEL[f.category]||f.category||'Other')} • ${esc(String(f.condition||'FAIR').charAt(0)+String(f.condition||'FAIR').slice(1).toLowerCase())}</p>
   <div class="pills"><span class="pill ${state==='Sold'?'sold':'spotted'}">${state}</span>
   <span class="pill rarity">${esc(f.rarity||'COMMON')}</span></div>
   <div class="stash-actions">
    <button class="btn pale small" data-edit-find="${esc(f.id)}">✏️ Edit</button>
    <button class="btn primary small" data-sell-find="${esc(f.id)}">💸 Sell</button>
    ${state!=='Listed'&&state!=='Sold'?`<button class="btn pale small" data-mark-find="${esc(f.id)}:LISTED">Mark listed</button>`:''}
    ${state!=='Sold'?`<button class="btn pale small" data-mark-find="${esc(f.id)}:SOLD">Mark sold</button>`:''}
   </div></div>
   <div class="stash-price">${price}${state==='Sold'?'<small>SOLD</small>':''}</div></article>`;
 }).join(''):'<div class="card">Nothing here yet — scan a pile or tap ＋ to add a find. 💎</div>';
 $$('[data-edit-find]').forEach(b=>b.onclick=e=>{e.stopPropagation();openEditor(stashFinds.find(f=>f.id===b.dataset.editFind));});
 $$('[data-sell-find]').forEach(b=>b.onclick=e=>{e.stopPropagation();openSell(findToDraft(stashFinds.find(f=>f.id===b.dataset.sellFind)));});
 $$('[data-mark-find]').forEach(b=>b.onclick=async e=>{e.stopPropagation();const[id,st]=b.dataset.markFind.split(':');await markFind(id,st);});
 $$('[data-stash-card]').forEach(c=>c.onclick=()=>openEditor(stashFinds.find(f=>f.id===c.dataset.stashCard)));
}
async function stashCollection(name){
 const {collection}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
 return collection(db,'users',uid,name);
}
async function saveTreasure(t,status='SPOTTED'){
 if(!await ensureDb()||!uid){toast('⚠️ Sign-in not ready — could not save.');return false;}
 try{
  const {addDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
  await addDoc(await stashCollection('finds'),{userId:uid,name:t.name,category:t.category||'OTHER',
   estimatedMinUsd:+t.estimatedMinUsd||0,estimatedMaxUsd:+t.estimatedMaxUsd||0,soldPriceUsd:null,
   rarity:t.rarity||'COMMON',condition:t.condition||'FAIR',status,
   flipTip:t.flipTip||'',brandClue:t.brandClue||'',safetyNote:t.safetyNote||'',
   notes:t.whyValuable||'',createdAt:serverTimestamp(),updatedAt:serverTimestamp()});
  toast(`💎 ${t.name} saved to stash!`);return true;
 }catch(e){toast('⚠️ Could not save: '+e.message,5000);return false;}
}
async function saveScanSummary(r){
 if(!db||!uid)return;
 try{
  const {addDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
  await addDoc(await stashCollection('scans'),{userId:uid,pileHeadline:r.pileHeadline||'',summary:r.summary||'',
   treasureCount:r.treasures.length,
   totalMinUsd:r.treasures.reduce((a,t)=>a+(+t.estimatedMinUsd||0),0),
   totalMaxUsd:r.treasures.reduce((a,t)=>a+(+t.estimatedMaxUsd||0),0),
   verdict:r.verdict||'WORTH_CHECKING',createdAt:serverTimestamp(),updatedAt:serverTimestamp()});
 }catch(e){console.warn('scan summary',e);}
}
async function markFind(id,status){
 if(!await ensureDb())return;
 let soldPriceUsd=null;
 if(status==='SOLD'){const v=prompt('Sold for how much? ($)','');if(v===null)return;soldPriceUsd=parseFloat(v)||null;}
 try{
  const {doc,updateDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
  const patch={status,updatedAt:serverTimestamp()};if(soldPriceUsd!==null)patch.soldPriceUsd=soldPriceUsd;
  await updateDoc(doc(db,'users',uid,'finds',id),patch);
  toast(status==='SOLD'?'💸 Marked sold!':'🏷 Marked listed!');
 }catch(e){toast('⚠️ '+e.message,5000);}
}
/* Editor */
let editingId=null;
function fillEditorCategories(){
 const sel=$('#editorForm').elements.namedItem('category');
 sel.innerHTML=FIND_CATEGORIES.map(c=>`<option value="${c}">${CAT_LABEL[c]}</option>`).join('');
}
fillEditorCategories();
function openEditor(f){
 editingId=f?.id||null;
 const form=$('#editorForm');form.reset();
 $('#editorTitle').textContent=f?'Edit find':'Add a find';
 $('#editorDelete').hidden=!f;$('#editorStatus').textContent='';
 if(f)for(const k of ['name','category','status','rarity','condition','estimatedMinUsd','estimatedMaxUsd','soldPriceUsd','brandClue','notes','flipTip','safetyNote']){
  const el=form.elements.namedItem(k);if(el)el.value=f[k]??'';}
 $('#editorSheet').hidden=false;
}
$('#stashFab').onclick=()=>openEditor(null);
$('#editorClose').onclick=()=>$('#editorSheet').hidden=true;
$('#editorSheet').addEventListener('click',e=>{if(e.target.id==='editorSheet')$('#editorSheet').hidden=true;});
$('#editorForm').onsubmit=async e=>{
 e.preventDefault();
 if(!await ensureDb()||!uid){$('#editorStatus').textContent='Sign-in not ready yet.';return;}
 const fd=new FormData(e.target);
 const data={userId:uid,name:fd.get('name'),category:fd.get('category'),status:fd.get('status'),
  rarity:fd.get('rarity'),condition:fd.get('condition'),
  estimatedMinUsd:parseFloat(fd.get('estimatedMinUsd'))||0,estimatedMaxUsd:parseFloat(fd.get('estimatedMaxUsd'))||0,
  soldPriceUsd:fd.get('soldPriceUsd')?parseFloat(fd.get('soldPriceUsd')):null,
  brandClue:fd.get('brandClue')||'',notes:fd.get('notes')||'',flipTip:fd.get('flipTip')||'',safetyNote:fd.get('safetyNote')||''};
 try{
  const {addDoc,doc,updateDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
  if(editingId)await updateDoc(doc(db,'users',uid,'finds',editingId),{...data,updatedAt:serverTimestamp()});
  else await addDoc(await stashCollection('finds'),{...data,createdAt:serverTimestamp(),updatedAt:serverTimestamp()});
  $('#editorSheet').hidden=true;toast('💎 Stash saved!');
 }catch(err){$('#editorStatus').textContent='Could not save: '+err.message;}
};
$('#editorDelete').onclick=async()=>{
 if(!editingId||!confirm('Trash this find?'))return;
 try{
  const {doc,deleteDoc}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
  await deleteDoc(doc(db,'users',uid,'finds',editingId));
  $('#editorSheet').hidden=true;toast('🗑 Find trashed.');
 }catch(e){$('#editorStatus').textContent=e.message;}
};
/* Sell sheet — exact Android SellPlatformHelper platforms/URLs/draft format */
const SELL_PLATFORMS=[
 {id:'EBAY',name:'eBay',tagline:'Best for vintage, electronics & collectibles',create:'https://www.ebay.com/sl/list',signIn:'https://signin.ebay.com/ws/eBayISAPI.dll?SignIn&ru=https%3A%2F%2Fwww.ebay.com%2Fsl%2Flist',comps:q=>`https://www.ebay.com/sch/i.html?_nkw=${q}&LH_Sold=1&LH_Complete=1`},
 {id:'FACEBOOK_MARKETPLACE',name:'FB Marketplace',tagline:'Best for furniture, bulky items & local cash',create:'https://m.facebook.com/marketplace/create/item',signIn:'https://m.facebook.com/login/?next=https%3A%2F%2Fm.facebook.com%2Fmarketplace%2Fcreate%2Fitem',comps:q=>`https://m.facebook.com/marketplace/search/?query=${q}`},
 {id:'OFFERUP',name:'OfferUp',tagline:'Fast neighborhood pickup & shipping',create:'https://offerup.com/post/',signIn:'https://offerup.com/login/?next=/post/',comps:q=>`https://offerup.com/search?q=${q}`},
 {id:'MERCARI',name:'Mercari',tagline:'Quick ship-only resale listings',create:'https://www.mercari.com/sell/',signIn:'https://www.mercari.com/login/?redirect=%2Fsell%2F',comps:q=>`https://www.mercari.com/search/?keyword=${q}`},
 {id:'POSHMARK',name:'Poshmark',tagline:'Fashion, shoes, decor & home goods',create:'https://poshmark.com/create-listing',signIn:'https://poshmark.com/login?redirect_url=%2Fcreate-listing',comps:q=>`https://poshmark.com/search?query=${q}`},
];
function treasureToDraft(t){
 const mid=Math.max(1,Math.round(((+t.estimatedMinUsd||0)+(+t.estimatedMaxUsd||0))/2));
 const desc=[`${t.name} (${String(t.condition||'FAIR').charAt(0)+String(t.condition||'FAIR').slice(1).toLowerCase()} condition)`,'',
  t.whyValuable||'',t.brandClue?`Details: ${t.brandClue}`:'',t.flipTip?`Note: ${t.flipTip}`:'',
  '',`Category: ${CAT_LABEL[t.category]||t.category}`,'Listed via Garbie.'].filter(x=>x!=='').join('\n');
 return {title:String(t.name).slice(0,80),price:mid,category:t.category,condition:t.condition,description:desc,findId:null};
}
function findToDraft(f){
 if(!f)return null;
 const mid=Math.max(1,Math.round(((+f.estimatedMinUsd||0)+(+f.estimatedMaxUsd||0))/2));
 const cond=String(f.condition||'FAIR').charAt(0)+String(f.condition||'FAIR').slice(1).toLowerCase();
 const desc=[`${f.name} (${cond} condition)`,'',f.brandClue?`Details: ${f.brandClue}`:'',f.notes||'',
  f.flipTip?`Note: ${f.flipTip}`:'','',`Category: ${CAT_LABEL[f.category]||f.category}`,
  'Local pickup / message with questions.'].filter(x=>x!=='').join('\n');
 return {title:String(f.name).slice(0,80),price:mid,category:f.category,condition:f.condition,description:desc,findId:f.id};
}
const draftText=d=>`${d.title}
Price: $${d.price}
Condition: ${String(d.condition||'FAIR').charAt(0)+String(d.condition||'FAIR').slice(1).toLowerCase()}

${d.description}`;
let currentDraft=null;
function openSell(draft){
 if(!draft)return;currentDraft=draft;
 $('#sellBody').innerHTML=`<div class="sell-draft">${esc(draftText(draft))}</div>
  <div class="treasure-actions"><button class="btn primary small" id="copyDraft">📋 Copy listing</button>
  <button class="btn pale small" id="shareDraft">Share draft</button>
  ${draft.findId?'<button class="btn pale small" id="markListed">🏷 Mark listed</button>':''}</div>
  <p class="muted">Tap a platform — Garbie copies the draft, then opens its sign-in &amp; listing page to paste.</p>`+
  SELL_PLATFORMS.map(p=>`<div class="sell-platform"><div><h3>${p.name}</h3><p class="muted">${p.tagline}</p></div>
   <button class="btn pale small" data-comps="${p.id}">Sold comps</button>
   <button class="btn primary small" data-sell-platform="${p.id}">List →</button></div>`).join('');
 $('#sellSheet').hidden=false;
 $('#copyDraft').onclick=async()=>{try{await navigator.clipboard.writeText(draftText(draft));toast('📋 Listing copied — ready to paste!');}catch(e){toast('Copy blocked — long-press the draft text.');}};
 $('#shareDraft').onclick=async()=>{
  if(navigator.share)try{await navigator.share({title:draft.title,text:draftText(draft)});return;}catch(e){}
  $('#copyDraft').click();};
 const ml=$('#markListed');if(ml)ml.onclick=async()=>{await markFind(draft.findId,'LISTED');$('#sellSheet').hidden=true;};
 $$('[data-sell-platform]').forEach(b=>b.onclick=async()=>{
  const p=SELL_PLATFORMS.find(x=>x.id===b.dataset.sellPlatform);
  try{await navigator.clipboard.writeText(draftText(draft));}catch(e){}
  toast(`📋 Draft copied! Opening ${p.name}…`);
  window.open(p.signIn,'_blank','noopener');
 });
 $$('[data-comps]').forEach(b=>b.onclick=()=>{
  const p=SELL_PLATFORMS.find(x=>x.id===b.dataset.comps);
  window.open(p.comps(encodeURIComponent(draft.title.slice(0,80))),'_blank','noopener');});
}
$('#sellClose').onclick=()=>$('#sellSheet').hidden=true;
$('#sellSheet').addEventListener('click',e=>{if(e.target.id==='sellSheet')$('#sellSheet').hidden=true;});
/* Scan history */
$('#historyBtn').onclick=()=>{
 $('#historyBody').innerHTML=scanHistory.length?scanHistory.map(s=>`<div class="history-item">
  <span class="verdict ${s.verdict==='STOP_NOW'?'stop':s.verdict==='SKIP_IT'?'skip':'worth'}">${verdictLabel(s.verdict)}</span>
  <h3>${esc(s.pileHeadline||'Pile scan')}</h3><p>${esc(s.summary||'')}</p>
  <p class="muted">${s.treasureCount||0} treasures · $${s.totalMinUsd||0}–$${s.totalMaxUsd||0}</p></div>`).join('')
  :'<div class="card">No scans yet — snap a pile in Scan. 📷</div>';
 $('#historySheet').hidden=false;
};
$('#historyClose').onclick=()=>$('#historySheet').hidden=true;
$('#historySheet').addEventListener('click',e=>{if(e.target.id==='historySheet')$('#historySheet').hidden=true;});
document.addEventListener('keydown',e=>{if(e.key==='Escape'){$('#editorSheet').hidden=true;$('#sellSheet').hidden=true;$('#historySheet').hidden=true;}});

/* Map + zones (preserved) */
const map=L.map('map',{zoomControl:false,tapHold:true}).setView([myPos.lat,myPos.lon],15);
map.doubleClickZoom.disable(); /* double-tap/click opens honeycomb, like Android */
const street=L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{attribution:'© OpenStreetMap'});
const aerial=L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',{attribution:'Esri'});
let baseLayer=street.addTo(map);
let zoneLayer=null,userZones=L.layerGroup().addTo(map);
const pinLayer=L.layerGroup().addTo(map);
const zoneColors={Monday:'#B388EB',Tuesday:'#AED581',Wednesday:'#F48FB1',Thursday:'#FFF176',Friday:'#90CAF9'};
$('#legend').innerHTML=Object.entries(zoneColors).map(([d,c])=>`<span style="background:${c}">${d}</span>`).join('');
let trashOn=true,zonesOn=true,alleysOn=true;
function refreshZones(){
 if(!zoneLayer)return;
 if(trashOn&&zonesOn)zoneLayer.addTo(map);else map.removeLayer(zoneLayer);
}
fetch('zones.geojson').then(r=>r.json()).then(g=>{
 zoneLayer=L.geoJSON(g,{style:f=>({color:'#555',weight:1,fillColor:f.properties.color||zoneColors[f.properties.day]||'#ccc',fillOpacity:.45,dashArray:f.properties.exact===false?'6 6':null}),
  onEachFeature:(f,l)=>{const area=String(f.properties.area||'').replace(/ Zone \d+$/,'');
   l.bindTooltip(`${area} ${String(f.properties.day||'').slice(0,3)}${f.properties.exact===false?' (approx)':''}`,{permanent:true,direction:'center',className:'zone-label'});}});
 refreshZones();
}).catch(e=>console.warn('zones',e));
function toggleBtn(btn,on,pink){
 btn.classList.toggle('on-green',on&&!pink);
 btn.classList.toggle('on-pink',on&&pink);
}
$('#trashToggle').onclick=e=>{trashOn=!trashOn;toggleBtn(e.target,trashOn);refreshZones();};
$('#zonesBtn').onclick=e=>{zonesOn=!zonesOn;toggleBtn(e.target,zonesOn);refreshZones();};
$('#alleysToggle').onclick=e=>{alleysOn=!alleysOn;toggleBtn(e.target,alleysOn,true);
 (document.querySelector('.leaflet-tile-pane')||{style:{}}).style.filter=alleysOn?'sepia(.35) hue-rotate(35deg) saturate(.75)':'';};
(document.querySelector('.leaflet-tile-pane')||{style:{}}).style.filter='sepia(.35) hue-rotate(35deg) saturate(.75)';
$$('.layer-chip').forEach(b=>b.onclick=()=>{
 $$('.layer-chip').forEach(x=>x.classList.toggle('active',x===b));
 map.removeLayer(baseLayer);
 baseLayer=b.dataset.layer==='aerial'?aerial:street;
 baseLayer.addTo(map);
 (document.querySelector('.leaflet-tile-pane')||{style:{}}).style.filter=b.dataset.layer==='alley'?'sepia(.35) hue-rotate(35deg) saturate(.75)':'';
});
$('#locateBtn').onclick=()=>locate(true);
$('#routeBtn').onclick=()=>$('#alleysToggle').click();
$('#zoomIn').onclick=()=>map.zoomIn();$('#zoomOut').onclick=()=>map.zoomOut();
$('#fitBtn').onclick=()=>{if(zoneLayer)map.fitBounds(zoneLayer.getBounds());};
function renderPins(list=finds){
 pinLayer.clearLayers();
 L.circleMarker([myPos.lat,myPos.lon],{radius:11,color:'#064E1F',weight:4,fillColor:'#9BE63B',fillOpacity:1}).addTo(pinLayer);
 list.filter(f=>f.latitude&&f.longitude).forEach(f=>{
  const st=stickerFor(f);
  const icon=L.divIcon({className:'sticker-pin',html:`<div style="background:${st.color}">${st.emoji}</div>`,iconSize:[44,44],iconAnchor:[22,22]});
  const src=sourceUrl(f);
  const marker=L.marker([f.latitude,f.longitude],{icon}).bindPopup(
   (src?`<a class="popup-title" href="${esc(src)}" target="_blank" rel="noopener"><b>${st.emoji} ${esc(f.title)} ↗</b></a>`:`<b>${st.emoji} ${esc(f.title)}</b>`)+
   `<br>${esc(f.locationHint||'')}<br>${statusOf(f)}`+
   (src?`<br><a class="popup-view" href="${esc(src)}" target="_blank" rel="noopener">🔗 View listing ↗</a>`:'')+
   `<br><button type="button" class="popup-trash" data-popup-delete="${esc(f.id)}">🗑 Trash this pin</button>`);
  marker.on('popupopen',e=>{
   const btn=e.popup.getElement()?.querySelector('[data-popup-delete]');
   if(btn)btn.onclick=()=>deletePin(btn.dataset.popupDelete);
  });
  marker.addTo(pinLayer);
 });
}
$('#viewList').onclick=()=>{$('#viewList').classList.add('active');$('#viewMap').classList.remove('active');$('#mapWrap').hidden=true;$('#finds').scrollIntoView({behavior:'smooth'});};
$('#viewMap').onclick=()=>{$('#viewMap').classList.add('active');$('#viewList').classList.remove('active');$('#mapWrap').hidden=false;setTimeout(()=>map.invalidateSize(),60);};

/* Honeycomb sheet */
function renderHoneycomb(){
 $('#honeycomb').innerHTML=STICKERS.map((s,i)=>`<button type="button" class="hex" data-hex="${s.id}" style="background:${s.color};animation-delay:${i*35}ms" title="${esc(s.label)}">${s.emoji}<small>${esc(s.label)}</small></button>`).join('');
 $$('[data-hex]').forEach(b=>b.onclick=()=>instantDrop(b.dataset.hex));
}
function setHoneyMode(mode){
 honeyMode=mode;
 $('#modeReturn').classList.toggle('active',mode==='RETURN_LATER');
 $('#modeFree').classList.toggle('active',mode==='FREE_PICKUP');
}
$('#modeReturn').onclick=()=>setHoneyMode('RETURN_LATER');
$('#modeFree').onclick=()=>setHoneyMode('FREE_PICKUP');
let honeyOpenedAt=0;
function openHoney(latlng){
 honeyLatLng=latlng||{lat:myPos.lat,lng:myPos.lon};
 $('#honeyCoords').textContent=`${honeyLatLng.lat.toFixed(5)},  ${honeyLatLng.lng.toFixed(5)}`;
 setHoneyMode(honeyMode);
 renderHoneycomb();$('#honeySheet').hidden=false;honeyOpenedAt=Date.now();
}
$('#honeyClose').onclick=()=>$('#honeySheet').hidden=true;
/* ignore the click that ends the long-press which just opened the sheet */
$('#honeySheet').addEventListener('click',e=>{if(e.target.id==='honeySheet'&&Date.now()-honeyOpenedAt>450)$('#honeySheet').hidden=true;});
$('#fab').onclick=()=>openHoney({lat:myPos.lat,lng:myPos.lon});
/* Long-press: Leaflet maps do NOT fire touchstart/touchend (only click/dblclick/
   mousedown/mouseup/contextmenu/...), so the old handler never ran on phones.
   Android long-press + desktop right-click arrive as contextmenu; iOS Safari
   gets a simulated contextmenu via tapHold:true above. A native pointer
   long-press timer covers everything else. */
map.on('contextmenu',e=>openHoney(e.latlng));
map.on('dblclick',e=>openHoney(e.latlng));
(function(){
 const el=map.getContainer();let timer=null,start=null,fired=false;
 const cancel=()=>{clearTimeout(timer);timer=null;start=null;};
 el.addEventListener('pointerdown',e=>{
  if(!e.isPrimary||(e.pointerType==='mouse'&&e.button!==0))return;
  if(e.target.closest('.leaflet-popup,.leaflet-control'))return;
  start={x:e.clientX,y:e.clientY};fired=false;clearTimeout(timer);
  timer=setTimeout(()=>{
   fired=true;
   const r=el.getBoundingClientRect();
   openHoney(map.containerPointToLatLng(L.point(e.clientX-r.left,e.clientY-r.top)));
  },550);
 });
 el.addEventListener('pointermove',e=>{
  if(start&&Math.hypot(e.clientX-start.x,e.clientY-start.y)>14)cancel();
 });
 ['pointerup','pointercancel','pointerleave'].forEach(t=>el.addEventListener(t,cancel));
 /* swallow the click ending a long-press so it can't hit the sheet backdrop */
 el.addEventListener('click',e=>{if(fired){e.preventDefault();e.stopPropagation();fired=false;}},true);
})();

async function addPickup(data){
 const {collection,addDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
 return addDoc(collection(db,'pickups'),{
  claimedByUid:'',posterLabel:'Kealy (web)',estimatedMinUsd:0,estimatedMaxUsd:0,
  status:'AVAILABLE',visibility:'PUBLIC',userId:uid,
  createdAt:serverTimestamp(),updatedAt:serverTimestamp(),...data});
}
async function instantDrop(stickerId){
 selectedSticker=stickerId;
 const st=stickerById(stickerId);
 const mode=honeyMode,ll=honeyLatLng||{lat:myPos.lat,lng:myPos.lon};
 $('#honeySheet').hidden=true; /* close immediately on tap, like Android — never wait on Firestore */
 toast(`${st.emoji} Dropping ${st.label}…`);
 if(!await ensureDb()){toast('⚠️ Firebase not ready yet — sticker not dropped. Try again in a moment.',5000);return;}
 try{
  await addPickup({title:st.label,category:'OTHER',sticker:stickerId,dropType:mode,
   locationHint:'',notes:mode==='RETURN_LATER'?'Return later pin':'Free pickup pin',
   latitude:ll.lat,longitude:ll.lng});
  $('#status').textContent=`${st.emoji} ${st.label} dropped!`;
  toast(`${st.emoji} ${st.label} dropped!`);
 }catch(e){toast('⚠️ Could not drop pin: '+e.message,6000);}
}
const field=(form,name)=>form.elements.namedItem(name);
function renderComposerStickers(){
 $('#composerStickers').innerHTML=STICKERS.map(s=>`<button type="button" data-csticker="${s.id}" class="${s.id===selectedSticker?'sel':''}" style="background:${s.color}" title="${esc(s.label)}">${s.emoji}</button>`).join('');
 $$('[data-csticker]').forEach(b=>b.onclick=()=>{selectedSticker=b.dataset.csticker;renderComposerStickers();
  $('#composerSticker').textContent=`Sticker: ${stickerById(selectedSticker).emoji} ${stickerById(selectedSticker).label}`;});
}
$('#detailedBtn').onclick=()=>{
 $('#honeySheet').hidden=true;
 const f=$('#postForm'),ll=honeyLatLng||{lat:myPos.lat,lng:myPos.lon};
 field(f,'latitude').value=ll.lat.toFixed(6);field(f,'longitude').value=ll.lng.toFixed(6);
 field(f,'dropType').value=honeyMode;
 $('#composerSticker').textContent=`Sticker: ${stickerById(selectedSticker).emoji} ${stickerById(selectedSticker).label}`;
 renderComposerStickers();
 $('#composer').hidden=false;
};
function addUserZone(latlng){
 const day=prompt('Trash / bulk pickup day for this zone? (Monday–Friday)','Wednesday');
 if(!day)return;
 const zones=JSON.parse(localStorage.getItem('garbie-user-zones')||'[]');
 zones.push({lat:latlng.lat,lng:latlng.lng,day});
 localStorage.setItem('garbie-user-zones',JSON.stringify(zones));
 L.circle([latlng.lat,latlng.lng],{radius:250,color:'#E82C7C',fillColor:zoneColors[day]||'#FFD6E8',fillOpacity:.4})
  .bindTooltip(`${day} zone`,{permanent:true,className:'zone-label'}).addTo(userZones);
 $('#status').textContent=`📅 ${day} trash zone set here.`;
}
$('#trashZoneBtn').onclick=()=>{$('#honeySheet').hidden=true;addUserZone(honeyLatLng||{lat:myPos.lat,lng:myPos.lon});};
$('#addZoneBtn').onclick=()=>addUserZone({lat:myPos.lat,lng:myPos.lon});
JSON.parse(localStorage.getItem('garbie-user-zones')||'[]').forEach(z=>{
 L.circle([z.lat,z.lng],{radius:250,color:'#E82C7C',fillColor:zoneColors[z.day]||'#FFD6E8',fillOpacity:.4})
  .bindTooltip(`${z.day} zone`,{permanent:true,className:'zone-label'}).addTo(userZones);
});

/* Detailed composer */
$('#composerClose').onclick=()=>$('#composer').hidden=true;
document.addEventListener('keydown',e=>{if(e.key==='Escape'){$('#honeySheet').hidden=true;$('#composer').hidden=true;}});
$('#composer').addEventListener('click',e=>{if(e.target.id==='composer')$('#composer').hidden=true;});
$('#gpsBtn').onclick=()=>{const f=$('#postForm');field(f,'latitude').value=myPos.lat.toFixed(6);field(f,'longitude').value=myPos.lon.toFixed(6);locate(false);};
async function updateStatus(id,status){
 if(!await ensureDb()){alert('Firebase not configured yet.');return;}
 const {doc,updateDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
 try{await updateDoc(doc(db,'pickups',id),{status,claimedByUid:status==='CLAIMED'?uid:'',updatedAt:serverTimestamp()});}
 catch(e){alert('Could not update: '+e.message+' (rules may need claim update clause)');}
}
$('#postForm').onsubmit=async e=>{
 e.preventDefault();
 if(!await ensureDb()){$('#postStatus').textContent='Firebase not configured yet.';return;}
 const fd=new FormData(e.target);
 const lat=parseFloat(fd.get('latitude')),lon=parseFloat(fd.get('longitude'));
 try{
  await addPickup({title:fd.get('title'),category:fd.get('category'),notes:fd.get('notes'),
   locationHint:fd.get('locationHint'),visibility:fd.get('visibility'),dropType:fd.get('dropType'),
   sticker:selectedSticker,latitude:isNaN(lat)?myPos.lat:lat,longitude:isNaN(lon)?myPos.lon:lon});
  $('#postStatus').textContent='Posted! ✨';e.target.reset();
  setTimeout(()=>{$('#composer').hidden=true;$('#postStatus').textContent='';},700);
 }catch(err){$('#postStatus').textContent='Could not post: '+err.message;}
};


/* Proximity alerts (web: watchPosition + Notification while open) */
let alertWatch=null;const alertedAt={};
/* Nearby-find sound: default nerdy-dude "OMG I'M CRUMMING!" (Richard inside joke).
   Browsers can't set the phone notification tone, so this plays in-app while
   Garbie is open (when proximity alerts run). Picker: crumming / chime / mute. */
const alertAudio=new Audio('alert-sound.mp3?v=13');alertAudio.preload='auto';
try{const savedSound=localStorage.getItem('garbie-alert-sound');if(savedSound)$('#alertSound').value=savedSound;}catch(e){}
function playAlertSound(){
 try{if(navigator.vibrate)navigator.vibrate([200,100,200]);}catch(e){}
 const mode=$('#alertSound')?$('#alertSound').value:'crumming';
 if(mode==='off')return;
 if(mode==='chime'){
  try{const ctx=playAlertSound.ctx||(playAlertSound.ctx=new (window.AudioContext||window.webkitAudioContext)());
   [1318.5,1760,2637].forEach((f,i)=>{const o=ctx.createOscillator(),g=ctx.createGain();
    o.type='sine';o.frequency.value=f;g.gain.setValueAtTime(.25,ctx.currentTime+i*.12);
    g.gain.exponentialRampToValueAtTime(.001,ctx.currentTime+i*.12+.5);
    o.connect(g).connect(ctx.destination);o.start(ctx.currentTime+i*.12);o.stop(ctx.currentTime+i*.12+.55);});
  }catch(e){}
  return;
 }
 try{alertAudio.currentTime=0;const p=alertAudio.play();if(p)p.catch(()=>{});}catch(e){}
}
if($('#alertSound'))$('#alertSound').onchange=e=>{
 try{localStorage.setItem('garbie-alert-sound',e.target.value);}catch(err){}
 playAlertSound(); /* preview + unlocks audio on this user gesture */
};
$('#alertSticker').innerHTML='<option value="">Any sticker</option>'+STICKERS.map(s=>`<option value="${s.id}">${s.emoji} ${s.label}</option>`).join('');
function haversineMi(a,b,c,d){const R=3958.8,dLat=(c-a)*Math.PI/180,dLon=(d-b)*Math.PI/180;
 const x=Math.sin(dLat/2)**2+Math.cos(a*Math.PI/180)*Math.cos(c*Math.PI/180)*Math.sin(dLon/2)**2;
 return 2*R*Math.asin(Math.sqrt(x));}
function checkProximity(){
 if(!$('#alertsToggle').checked)return;
 const radius=parseFloat($('#alertRadius').value)||0.5,want=$('#alertSticker').value;
 finds.filter(f=>f.latitude&&f.longitude&&statusOf(f)==='AVAILABLE')
  .filter(f=>!want||stickerFor(f).id===want)
  .forEach(f=>{
   const mi=haversineMi(myPos.lat,myPos.lon,f.latitude,f.longitude);
   if(mi<=radius&&Date.now()-(alertedAt[f.id]||0)>30*60*1000){
    alertedAt[f.id]=Date.now();
    const msg=`${stickerFor(f).emoji} ${f.title} is ${mi.toFixed(2)} mi away!`;
    toast('🔔 '+msg,6000);$('#status').textContent='🔔 '+msg;
    playAlertSound();
    if('Notification' in window&&Notification.permission==='granted'){
     try{new Notification('Garbie nearby treasure',{body:msg,icon:'icons/icon-192.png'});}catch(e){}
    }
   }});
}
$('#alertsToggle').onchange=async e=>{
 $('#alertSettings').hidden=!e.target.checked;
 if(e.target.checked){
  try{alertAudio.load();}catch(err){} /* prime sound on user gesture */
  if('Notification' in window&&Notification.permission==='default')try{await Notification.requestPermission();}catch(err){}
  $('#status').textContent='🔔 Live Nearby Alerts on — keep Garbie open while hunting.';
  if(navigator.geolocation&&alertWatch===null)alertWatch=navigator.geolocation.watchPosition(p=>{
   myPos={lat:p.coords.latitude,lon:p.coords.longitude,acc:Math.round(p.coords.accuracy)};
   $('#gpsCoords').textContent=`${myPos.lat.toFixed(5)}, ${myPos.lon.toFixed(5)} ±${myPos.acc}m`;
   checkProximity();
  },()=>{},{enableHighAccuracy:true,maximumAge:15000});
  checkProximity();
 }else{
  $('#status').textContent='Live Nearby Alerts off.';
  if(alertWatch!==null&&navigator.geolocation){navigator.geolocation.clearWatch(alertWatch);alertWatch=null;}
 }
};
$('#alertRadius').onchange=checkProximity;$('#alertSticker').onchange=checkProximity;
/* Alley overlay via OpenStreetMap Overpass (alleys/service roads + bins) */
let alleyLayer=L.layerGroup(),alleyTimer=null,alleyKey='';
async function loadAlleys(){
 if(!alleysOn||map.getZoom()<14){alleyLayer.removeFrom(map);return;}
 const b=map.getBounds(),key=[b.getSouth(),b.getWest(),b.getNorth(),b.getEast()].map(x=>x.toFixed(3)).join(',');
 if(key===alleyKey){alleyLayer.addTo(map);return;}alleyKey=key;
 const q=`[out:json][timeout:20];(way["highway"~"service|alley|track"](${b.getSouth()},${b.getWest()},${b.getNorth()},${b.getEast()});node["amenity"~"waste_basket|recycling"](${b.getSouth()},${b.getWest()},${b.getNorth()},${b.getEast()}););out geom;`;
 try{
  const r=await fetch('https://overpass-api.de/api/interpreter',{method:'POST',body:'data='+encodeURIComponent(q)});
  if(!r.ok)throw new Error('Overpass '+r.status);
  const data=await r.json();alleyLayer.clearLayers();
  (data.elements||[]).forEach(el=>{
   if(el.type==='way'&&el.geometry){
    const alley=(el.tags?.service==='alley'||el.tags?.highway==='alley');
    L.polyline(el.geometry.map(p=>[p.lat,p.lon]),{color:alley?'#FF5FA2':'#9BE63B',weight:alley?5:4,opacity:.85}).addTo(alleyLayer);
   }else if(el.type==='node'){
    L.circleMarker([el.lat,el.lon],{radius:7,color:'#064E1F',weight:3,fillColor:'#9BE63B',fillOpacity:1})
     .bindTooltip(el.tags?.amenity==='recycling'?'♻️ Recycling':'🗑 Bin').addTo(alleyLayer);
   }});
  if(alleysOn)alleyLayer.addTo(map);
 }catch(e){console.warn('alley overlay',e);alleyKey='';}
}
map.on('moveend zoomend',()=>{clearTimeout(alleyTimer);alleyTimer=setTimeout(loadAlleys,600);});
const _alleysClick=$('#alleysToggle').onclick;
$('#alleysToggle').onclick=e=>{_alleysClick(e);if(alleysOn)loadAlleys();else alleyLayer.removeFrom(map);};
$('#routeBtn').onclick=()=>$('#alleysToggle').click();
setTimeout(loadAlleys,1200);
/* User pickup zones list + Firestore sync */
function renderUserZones(){
 const zones=JSON.parse(localStorage.getItem('garbie-user-zones')||'[]');
 $('#userZones').innerHTML=zones.map((z,i)=>`<div class="user-zone"><span>📅 <b>${esc(z.day)}</b> zone · ${Number(z.lat).toFixed(4)}, ${Number(z.lng).toFixed(4)}</span>
  <button class="act-ghost act-trash" data-del-zone="${i}" aria-label="Delete zone">🗑</button></div>`).join('');
 $$('[data-del-zone]').forEach(b=>b.onclick=()=>{
  const zones=JSON.parse(localStorage.getItem('garbie-user-zones')||'[]');
  zones.splice(+b.dataset.delZone,1);localStorage.setItem('garbie-user-zones',JSON.stringify(zones));
  userZones.clearLayers();
  zones.forEach(z=>L.circle([z.lat,z.lng],{radius:250,color:'#E82C7C',fillColor:zoneColors[z.day]||'#FFD6E8',fillOpacity:.4})
   .bindTooltip(`${z.day} zone`,{permanent:true,className:'zone-label'}).addTo(userZones));
  renderUserZones();toast('🗑 Zone removed.');
 });
}
renderUserZones();
const _addUserZone=addUserZone;
addUserZone=function(latlng){
 const before=JSON.parse(localStorage.getItem('garbie-user-zones')||'[]').length;
 _addUserZone(latlng);
 const zones=JSON.parse(localStorage.getItem('garbie-user-zones')||'[]');
 renderUserZones();
 if(zones.length>before&&db&&uid){
  import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js').then(async({addDoc,collection,serverTimestamp})=>{
   try{await addDoc(collection(db,'users',uid,'pickupZones'),{userId:uid,...zones[zones.length-1],createdAt:serverTimestamp(),updatedAt:serverTimestamp()});}catch(e){console.warn('zone sync',e);}
  });
 }
};

/* Firebase + Google sign-in (anon browse preserved) */

let firebaseReady=null,firebaseError=null;
async function ensureDb(){
 if(db&&uid)return true;
 if(!firebaseReady)firebaseReady=initFirebase().catch(e=>{firebaseError=e;throw e;});
 let t;try{await Promise.race([firebaseReady,new Promise(r=>t=setTimeout(r,8000))]);}
 catch(e){firebaseError=e;console.warn('Firebase init',e);}clearTimeout(t);
 return !!(db&&uid);
}
function updateAccountUI(){
 const btn=$('#googleBtn');
 if(currentUser&&!currentUser.isAnonymous){
  $('#accountTitle').textContent='Hi, '+(currentUser.displayName||'Garbie hunter')+' 💎';
  $('#accountNote').textContent='Signed in as '+currentUser.email+' — this stash syncs with the Android app.';
  $('#accountInitial').textContent=(currentUser.displayName||currentUser.email||'K').charAt(0).toUpperCase();
  btn.textContent='Sign out';
 }else{
  $('#accountTitle').textContent='Guest stash';
  $('#accountNote').textContent='Sign in with Google to share this stash with the Android app. Browsing stays anonymous until you choose.';
  $('#accountInitial').textContent='K';btn.textContent='Sign in with Google';
 }
}
async function subscribeStash(){
 stashUnsubs.forEach(u=>{try{u();}catch(e){}});stashUnsubs=[];
 if(!db||!uid){stashFinds=[];scanHistory=[];renderStash();return;}
 const {collection,query,orderBy,onSnapshot}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
 const mk=(name,set)=>onSnapshot(query(collection(db,'users',uid,name),orderBy('createdAt','desc')),
  snap=>{set(snap.docs.map(d=>({id:d.id,...d.data()})));renderStash();},
  err=>console.warn(name,err));
 stashUnsubs.push(mk('finds',v=>stashFinds=v));
 stashUnsubs.push(mk('scans',v=>scanHistory=v));
}
$('#googleBtn').onclick=async()=>{
 if(!auth){toast('⚠️ Firebase not ready yet.');return;}
 const {GoogleAuthProvider,signInWithPopup,linkWithPopup,signOut,signInAnonymously}=
  await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-auth.js');
 try{
  if(currentUser&&!currentUser.isAnonymous){await signOut(auth);await signInAnonymously(auth);toast('Signed out — back to guest stash.');return;}
  const provider=new GoogleAuthProvider();
  try{await linkWithPopup(auth.currentUser,provider);} /* keep guest stash */
  catch(e){
   if(/credential-already-in-use|email-already-in-use|provider-already-linked/.test(e.code||''))await signInWithPopup(auth,provider);
   else throw e;
  }
  toast('💎 Signed in — stash syncing with Android!');
 }catch(e){
  if(/popup-closed|cancelled/.test(e.code||''))return;
  toast('⚠️ Google sign-in failed: '+e.message+' (enable Google provider + authorized domain in Firebase console)',7000);
 }
};
async function initFirebase(){
 if(!window.GARBIE_FIREBASE_CONFIG){$('#status').textContent='⚠️ Firebase web config not added yet — map/zones work, live finds need README steps.';render();return;}
 const {initializeApp}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-app.js');
 firebaseApp=initializeApp(window.GARBIE_FIREBASE_CONFIG);
 /* Optional App Check (reCAPTCHA Enterprise site key) — required by AI Logic
    enforcement for some projects; set window.GARBIE_RECAPTCHA_SITE_KEY to enable. */
 if(window.GARBIE_RECAPTCHA_SITE_KEY){
  try{
   const {initializeAppCheck,ReCaptchaEnterpriseProvider}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-app-check.js');
   initializeAppCheck(firebaseApp,{provider:new ReCaptchaEnterpriseProvider(window.GARBIE_RECAPTCHA_SITE_KEY),isTokenAutoRefreshEnabled:true});
  }catch(e){console.warn('App Check',e);}
 }
 const {getAuth,signInAnonymously,onAuthStateChanged}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-auth.js');
 const {getFirestore,collection,query,where,orderBy,limit,onSnapshot}=await import('https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js');
 /* CRITICAL: Garbie data lives in the AI Studio named Firestore database,
   NOT (default) — this project has no (default) database at all, so
   getFirestore(firebaseApp) silently read 0 finds / hung retrying.
   Same database id as firebase.json + Android firebase_applet_config. */
 db=getFirestore(firebaseApp,'ai-studio-android-garbie-51354774-01af-4171-8b45-a633f97652ff');auth=getAuth(firebaseApp);
 $('#status').textContent='⏳ Signing in & loading live finds…';
 await Promise.race([new Promise(resolve=>{
  let first=true;
  onAuthStateChanged(auth,async user=>{
   currentUser=user;uid=user?.uid||null;updateAccountUI();
   if(user){subscribeStash();if(first){first=false;resolve();}}
   else if(first){first=false;try{await signInAnonymously(auth);}catch(e){firebaseError=e;console.warn('Anonymous sign-in',e);$('#status').textContent='⚠️ Anonymous sign-in failed: '+e.message;}resolve();}
  });
 }),new Promise((_,rej)=>setTimeout(()=>rej(new Error('sign-in timed out after 15s — check connection and refresh')),15000))]);
 const q=query(collection(db,'pickups'),where('visibility','==','PUBLIC'),orderBy('createdAt','desc'),limit(100));
 let gotSnap=false;
 const snapWatch=setTimeout(()=>{if(!gotSnap)$('#status').textContent='⚠️ Live finds not loading (no response in 15s) — check connection, then refresh. If this persists, screenshot this line.';},15000);
 onSnapshot(q,snap=>{gotSnap=true;clearTimeout(snapWatch);finds=snap.docs.map(d=>({id:d.id,...d.data()}));
  $('#status').textContent=finds.length?`${finds.length} free finds · updates automatically ✨`:'0 free finds — connected, but the database returned none. Screenshot this line if Android shows finds.';
  render();checkProximity();
 },err=>{gotSnap=true;clearTimeout(snapWatch);firebaseError=err;console.warn('Live finds',err);
  $('#status').textContent='⚠️ Live finds error ('+(err.code||'unknown')+'): '+err.message+' — screenshot this line.';toast('⚠️ Live finds error: '+err.message,7000);});
}

/* Startup — actually start Firebase (was defined but never called, so db/uid/
   firebaseApp stayed null and Scan/Stash/Drops all reported "not ready"). */
render();updateAccountUI();
firebaseReady=initFirebase().catch(e=>{
 firebaseError=e;console.warn('Firebase init failed',e);
 $('#status').textContent='⚠️ Firebase failed to start: '+(e.message||e);
 toast('⚠️ Firebase failed to start: '+(e.message||e),7000);
});

if('serviceWorker' in navigator)navigator.serviceWorker.register('sw.js?v=13',{updateViaCache:'none'}).catch(()=>{});
