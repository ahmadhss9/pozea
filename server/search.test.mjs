import {test} from 'node:test'
import assert from 'node:assert/strict'
import {createSearch} from './search.mjs'

test('safe people photo searches share a 24-hour cache',async()=>{
  let calls=0,time=0
  const search=createSearch('test',async url=>{
    calls++
    const p=new URL(url).searchParams
    assert.equal(p.get('q'),'friends pose')
    assert.equal(p.get('safesearch'),'true')
    assert.equal(p.get('image_type'),'photo')
    return {ok:true,json:async()=>({hits:[]})}
  },()=>time)
  await assert.rejects(search('  '),RangeError)
  await Promise.all([search(' Friends '),search('friends pose')])
  assert.equal(calls,1)
  time=86400000
  await search('friends')
  assert.equal(calls,2)
})
