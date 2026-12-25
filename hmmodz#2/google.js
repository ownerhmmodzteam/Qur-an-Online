/* Akun (login Google), edit profil, foto, dan podium. Firestore: users/{uid} dan podium/{uid} */
(()=>{
const P=window.Capacitor?.Plugins||{},A=P.FirebaseAuthentication,D=P.FirebaseFirestore;
let user=null,sibuk=false,siap=false,terkirim=0,daftar=[],pesanPodium='',diambil=0;
const set0=LS.set.bind(LS);
const namaKu=()=>LS.get('tilawah-nama','')||user?.displayName||'';
const fotoKu=()=>LS.get('tilawah-foto','')||user?.photoUrl||'';
const avatar=(n,f)=>ini(n||'?')+(f?`<img alt="" src="${esc(f)}" referrerpolicy="no-referrer" onerror="this.remove()">`:'');
/* streak: hangus bila kemarin dan hari ini tidak mendengar */
const streakKu=()=>{let n=0;for(let i=DT[hari()]?0:1;DT[hari(i)];i++)n++;return n};
const totalKu=()=>Object.values(DT).reduce((a,b)=>a+b,0);
/* poin = 1 per menit aktif + 10 per hari beruntun */
const poin=(detik,runtun)=>Math.floor(detik/60)+runtun*10;

const isi=k=>LS.get('tilawah-'+k,'');
const profilKu=()=>({bio:isi('bio'),kota:isi('kota'),surahfav:+isi('surahfav')||0});

const ADMIN='bamawardhana70@gmail.com';
const admin=()=>String(user?.email||'').toLowerCase()===ADMIN;
let bonus={};

/* ---------- satu kartu di Pengaturan ---------- */
const kartuAkun=atur.querySelector('.card.row'),av=kartuAkun.querySelector('.av');
kartuAkun.insertAdjacentHTML('afterend',`<button class="card row" id="adm" hidden><div class="av">${ic('star')}</div><p>Admin<span>Kelola pendengar dan podium</span></p>${ic('go')}</button>`);
const kartuAdmin=document.getElementById('adm');
nama=()=>{
  kartuAdmin.hidden=!admin();
  av.innerHTML=namaKu()||fotoKu()?avatar(namaKu(),fotoKu()):ic('user');
  kartuAkun.querySelector('p').innerHTML=`${esc(namaKu()||'Masuk')}<span>${user?esc(user.email||'Akun Google'):'Login Google dan atur profil'}</span>`;
};

/* ---------- sinkron ---------- */
const data=()=>({surah:[...PL[0].s],qari:[...favQ],stat:{...DT},nama:namaKu(),foto:LS.get('tilawah-foto',''),...profilKu()});
async function kirim(){
  if(!user||!siap)return true;
  terkirim=Date.now();
  try{
    await D.setDocument({reference:'users/'+user.uid,data:data()});
    const t=totalKu(),r=streakKu();
    await D.setDocument({reference:'podium/'+user.uid,data:{nama:(namaKu()||'Pendengar').slice(0,40),foto:fotoKu(),detik:t,runtun:r,hari:DT[hari()]?hari():hari(1),poin:poin(t,r)}});
    return true;
  }catch{return false}
}
/* hemat kuota: statistik dikirim tiap 5 menit, saat dijeda, dan saat app ditutup */
LS.set=(k,v)=>{set0(k,v);if(k==='tilawah-fav'||k==='tilawah-favq'||(k==='tilawah-stat'&&Date.now()-terkirim>3e5))kirim()};
au.addEventListener('pause',kirim);
document.addEventListener('visibilitychange',()=>{if(document.hidden)kirim()});

async function ambil(){
  const awan=(await D.getDocument({reference:'users/'+user.uid})).snapshot.data;
  if(awan){
    const gabung=LS.get('tilawah-akun','')!==user.uid;
    const satu=(a,b)=>gabung?[...new Set([...(a||[]),...b])]:(a||[]);
    PL[0].s.splice(0,PL[0].s.length,...satu(awan.surah,PL[0].s));
    favQ=satu(awan.qari,favQ);
    set0('tilawah-fav',PL[0].s);set0('tilawah-favq',favQ);
    if(cur)fav.setAttribute('aria-pressed',PL[0].s.includes(cur.n));
    if(awan.nama)set0('tilawah-nama',awan.nama);
    if(awan.foto)set0('tilawah-foto',awan.foto);
    for(const k of ['bio','kota','surahfav'])if(awan[k])set0('tilawah-'+k,awan[k]);
  }
  for(const [h,d] of Object.entries(awan?.stat||{}))DT[h]=Math.max(DT[h]||0,d);
  set0('tilawah-stat',DT);statistik();
  set0('tilawah-akun',user.uid);
  siap=true;await kirim();
}
async function sinkron(){
  try{await ambil()}catch{kabar('Sinkron gagal. Cek internet.')}
  nama();await muatPodium(true);
}

/* ---------- halaman profil: login + edit jadi satu ---------- */
let draf=null;
const kabar=t=>{const e=document.getElementById('pf-ket');if(e)e.textContent=t};
function halaman(){
  draf=null;
  const bn=bonus[user?.uid]||{},t=Math.max(0,totalKu()+(bn.detik||0)),r=Math.max(0,streakKu()+(bn.runtun||0)),f=profilKu(),u=user&&urutan().findIndex(x=>x.id===user.uid);
  const baris=(label,isian)=>`<label class="opt"><span>${label}</span>${isian}</label>`;
  const peringkat=user&&u>=0&&u<25?u+1:0;
  show('Profil',`<div class="card pf"><button class="foto${peringkat&&peringkat<4?' j'+peringkat:''}" id="pf-ubah" aria-label="Ubah foto profil"><span class="av" id="pf-av">${avatar(namaKu(),fotoKu())}</span><i>${ic('user')}</i></button>
  <input type="file" id="pf-file" accept="image/*" hidden>
  <h3>${esc(namaKu()||'Pendengar')}${admin()?' <em>Admin</em>':''}</h3>
  <p class="sub">${esc([f.kota,f.surahfav?'Surah favorit: '+nm2(f.surahfav):''].filter(Boolean).join(' · ')||'Ketuk foto untuk menggantinya')}</p>
  ${f.bio?`<p class="bio">${esc(f.bio)}</p>`:''}
  <div class="petak">${[[lama(t),'Waktu aktif'],[api(r)+' '+r+' hari','Beruntun'],[peringkat?'#'+peringkat:'–','Peringkat']].map(([b,n])=>`<div><b>${b}</b>${n}</div>`).join('')}</div></div>
  <h2>Data diri</h2><div class="card grp">
  ${baris('Nama',`<input id="nm" maxlength="40" placeholder="Nama Anda" value="${esc(namaKu())}">`)}
  ${baris('Bio <output id="pf-n">'+f.bio.length+'/120</output>',`<textarea id="pf-bio" maxlength="120" rows="2" placeholder="Ceritakan sedikit tentangmu">${esc(f.bio)}</textarea>`)}
  ${baris('Kota',`<input id="pf-kota" maxlength="40" placeholder="Contoh: Sumenep" value="${esc(f.kota)}">`)}
  ${baris('Surah favorit',`<select id="pf-surah"><option value="0">Belum dipilih</option>${[...Array(114)].map((_,i)=>`<option value="${i+1}"${f.surahfav===i+1?' selected':''}>${i+1}. ${esc(nm2(i+1))}</option>`).join('')}</select>`)}
  </div><button class="pill" id="pf-simpan">Simpan profil</button><p class="sub" id="pf-ket" role="status"></p>
  <h2>Akun</h2><div class="card"><p class="sub" style="margin:0">${user?`Masuk sebagai ${esc(user.email||'akun Google')}. Hanya nama dan foto yang tampil di podium.`:'Masuk agar profilmu tersimpan dan ikut podium global.'}</p>
  <button class="pill" id="pf-akun">${user?'Keluar':'Masuk dengan Google'}</button></div>`);
  sl.classList.remove('card');
  const $i=id=>document.getElementById(id);
  $i('pf-ubah').onclick=()=>$i('pf-file').click();
  $i('pf-file').onchange=async e=>{
    const file=e.target.files[0];if(!file)return;
    try{
      /* potong persegi dan kecilkan ke 192px supaya muat di Firestore */
      const g=await createImageBitmap(file),m=Math.min(g.width,g.height),c=document.createElement('canvas');
      c.width=c.height=192;
      c.getContext('2d').drawImage(g,(g.width-m)/2,(g.height-m)/2,m,m,0,0,192,192);
      draf=c.toDataURL('image/jpeg',.8);
      $i('pf-av').innerHTML=avatar(namaKu(),draf);kabar('Ketuk Simpan profil untuk memakai foto ini.');
    }catch{kabar('Foto tidak bisa dibuka. Pilih gambar lain.')}
  };
  $i('pf-bio').oninput=e=>$i('pf-n').textContent=e.target.value.length+'/120';
  $i('pf-simpan').onclick=async()=>{
    set0('tilawah-bio',$i('pf-bio').value.trim());set0('tilawah-kota',$i('pf-kota').value.trim());set0('tilawah-surahfav',+$i('pf-surah').value);
    set0('tilawah-nama',$i('nm').value.trim());
    if(draf)set0('tilawah-foto',draf);
    nama();kabar('Menyimpan…');
    const ok=await kirim();
    kabar(ok?'Profil disimpan.':'Tersimpan di HP, belum terkirim. Cek internet.');
    if(ok)muatPodium(true);
  };
  $i('pf-akun').onclick=async()=>{
    if(!A||!D)return kabar('Login Google hanya bisa di aplikasi Android.');
    if(sibuk)return;sibuk=true;
    try{
      if(user){
        await kirim();await A.signOut();user=null;siap=false;set0('tilawah-akun','');
      }else{
        kabar('Membuka pilihan akun…');user=(await A.signInWithGoogle()).user;await sinkron();
      }
      nama();await muatPodium(true);halaman();
    }catch(e){
      const m=String(e?.message||e);
      kabar(/(^|\D)10(\D|$)/.test(m)?'Gagal (kode 10): SHA-1 belum cocok di Firebase.':/cancel|12501/i.test(m)?'Login dibatalkan.':'Login gagal: '+m.slice(0,80));
    }
    sibuk=false;
  };
}
tekan(kartuAkun,halaman);

/* ---------- podium di Beranda: waktu aktif + streak jadi satu ---------- */
wawasan.insertAdjacentHTML('beforebegin','<h2>Podium global <small>Lihat lebih banyak</small></h2><div class="card" id="podium"></div>');
const kotak=document.getElementById('podium');
tekan(kotak.previousElementSibling.querySelector('small'),top25);
const lama=d=>d<3600?Math.floor(d/60)+' mnt':(d/3600).toFixed(1).replace('.',',')+' jam';
const api=n=>apiSvg(n,'apik');
const nyala=n=>`<span class="runtun" aria-label="${+n} hari beruntun">${api(n)}${+n}</span>`;
const sayaData=()=>({id:user.uid,nama:namaKu()||'Kamu',foto:fotoKu(),detik:totalKu(),runtun:streakKu(),...profilKu()});
const semuaOrang=()=>[...daftar.filter(x=>x.id!==user?.uid),...(user?[sayaData()]:[])]
  .map(x=>{const b=bonus[x.id]||{},detik=Math.max(0,x.detik+(b.detik||0)),runtun=Math.max(0,x.runtun+(b.runtun||0));
    return{...x,nama:b.nama||x.nama,foto:b.tanpaFoto?'':x.foto,sembunyi:!!b.sembunyi,detik,runtun,poin:poin(detik,runtun)}}).sort((a,b)=>b.poin-a.poin);
const urutan=()=>semuaOrang().filter(x=>!x.sembunyi);
const baris=(x,i)=>`<div class="row${x.id===user?.uid?' aku':''}"><em>${i+1}</em><div class="av">${avatar(x.nama,x.foto)}</div><p>${esc(x.nama)}<span>${lama(x.detik)} · ${x.poin} poin</span></p>${nyala(x.runtun)}</div>`;
function gambar(){
  const semua=urutan();
  const tiang=i=>{const x=semua[i];return `<div class="tiang j${i+1}">${x?`<div class="av">${avatar(x.nama,x.foto)}</div><b>${esc(x.nama)}</b><small>${lama(x.detik)}</small>${nyala(x.runtun)}`:'<div class="av">?</div><small>Masih kosong</small>'}<i>${i+1}</i></div>`};
  const aku=semua.findIndex(x=>x.id===user?.uid);
  kotak.innerHTML=`<div class="tangga">${tiang(1)}${tiang(0)}${tiang(2)}</div>`+
    `<p class="sub">${pesanPodium||(user?(aku<0?'Akunmu tidak ditampilkan di podium.':aku<25?`Peringkatmu ${aku+1}.`:'Kamu belum masuk 25 besar.'):'Masuk untuk ikut bersaing di podium global.')}</p>`+
    (user?'':'<button class="pill">Masuk dengan Google</button>');
  const b=kotak.querySelector('.pill');if(b)b.onclick=()=>{go(3);halaman()};
}
async function top25(){
  const isiTop=()=>{const a=urutan().slice(0,25);show('Top 25',(a.length?`<div class="list card" id="top25">${a.map(baris).join('')}</div>`:'')+`<p class="sub">${pesanPodium||(a.length?'Poin: 1 per menit aktif, 10 per hari beruntun.':'Belum ada pendengar di podium.')}</p>`);sl.classList.remove('card')};
  isiTop();await muatPodium(true);
  if(ttl.textContent==='Top 25')isiTop();
}
async function muatPodium(paksa){
  if(!D||(!paksa&&Date.now()-diambil<3e5))return gambar();
  diambil=Date.now();
  muatSetelan();
  try{
    const r=await D.getCollection({reference:'podium',queryConstraints:[{type:'orderBy',fieldPath:'poin',directionStr:'desc'},{type:'limit',limit:50}]});
    daftar=r.snapshots.map(s=>({id:s.id,...s.data,runtun:s.data.hari>=hari(1)?s.data.runtun:0}));
    const bs=await D.getCollection({reference:'bonus'});
    bonus=Object.fromEntries(bs.snapshots.map(x=>[x.id,x.data]));
    /* penerima bonus di luar 50 besar tetap ikut diurutkan */
    for(const id of Object.keys(bonus))if(!daftar.some(x=>x.id===id)){
      const d=(await D.getDocument({reference:'podium/'+id})).snapshot.data;
      if(d)daftar.push({id,...d,runtun:d.hari>=hari(1)?d.runtun:0});
    }
    pesanPodium='';
  }catch{pesanPodium='Podium belum bisa dimuat. Cek internet.';diambil=0}
  gambar();
}
/* ---------- halaman admin (hak tulis dijaga juga oleh firestore.rules) ---------- */
const kotakKet='<p class="sub" id="pf-ket" role="status"></p>';
const el=id=>document.getElementById(id);
async function muatSemua(){
  const r=await D.getCollection({reference:'podium'});
  daftar=r.snapshots.map(x=>({id:x.id,...x.data,runtun:x.data.hari>=hari(1)?x.data.runtun:0}));
}
function halamanAdmin(){
  if(!admin())return;
  const a=semuaOrang(),aktifHariIni=a.filter(x=>x.hari===hari()).length;
  const petak=[[a.length,'Pendengar'],[aktifHariIni,'Aktif hari ini'],[lama(a.reduce((n,x)=>n+x.detik,0)),'Total waktu'],[Math.max(0,...a.map(x=>x.runtun))+' hari','Streak tertinggi'],[a.filter(x=>x.sembunyi).length,'Disembunyikan'],[a.filter(x=>bonus[x.id]?.detik||bonus[x.id]?.runtun).length,'Dapat bonus']];
  show('Admin',`<div class="card"><div class="petak" style="margin:0">${petak.map(([b,n])=>`<div><b>${b}</b>${n}</div>`).join('')}</div></div>
  <h2>Banner dukungan</h2><div class="card grp"><button class="opt tg" role="switch" id="ad-banner" aria-checked="${banner}"><span>Tampilkan di Beranda</span><i></i></button></div>
  <h2>Saran dan kolaborasi</h2><div id="ad-pesan"></div>
  <h2>Pendengar <small id="ad-muat" role="button" tabindex="0">Muat ulang</small></h2>
  <input id="ad-cari" type="search" placeholder="Cari nama" aria-label="Cari nama"><div class="list card" id="ad-list" style="margin-top:12px"></div>${kotakKet}`);
  sl.classList.remove('card');
  const isiList=()=>{
    const k=el('ad-cari').value.trim().toLowerCase(),hasil=a.filter(x=>x.nama.toLowerCase().includes(k));
    el('ad-list').innerHTML=hasil.map(x=>`<button class="row" data-id="${esc(x.id)}"><div class="av">${avatar(x.nama,x.foto)}</div><p>${esc(x.nama)}<span>${lama(x.detik)} · ${x.runtun} hari${x.sembunyi?' · disembunyikan':''}</span></p>${ic('go')}</button>`).join('')||'<p class="sub">Tidak ada pendengar.</p>';
    el('ad-list').querySelectorAll('[data-id]').forEach(b=>b.onclick=()=>kelola(b.dataset.id));
  };
  el('ad-cari').oninput=isiList;isiList();
  el('ad-muat').onclick=bukaAdmin;
  isiAdminPesan();
}
function kelola(id){
  const x=semuaOrang().find(o=>o.id===id);if(!x||!admin())return halamanAdmin();
  const b=bonus[id]||{},angka=(i,l)=>`<label class="opt"><span>${l}</span><input id="${i}" type="number" inputmode="numeric" placeholder="0"></label>`;
  const saklar=(i,l,v)=>`<button class="opt tg" role="switch" id="${i}" aria-checked="${!!v}"><span>${l}</span><i></i></button>`;
  show('Kelola',`<div class="card pf"><div class="av" style="width:88px;height:88px">${avatar(x.nama,x.foto)}</div><h3>${esc(x.nama)}</h3>
  <div class="petak">${[[lama(x.detik),'Waktu aktif'],[api(x.runtun)+' '+x.runtun,'Streak'],[x.poin,'Poin']].map(([v,n])=>`<div><b>${v}</b>${n}</div>`).join('')}</div></div>
  <h2>Streak dan waktu aktif</h2><div class="card grp">${angka('ad-hari','Tambah streak (hari)')}${angka('ad-menit','Tambah waktu aktif (menit)')}</div>
  <button class="pill" id="ad-tambah">Tambahkan</button> <button class="pill" id="ad-reset">Reset bonus</button>
  <h2>Moderasi</h2><div class="card grp"><label class="opt"><span>Nama di podium</span><input id="ad-nama" maxlength="40" placeholder="Pakai nama asli akun" value="${esc(b.nama||'')}"></label>
  ${saklar('ad-foto','Sembunyikan foto',b.tanpaFoto)}${saklar('ad-hilang','Sembunyikan dari podium',b.sembunyi)}</div>
  <button class="pill" id="ad-simpan">Simpan moderasi</button> <button class="pill" id="ad-kembali">Kembali</button>${kotakKet}`);
  sl.classList.remove('card');
  const simpan=async(ubah,pesan)=>{
    const d={...bonus[id],...ubah};kabar('Menyimpan…');
    try{await D.setDocument({reference:'bonus/'+id,data:d});bonus[id]=d;gambar();kelola(id);kabar(pesan)}
    catch{kabar('Gagal. Cek internet dan Rules Firestore.')}
  };
  el('ad-tambah').onclick=()=>{
    const h=Math.trunc(+el('ad-hari').value||0),m=Math.trunc(+el('ad-menit').value||0);
    if(!h&&!m)return kabar('Isi jumlah hari atau menit.');
    simpan({runtun:(b.runtun||0)+h,detik:(b.detik||0)+m*60},'Sudah ditambahkan.');
  };
  el('ad-reset').onclick=()=>simpan({runtun:0,detik:0},'Bonus direset.');
  for(const i of ['ad-foto','ad-hilang'])el(i).onclick=e=>{const t=e.currentTarget;t.setAttribute('aria-checked',t.getAttribute('aria-checked')!=='true')};
  el('ad-simpan').onclick=()=>simpan({nama:el('ad-nama').value.trim(),tanpaFoto:el('ad-foto').getAttribute('aria-checked')==='true',sembunyi:el('ad-hilang').getAttribute('aria-checked')==='true'},'Moderasi disimpan.');
  el('ad-kembali').onclick=halamanAdmin;
}
async function bukaAdmin(){
  await muatPodium(true);
  try{await muatSemua()}catch{}
  await muatSetelan();await muatPesan();
  halamanAdmin();
}
tekan(kartuAdmin,bukaAdmin);

/* ---------- dukung kami, banner ajakan, saran dan kolaborasi ---------- */
const SAWERIA='https://saweria.co/bamzxdaa';
let pesanMasuk=[],gagalPesan=false,terakhirKirim=0;
const chevron='<svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"/></svg>';
function dukung(){
  show('Dukung kami',`<div class="card dukung"><p class="sub">Dukunganmu membantu Murottalku terus dirawat dan dikembangkan. Berapa pun nilainya, terima kasih.</p>
  <img src="qris.jpg" alt="Kode QRIS TOKO BAMA STORE"><b>TOKO BAMA STORE</b>
  <p class="sub">QRIS: screenshot kode ini, lalu buka dari galeri di aplikasi bank atau dompet digitalmu.</p>
  <a class="pill" href="${SAWERIA}" target="_blank" rel="noopener">Dukung lewat Saweria</a></div>`);
  sl.classList.remove('card');
}
atur.querySelector('.list').insertAdjacentHTML('afterbegin',`<button class="row" id="dk">${ic('star')}<p>Dukung kami</p>${chevron}</button>`);
document.getElementById('dk').onclick=dukung;

document.getElementById('waktu').insertAdjacentHTML('beforebegin',
  `<button id="ajakan" hidden>
  <svg class="bulan" viewBox="0 0 64 64" aria-hidden="true"><path d="M40 6a27 27 0 1 0 18 41A24 24 0 0 1 40 6z"/><path d="M48 18l3 7 7 3-7 3-3 7-3-7-7-3 7-3z"/></svg>
  <b>Mari beramal jariyah</b>
  <span>Bantu lantunan Al-Qur'an di Murottalku terus terdengar. Insya Allah jadi kebaikan yang mengalir.</span>
  <q>Infak di jalan Allah ibarat sebutir biji yang menumbuhkan tujuh tangkai.</q><small>QS. Al-Baqarah: 261</small>
  <em>Ikut berinfak</em></button>`);
const ajakan=document.getElementById('ajakan');
ajakan.onclick=dukung;
let banner=LS.get('tilawah-banner',{on:true}).on;
const pasangBanner=()=>ajakan.hidden=!banner;
async function muatSetelan(){
  if(!D)return;
  try{const d=(await D.getDocument({reference:'setelan/app'})).snapshot.data;banner=d?d.banner!==false:true;set0('tilawah-banner',{on:banner});pasangBanner()}catch{}
}
pasangBanner();

function formPesan(jenis){
  show(jenis,user?`<div class="card grp"><label class="opt"><span>Pesan <output id="ps-n">0/1000</output></span><textarea id="ps-isi" maxlength="1000" placeholder="Tulis pesan Anda"></textarea></label>
  ${jenis==='Berkolaborasi'?'<label class="opt"><span>Kontak (WhatsApp atau email)</span><input id="ps-kontak" maxlength="100" placeholder="Agar bisa kami hubungi"></label>':''}</div>
  <button class="pill" id="ps-kirim">Kirim pesan</button><p class="sub" id="pf-ket" role="status"></p>`
  :`<div class="card"><p class="sub" style="margin:0">Masuk dengan Google dulu untuk mengirim pesan.</p><button class="pill" id="ps-masuk">Masuk dengan Google</button></div>`);
  sl.classList.remove('card');
  if(!user){el('ps-masuk').onclick=halaman;return}
  el('ps-isi').oninput=e=>el('ps-n').textContent=e.target.value.length+'/1000';
  el('ps-kirim').onclick=async()=>{
    const isiPesan=el('ps-isi').value.trim();
    if(!isiPesan)return kabar('Tulis pesannya dulu.');
    if(Date.now()-terakhirKirim<30000)return kabar('Tunggu sebentar sebelum mengirim lagi.');
    el('ps-kirim').disabled=true;kabar('Mengirim…');
    try{
      await D.addDocument({reference:'pesan',data:{uid:user.uid,nama:(namaKu()||'Pendengar').slice(0,40),email:user.email||'',jenis,isi:isiPesan,kontak:el('ps-kontak')?.value.trim()||'',waktu:Date.now()}});
      terakhirKirim=Date.now();el('ps-isi').value='';kabar('Pesan terkirim. Terima kasih.');
    }catch{kabar('Gagal mengirim. Cek internet.')}
    el('ps-kirim').disabled=false;
  };
}
saran.onclick=()=>formPesan('Sarankan fitur');
kolab.onclick=()=>formPesan('Berkolaborasi');

async function muatPesan(){
  try{
    const r=await D.getCollection({reference:'pesan',queryConstraints:[{type:'orderBy',fieldPath:'waktu',directionStr:'desc'},{type:'limit',limit:100}]});
    pesanMasuk=r.snapshots.map(x=>({id:x.id,...x.data}));gagalPesan=false;
  }catch{gagalPesan=true}
}
function isiAdminPesan(){
  const t=el('ad-banner');
  t.onclick=async()=>{
    const baru=!banner;t.disabled=true;
    try{await D.setDocument({reference:'setelan/app',data:{banner:baru}});banner=baru;set0('tilawah-banner',{on:banner});pasangBanner();t.setAttribute('aria-checked',banner);kabar(banner?'Banner ditampilkan.':'Banner disembunyikan.')}
    catch{kabar('Gagal. Cek internet dan Rules Firestore.')}
    t.disabled=false;
  };
  const kotakPesan=el('ad-pesan');
  kotakPesan.innerHTML=gagalPesan?'<p class="sub">Pesan belum bisa dimuat. Cek internet dan Rules Firestore.</p>':pesanMasuk.map(x=>`<div class="card psn"><b>${esc(x.jenis)}</b><p>${esc(x.isi)}</p><span>${esc(x.nama)} · ${esc(x.email)}${x.kontak?' · '+esc(x.kontak):''}<br>${new Date(x.waktu).toLocaleString('id-ID',{dateStyle:'medium',timeStyle:'short'})}</span><button data-hapus="${esc(x.id)}">Hapus</button></div>`).join('')||'<p class="sub">Belum ada pesan.</p>';
  kotakPesan.querySelectorAll('[data-hapus]').forEach(b=>b.onclick=async()=>{
    if(!b.dataset.yakin){b.dataset.yakin=1;b.textContent='Ketuk lagi untuk menghapus';return}
    try{await D.deleteDocument({reference:'pesan/'+b.dataset.hapus});pesanMasuk=pesanMasuk.filter(x=>x.id!==b.dataset.hapus);isiAdminPesan()}
    catch{kabar('Gagal menghapus. Cek internet.')}
  });
}

const go1=go;go=i=>{go1(i);if(i===0)muatPodium()};

nama();gambar();muatPodium(true);
setInterval(()=>{if(!document.hidden&&sec[0].classList.contains('on'))gambar()},60000);
A?.getCurrentUser().then(r=>{if(r.user){user=r.user;nama();sinkron()}}).catch(()=>{});
})();
