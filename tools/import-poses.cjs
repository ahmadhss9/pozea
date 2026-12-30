// Build-time asset importer. No provider or network connection is used by Android.
const fs=require('node:fs'), cp=require('node:child_process')
const assert=require('node:assert/strict')
const revision='22ba148db7e7714920b08fecd9b33aa564881915'
const dir='app/src/main/assets/'
const source='build/opensegra'
function read(path){
  return cp.execFileSync('git',['-C',source,'show',revision+':'+path],{maxBuffer:32e6})
}
const catalog=JSON.parse(read('data/catalogue.json')).poses
const angles=['front','high','low','side','diag']
assert.equal(catalog.length,288)
fs.mkdirSync(dir+'poses',{recursive:true})
const originals=[]
const rows=catalog.map(({code,lineName,cls,name,images})=>[code,lineName,cls,name,angles.map(key=>{
  const item=Object.values(images).find(im=>im.full.endsWith('_'+key+'.webp'))
  if(!item){
    assert.equal(code+'-'+key,'P-GL-018-low')
    return null
  }
  const file=item.full.split('/').pop()
  originals.push(['public'+item.full,file])
  return file
})])
assert.equal(new Set(originals.map(pair=>pair[1])).size,1439)
fs.writeFileSync(dir+'catalog.json',JSON.stringify(rows))
fs.writeFileSync(dir+'NOTICE.txt','Pose catalogue and 1,439 views from OpenSegra AI Library\nhttps://github.com/opensegra/ai-library/tree/'+revision+'\n\nP-GL-018 has four views in the original catalog.\n\n'+read('LICENSE'))

if(process.argv.includes('--preview')) process.exit(0)
const input=originals.map(([path])=>revision+':'+path+'\n').join('')
const pack=cp.execFileSync('git',['-C',source,'cat-file','--batch'],{input,maxBuffer:250e6,env:{...process.env,GIT_NO_LAZY_FETCH:'1'}})
let pos=0
for(const [path,file] of originals){
  const end=pack.indexOf(10,pos)
  const [hash,type,size]=pack.toString('ascii',pos,end).split(' ')
  assert.equal(type,'blob',path)
  const data=pack.subarray(end+1,end+1+Number(size))
  assert.equal(data.toString('ascii',8,12),'WEBP')
  fs.writeFileSync(dir+'poses/'+file,data)
  pos=end+2+Number(size)
}
console.log('Verified and imported',originals.length,'original 2D reference images')
