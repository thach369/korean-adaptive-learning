import assert from 'node:assert/strict'
import test from 'node:test'
import { analysisPresentation, relatedPracticePath, writingErrorLabel, writingModes } from './writingExperience.js'

test('writing starts with the three agreed practice modes', () => {
  assert.deepEqual(writingModes.map((mode) => mode.id), ['DAILY', 'TOPIC', 'FREE'])
})

test('uncertain analysis never claims that a sentence is correct', () => {
  const presentation = analysisPresentation('UNABLE_TO_ANALYZE')

  assert.equal(presentation.title, 'Chưa thể phân tích chắc chắn')
  assert.match(presentation.description, /không kết luận câu đúng hay sai/)
})

test('technical writing error code is translated', () => {
  assert.equal(writingErrorLabel('PARTICLE_ERROR'), 'Cách dùng trợ từ')
})

test('related practice prioritizes the exact error entry', () => {
  assert.equal(relatedPracticePath({ errorEntryId: 12, skillCode: 'particle_e_eseo' }), '/practice/session?source=error&errorEntryId=12')
})
