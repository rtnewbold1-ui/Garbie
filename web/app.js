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

/* Scan */
function showScan(src,label){
 $('#scanImg').src=src;$('#scanStage').hidden=false;
 $('#scanStatus').textContent=label;
}
[$('#scanFile'),$('#scanTake')].forEach(inp=>inp.onchange=e=>{
 const f=e.target.files[0];if(!f)return;
 showScan(URL.createObjectURL(f),'Photo loaded — AI appraisal needs the secure backend (Phase D), so no key ships in this page.');
});
const sample=()=>showScan(A.demo,'Demo pile loaded — AI appraisal needs the secure backend (Phase D).');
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
let finds=[],db=null,uid=null,myPos={lat:37.15528,lon:-88.72887,acc:null};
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
$('#alertsToggle').onchange=e=>{$('#status').textContent=e.target.checked?'Live Nearby Alerts on — keep Garbie open while hunting.':'Live Nearby Alerts off.';};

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
 return `<article class="find-card">
  <div class="find-top">
   <div class="sticker-badge" style="background:${st.color}">${st.emoji}<i>${i+1}</i></div>
   <div class="find-head"><h3>${esc(f.title)}</h3>
    <p class="find-by">${typeLabel(f)} • by ${esc(f.posterLabel||'Garbie')}</p></div>
   <div class="find-status"><span class="avail-pill ${pillCls}">${status.replace('_',' ')}</span>
    <span class="distance">${distLabel(f)}</span></div>
  </div>
  <div class="find-pills"><span class="find-pill gem">💎 Hidden Gem</span>
   <span class="find-pill cat">${st.emoji} ${esc(catLabel(f))}</span></div>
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
  const {doc,deleteDoc}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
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

/* Stash */
const STASH_CHIPS=['All','Spotted','Grabbed','Listed','Sold'];
function renderStashChips(){
 $('#stashChips').innerHTML=STASH_CHIPS.map(c=>`<button class="${c===stashFilter?(c==='All'?'active-lime':'active'):''}" data-stash-chip="${c}">${c}</button>`).join('');
 $$('[data-stash-chip]').forEach(b=>b.onclick=()=>{stashFilter=b.dataset.stashChip;renderStashChips();renderStash();});
}
renderStashChips();$('#stashSearch').oninput=renderStash;
function stashState(f){
 const s=statusOf(f);
 return s==='PICKED_UP'?'Sold':s==='CLAIMED'?'Grabbed':'Spotted';
}
function renderStash(){
 const mine=finds.filter(f=>['CLAIMED','PICKED_UP'].includes(statusOf(f)));
 const stashSum=mine.filter(f=>statusOf(f)==='CLAIMED').reduce((a,f)=>a+(+f.estimatedMaxUsd||0),0);
 const soldSum=mine.filter(f=>statusOf(f)==='PICKED_UP').reduce((a,f)=>a+(+f.estimatedMaxUsd||0),0);
 $('#mStash').textContent='$'+Math.round(stashSum);
 $('#mSold').textContent='$'+Math.round(soldSum);
 $('#mFinds').textContent=mine.length;
 const q=($('#stashSearch').value||'').toLowerCase();
 let list=finds.filter(f=>(stashFilter==='All'||stashState(f)===stashFilter)&&(!q||JSON.stringify(f).toLowerCase().includes(q)));
 if(stashFilter==='Listed')list=[];
 $('#stashList').innerHTML=list.length?list.map(f=>{
  const st=stickerFor(f),state=stashState(f);
  const price=f.estimatedMaxUsd?`$${f.estimatedMinUsd||0}–$${f.estimatedMaxUsd}`:'Free';
  return `<article class="stash-card"><span class="cat-icon">${st.emoji}</span>
   <div class="stash-main"><h3>${esc(f.title)}</h3>
   <p class="stash-sub">${esc(catLabel(f))} • Good</p>
   <div class="pills"><span class="pill ${state==='Sold'?'sold':'spotted'}">${state}</span>
   <span class="pill rarity">Common</span></div></div>
   <div class="stash-price">${price}${state==='Sold'?'<small>SOLD</small>':''}</div></article>`;
 }).join(''):'<div class="card">Nothing here yet — claim a treasure in Drops. 💎</div>';
}
$('#stashFab').onclick=()=>{showTab('drops');openHoney({lat:myPos.lat,lng:myPos.lon});};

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
  const marker=L.marker([f.latitude,f.longitude],{icon}).bindPopup(
   `<b>${st.emoji} ${esc(f.title)}</b><br>${esc(f.locationHint||'')}<br>${statusOf(f)}`+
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
 const {collection,addDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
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
 const {doc,updateDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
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

/* Firebase (preserved) */
let firebaseReady=null;
async function ensureDb(){
 if(db)return true;
 if(firebaseReady){let t;try{await Promise.race([firebaseReady,new Promise(r=>t=setTimeout(r,8000))]);}catch(e){}clearTimeout(t);}
 return !!db;
}
async function initFirebase(){
 if(!window.GARBIE_FIREBASE_CONFIG){$('#status').textContent='⚠️ Firebase web config not added yet — map/zones work, live finds need README steps.';render();return;}
 const {initializeApp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js');
 const {getAuth,signInAnonymously}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js');
 const {getFirestore,collection,query,where,orderBy,limit,onSnapshot}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
 const app=initializeApp(window.GARBIE_FIREBASE_CONFIG);
 db=getFirestore(app);
 const cred=await signInAnonymously(getAuth(app));uid=cred.user.uid;
 const q=query(collection(db,'pickups'),where('visibility','==','PUBLIC'),orderBy('createdAt','desc'),limit(100));
 onSnapshot(q,snap=>{finds=snap.docs.map(d=>({id:d.id,...d.data()}));
  $('#status').textContent=`${finds.length} free finds · updates automatically ✨`;render();
 },err=>{$('#status').textContent='Live finds error: '+err.message;});
}
showTab('scan');render();
firebaseReady=initFirebase();
firebaseReady.catch(e=>{$('#status').textContent='Firebase error: '+e.message;});
if('serviceWorker' in navigator)navigator.serviceWorker.register('sw.js',{updateViaCache:'none'}).catch(()=>{});
