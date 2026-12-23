const $=s=>document.querySelector(s);
document.querySelector('#hero').src=window.GARBIE_HERO||'';
const days=['Sunday','Monday','Tuesday','Wednesday','Thursday','Friday','Saturday'];
$('#today').textContent=`Today is ${days[new Date().getDay()]} — check the map for today's trash zones.`;
document.querySelectorAll('nav button').forEach(b=>b.onclick=()=>{
  document.querySelectorAll('nav button').forEach(x=>x.classList.toggle('active',x===b));
  ['finds','map','post','install'].forEach(t=>$('#tab-'+t).hidden=t!==b.dataset.tab);
  if(b.dataset.tab==='map') setTimeout(()=>map.invalidateSize(),50);
});
const cats=['All','Furniture','Electronics','Plants','Books','Kids','Kitchen','Clothing','Sports','Toys','Decor','Garden','Other'];
let activeCat='All', finds=[], db=null, auth=null, uid=null;
$('#chips').innerHTML=cats.map(c=>`<button class="${c==='All'?'active':''}">${c}</button>`).join('');
document.querySelectorAll('#chips button').forEach(b=>b.onclick=()=>{
  activeCat=b.textContent;
  document.querySelectorAll('#chips button').forEach(x=>x.classList.toggle('active',x===b));
  render();
});
$('#search').oninput=render;
function esc(s){return String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function render(){
  const q=$('#search').value.toLowerCase();
  const list=finds.filter(f=>(activeCat==='All'||String(f.category||'OTHER').toUpperCase()===activeCat.toUpperCase())
    &&(!q||JSON.stringify(f).toLowerCase().includes(q)));
  $('#finds').innerHTML=list.map(f=>`<article class="card">
    <h3>${esc(f.title)}</h3>
    <p>${esc(f.locationHint||'')} · ${esc(f.category||'OTHER')} · ${esc(f.status||'AVAILABLE')}</p>
    <p>${esc(f.notes||'')}</p>
    ${f.status==='AVAILABLE'?`<button data-claim="${esc(f.id)}">Claim it</button>`:''}
    ${f.status==='CLAIMED'?`<button data-picked="${esc(f.id)}">I picked it up</button>`:''}
  </article>`).join('')||'<p>No finds match.</p>';
  document.querySelectorAll('[data-claim]').forEach(b=>b.onclick=()=>updateStatus(b.dataset.claim,'CLAIMED'));
  document.querySelectorAll('[data-picked]').forEach(b=>b.onclick=()=>updateStatus(b.dataset.picked,'PICKED_UP'));
  renderPins();
}
// Map + zones (works even before Firebase config is added)
const map=L.map('map').setView([37.12,-88.68],9);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{attribution:'© OpenStreetMap contributors'}).addTo(map);
let zoneLayer=null, pinLayer=L.layerGroup().addTo(map);
const colors={Monday:'#B388EB',Tuesday:'#AED581',Wednesday:'#F48FB1',Thursday:'#FFF176',Friday:'#90CAF9'};
$('#legend').innerHTML=Object.entries(colors).map(([d,c])=>`<span style="background:${c};padding:4px 10px;border-radius:999px;margin:2px;display:inline-block">${d}</span>`).join('');
fetch('zones.geojson').then(r=>r.json()).then(g=>{
  zoneLayer=L.geoJSON(g,{
    style:f=>({color:'#555',weight:1,fillColor:f.properties.color||colors[f.properties.day]||'#ccc',
      fillOpacity:.45,dashArray:f.properties.exact===false?'6 6':null}),
    onEachFeature:(f,l)=>{
      const area=String(f.properties.area||'').replace(/ Zone \d+$/,'');
      const label=`${area} ${String(f.properties.day||'').slice(0,3)}${f.properties.exact===false?' (approx)':''}`;
      l.bindTooltip(label,{permanent:true,direction:'center',className:'zone-label'});
    }}).addTo(map);
}).catch(e=>console.warn('zones',e));
$('#zonesToggle').onchange=e=>{
  if(!zoneLayer)return;
  e.target.checked?zoneLayer.addTo(map):map.removeLayer(zoneLayer);
};
function renderPins(){
  pinLayer.clearLayers();
  finds.filter(f=>f.latitude&&f.longitude).forEach(f=>{
    L.marker([f.latitude,f.longitude]).bindPopup(`<b>${esc(f.title)}</b><br>${esc(f.locationHint||'')}`).addTo(pinLayer);
  });
}
async function updateStatus(id,status){
  if(!db){alert('Firebase not configured yet.');return;}
  const {doc,updateDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
  try{
    await updateDoc(doc(db,'pickups',id),{status,claimedByUid:status==='CLAIMED'?uid:'',updatedAt:serverTimestamp()});
  }catch(e){alert('Could not update: '+e.message+' (rules may need claim update clause)');}
}
$('#postForm').onsubmit=async e=>{
  e.preventDefault();
  if(!db){$('#postStatus').textContent='Firebase not configured yet.';return;}
  const fd=new FormData(e.target);
  const {collection,addDoc,serverTimestamp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
  try{
    await addDoc(collection(db,'pickups'),{
      title:fd.get('title'),category:fd.get('category'),notes:fd.get('notes'),
      locationHint:fd.get('locationHint'),status:'AVAILABLE',visibility:'PUBLIC',
      dropType:'FREE_PICKUP',claimedByUid:'',posterLabel:'Kealy (web)',
      estimatedMinUsd:0,estimatedMaxUsd:0,latitude:37.1512,longitude:-88.7320,
      userId:uid,createdAt:serverTimestamp(),updatedAt:serverTimestamp()});
    $('#postStatus').textContent='Posted!';e.target.reset();
  }catch(err){$('#postStatus').textContent='Could not post: '+err.message;}
};
async function initFirebase(){
  if(!window.GARBIE_FIREBASE_CONFIG){
    $('#status').innerHTML='⚠️ Firebase web config not added yet — map/zones work, live finds need the Firebase console steps in README.md.';
    return;
  }
  const {initializeApp}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js');
  const {getAuth,signInAnonymously}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js');
  const {getFirestore,collection,query,where,orderBy,limit,onSnapshot}=await import('https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js');
  const app=initializeApp(window.GARBIE_FIREBASE_CONFIG);
  auth=getAuth(app); db=getFirestore(app);
  const cred=await signInAnonymously(auth); uid=cred.user.uid;
  const q=query(collection(db,'pickups'),where('visibility','==','PUBLIC'),orderBy('createdAt','desc'),limit(100));
  onSnapshot(q,snap=>{
    finds=snap.docs.map(d=>({id:d.id,...d.data()}));
    $('#status').textContent=`${finds.length} free finds · updates automatically`;
    render();
  },err=>{$('#status').textContent='Live finds error: '+err.message;});
}
initFirebase().catch(e=>{$('#status').textContent='Firebase error: '+e.message;});
if('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(()=>{});
