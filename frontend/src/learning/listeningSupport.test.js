import assert from 'node:assert/strict'
import test from 'node:test'
import { transcriptState } from './listeningSupport.js'

test('listening transcript stays hidden before answer or intentional hint', () => {
  assert.equal(transcriptState({ hasAudio: true }), 'HIDDEN')
})

test('listening transcript can appear after answer or intentional hint', () => {
  assert.equal(transcriptState({ hasAudio: true, hintUsed: true }), 'HINT_USED')
  assert.equal(transcriptState({ hasAudio: true, submitted: true }), 'AFTER_ANSWER')
})

test('ordinary reading context is not treated as an audio transcript', () => {
  assert.equal(transcriptState({ hasAudio: false, submitted: true }), 'NOT_APPLICABLE')
})
