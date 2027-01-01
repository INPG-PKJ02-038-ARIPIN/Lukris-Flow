const hashes=HASHES79;
let gen=0;
async function download(x){
 const group=Math.floor(x.slot/40),epoch=gen;
 const controller=new AbortController(),timer=setTimeout(()=>controller.abort(),18000);
 try{
  const url='https://raw.githubusercontent.com/INPG-PKJ02-038-ARIPIN/Lukris-Flow/main/motion/v1/'+group+'.json';
  const r=await fetch(url,{cache:'no-store',credentials:'omit',redirect:'error',signal:controller.signal});
  if(!r.ok)throw Error('HTTP '+r.status);
  const bytes=await r.arrayBuffer();
  const digest=await crypto.subtle.digest('SHA-256',bytes);
  if(Array.from(new Uint8Array(digest),n=>n.toString(16).padStart(2,'0')).join('')!==hashes[group])throw Error('Paket tidak cocok');
  const cmd=JSON.parse(new TextDecoder().decode(bytes))[x.slot];
  if(epoch!==gen)return;
  if(!cmd||cmd[0]!==x.index)throw Error('Item tidak cocok');
  const obj={cmd};
  if(mobile){if(!mobile.store(x.slot,JSON.stringify(obj)))throw Error('Cache penuh')}
  else localStorage.setItem(cacheName,JSON.stringify({...cache,[x.slot]:obj}));
  cache[x.slot]=obj;
 }finally{clearTimeout(timer)}
}
function clear(){
 gen++;
 if(mobile){mobile.clear();cache=readCache()}else{localStorage.removeItem(cacheName);cache={}}
 stop();refreshFrame();kotor=true
}
const dlg=el2('dialog',{id:'flow79'},document.body);
dlg.innerHTML=`<header><strong>Framekit</strong><span id="size79"></span><button id="clear79">Bersihkan cache</button><button id="end79" aria-label="Tutup Framekit">×</button></header>
<nav id="tabs79"></nav>
<section><input id="query79" type="search" autocomplete="off" placeholder="Cari aset" aria-label="Cari aset"><select id="group79" aria-label="Kategori"></select></section>
<section id="options79"><select id="phase79" aria-label="Fase animasi"><option>Masuk</option><option>Loop</option><option>Keluar</option></select><label id="time79">Durasi <input id="dur79" type="number" min=".1" max="60" step=".1"> dtk</label>
<select id="scope79" aria-label="Terapkan filter pada"><option>Klip</option><option>Proyek</option><option>Rentang</option></select>
<button id="classic79">Filter lama</button><button id="reset79">Tanpa</button><button id="all79">Semua klip</button></section>
<section id="frame79"><output id="at79"></output><input type="range" step=".033333" min="0" id="seek79" aria-label="Posisi playhead"></section>
<button hidden id="restore79">Unduh ulang aset proyek</button><output role="status" id="msg79"></output><div id="grid79"></div>`;
el2('style',{textContent:`
#flow79{box-sizing:border-box;margin:auto auto 0;padding:10px 12px max(12px,env(safe-area-inset-bottom));width:min(100%,640px);max-width:100%;height:min(60vh,580px);max-height:96vh;background:#141417;color:white;border:0;border-radius:16px 16px 0 0;font:13px system-ui;overflow:hidden}
#flow79[open]{display:flex;flex-direction:column;gap:6px}
#flow79::backdrop{background:#0003}
#flow79 :is(header,section,nav){display:flex;align-items:center;gap:7px;flex:none;overflow:auto;scrollbar-width:none}
#flow79 [hidden]{display:none!important}
#flow79 strong{font-size:16px}#size79{margin-right:auto;color:#aaa}
#flow79 :is(input,select,button){margin:0;box-sizing:border-box;color:#eee;font:inherit;border:0;border-radius:9px;background:#28292e;min-height:35px;padding:6px 10px;white-space:nowrap;flex-shrink:0}
#flow79 button:active,#flow79 button[aria-pressed=true]{color:#101214;background:#56e6cf}
#flow79 #end79{font-size:22px;line-height:1}
#flow79 #query79,#flow79 #seek79{flex:1;min-width:0;width:90px;accent-color:#56e6cf}
#flow79 #group79{max-width:46%}#flow79 #dur79{width:66px}#time79{white-space:nowrap}
#flow79 #msg79{display:block;font-size:12px;color:#a9b1bb;min-height:16px}
#grid79{display:grid;grid-template-columns:repeat(auto-fill,minmax(76px,1fr));gap:12px 8px;align-content:start;overflow:auto;overscroll-behavior:contain;flex:1;min-height:0;padding-bottom:10px}
#flow79 .tile79{position:relative;min-width:0}
#flow79 button.card{display:block;width:100%;font-size:11px;line-height:1.3;color:#ddd;background:none;margin:0;padding:0;white-space:nowrap;text-overflow:ellipsis;overflow:hidden}
#flow79 canvas{display:block;box-sizing:border-box;width:100%;aspect-ratio:1;object-fit:cover;border-radius:9px;border:2px solid transparent;background:#282930;margin-bottom:5px}
#flow79 button.card[aria-pressed=true] canvas{border-color:#55ebd5}
#flow79 .tile79 .badge79{position:absolute;display:grid;place-items:center;top:3px;width:35px;height:35px;border-radius:50%;padding:6px;background:#0d1017c9;color:white}
#flow79 .eye79{left:3px}#flow79 .down79{right:3px}
#flow79 .eye79[aria-pressed=true]{background:#54e5cc;color:#121315}
#flow79 .tile79 svg{width:20px;height:20px}
#flow79 #at79{font-variant-numeric:tabular-nums}
@media(max-height:540px){#flow79{height:96vh;width:min(100%,700px);gap:3px}#flow79 #frame79{position:absolute;top:6px;left:25%;width:30%}#flow79 #size79{visibility:hidden}}
`},document.head);
const grid=$('grid79'),search=$('query79'),group=$('group79'),phase=$('phase79'),duration=$('dur79'),msg=$('msg79'),seek=$('seek79');
const tabs=['Filter','Animasi','Transisi','Efek','Template','Audio'];
let tab,target,join,part,rows,drawId=0,eye=null,snapshot=surface(112),pending=0;
function sample(second){
 const c=surface(112),g=c.getContext('2d'),b=g.createLinearGradient(0,0,110,110);
 b.addColorStop(0,second?'#fec769':'#1d899a');b.addColorStop(1,second?'#b33170':'#132448');g.fillStyle=b;g.fillRect(0,0,112,112);
 g.fillStyle=second?'#faeadc':'#79eedb';g.beginPath();g.arc(second?37:76,45,19,0,Math.PI*2);g.fill();
 g.fillStyle=second?'#782763':'#132c46';g.beginPath();g.moveTo(0,85);g.lineTo(second?75:32,52);g.lineTo(112,94);g.lineTo(112,112);g.lineTo(0,112);g.fill();return c
}
const first=sample(false),second=sample(true);
function stop(){
 if(!eye)return;const e=eye;eye=null;cancelAnimationFrame(e.id);
 e.b.setAttribute('aria-pressed','false');if(e.b.isConnected)e.paint(.52)
}
function play(b,paint){
 const same=eye?.b===b;stop();if(same)return;
 b.setAttribute('aria-pressed','true');const e=eye={b,paint};let started=performance.now(),last=-100;
 function tick(t){
  if(eye!==e)return;
  if(!b.isConnected||document.hidden||!dlg.open)return stop();
  if(t-last>48){paint(((t-started)%1550)/1550);last=t}
  e.id=requestAnimationFrame(tick)
 }
 e.id=requestAnimationFrame(tick)
}
grid.addEventListener('scroll',stop,{passive:true});document.addEventListener('visibilitychange',stop);
function square(src){
 const g=snapshot.getContext('2d'),s=Math.min(src.width,src.height);
 if(s>0)g.drawImage(src,(src.width-s)/2,(src.height-s)/2,s,s,0,0,112,112)
}
function refreshFrame(){
 const [a,b]=pasangan();for(const i of new Set([a,b]))if(i>=0)lukisM(S.klip[i].m);
 kotor=freeDirty=true
}
let seekToken=0;
async function capture(){
 const token=++seekToken;const [a,b,t]=pasangan();
 $('at79').textContent=waktu.toFixed(2)+' dtk';seek.value=waktu;
 if(a<0){square(first);visible();return}
 ikutiMedia();const nodes=[M[S.klip[a].m],pairPaint79(a,b)];
 await Promise.all([...new Set(nodes.map(o=>o.el))].map(v=>v.seeking?new Promise(resolve=>{
  const end=()=>{v.removeEventListener('seeked',end);clearTimeout(timer);resolve()};
  const timer=setTimeout(end,1600);v.addEventListener('seeked',end)
 }):null));
 if(token!==seekToken||!dlg.open)return;
 refreshFrame();pairPaint79(a,b);const A=nodes[0].kanvas,B=nodes[1].kanvas;
 square(A);
 if(a!==b){
  const j=use(S.klip[b].join78?.key79);
  if(j){const c=surface(112);cut(c,A,B,j,t);square(c)}
  else{const g=snapshot.getContext('2d'),s=Math.min(B.width,B.height);g.globalAlpha=t;g.drawImage(B,(B.width-s)/2,(B.height-s)/2,s,s,0,0,112,112);g.globalAlpha=1}
 }
 visible()
}
function paintCard(c,x,t){
 const g=c.getContext('2d');g.clearRect(0,0,112,112);
 switch(x.type){
 case 'Filter':color(c,snapshot,x);break;
 case 'Efek':effect(c,snapshot,x,t);break;
 case 'Transisi':cut(c,first,second,x,t);break;
 case 'Animasi':{
  const p=phases.indexOf(x.phase);
  if(x.family==='image')FK.animate(c,first,p,x.preview,t);
  else if(x.pair){
   const o={phases:[null,null,null],durations:[1,1,1],lama:1};o.phases[p]=x.pair;
   gambarTeks(g,'Flow',t,letters76(o,t),null,{fontSize:31})
  }else{
   const shape=x.family==='shapeAnimation';
   FK.draw(c,null,FK.normalized({...shape?FK.shapeBase:{},size:shape?50:27,ink:'#65eddb'}),'Flow','#242632',x.preview,p,t,shape?'all':'letter')
  }break}
 case 'Template':
  if(x.family==='skTemplate'){const [k,n]=tpl.find(p=>p[1]===x.name);const fn=TPL[k][n];gambarTemplate(g,{...dataTpl(),judul:'Flow'},1,fn,aturDari(fn))}
  else {const s=x.recipe.style;FK.draw(c,null,FK.normalized({...s,size:s.shape?53:25}),'Flow','#252634')}
  break;
 case 'Audio':
  g.fillStyle='#64e5d1';for(let i=0;i<10;i++){const h=x.recipe.db?32+x.recipe.db[i]*2:12+Math.abs(Math.cos(i*x.recipe.style[1]))*48;g.fillRect(8+i*10,56-h/2,6,h)}
 }
}
const paths={eye:'<path d="M1 12Q12 -4 23 12Q12 28 1 12Z"/><circle cx="12" cy="12" r="3"/>',down:'<path d="M12 3v12m-5-5 5 5 5-5M4 16v5h16v-5"/>'};
function badge(parent,icon,label,cb){
 const b=el2('button',{className:'badge79 '+icon+'79',ariaLabel:label,onclick:cb},parent);
 b.setAttribute('aria-label',label);b.innerHTML='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">'+paths[icon]+'</svg>';return b
}
function selected(x){
 return [S.fl?.key79,target?.moves79?.[part],target?.fx79,target?.eq79,target?.rooms79,S.klip[join]?.join78?.key79].includes(x.key)
}
function size(){ $('restore79').hidden=!missing();$('size79').textContent=Object.keys(cache).length+' unduhan' }
const observer=new IntersectionObserver(entries=>{
 for(const {target:e,isIntersecting} of entries)if(isIntersecting&&e.isConnected){observer.unobserve(e);e.paint(.52)}
},{root:grid,rootMargin:'50px'});
function visible(){for(const e of grid.children)observer.observe(e)}
function append(){
 const start=grid.childElementCount;
 for(const x of rows.slice(start,start+40)){
  const tile=el2('div',{className:'tile79'},grid),b=el2('button',{className:'card',title:x.name},tile);
  tile.dataset.key=x.key;b.setAttribute('aria-pressed',selected(x));const c=surface(112);b.append(c,x.name);
  tile.paint=t=>{try{paintCard(c,x,t)}catch(err){console.error(x.key,err);tile.dataset.error='1'}};
  if(moving(x)||x.type==='Efek'){
   const btn=badge(tile,'eye','Pratinjau '+x.name,()=>play(btn,tile.paint));btn.setAttribute('aria-pressed','false')
  }
  async function get(){
   if(b.disabled)return;
   b.disabled=true;msg.textContent='Mengunduh '+x.name+'…';
   try{
    await download(x);if(!ready(x))return;
    tile.querySelector('.down79')?.remove();size();msg.textContent=x.name+' siap. Ketuk kartu untuk menerapkan.';refreshFrame()
   }catch(e){msg.textContent='Unduhan gagal. Cek internet dan coba lagi.'}
   finally{b.disabled=false}
  }
  if(!ready(x))badge(tile,'down','Unduh '+x.name,get);
  b.onclick=()=>ready(x)?apply(x):get();observer.observe(tile)
 }
}
grid.addEventListener('scroll',()=>{if(grid.scrollTop+grid.clientHeight>=grid.scrollHeight-160)append()});
function populate(){
 stop();size();observer.disconnect();grid.replaceChildren();grid.scrollTop=0;
 const q=search.value.toLowerCase().trim();rows=list.filter(x=>matches(x)&&(!group.value||group.value===x.group)&&x.name.toLowerCase().includes(q));
 msg.textContent=rows.length?rows.length+' '+tab.toLowerCase()+(tab==='Filter'?' · offline':tab==='Animasi'||tab==='Transisi'?' · Ketuk mata untuk pratinjau':''):'Tidak ada hasil';
 append()
}
function matches(x){
 if(x.type!==tab)return false;
 if(tab!=='Animasi')return true;
 const family=target?.jenis==='teks'?'textAnimation':target?.jenis==='shape'?'shapeAnimation':'image';
 return x.phase===phases[part]&&(x.family===family||family==='textAnimation'&&x.pair)
}
function change(name){
 stop();tab=name;part=phase.selectedIndex;
 const motion=tab==='Animasi',transition=tab==='Transisi';
 $('classic79').hidden=tab!=='Filter';$('phase79').hidden=!motion;$('time79').hidden=!motion&&!transition;
 $('all79').hidden=!transition;$('scope79').hidden=tab!=='Filter';$('frame79').hidden=!['Filter','Efek'].includes(tab);
 $('options79').hidden=tab==='Template';
 duration.value=motion?target?.times79?.[part]||[.7,1.2,.6][part]:S.klip[join]?.join78?.dur||.7;
 for(const b of $('tabs79').children)b.setAttribute('aria-pressed',b.textContent===name);
 group.replaceChildren(new Option('Semua',''));for(const g of new Set(list.filter(matches).map(x=>x.group)))group.add(new Option(g,g));
 search.value='';populate();if(!$('frame79').hidden)capture()
}
function open(name,o=selectedItem(),j=Math.max(1,clipNow()),initial=0){
 playing=false;ulang=null;label();target=o||S.klip[clipNow()];join=j;phase.selectedIndex=initial;seek.max=total();
 cache=readCache();if(!dlg.open)dlg.showModal();change(name);
 $('tabs79').querySelector('[aria-pressed=true]')?.scrollIntoView({block:'nearest',inline:'nearest'})
}
function apply(x,all=false){
 const o=target,d=Math.max(.1,Math.min(+duration.value||.7,60)),i=clipNow();
 const fail=s=>{msg.textContent=s};
 if(o?.locked78&&!['Filter','Transisi'].includes(tab))return fail('Buka kunci item terlebih dahulu.');
 if(tab==='Animasi'){
  if(!o||['audio','model','template'].includes(o.jenis))return fail('Pilih video, gambar, teks, atau bentuk.');
  catat();o.moves79=[...(o.moves79||[null,null,null])];o.times79=[...(o.times79||[.7,1.2,.6])];
  o.moves79[part]=x?.key||null;o.times79[part]=d;
  if(o.jenis==='teks'){o.durations=o.times79.slice();$('seconds76').value=d}
  if(x){o.motion=null;o.gerak='Diam';if(o.jenis==='teks'){o.phases=[null,null,null];o.anim=null}}
 }else if(tab==='Transisi'){
  if(!S.klip[join])return fail('Tambahkan klip kedua untuk transisi.');
  if(S.klip[join].locked78)return fail('Buka kunci klip tujuan.');
  catat();S.klip.forEach((k,j)=>{if(j&&(all||j===join)&&!k.locked78)k.join78={dur:x?d:0,n:0,vals:DATA[0][0].v,key79:x?.key}})
 }else if(tab==='Filter'){
  if(x&&i<0)return fail('Tempatkan playhead di atas klip.');
  catat();const scope=$('scope79').value,start=scope==='Klip'?mulaiK(i):scope==='Proyek'?0:waktu;
  S.fl=x?{key79:x.key,name79:x.name,k:0,mulai:start,lama:scope==='Klip'?S.klip[i].dur:scope==='Proyek'?total():Math.min(3,total()-start)}:null;
  pilih=x?'filter':null
 }else if(tab==='Efek'){
  const k=o?.m?o:S.klip[i];if(!k||k.locked78)return fail('Pilih klip video yang tidak terkunci.');
  catat();k.fx79=x?.key||null;redraw(k)
 }else if(tab==='Template'){
  if(x.family==='skTemplate')itemBaru({jenis:'template',isi:tpl.find(p=>p[1]===x.name),d:dataTpl()});
  else if(x.family==='text'&&o?.jenis==='teks'){catat();o.style79=x.key}
  else itemBaru({jenis:x.family==='shape'?'shape':'teks',isi:x.family==='shape'?x.name:'Lukris Flow',style79:x.key,warna:x.recipe.style.ink})
 }else{
  if(!o||(!o.m&&o.jenis!=='audio'))return fail('Pilih musik atau video terlebih dahulu.');
  catat();if(x)o[x.family+'79']=x.key;else delete o.eq79,delete o.rooms79;
  live(o.m?M[o.m].el:unggahan[o.isi],o)
 }
 dlg.close();refreshFrame();tata();scheduleDraft()
}
for(const name of tabs)el2('button',{textContent:name,onclick:()=>change(name)},$('tabs79'));
search.oninput=group.onchange=populate;phase.onchange=()=>change('Animasi');
seek.oninput=()=>{waktu=+seek.value;gulung.scrollLeft=waktu*PX;zoomLeft=gulung.scrollLeft;kotor=true;label();cancelAnimationFrame(pending);pending=requestAnimationFrame(capture)};
$('all79').onclick=()=>{const x=use(S.klip[join]?.join78?.key79);if(x)apply(x,true);else msg.textContent='Terapkan satu transisi terlebih dahulu.'};
$('end79').onclick=()=>dlg.close();$('reset79').onclick=()=>apply(null);
$('clear79').onclick=()=>{
 if(!confirm('Hapus semua unduhan animasi dan transisi? Untuk proyek yang memakainya, unduh lagi sebelum ekspor. Filter tetap tersedia.'))return;
 clear();populate();msg.textContent=Object.keys(cache).length?'Sebagian cache belum terhapus.':'Unduhan dihapus. Filter tetap tersedia.'
};
dlg.onclose=()=>{if(dlg.open)return;seekToken++;cancelAnimationFrame(pending);stop();observer.disconnect();grid.replaceChildren()};
$('restore79').onclick=async()=>{
 const items=new Set([...S.klip,...S.L].flatMap(k=>[k.join78?.key79,...(k.moves79||[])]).filter(k=>k&&!use(k)));
 const token=gen;$('restore79').disabled=true;
 try{
  for(const k of items){
   if(token!==gen)break;
   const x=byKey.get(k);msg.textContent='Mengunduh '+x.name+'…';await download(x)
  }
  refreshFrame();populate()
 }catch{msg.textContent='Belum semua aset terunduh. Coba lagi.'}
 finally{$('restore79').disabled=false;size()}
};
$('classic79').onclick=()=>{dlg.close();window.legacy79=true;try{bukaLembar('filter')}finally{window.legacy79=false}};
const tool=tombolAlat('◈','Framekit',()=>open('Filter'));tool.id='kit79';menuUtama.splice(1,0,tool);
alat.replaceChildren(...menuUtama);
const clipBtn=tombolA('◈','Framekit',['klip'],()=>open('Filter'));
const layerBtn=tombolL('◈','Framekit',o=>open(o.jenis==='audio'?'Audio':'Animasi',o)).parentNode;
const prior=tata;tata=()=>{prior();const l=terpilih();layerBtn.hidden=!l;layerBtn.disabled=!!l?.locked78};
aksi.children[1].before(clipBtn);aksiL.children[1].before(layerBtn);
return {open,clip,layer,composite,afterDraw,mix,live,missing,active,paintCard,list,clear,ready,download,change,capture}
})();
