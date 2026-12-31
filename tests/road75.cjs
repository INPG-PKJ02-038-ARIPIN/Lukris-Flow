// Run from the repo root. Exercise the actual editor math without a DOM.
const assert=require('node:assert/strict');
const html=require('node:fs').readFileSync('assets/index.html','utf8');
const between=(a,b)=>html.slice(html.indexOf(a),html.indexOf(b,html.indexOf(a)));
const test=new Function('assert',[
 between('function rod(r)','function toGround('),
 between('function solve(A,b)','/* camera pose'),
 between('function refine75','async function optimize75'),
 between('function road75','function roadLines75'),
 '('+fixtures.toString()+')(assert,rod,project,road75,refine75,poses);'
].join('\n').replace('function rod(r)', 'const F=480,aW=360,aH=640,CAMH=1.5,poses=[],dot73=(a,b)=>a.reduce((s,x,i)=>s+x*b[i],0);function rod(r)'));
test(assert);
function fixtures(assert,rod,project,road75,refine75,poses){
 const markers=[],times=[];
 for(let i=0;i<9;i++){
  const p={C:[.12*i,0,0],M:rod([0,0,0])};
  poses.push(p);times.push(i);const row=[];
  for(let n=0;n<5;n++)for(let x=-2;x<=2;x++)for(let j=0;j<4;j++){
   const X=[.5*x+.01*j,1.42+.04*n,4+.5*n];
   const [u,v]=project(p,X,1);row.push(X[0],X[2],row.length+1,u,v)
  }
  markers.push(row)
 }
 const road=road75({times,markers,stride:1});
 assert.ok(road.tiles.length>=12);
 assert.ok(road.sample(0,5.5)-road.sample(0,4.5)>.055);
 assert.equal(road.sample(5,1),null);
 assert.equal(road75({times,markers:markers.map(()=>markers[0]),stride:1}).tiles.length,0);
 const problem=()=>{const xs=[],times=[],points=[];
  for(let n=0;n<2;n++){
   for(let i=0;i<6;i++){times.push(n*270+i);xs.push([0,0,0,i*.02+.01*n,0,0])}
   for(let j=0;j<16;j++){
    const X=[j%4-1.5,(j>>2)-1.5,3.5],pixels=[];
    for(let i=0;i<6;i++)pixels.push(n*270+i,...project(poses[0], [X[0]-.02*i,X[1],X[2]],1).slice(0,2));
    points.push({t:270*n,X,rgb:0x999999,pixels})
   }
  }
  return {xs,times,points,F:480,w:360,h:640}
 };
 const input=problem(),result=refine75(input);
 assert.ok(result.after<result.before);
 assert.equal(result.links,16);
 assert.deepEqual(result.xs[0],[0,0,0,0,0,0]);
 const mismatch=problem();mismatch.points.slice(16).forEach(q=>q.rgb=0);
 assert.equal(refine75(mismatch).links,0);
 console.log('OK slope, missing data, no parallax, loop, mismatch, robust cost, fixed origin');
}
