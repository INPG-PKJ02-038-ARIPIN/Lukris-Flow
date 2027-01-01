// Framekit rendering for preview, thumbnail and fixed-frame export.
const flow79=window.flow79=(()=>{
const list=CATALOG79, byKey=new Map(list.map((x,i)=>[x.key,Object.assign(x,{slot:i})]));
const phases=['Masuk','Loop','Keluar'],tpl=Object.entries(TPL).flatMap(([k,v])=>Object.keys(v).map(n=>[k,n]));
const skPairs=Object.entries(TEKS).flatMap(([k,v])=>Object.keys(v).map(n=>[k,n]));
for(const x of list){
 if(x.family==='skAnimasi'){
  x.pair=skPairs.find(([k,n])=>k===x.group.split(' · ')[1]&&n===x.name)||skPairs[x.index];
  x.phase=phases[kind76(x.pair)]
 }
}
const mobile=window.FlowAssets,cacheName='flow-motion-v1';
function readCache(){
 try{return JSON.parse(mobile?mobile.read():localStorage.getItem(cacheName)||'{}')}catch{return {}}
}
let cache=readCache();
const moving=x=>x.type==='Animasi'||x.type==='Transisi';
const ready=x=>!!x&&(!moving(x)||Array.isArray(cache[x.slot]?.cmd));
const use=key=>{const x=byKey.get(key);if(!ready(x))return null;if(!moving(x))return x;const [index,preview]=cache[x.slot].cmd;return {...x,index,preview}};
const surface=(w,h=w)=>Object.assign(document.createElement('canvas'),{width:w,height:h});
function fit(out,src){
 if(out.width!==src.width)out.width=src.width;
 if(out.height!==src.height)out.height=src.height;
 return out
}
const fx=surface(1),grade=surface(1),anim=surface(1),srcLayer=surface(1),lutCache=new Map();
let gpu=surface(1),gpuDraw;
const base=FK.bake(FK.fresh(),17);
function color(out,input,x){
 const r=x.recipe;
 if(r.look)return FK.applyLook(out,input,r.look);
 let lut=lutCache.get(x.key);
 if(!lut){
  lut=r.colors?FK.toneLut(base,r,1,1)[0]:FK.bake(r.grade,17);
  if(lutCache.size>=32)lutCache.delete(lutCache.keys().next().value);
  lutCache.set(x.key,lut)
 }
 const a=r.grade||{},adj={grain:(a.grain||0)/100,vignette:(a.vignette||0)/100,sharp:(a.sharpen||0)/50,clarity:(a.clarity||0)/100};
 if(out.width>160&&gpuDraw!==false){
  try{
   fit(gpu,out);gpuDraw??=FK.engine(gpu);
   gpuDraw(input,lut,r.shaderId||0,1,1,adj,0);
   out.getContext('2d').drawImage(gpu,0,0);return
  }catch{gpuDraw=false}
 }
 FK.software(out)(input,lut,r.shaderId||0,1,1,adj,0)
}
function effect(out,input,x,t){
 const r=x.recipe;
 if(r.n!=null)FK.move(out,input,r.n,t,1);
 else FK.still(out,input,r,1)
}
function active(o,t){
 if(!o?.moves79)return;
 const [p,u]=phase76(Math.max(0,t),o.dur??o.lama,o.moves79,o.times79);
 const x=use(o.moves79[p]);if(x)return [x,p,u]
}
function artwork(out,o,a){
 const r=byKey.get(o.style79)?.recipe?.style||{};
 const [x,p,u]=a||[null,0,1];
 const shape=o.jenis==='shape';
 const s=FK.normalized({...shape?{...FK.shapeBase,shape:'star'}:{},...r});
 if(!shape){
  if(o.fillTextColor)s.ink=o.fillTextColor;
  if(o.fontSize)s.size=o.fontSize;
  if(o.family)s.font=o.family;
  if(o.outline!=null)s.stroke=o.outline;
  if(o.lineColor)s.edge=o.lineColor;
  if(o.upper)s.caseMode='upper'
 }
 FK.draw(out,null,s,o.isi,'clear',x?.preview||0,p,u,shape?'all':'letter')
}
function layer(ctx,k,t){
 const a=active(k,t);
 if(!k.style79&&!a)return false;
 if(a?.[0].pair)return false;
 const c=fit(srcLayer,ctx.canvas),g=c.getContext('2d');
 g.clearRect(0,0,c.width,c.height);
 if(k.style79||a?.[0].family==='textAnimation'){
  artwork(c,k,a?.[0].pair?null:a);
  const w=ctx.canvas.width,h=ctx.canvas.height;
  ctx.save();ctx.translate(w/2+k.x,h/2+k.y+(k.jenis==='teks'?h*.3:0));ctx.rotate(k.r);ctx.scale(k.z,k.z);ctx.drawImage(c,-w/2,-h/2);ctx.restore();
  if(k.jenis==='teks')textHits.delete(k);
  return true
 }
 if(!a)return false;
 if(a[0].family==='shapeAnimation'){
  ctx.save();ctx.translate(LW/2+k.x,LH/2+k.y);
  FK.perform(ctx,a[0].preview,a[1],a[2],0,1,220*k.z,220*k.z,()=>{ctx.save();ctx.translate(-LW/2-k.x,-LH/2-k.y);gambarSatu(ctx,k,t,unggahan[k.isi]);ctx.restore()});ctx.restore();return true
 }
 if(k.jenis==='overlay74')cameraUI.overlay(g,k,t);
 else gambarSatu(g,k,t,unggahan[k.isi]);
 const out=fit(anim,c);out.getContext('2d').clearRect(0,0,c.width,c.height);
 FK.animate(out,c,a[1],a[0].preview,a[2],true);ctx.drawImage(out,0,0);return true
}
function clip(c,k){
 if(!k)return;
 const a=active(k,waktu-mulaiK(S.klip.indexOf(k)));
 if(a){FK.animate(fit(anim,c.canvas),c.canvas,a[1],a[0].preview,a[2]);c.drawImage(anim,0,0)}
 const e=use(k.fx79);
 if(e){effect(fit(fx,c.canvas),c.canvas,e,waktu);c.drawImage(fx,0,0)}
}
function cut(out,A,B,x,t){FK.frame(out,A,B,x.index+(x.family==='skTransisi'?216:0),Math.min(1,Math.max(0,t)))}
function currentFilter(){
 const f=S.fl;
 return !window.before78&&f&&!f.off&&waktu>=f.mulai&&waktu<f.mulai+f.lama&&use(f.key79)
}
function composite(a,b,sources){
 const j=a!==b&&use(S.klip[b]?.join78?.key79),f=currentFilter();
 if(!j&&!f)return false;
 if(!j&&a!==b&&!S.dissolve)return false;
 const out=fit(fastOutput,sources[0]),g=out.getContext('2d');
 fastOutput.hidden=false;
 if(j)cut(out,...sources.slice(0,2),j,pasangan()[2]);
 else{g.drawImage(sources[0],0,0);if(a!==b){const t=pasangan()[2];g.globalAlpha=t*t*(3-2*t);g.drawImage(sources[1],0,0);g.globalAlpha=1}}
 if(f){color(fit(grade,out),out,f);g.drawImage(grade,0,0)}
 return true
}
function afterDraw(){
 const f=currentFilter();if(!f)return;
 const src=$('c');color(fit(grade,src),src,f);fastOutput.hidden=false;fit(fastOutput,src).getContext('2d').drawImage(grade,0,0)
}
function missing(){
 return [...S.L,...S.klip].some(o=>[...(o.moves79||[]),o.join78?.key79].some(k=>k&&!use(k)))
}
function chain(c,node,o){
 let last=node;
 const eq=use(o.eq79),room=use(o.rooms79);
 if(eq){const f=FK.equalizer(c,last),s={...FK.eqBase};eq.recipe.db.forEach((v,i)=>s['band'+i]=v);f.update(s);last=f.last}
 if(room){const s={room:room.index,roomMix:55};const r=FK.roomEffect(c,last,s);r.update(s);last=r.last}
 return last
}
const liveAudio=new WeakMap();let sound;
function live(el,o){
 if(!el?.play)return;
 const key=(o?.eq79||'')+'/'+(o?.rooms79||'');
 let a=liveAudio.get(el);if(!a&&key==='/')return;
 if(!a){
  sound??=new AudioContext();a={input:sound.createMediaElementSource(el)};liveAudio.set(el,a)
 }
 if(sound.state==='suspended')sound.resume().catch(()=>{});
 if(a.key===key)return;
 a.last?.disconnect();a.input.disconnect();a.last=chain(sound,a.input,o||{});a.last.connect(sound.destination);a.key=key
}
async function mix(tracks){
 for(const tr of tracks){
  const o=tr.k||tr.l;if(!o.eq79&&!o.rooms79)continue;
  const n=tr.pcm[0].length,c=new OfflineAudioContext(2,n,48000),b=c.createBuffer(2,n,48000),s=c.createBufferSource();
  tr.pcm.forEach((arr,i)=>b.copyToChannel(arr,i));s.buffer=b;chain(c,s,o).connect(c.destination);s.start();
  const out=await c.startRendering();tr.pcm=[out.getChannelData(0),out.getChannelData(1)]
 }
}
