import {createServer} from 'node:http'
import {createSearch} from './search.mjs'

if(!process.env.PIXABAY_KEY) throw new Error('Set PIXABAY_KEY on the server.')
const search=createSearch(process.env.PIXABAY_KEY)
createServer(async(req,res)=>{
  res.setHeader('Content-Type','application/json')
  res.setHeader('Cache-Control','no-store')
  try {
    const url=new URL(req.url,'http://localhost')
    if(req.method!=='GET' || url.pathname!=='/search') {res.writeHead(404);return res.end('{}')}
    const photos=await search(url.searchParams.get('q'))
    res.end(JSON.stringify({source:'Pixabay',url:'https://pixabay.com/',photos}))
  } catch(error) {
    res.writeHead(error instanceof RangeError?400:503)
    res.end('{}')
  }
}).listen(Number(process.env.PORT||8080),'127.0.0.1')
