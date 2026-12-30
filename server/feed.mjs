import {discoveryPath} from './search.mjs'
import {createServer} from 'node:http'
import {readFile} from 'node:fs/promises'
import {OAuth2Client} from 'google-auth-library'

const {GOOGLE_CLIENT_ID,BOARD_ID,PINTEREST_TOKEN}=process.env
if (!GOOGLE_CLIENT_ID || !/^\d+$/.test(BOARD_ID) || !PINTEREST_TOKEN) throw Error('Missing feed configuration')
const google=new OAuth2Client(GOOGLE_CLIENT_ID)
const allowed=new Set((process.env.OFFLINE_IDS||'').split(',').filter(Boolean))
createServer(async(req,res)=>{
  res.setHeader('Cache-Control','private, no-store')
  const fail=code=>{res.writeHead(code);res.end()}
  if(req.method!=='GET') return fail(405)
  try {
    await google.verifyIdToken({idToken:req.headers.authorization.match(/^Bearer (\S+)$/)[1],audience:GOOGLE_CLIENT_ID})
  } catch {return fail(401)}
  try {
    const id=req.url.match(/^\/image\/(\d+)$/)?.[1]
    if(id && allowed.has(id)){
      const image=await readFile(new URL('./licensed/'+id+'.jpg',import.meta.url))
      res.setHeader('Content-Type','image/jpeg')
      return res.end(image)
    }
    const url=new URL(req.url,'https://localhost')
    if(url.pathname!=='/pins') return fail(404)
    const path=discoveryPath(url.searchParams.get('q'),BOARD_ID)
    const response=await fetch('https://api.pinterest.com/v5'+path,{
      headers:{Authorization:'Bearer '+PINTEREST_TOKEN},signal:AbortSignal.timeout(9000)})
    if(!response.ok) return fail(502)
    const {items}=await response.json()
    const result=[]
    for(const pin of items){
      const preview=pin.media?.images?.['600x']?.url || pin.media?.images?.['400x300']?.url
      if(!/^\d+$/.test(pin.id)|| !/^https:\/\/[a-z0-9.-]+\.pinimg\.com\//i.test(preview)) continue
      result.push({id:pin.id,title:pin.title||pin.alt_text||'Pose',preview,
        source:'https://www.pinterest.com/pin/'+pin.id+'/',permitted:allowed.has(pin.id)})
    }
    res.setHeader('Content-Type','application/json')
    res.end(JSON.stringify(result))
  } catch {fail(502)}
}).listen(Number(process.env.PORT||8080),'127.0.0.1')
