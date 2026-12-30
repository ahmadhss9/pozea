import {test} from 'node:test'
import assert from 'node:assert/strict'
import {discoveryPath} from './search.mjs'

test('empty query opens the configured board',()=>{
  assert.equal(discoveryPath('  ','12'),'/boards/12/pins?page_size=50')
})
test('adds pose once and encodes punctuation',()=>{
  assert.equal(discoveryPath('bro & sis'),'/search/pins?query=bro%20%26%20sis%20pose')
  assert.equal(discoveryPath(' Family poses '),'/search/pins?query=Family%20poses')
})
