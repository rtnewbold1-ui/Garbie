const $=s=>document.querySelector(s), $$=s=>[...document.querySelectorAll(s)];
const hero=window.GARBIE_HERO||'';
$('#hero').src=hero; $('#guideHero').src=hero;
const days=['Sunday','Monday','Tuesday','Wednesday','Thursday','Friday','Saturday'];
$('#today').textContent=`Today is ${days[new Date().getDay()]} — check Drops for today's trash zones.`;

/* 12 MapStickers — exact Android emoji + colors */
const STICKERS=[
 {id:'GEM',emoji:'💎',color:'#D49B00',label:'Gem'},
 {id:'FURNITURE',emoji:'🛋️',color:'#E82C7C',label:'Furniture'},
 {id:'LAMP',emoji:'💡',color:'#E69A00',label:'Lamp'},
 {id:'TECH',emoji:'🎮',color:'#6B4EFF',label:'Tech'},
 {id:'TOOLS',emoji:'🧰',color:'#0A5C26',label:'Tools'},
 {id:'HOT_BIN',emoji:'🗑️',color:'#02511B',label:'Hot Bin'},
 {id:'CURB_PILE',emoji:'📦',color:'#C9641B',label:'Curb Pile'},
 {id:'FASHION',emoji:'👜',color:'#FF4D97',label:'Fashion'},
 {id:'BOOKS',emoji:'📚',color:'#1F78D1',label:'Books'},
 {id:'BIKE',emoji:'🚲',color:'#5A9A12',label:'Bike'},
 {id:'NEEDS_TRUCK',emoji:'🚚',color:'#C92A56',label:'Needs Truck'},
 {id:'QUICK_FLIP',emoji:'✨',color:'#B81D78',label:'Quick Flip'},
];
const stickerById=id=>STICKERS.find(s=>s.id===id);
function stickerFor(f){
 if(f.sticker&&stickerById(String(f.sticker).toUpperCase()))return stickerById(String(f.sticker).toUpperCase());
 const c=String(f.category||'OTHER').toUpperCase(), t=String(f.title||'').toLowerCase();
 if(/lamp|light/.test(t))return stickerById('LAMP');
 if(/bike|bicycle/.test(t))return stickerById('BIKE');
 if(/tool|deck|mower|tire/.test(t))return stickerById('TOOLS');
 if(c==='FURNITURE')return stickerById('FURNITURE');
 if(c==='ELECTRONICS'||c==='TOYS')return stickerById('TECH');
 if(c==='BOOKS')return stickerById('BOOKS');
 if(c==='CLOTHING')return stickerById('FASHION');
 if(c==='GARDEN'||c==='PLANTS')return stickerById('HOT_BIN');
 return stickerById('CURB_PILE');
}
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const linkify=s=>esc(s).replace(/(https?:\/\/[^\s]+)/g,'<a class="source-link" href="$1" target="_blank" rel="noopener">Source listing ↗</a>');

/* Tabs */
function showTab(name){
 $$('.bottom-nav button').forEach(b=>b.classList.toggle('active',b.dataset.tab===name));
 ['scan','stash','drops','guide'].forEach(t=>$('#tab-'+t).hidden=t!==name);
 $('#fab').hidden=name!=='drops';
 if(name==='drops'&&!$('#mapWrap').hidden)setTimeout(()=>map.invalidateSize(),60);
 window.scrollTo({top:0});
}
$$('.bottom-nav button').forEach(b=>b.onclick=()=>showTab(b.dataset.tab));
$$('[data-goto]').forEach(b=>b.onclick=()=>showTab(b.dataset.goto));
showTab('scan');

/* Scan preview (AI = Phase D) */
$('#scanFile').onchange=e=>{
 const f=e.target.files[0]; if(!f)return;
 $('#scanImg').src=URL.createObjectURL(f); $('#scanStage').hidden=false;
 $('#scanStatus').textContent='Photo loaded. AI appraisal arrives in Phase D — for now, post it as a Drop so Kealy can claim it.';
};

/* Guide content — ported from Android GuideScreen */
const GEAR=[['headlamp','Headlamp for evening & alley runs'],['gloves','Cut-resistant work gloves on utility belt'],['grabber','Reacher / grabber tool for deep bins'],['flashlight','Bright pocket flashlight for maker stamps'],['tote','Sturdy reusable canvas tote bag'],['respect','Leave every spot cleaner & skip locked gates']];
const gearState=JSON.parse(localStorage.getItem('garbie-gear')||'{}');
function renderGear(){
 $('#gear').innerHTML=GEAR.map(([id,label])=>`<label class="gear-item ${gearState[id]?'done':''}"><input type="checkbox" data-gear="${id}" ${gearState[id]?'checked':''}><span>${esc(label)}</span></label>`).join('');
 $$('[data-gear]').forEach(c=>c.onchange=()=>{gearState[c.dataset.gear]=c.checked;localStorage.setItem('garbie-gear',JSON.stringify(gearState));renderGear();});
}
renderGear();
const TARGETS=[
 ['💡 Mid-Century & Brass Lamps','$40–$250+','Solid brass bases stay cool and resist magnets. Look for Stiffel, Laurel, Hubbell, or heavy ceramic glazes.','Leave cracked glass shades unless the base itself is rare.'],
 ['🧰 Vintage Hand Tools & Toolboxes','$30–$180','USA-stamped Craftsman, Snap-on, Stanley planes, and red steel cantilevered boxes move fast locally.','Surface rust cleans off easily; deeply pitted jaws or cracked housings lose value.'],
 ['🎮 Turntables, Amps & Vinyl','$25–$400+','Silver-face receivers (Pioneer, Marantz, Technics), heavy weighted speakers, and jazz/rock first-press vinyl.','Avoid swollen particleboard speaker cabinets from water exposure.'],
 ['🛋️ Solid Wood & Designer Chairs','$60–$350+','Dovetail drawer joints, walnut/teak grain, bentwood frames, and Danish markings stamped underneath.','Pass immediately on upholstered pieces with damp smells or pest spots.'],
 ['📚 Film Cameras & Retro Games','$35–$300+','Metal-body 35mm SLRs, Polaroid SX-70s, classic handheld consoles, and brass lenses sell even untested for parts.','Check lens glass with a flashlight for heavy fungus or separation.'],
];
let openTarget=0;
function renderTargets(){
 $('#targets').innerHTML=TARGETS.map(([t,v,clues,skip],i)=>`<div class="target">
  <button class="target-head" data-target="${i}"><span>${esc(t)}</span><span class="value-badge">${esc(v)}</span><span>${openTarget===i?'▾':'▸'}</span></button>
  ${openTarget===i?`<div class="target-body"><p>${esc(clues)}</p><p class="skip">Skip if: ${esc(skip)}</p></div>`:''}</div>`).join('');
 $$('[data-target]').forEach(b=>b.onclick=()=>{openTarget=openTarget==b.dataset.target?-1:+b.dataset.target;renderTargets();});
}
renderTargets();
const PLATFORMS=[['Local Cash',0],['Local Ship',0.10],['Auction App',0.1325],['Vintage Site',0.15]];
let platform=0;
function renderCalc(){
 $('#calcPlatforms').innerHTML=PLATFORMS.map(([l,f],i)=>`<button class="${i===platform?'active':''}" data-platform="${i}">${l} (${Math.round(f*100)}%)</button>`).join('');
 $$('[data-platform]').forEach(b=>b.onclick=()=>{platform=+b.dataset.platform;renderCalc();});
 const price=parseFloat($('#calcPrice').value)||0, prep=parseFloat($('#calcPrep').value)||0;
 const fee=price*PLATFORMS[platform][1], net=Math.round(price-fee-prep);
 $('#calcNet').textContent=(net<0?'-$'+(-net):'$'+net);
 $('#calcDetail').textContent=`Fee: $${Math.round(fee)} • Prep: $${Math.round(prep)}`;
}
$('#calcPrice').oninput=renderCalc; $('#calcPrep').oninput=renderCalc; renderCalc();

/* Drops state */
const cats=['All','Furniture','Electronics','Plants','Books','Kids','Kitchen','Clothing','Sports','Toys','Decor','Garden','Other'];
let activeCat='All', activeSticker='All', finds=[], db=null, uid=null, selectedSticker='CURB_PILE';
$('#chips').innerHTML=cats.map(c=>`<button class="${c==='All'?'active':''}">${c}</button>`).join('');
$$('#chips button').forEach(b=>b.onclick=()=>{activeCat=b.textContent;$$('#chips button').forEach(x=>x.classList.toggle('active',x===b));render();});
$('#stickerFilters').innerHTML=['All',...STICKERS.map(s=>s.id)].map(id=>{
 const s=stickerById(id);return `<button data-sticker-filter="${id}" class="${id==='All'?'active':''}">${s?s.emoji+' '+s.label:'✨ All stickers'}</button>`;}).join('');
$$('[data-sticker-filter]').forEach(b=>b.onclick=()=>{activeSticker=b.dataset.stickerFilter;$$('[data-sticker-filter]').forEach(x=>x.classList.toggle('active',x===b));render();});
$('#search').oninput=render;

function statusLabel(s){return {AVAILABLE:'Available',CLAIMED:'Claimed',PICKED_UP:'Picked up'}[s]||s||'Available';}
function findCard(f){
 const st=stickerFor(f), status=String(f.status||'AVAILABLE').toUpperCase();
 const nav=f.latitude&&f.longitude?`https://www.google.com/maps/dir/?api=1&destination=${f.latitude},${f.longitude}`:null;
 return `<article class="card find-card">
  <div class="sticker-badge" style="background:${st.color}" title="${esc(st.label)}">${st.emoji}</div>
  <div class="find-main"><h3>${esc(f.title)}</h3>
   <div class="pills"><span class="pill status-${status.toLowerCase()}">${esc(statusLabel(status))}</span>
   <span class="pill cat">${esc(f.category||'OTHER')}</span>
   ${f.locationHint?`<span class="pill loc">📍 ${esc(f.locationHint)}</span>`:''}
   ${f.posterLabel?`<span class="pill cat">${esc(f.posterLabel)}</span>`:''}</div>
   <p>${linkify(f.notes||'')}</p>
   <div class="find-actions">
    ${status==='AVAILABLE'?`<button class="act-claim" data-act="CLAIMED" data-id="${esc(f.id)}">Claim it</button>`:''}
    ${status==='CLAIMED'?`<button class="act-picked" data-act="PICKED_UP" data-id="${esc(f.id)}">I picked it up</button><button class="act-ghost" data-act="AVAILABLE" data-id="${esc(f.id)}">Release</button>`:''}
    ${status==='PICKED_UP'?`<button class="act-ghost" data-act="AVAILABLE" data-id="${esc(f.id)}">Reopen</button>`:''}
    ${nav?`<a class="act-ghost" href="${nav}" target="_blank" rel="noopener">Navigate</a>`:''}
    <button class="act-ghost" data-share="${esc(f.id)}">Share</button>
   </div></div></article>`;
}
function filtered(){
 const q=$('#search').value.toLowerCase();
 return finds.filter(f=>(activeCat==='All'||String(f.category||'OTHER').toUpperCase()===activeCat.toUpperCase())
  &&(activeSticker==='All'||stickerFor(f).id===activeSticker)
  &&(!q||JSON.stringify(f).toLowerCase().includes(q)));
}
function render(){
 const list=filtered();
 $('#finds').innerHTML=list.map(findCard).join('')||'<div class="card">No finds match. Try another sticker or search.</div>';
 $$('[data-act]').forEach(b=>b.onclick=()=>updateStatus(b.dataset.id,b.dataset.act));
 $$('[data-share]').forEach(b=>b.onclick=async()=>{
  const f=finds.find(x=>x.id===b.dataset.share);
  const text=`${stickerFor(f).emoji} ${f.title} — ${f.locationHint||''} (Garbie free find)`;
  if(navigator.share)try{await navigator.share({title:'Garbie find',text,url:location.href});return;}catch(e){}
  try{await navigator.clipboard.writeText(text+' '+location.href);b.textContent='Copied!';}catch(e){alert(text);}
 });
 renderPins(list); renderStash();
}
function renderStash(){
 const claimed=finds.filter(f=>String(f.status).toUpperCase()==='CLAIMED');
 const picked=finds.filter(f=>String(f.status).toUpperCase()==='PICKED_UP');
 $('#mFinds').textContent=finds.length; $('#mClaimed').textContent=claimed.length; $('#mPicked').textContent=picked.length;
 const mine=[...claimed,...picked];
 $('#stashList').innerHTML=mine.length?mine.map(findCard).join(''):'<div class="card">Nothing claimed yet — hit <b>Drops</b> and claim a treasure. 💎</div>';
 $$('#stashList [data-act]').forEach(b=>b.onclick=()=>updateStatus(b.dataset.id,b.dataset.act));
}

/* Map + zones */
const map=L.map('map').setView([37.12,-88.68],9);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{attribution:'© OpenStreetMap contributors'}).addTo(map);
let zoneLayer=null; const pinLayer=L.layerGroup().addTo(map);
const zoneColors={Monday:'#B388EB',Tuesday:'#AED581',Wednesday:'#F48FB1',Thursday:'#FFF176',Friday:'#90CAF9'};
$('#legend').innerHTML=Object.entries(zoneColors).map(([d,c])=>`<span style="background:${c}">${d}</span>`).join('');
fetch('zones.geojson').then(r=>r.json()).then(g=>{
 zoneLayer=L.geoJSON(g,{style:f=>({color:'#555',weight:1,fillColor:f.properties.color||zoneColors[f.properties.day]||'#ccc',fillOpacity:.45,dashArray:f.properties.exact===false?'6 6':null}),
  onEachFeature:(f,l)=>{const area=String(f.properties.area||'').replace(/ Zone \d+$/,'');
   l.bindTooltip(`${area} ${String(f.properties.day||'').slice(0,3)}${f.properties.exact===false?' (approx)':''}`,{permanent:true,direction:'center',className:'zone-label'});}}).addTo(map);
}).catch(e=>console.warn('zones',e));
$('#zonesToggle').onchange=e=>{if(!zoneLayer)return;e.target.checked?zoneLayer.addTo(map):map.removeLayer(zoneLayer);};
function renderPins(list=finds){
 pinLayer.clearLayers();
 list.filter(f=>f.latitude&&f.longitude).forEach(f=>{
  const st=stickerFor(f);
  const icon=L.divIcon({className:'sticker-pin',html:`<div style="background:${st.color}">${st.emoji}</div>`,iconSize:[40,40],iconAnchor:[20,20]});
  L.marker([f.latitude,f.longitude],{icon}).bindPopup(`<b>${st.emoji} ${esc(f.title)}</b><br>${esc(f.locationHint||'')}<br>${esc(statusLabel(String(f.status||'AVAILABLE').toUpperCase()))}`).addTo(pinLayer);
 });
}
$('#viewList').onclick=()=>{$('#viewList').classList.add('active');$('#viewMap').classList.remove('active');$('#finds').hidden=false;$('#mapWrap').hidden=true;};
$('#viewMap').onclick=()=>{$('#viewMap').classList.add('active');$('#viewList').classList.remove('active');$('#finds').hidden=true;$('#mapWrap').hidden=false;setTimeout(()=>map.invalidateSize(),60);};
$('#locateBtn').onclick=()=>navigator.geolocation?.getCurrentPosition(p=>map.setView([p.coords.latitude,p.coords.longitude],13),()=>alert('Location unavailable — check Safari location permission.'));
let pressTimer=null;
map.on('mousedown touchstart',e=>{pressTimer=setTimeout(()=>openComposer(e.latlng),650);});
map.on('mouseup touchend move',()=>clearTimeout(pressTimer));
map.on('dblclick',e=>openComposer(e.latlng));

/* Composer + honeycomb */
function renderHoneycomb(){
 $('#honeycomb').innerHTML=STICKERS.map((s,i)=>`<button type="button" class="hex ${s.id===selectedSticker?'selected':''}" data-hex="${s.id}" style="background:${s.color};animation-delay:${i*35}ms" title="${esc(s.label)}">${s.emoji}<small>${esc(s.label)}</small></button>`).join('');
 $$('[data-hex]').forEach(b=>b.onclick=()=>{selectedSticker=b.dataset.hex;renderHoneycomb();});
}
function openComposer(latlng){
 renderHoneycomb(); $('#composer').hidden=false;
 if(latlng){const f=$('#postForm');f.latitude.value=latlng.lat.toFixed(6);f.longitude.value=latlng.lng.toFixed(6);}
}
$('#fab').onclick=()=>openComposer(null);
$('#composerClose').onclick=()=>$('#composer').hidden=true;
$('#composer').addEventListener('click',e=>{if(e.target.id==='composer')$('#composer').hidden=true;});
$('#gpsBtn').onclick=()=>navigator.geolocation?.getCurrentPosition(p=>{const f=$('#postForm');f.latitude.value=p.coords.latitude.toFixed(6);f.longitude.value=p.coords.longitude.toFixed(6);},()=>alert('GPS unavailable.'));

async function updateStatus(id,status){
 if(!db){alert('Firebase not configured yet.');return;}
 const {doc,updateDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
 try{await updateDoc(doc(db,'pickups',id),{status,claimedByUid:status==='CLAIMED'?uid:'',updatedAt:serverTimestamp()});}
 catch(e){alert('Could not update: '+e.message+' (rules may need claim update clause)');}
}
$('#postForm').onsubmit=async e=>{
 e.preventDefault();
 if(!db){$('#postStatus').textContent='Firebase not configured yet.';return;}
 const fd=new FormData(e.target);
 const lat=parseFloat(fd.get('latitude')), lon=parseFloat(fd.get('longitude'));
 const {collection,addDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
 try{
  await addDoc(collection(db,'pickups'),{
   title:fd.get('title'),category:fd.get('category'),notes:fd.get('notes'),
   locationHint:fd.get('locationHint'),status:'AVAILABLE',visibility:fd.get('visibility'),
   dropType:fd.get('dropType'),sticker:selectedSticker,claimedByUid:'',posterLabel:'Kealy (web)',
   estimatedMinUsd:0,estimatedMaxUsd:0,
   latitude:isNaN(lat)?37.1512:lat,longitude:isNaN(lon)?-88.7320:lon,
   userId:uid,createdAt:serverTimestamp(),updatedAt:serverTimestamp()});
  $('#postStatus').textContent='Posted! ✨';e.target.reset();selectedSticker='CURB_PILE';
  setTimeout(()=>{$('#composer').hidden=true;$('#postStatus').textContent='';},700);
 }catch(err){$('#postStatus').textContent='Could not post: '+err.message;}
};

async function initFirebase(){
 if(!window.GARBIE_FIREBASE_CONFIG){$('#status').textContent='⚠️ Firebase web config not added yet — map/zones work, live finds need README steps.';render();return;}
 const {initializeApp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js');
 const {getAuth,signInAnonymously}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js');
 const {getFirestore,collection,query,where,orderBy,limit,onSnapshot}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
 const app=initializeApp(window.GARBIE_FIREBASE_CONFIG);
 db=getFirestore(app);
 const cred=await signInAnonymously(getAuth(app)); uid=cred.user.uid;
 const q=query(collection(db,'pickups'),where('visibility','==','PUBLIC'),orderBy('createdAt','desc'),limit(100));
 onSnapshot(q,snap=>{finds=snap.docs.map(d=>({id:d.id,...d.data()}));
  $('#status').textContent=`${finds.length} free finds · updates automatically ✨`;render();
 },err=>{$('#status').textContent='Live finds error: '+err.message;});
}
initFirebase().catch(e=>{$('#status').textContent='Firebase error: '+e.message;});
if('serviceWorker' in navigator)navigator.serviceWorker.register('sw.js').catch(()=>{});
