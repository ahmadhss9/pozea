export function discoveryPath(raw,boardId) {
  const query=(raw||'').trim().slice(0,100)
  if (!query) return '/boards/'+boardId+'/pins?page_size=50'
  const terms=/\bposes?$/i.test(query)?query:query+' pose'
  return '/search/pins?query='+encodeURIComponent(terms)
}
