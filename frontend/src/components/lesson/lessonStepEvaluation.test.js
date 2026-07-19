import assert from 'node:assert/strict'
import test from 'node:test'
import { evaluateStep } from './lessonStepEvaluation.js'

test('quiz requires every answer and counts correct answers', () => {
  const step = {
    type: 'QUIZ',
    required: true,
    content: { questions: [
      { id: 'q1', correctAnswer: 'A' },
      { id: 'q2', correctAnswer: 'B' },
    ] },
  }

  assert.deepEqual(evaluateStep(step, { answers: { q1: 'A' } }), { valid: false, correct: 1, total: 1 })
  assert.deepEqual(evaluateStep(step, { answers: { q1: 'A', q2: 'C' } }), { valid: true, correct: 1, total: 2 })
})

test('writing requires the basic introduction structure without assigning a fake score', () => {
  const step = {
    type: 'WRITING',
    required: true,
    content: { minimumLength: 6, requiredTokens: ['저는'], endingTokens: ['예요', '이에요'] },
  }

  assert.equal(evaluateStep(step, { text: '안나' }).valid, false)
  assert.deepEqual(evaluateStep(step, { text: '저는 안나예요.' }), { valid: true, correct: 0, total: 1 })
})

test('speaking self-practice only unlocks navigation and never creates a score', () => {
  const step = { type: 'SPEAKING_PRACTICE', required: true, content: {} }

  assert.deepEqual(evaluateStep(step, { practiceCompleted: false }), { valid: false, correct: 0, total: 0 })
  assert.deepEqual(evaluateStep(step, { practiceCompleted: true }), { valid: true, correct: 0, total: 0 })
})
