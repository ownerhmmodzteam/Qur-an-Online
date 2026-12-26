
(()=>{
const IKON=[
['hujan|rain|gerimis','M7 14a4 4 0 01.5-8 6 6 0 0111 1.5 3.3 3.3 0 01-.5 6.500zM8 17l-1 3M13 17l-1 3M18 17l-1 3'],
['salju|snow','M12 3v18M4 7.500l16 9M20 7.500l-16 9M9 4l3 2 3-2M9 20l3-2 3 2'],
['airterjun|sungai|river|waterfall','M4 4h7v12M11 7h5v9M16 10h4v6M3 19q3-2 6 0t6 0 6 0'],
['laut|pantai|ombak|sea|ocean|beach|ikan|danau','M3 8q3-3 6 0t6 0 6 0M3 13q3-3 6 0t6 0 6 0M3 18q3-3 6 0t6 0 6 0'],
['masjid|mosque|kabah|kaabah|mekah|mekkah|makkah|madinah','M3 21h18M5 21v-7h14v7M5 14c0-5 7-5 7-10 0 5 7 5 7 10M10 21v-3a2 2 0 014 0v3'],
['malam|bulan|night|moon','M20 14A8.500 8.500 0 0110 4a8.500 8.500 0 1010 10zM17 4v4M15 6h4'],
['bintang|langit malam|galaksi|star|space','M12 3l2.700 5.800 6.300.700-4.700 4.300 1.300 6.200L12 16.800 6.400 20l1.300-6.200L3 9.500l6.300-.700z'],
['senja|matahari|pagi|fajar|sunset|sunrise|sun','M3 18h18M6 18a6 6 0 0112 0M12 5v3M4 11l2 1.500M20 11l-2 1.500M7 21h10'],
['awan|langit|cloud|sky','M7 18a4.500 4.500 0 01.5-9 6 6 0 0111 2 3.500 3.500 0 01-.5 7z'],
['hutan|pohon|forest|tree|taman','M8 3l5 8h-2.500l4 6h-13l4-6H3zM8 17v4M17 8l4 7h-3M18 15v6'],
['daun|sawah|kebun|leaf|alam','M20 4C9 4 4 9 5 18c9 1 15-4 15-14zM4 21c3-6 7-9 11-11'],
['bunga|flower|sakura','M12 9a3 3 0 110 6 3 3 0 010-6zM12 9c-4-8 4-8 0 0M15 12c8-4 8 4 0 0M12 15c4 8-4 8 0 0M9 12c-8 4-8-4 0 0'],
['api|fire|unggun','M12 3c1 4 6 6 6 11a6 6 0 01-12 0c0-3 2-4 2-6 2 1 3 2 3 3 1-2 2-5 1-8z'],
['kota|city|gedung','M3 21h18M5 21V9h6v12M11 21V4h8v17M8 12v.1M8 16v.1M15 8v.1M15 12v.1M15 16v.1'],
['burung|bird','M3 9q5-4 9 2 4-6 9-2M7 17q3-2 5 1 2-3 5-1'],
['gunung|bukit|mountain|hill','M2 20l7-13 4 7 3-4 6 10z']
];

const polos=f=>f.replace(/\.[^.]+$/,'').replace(/([a-z])([A-Z])/g,'$1 $2').replace(/[-_.]+/g,' ').trim();
const judul=f=>polos(f).replace(/(^|\s)\S/g,c=>c.toUpperCase())||f;
const aman=s=>s.replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));

function ikon(f){
const n=' '+polos(f).toLowerCase().replace('air terjun','airterjun')+' ';
const cocok=IKON.find(([k])=>new RegExp(' ('+k+')(?=[ 0-9])').test(n));
let isi;

if(cocok){
isi=`<path d="${cocok[1]}"/>`;
}else{
const h=[...n].reduce((a,c)=>(a*31+c.charCodeAt(0))>>>0,7);
const sisi=5+h%5;
const r=6+(h>>4)%3;
const titik=[...Array(sisi*2)].map((_,i)=>{
const a=Math.PI*i/sisi-Math.PI/2;
const j=i%2?r:10.5;
return (12+j*Math.cos(a)).toFixed(1)+' '+(12+j*Math.sin(a)).toFixed(1);
});
isi=`<path d="M${titik.join('L')}z"/><text x="12" y="15" text-anchor="middle" font-size="8.5" fill="currentColor" stroke="none">${aman(judul(f)[0])}</text>`;
}

return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${isi}</svg>`;
}

async function daftar(){
const fallback=[
{name:'hujan.mp4',url:'https://files.catbox.moe/4llwwo.mp4'},
{name:'hmmodz.mp4',url:'https://files.catbox.moe/u98p51.mp4'}
];
try{
const response=await fetch('https://raw.githubusercontent.com/ownerhmmodzteam/Qur-an-Online/main/hmmodz%232/video/config.json',{cache:'no-store'});
if(!response.ok)throw new Error('Konfigurasi video tidak tersedia');
const data=await response.json();
const rows=Array.isArray(data)?data:(Array.isArray(data.videos)?data.videos:[]);
const parsed=rows.map(item=>typeof item==='string'?null:{
name:String(item.name||item.file||item.title||'').trim(),
url:String(item.url||item.src||'').trim()
}).filter(item=>item&&item.name&&/^https:\/\//i.test(item.url)&&/\.(mp4|webm|m4v)(?:[?#]|$)/i.test(item.url));
return parsed.length?parsed:fallback;
}catch(error){
return fallback;
}
}

document.head.insertAdjacentHTML('beforeend',`<style>
#pl.polos,.novid #pl{background:linear-gradient(var(--top),var(--bg) 280px),var(--bg)}
#pl.polos #bgm,.novid #bgm{display:none}
#latar{opacity:0;transition:opacity .5s}
#latar.siap{opacity:1}
.bayang{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;z-index:-1;filter:brightness(.55);pointer-events:none;opacity:0;transition:opacity .6s}
.bayang.siap{opacity:1}
.novid .bayang{display:none}
#pl #rain{max-width:60%}
#rain svg{width:22px;height:22px;flex:none}
#rain span{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
#vs{position:absolute;inset:0;z-index:20;display:flex;align-items:flex-end;background:#0009}
#vs[hidden]{display:none}
#vs .kotak{width:100%;max-height:72%;overflow:auto;overscroll-behavior:contain;background:#151515;border-radius:28px 28px 0 0;padding:20px 16px calc(20px + env(safe-area-inset-bottom,0px))}
#vs h3{margin:0 4px 14px;font-size:20px}
#vs .petak{display:grid;grid-template-columns:repeat(auto-fill,minmax(92px,1fr));gap:10px}
#vs .petak button{display:flex;flex-direction:column;align-items:center;gap:8px;padding:14px 6px;min-width:0;border-radius:20px;background:#222;border:2px solid transparent;font-size:12px;line-height:1.3;text-align:center;overflow-wrap:anywhere}
#vs .petak svg{width:34px;height:34px}
#vs .petak button[aria-pressed=true]{border-color:var(--blue);color:var(--blue)}
#vs .suara{width:100%;display:flex;justify-content:space-between;margin-top:14px;padding:15px 16px;border-radius:18px;background:#222}
#vs .suara[aria-checked=true] b{color:var(--blue)}
</style>`);

pl.insertAdjacentHTML('beforeend','<div id="vs" role="dialog" aria-label="Video latar" hidden><div class="kotak"><h3>Video latar</h3><div class="petak"></div><button class="suara" role="switch" aria-checked="false"><span>Suara video</span><b>Mati</b></button></div></div>');

const lembar=document.getElementById('vs');
const petak=lembar.querySelector('.petak');
const suara=lembar.querySelector('.suara');

const KONFIG_VIDEO={
loop:true,
muted:true,
playsInline:true,
preload:'auto'
};

function konfigurasiVideo(video){
video.loop=KONFIG_VIDEO.loop;
video.muted=KONFIG_VIDEO.muted;
video.playsInline=KONFIG_VIDEO.playsInline;
video.preload=KONFIG_VIDEO.preload;
video.setAttribute('playsinline','');
video.setAttribute('webkit-playsinline','');
return video;
}

function aktifkanLoop(video){
video.addEventListener('ended',()=>{
if(video.loop){
video.currentTime=0;
video.play().catch(()=>{});
}
});
}

const bunyi=new Audio();
bunyi.loop=true;
bunyi.preload='auto';

const V={m:100,l:30,akhir:30,...LS.get('tilawah-volume',{})};

konfigurasiVideo(latar);
aktifkanLoop(latar);

latar.poster='data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7';

latar.addEventListener('emptied',()=>latar.classList.remove('siap'));
latar.addEventListener('playing',()=>latar.classList.add('siap'));

function selaras(){
const jalan=bunyi.getAttribute('src')&&V.l>0&&(!au.paused||(pl.classList.contains('on')&&!document.hidden));
if(!jalan){
bunyi.pause();
}else if(bunyi.paused){
bunyi.play().catch(()=>{});
}
}

pl.insertAdjacentHTML('beforeend',`<div id="vv" role="dialog" aria-label="Volume" hidden><div class="kotak"><h3>Volume</h3>
${[['m','Murotal'],['l','Suara latar']].map(([k,t])=>`<label><span>${t}<output></output></span><input type="range" min="0" max="100" data-v="${k}" aria-label="Volume ${t}"></label>`).join('')}
<p></p></div></div>`);

const panelVol=document.getElementById('vv');

function volume(){
au.muted=false;
au.volume=V.m/100;
bunyi.volume=V.l/100;

if(V.l>0)V.akhir=V.l;

panelVol.querySelectorAll('input').forEach(i=>{
const n=V[i.dataset.v];
i.value=n;
i.style.setProperty('--p',n+'%');
i.parentNode.querySelector('output').textContent=n+'%';
});

panelVol.querySelector('p').textContent=bunyi.getAttribute('src')?'':'Pilih video dulu untuk mendengar suara latar.';
suara.setAttribute('aria-checked',V.l>0);
suara.querySelector('b').textContent=V.l>0?'Nyala':'Mati';
vol.style.opacity=V.m?1:.35;
LS.set('tilawah-volume',V);
selaras();
}

panelVol.oninput=e=>{
const k=e.target.dataset.v;
if(k){
V[k]=+e.target.value;
volume();
}
};

panelVol.onclick=e=>{
e.stopPropagation();
if(e.target===panelVol)panelVol.hidden=true;
};

vol.onclick=()=>{
volume();
panelVol.hidden=false;
};

au.addEventListener('play',selaras);
au.addEventListener('pause',()=>setTimeout(selaras,600));
document.addEventListener('visibilitychange',selaras);
new MutationObserver(selaras).observe(pl,{attributes:true,attributeFilter:['class']});

const TANPA='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M5.6 5.6l12.8 12.8"/></svg>';

let semua=[];
let aktif=localStorage.getItem('tilawah-video')==='""'?'':LS.get('tilawah-video',null);

let tiket=0;
let tujuan=null;

const buang=v=>{
v.pause();
v.removeAttribute('src');
v.load();
v.remove();
};

const bersih=pilih=>pl.querySelectorAll(pilih||'.bayang').forEach(buang);

function langsung(src){
bersih();
if(latar.getAttribute('src')!==src){
latar.src=src;
}
pl.classList.remove('polos');
}

function pindah(src){
const t=++tiket;
tujuan=src;

bersih('.bayang:not(.siap)');

if(!src){
latar.classList.remove('siap');
pl.querySelectorAll('.bayang').forEach(v=>v.classList.remove('siap'));

const kosongkan=()=>{
if(t!==tiket)return;
bersih();
latar.pause();
latar.removeAttribute('src');
latar.load();
pl.classList.add('polos');
};

pl.classList.contains('on')?setTimeout(kosongkan,600):kosongkan();
return;
}

if(!pl.classList.contains('on')||document.body.classList.contains('novid')||(latar.getAttribute('src')===src&&!pl.querySelector('.bayang'))){
langsung(src);
if(latar.readyState>2&&!latar.paused)latar.classList.add('siap');
return;
}

const b=konfigurasiVideo(document.createElement('video'));
aktifkanLoop(b);

b.className='bayang';
b.poster=latar.poster;
b.setAttribute('aria-hidden','true');
b.src=src;

px.before(b);

b.addEventListener('error',()=>{
if(t===tiket&&b.isConnected)langsung(src);
});

b.addEventListener('playing',()=>{
if(t!==tiket)return buang(b);

pl.classList.remove('polos');
void b.offsetWidth;
b.classList.add('siap');

setTimeout(()=>{
if(t!==tiket)return;

latar.addEventListener('loadedmetadata',()=>{
if(t===tiket)latar.currentTime=b.currentTime;
},{once:true});

latar.addEventListener('playing',()=>{
setTimeout(()=>{
if(t===tiket)bersih();
},450);
},{once:true});

latar.src=src;
window.videoLatar?.putar();
},700);
},{once:true});

b.play().catch(()=>{});
}

new MutationObserver(()=>{
if(!pl.classList.contains('on')&&tujuan&&pl.querySelector('.bayang')){
tiket++;
langsung(tujuan);
}
}).observe(pl,{attributes:true,attributeFilter:['class']});

function pakai(f){
aktif=f;
LS.set('tilawah-video',f);

if(f){
const entry=semua.find(item=>item.name===f);
const src=entry?entry.url:'';
if(src&&bunyi.getAttribute('src')!==src)bunyi.src=src;
latar.style.display='';
pindah(src);
window.videoLatar?.putar();
}else{
pindah(null);
bunyi.pause();
bunyi.removeAttribute('src');
}

volume();

rain.innerHTML=(f?ikon(f):TANPA)+`<span>${f?aman(judul(f)):'Tanpa video'}</span>`;

petak.querySelectorAll('button').forEach(b=>{
b.setAttribute('aria-pressed',b.dataset.f===(f||''));
});
}

function gambar(){
petak.innerHTML=semua.map(item=>{const f=item.name;return `<button data-f="${aman(f)}">${ikon(f)}<span>${aman(judul(f))}</span></button>`}).join('')
+`<button data-f="">${TANPA}<span>Tanpa video</span></button>`;
}

async function muat(){
semua=await daftar();
gambar();
pakai(aktif===''?'':semua.some(item=>item.name===aktif)?aktif:semua[0]?.name||'');
}

window.tutupVideo=()=>{
if(!pl.classList.contains('on'))return false;
const m=[panelVol,lembar,document.getElementById('lain')].find(e=>e&&!e.hidden);
if(!m)return false;
m.hidden=true;
return true;
};

rain.onclick=()=>{
lembar.hidden=false;
};

px.addEventListener('click',()=>{
panelVol.hidden=true;
lembar.hidden=true;
document.getElementById('lain').hidden=true;
});

lembar.onclick=e=>{
e.stopPropagation();

if(e.target===lembar){
lembar.hidden=true;
return;
}

const b=e.target.closest('[data-f]');

if(b){
if(b.dataset.f)window.videoLatar?.nyalakan();
pakai(b.dataset.f);
}

if(e.target.closest('.suara')){
V.l=V.l>0?0:V.akhir;
volume();
}
};

['touchstart','touchmove','touchend','pointerdown','pointerup'].forEach(t=>{
[lembar,panelVol].forEach(x=>x.addEventListener(t,e=>e.stopPropagation(),{passive:true}));
});

muat();
})();