import test from 'node:test'
import assert from 'node:assert/strict'
import { getChapterPresentation, getRoadmapDayAccess, reviewTypeLabel } from './learningUx.js'

test('locked roadmap day includes its prerequisite without exposing questions', () => {
  const overview = {
    plan: { currentDay: 1 },
    days: [
      { dayNumber: 1, title: 'Nghe và chọn đáp án', status: 'AVAILABLE' },
      { dayNumber: 2, title: 'Tìm địa điểm', status: 'LOCKED_PREREQUISITE' },
    ],
  }

  const access = getRoadmapDayAccess(overview, 2)

  assert.equal(access.state, 'LOCKED')
  assert.equal(access.prerequisiteDay.dayNumber, 1)
  assert.equal(access.prerequisiteDay.title, 'Nghe và chọn đáp án')
})

test('roadmap requires the learner to start a plan before opening a day', () => {
  const access = getRoadmapDayAccess({ plan: null, days: [{ dayNumber: 1 }] }, 1)
  assert.equal(access.state, 'NOT_STARTED')
})

test('empty chapter is developing instead of premium with zero lessons', () => {
  const presentation = getChapterPresentation({ accessType: 'PREMIUM', lessons: [] })

  assert.equal(presentation.state, 'DEVELOPING')
  assert.equal(presentation.label, 'Đang phát triển')
  assert.equal(presentation.lessonCount, null)
})

test('review types are presented with learner-friendly Vietnamese labels', () => {
  assert.equal(reviewTypeLabel('WEAK_SKILL'), 'Kỹ năng cần củng cố')
  assert.equal(reviewTypeLabel('UNKNOWN'), 'Ôn tập thông minh')
})
