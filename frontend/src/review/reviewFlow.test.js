import assert from 'node:assert/strict'
import test from 'node:test'
import { firstUnansweredIndex, markReviewItemAnswered, nextUnansweredIndex } from './reviewFlow.js'

test('resumed review starts at the first unanswered item', () => {
  const items = [{ answered: true }, { answered: false }, { answered: false }]
  assert.equal(firstUnansweredIndex(items), 1)
})

test('fully answered review points to result state instead of resubmitting', () => {
  const items = [{ answered: true }, { answered: true }]
  assert.equal(firstUnansweredIndex(items), 2)
  assert.equal(nextUnansweredIndex(items, 0), 2)
})

test('answering locally advances correct count and prevents duplicate submit', () => {
  const session = { correctItems: 0, items: [{ itemId: 5, answered: false }] }
  const updated = markReviewItemAnswered(session, 5, true)
  assert.equal(updated.correctItems, 1)
  assert.equal(updated.items[0].answered, true)
})
