(()=>{
const ONBOARDING_KEY='quran-online-onboarding-v1';
const RESERVED=new Set(['admin','administrator','support','root','quran','alquran','moderator','system']);
const SYNC_KEYS=new Set(['tilawah-nama','tilawah-bio','tilawah-fav','tilawah-favq','tilawah-stat','tilawah-riwayat']);
let cloud=null,cloudState='Hanya di perangkat',pulling=false,syncTimer=0,syncBusy=false;
const username=()=>String(LS.get('tilawah-nama','')||'').trim();
const cleanUsername=v=>String(v||'').trim().toLowerCase();
const validUsername=v=>/^[a-z0-9_]{3,20}$/.test(v)&&!RESERVED.has(v);
const bio=()=>String(LS.get('tilawah-bio','')||'');
const totalSeconds=()=>Object.values(DT||{}).reduce((a,b)=>a+(Number(b)||0),0);
const streak=()=>{let n=0;for(let i=DT[hari()]?0:1;DT[hari(i)];i++)n++;return n};
const profileCard=atur.querySelector('.card.row');
const baseSet=LS.set.bind(LS);
LS.set=(k,v)=>{baseSet(k,v);if(!pulling&&SYNC_KEYS.has(k))scheduleSync()};
function updateCard(){
 if(!profileCard)return;
 const p=profileCard.querySelector('p');
 if(p)p.innerHTML=esc(username()||'Buat username')+'<span>'+(username()?'Profil dan preferensi tersimpan':'Atur identitas pendengar')+'</span>';
 const av=profileCard.querySelector('.av');
 if(av)av.innerHTML=username()?esc(ini(username())):ic('user');
}
nama=updateCard;
function loadScript(src){
 return new Promise((resolve,reject)=>{
  if(document.querySelector('script[data-quran-src="'+src+'"]'))return resolve();
  const s=document.createElement('script');s.src=src;s.async=true;s.dataset.quranSrc=src;
  s.onload=resolve;s.onerror=()=>reject(new Error('SDK Firebase gagal dimuat'));document.head.appendChild(s);
 });
}
async function initCloud(){
 const cfg=window.QURAN_FIREBASE_CONFIG;
 if(!cfg||!cfg.apiKey||!cfg.projectId||!cfg.appId){cloudState='Hanya di perangkat';return null}
 try{
  await loadScript('https://www.gstatic.com/firebasejs/10.14.1/firebase-app-compat.js');
  await loadScript('https://www.gstatic.com/firebasejs/10.14.1/firebase-auth-compat.js');
  await loadScript('https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore-compat.js');
  if(!firebase.apps.length)firebase.initializeApp(cfg);
  const auth=firebase.auth();
  await auth.setPersistence(firebase.auth.Auth.Persistence.LOCAL);
  if(!auth.currentUser)await auth.signInAnonymously();
  cloud={db:firebase.firestore(),uid:auth.currentUser.uid};
  cloudState='Tersinkronisasi';
  return cloud;
 }catch(e){cloudState='Belum tersambung';return null}
}
function profileData(name,bioText){
 return {
  username:name,
  bio:bioText===undefined?bio():bioText,
  favorites:LS.get('tilawah-fav',PL[0].s),
  qariFavorites:LS.get('tilawah-favq',[]),
  history:LS.get('tilawah-riwayat',[]),
  stats:DT,
  updatedAt:firebase.firestore.FieldValue.serverTimestamp()
 };
}
async function claimUsername(name,bioText){
 if(!cloud)return false;
 const db=cloud.db,uid=cloud.uid,users=db.collection('users'),names=db.collection('usernames');
 await db.runTransaction(async tx=>{
  const userRef=users.doc(uid),nameRef=names.doc(name);
  const reads=await Promise.all([tx.get(userRef),tx.get(nameRef)]);
  const userDoc=reads[0],nameDoc=reads[1];
  if(nameDoc.exists&&nameDoc.data().uid!==uid)throw new Error('USERNAME_TAKEN');
  const oldName=userDoc.exists?userDoc.data().username:'';
  if(oldName&&oldName!==name)tx.delete(names.doc(oldName));
  tx.set(nameRef,{uid:uid,username:name});
  const data=profileData(name,bioText);
  if(!userDoc.exists)data.createdAt=firebase.firestore.FieldValue.serverTimestamp();
  tx.set(userRef,data,{merge:true});
 });
 cloudState='Tersinkronisasi';
 return true;
}
async function syncCloud(){
 if(!cloud||!username()||syncBusy||pulling)return;
 syncBusy=true;
 try{
  await cloud.db.collection('users').doc(cloud.uid).set(profileData(username()),{merge:true});
  cloudState='Tersinkronisasi';
 }catch(e){cloudState='Menunggu koneksi'}
 finally{syncBusy=false}
}
function scheduleSync(){
 if(!cloud||pulling)return;
 clearTimeout(syncTimer);
 syncTimer=setTimeout(syncCloud,1800);
}
async function pullCloud(){
 if(!cloud)return;
 try{
  const snap=await cloud.db.collection('users').doc(cloud.uid).get();
  if(!snap.exists)return;
  const d=snap.data()||{};
  pulling=true;
  if(d.username)baseSet('tilawah-nama',d.username);
  if(typeof d.bio==='string')baseSet('tilawah-bio',d.bio);
  if(Array.isArray(d.favorites)){PL[0].s.splice(0,PL[0].s.length,...d.favorites);baseSet('tilawah-fav',d.favorites)}
  if(Array.isArray(d.qariFavorites)){favQ=d.qariFavorites;baseSet('tilawah-favq',favQ)}
  if(Array.isArray(d.history))baseSet('tilawah-riwayat',d.history);
  if(d.stats&&typeof d.stats==='object'){
   for(const [day,seconds] of Object.entries(d.stats))DT[day]=Math.max(Number(DT[day])||0,Number(seconds)||0);
   baseSet('tilawah-stat',DT);statistik();
  }
 }catch(e){cloudState='Menunggu koneksi'}
 finally{pulling=false;updateCard()}
}
async function saveProfile(name,bioText){
 if(cloud)await claimUsername(name,bioText);
 pulling=true;
 baseSet('tilawah-nama',name);
 baseSet('tilawah-bio',bioText);
 pulling=false;
 updateCard();
 if(cloud)await syncCloud();
}
function openProfile(){
 const n=username(),b=bio(),t=totalSeconds(),r=streak();
 show('Profil',
 '<div class="card pf"><div class="av" style="width:88px;height:88px;font-size:28px">'+(n?esc(ini(n)):ic('user'))+'</div>'+
 '<h3>'+(n?'@'+esc(n):'Pendengar')+'</h3><p class="sub">Identitas pengguna berbasis username</p>'+
 '<div class="petak"><div><b>'+dur(t)+'</b>Waktu mendengarkan</div><div><b>'+r+' hari</b>Rentetan</div><div><b>'+(cloud?'Aktif':'Lokal')+'</b>Sinkronisasi</div></div></div>'+
 '<h2>Identitas</h2><div class="card grp">'+
 '<label class="opt"><span>Username</span><input id="q-username" maxlength="20" autocomplete="username" autocapitalize="none" spellcheck="false" placeholder="contoh: raihan_01" value="'+esc(n)+'"></label>'+
 '<label class="opt"><span>Bio <output id="q-bio-count">'+b.length+'/120</output></span><textarea id="q-bio" maxlength="120" rows="3" placeholder="Ceritakan sedikit tentangmu">'+esc(b)+'</textarea></label></div>'+
 '<button class="pill" id="q-profile-save" style="width:100%">Simpan profil</button><p class="sub" id="q-profile-status" role="status">'+(cloud?'Firebase tersambung melalui akun anonim.':'Data tersimpan di perangkat ini.')+'</p>'+
 '<div class="card" style="margin-top:16px"><b>Privasi akun</b><p class="sub">Tidak ada login Google, email, atau kata sandi. Username menjadi identitas yang ditampilkan. Sinkronisasi cloud memakai identitas anonim Firebase di belakang layar.</p></div>');
 sl.classList.remove('card');
 const input=document.getElementById('q-username'),bioInput=document.getElementById('q-bio'),status=document.getElementById('q-profile-status');
 bioInput.oninput=()=>document.getElementById('q-bio-count').textContent=bioInput.value.length+'/120';
 document.getElementById('q-profile-save').onclick=async()=>{
  const next=cleanUsername(input.value),textBio=bioInput.value.trim();
  if(!validUsername(next)){status.textContent='Username 3–20 karakter: huruf kecil, angka, dan garis bawah. Hindari kata yang dicadangkan.';return}
  if(syncBusy){status.textContent='Sedang menyimpan data…';return}
  const button=document.getElementById('q-profile-save');button.disabled=true;status.textContent='Menyimpan profil…';
  try{await saveProfile(next,textBio);status.textContent=cloud?'Profil berhasil disimpan dan disinkronkan.':'Profil disimpan di perangkat ini.';openProfile()}
  catch(e){status.textContent=e.message==='USERNAME_TAKEN'?'Username sudah digunakan. Pilih username lain.':'Gagal menyimpan. Periksa koneksi Firebase.'}
  finally{const x=document.getElementById('q-profile-save');if(x)x.disabled=false}
 };
}
if(profileCard)tekan(profileCard,openProfile);
function onboarding(){
 if(document.getElementById('q-onboarding'))return;
 const style=document.createElement('style');
 style.textContent='#q-onboarding{position:fixed;inset:0;z-index:100;background:radial-gradient(ellipse at 50% 0,#123a9a 0,#050609 55%);display:flex;align-items:center;justify-content:center;padding:24px;color:#fff;font-family:Inter,system-ui,sans-serif}#q-onboarding .panel{width:min(100%,420px);text-align:center}#q-onboarding .symbol{width:92px;height:92px;border-radius:30px;margin:0 auto 28px;display:grid;place-items:center;background:linear-gradient(145deg,#ffffff30,#ffffff08);border:1px solid #ffffff35;font-size:42px;box-shadow:inset 0 1px #ffffff70}#q-onboarding h1{font-size:29px;line-height:1.15;margin:0 0 14px;letter-spacing:-.7px}#q-onboarding p{font-size:14px;line-height:1.7;color:#ffffffb8;margin:0 auto 24px;max-width:340px}#q-onboarding .dots{display:flex;justify-content:center;gap:7px;margin:28px 0}#q-onboarding .dots i{width:7px;height:7px;border-radius:9px;background:#ffffff45}#q-onboarding .dots i.on{width:24px;background:#fff}#q-onboarding input{background:#ffffff12;border:1px solid #ffffff35;border-radius:16px;text-align:center;margin:0 0 10px;padding:15px;color:#fff}#q-onboarding .hint{min-height:22px;font-size:12px;color:#ffffffa0}#q-onboarding button{width:100%;border:0;border-radius:99px;background:#fff;color:#08101e;font-weight:900;padding:15px;margin-top:12px}#q-onboarding .skip{background:transparent;color:#ffffffa8;margin-top:4px}';
 document.head.appendChild(style);
 const overlay=document.createElement('div');overlay.id='q-onboarding';
 overlay.innerHTML='<div class="panel"><div class="symbol" id="q-ob-symbol">۞</div><div id="q-ob-content"></div><div class="dots" id="q-ob-dots"></div><button id="q-ob-next">Lanjutkan</button><button class="skip" id="q-ob-skip">Lewati pengenalan</button></div>';
 document.body.appendChild(overlay);
 const slides=[
  {icon:'۞',title:'Dekatkan diri dengan Al-Qur’an',body:'Nikmati lantunan ayat suci dari berbagai qari dalam satu ruang dengar yang nyaman.'},
  {icon:'♫',title:'Dengarkan dengan cara yang kamu suka',body:'Jelajahi qari, pilih surah, susun favorit, lanjutkan riwayat, dan atur pengalaman pemutar.'},
  {icon:'@',title:'Buat username kamu',body:'Username digunakan sebagai identitas pendengar. Tidak perlu login Google, email, atau kata sandi.'}
 ];
 let step=0;
 const content=document.getElementById('q-ob-content'),dots=document.getElementById('q-ob-dots'),next=document.getElementById('q-ob-next'),skip=document.getElementById('q-ob-skip');
 function render(){
  const s=slides[step];document.getElementById('q-ob-symbol').textContent=s.icon;
  content.innerHTML='<h1>'+s.title+'</h1><p>'+s.body+'</p>'+
   (step===2?'<input id="q-ob-username" maxlength="20" autocomplete="username" autocapitalize="none" spellcheck="false" placeholder="contoh: raihan_01" value="'+esc(username())+'"><div class="hint" id="q-ob-hint">3–20 karakter: a–z, 0–9, dan _</div>':'');
  dots.innerHTML=slides.map((x,i)=>'<i class="'+(i===step?'on':'')+'"></i>').join('');
  next.textContent=step===2?'Mulai mendengarkan':'Lanjutkan';
  skip.style.display=step===2?'none':'block';
 }
 next.onclick=async()=>{
  if(step<2){step++;render();return}
  const input=document.getElementById('q-ob-username'),name=cleanUsername(input.value),hint=document.getElementById('q-ob-hint');
  if(!validUsername(name)){hint.textContent='Username belum valid atau tidak dapat digunakan.';return}
  next.disabled=true;next.textContent='Menyimpan…';
  try{
   await saveProfile(name,bio());
   localStorage.setItem(ONBOARDING_KEY,'done');overlay.remove();go(0);
  }catch(e){hint.textContent=e.message==='USERNAME_TAKEN'?'Username sudah digunakan. Coba yang lain.':'Gagal menyimpan username. Coba lagi.'}
  next.disabled=false;next.textContent='Mulai mendengarkan';
 };
 skip.onclick=()=>{if(step<2){step=2;render()}};
 render();
}
window.quranBack=()=>{
 const overlay=document.getElementById('q-onboarding');if(overlay)return true;
 if(window.tutupVideo&&window.tutupVideo())return true;
 const player=document.getElementById('pl');if(player&&player.classList.contains('on')){player.classList.remove('on');return true}
 const current=document.querySelector('section.on');
 if(current&&current.querySelector('#qhero')){const back=document.getElementById('qback');if(back){back.click();return true}}
 const first=document.querySelector('main>section:first-of-type');
 if(first&&!first.classList.contains('on')){go(0);return true}
 return false;
};
updateCard();
initCloud().then(async c=>{
 if(c){
  await pullCloud();
  if(username()){
   try{await claimUsername(username(),bio());await syncCloud()}catch(e){cloudState='Username perlu diperiksa'}
  }
 }
 updateCard();
});
if(localStorage.getItem(ONBOARDING_KEY)!=='done'||!username())onboarding();
})();