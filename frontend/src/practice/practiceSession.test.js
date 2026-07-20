import assert from 'node:assert/strict'
import test from 'node:test'
import { availableQuestionMessage, practiceConfig, practiceResult } from './practiceSession.js'

test('error source keeps the selected error and defaults to five questions', () => {
  const config = practiceConfig(new URLSearchParams('source=error&errorEntryId=12'))
  assert.equal(config.errorEntryId, 12)
  assert.equal(config.limit, 5)
  assert.equal(config.title, 'Luyện lại lỗi sai')
})

test('entry point can provide a learner-friendly session title', () => {
  const config = practiceConfig(new URLSearchParams('source=lesson&lessonId=7&title=Luyện bài chào hỏi'))

  assert.equal(config.title, 'Luyện bài chào hỏi')
  assert.equal(config.lessonId, 7)
})

test('available count is honest when fewer questions exist', () => {
  assert.match(availableQuestionMessage(3, 5), /Hiện có 3 câu/)
  assert.match(availableQuestionMessage(3, 5), /không lặp câu/)
})

test('result groups mastered and weak skills without duplicate labels', () => {
  const result = practiceResult([
    { answered: true, correct: true, skillNameVi: 'Ngữ pháp' },
    { answered: true, correct: true, skillNameVi: 'Ngữ pháp' },
    { answered: true, correct: false, skillNameVi: 'Từ vựng' },
  ])
  assert.deepEqual(result, { total: 3, correct: 2, mastered: ['Ngữ pháp'], weak: ['Từ vựng'] })
})
