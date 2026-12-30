export function createSearch(key,request=fetch,now=Date.now) {
  const cache=new Map()
  const day=24*60*60*1000
  return async raw=>{
    const query=String(raw??'').trim().toLowerCase().replace(/\s+/g,' ')
    if(!query || query.length>90) throw new RangeError('Enter a search term up to 90 characters.')
    const term=/\bposes?$/.test(query)?query:query+' pose'
    for(const [q,entry] of cache) if(entry.expires<=now()) cache.delete(q)
    if(cache.has(term)) return cache.get(term).result
    if(cache.size>=1000) throw new Error('Search cache full')
    const params=new URLSearchParams({key,q:term,image_type:'photo',category:'people',safesearch:'true',per_page:'20'})
    const result=(async()=>{
      const response=await request('https://pixabay.com/api/?'+params,{signal:AbortSignal.timeout(12000)})
      if(!response.ok) throw new Error('Search unavailable')
      const {hits}=await response.json()
      return hits.map(({id,user,pageURL,previewURL,tags})=>({id,user,pageURL,previewURL,tags}))
    })()
    cache.set(term,{result,expires:now()+day})
    try {return await result} catch(error) {cache.delete(term); throw error}
  }
}
