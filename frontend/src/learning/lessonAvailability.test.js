import assert from 'node:assert/strict'
import test from 'node:test'
import { findAvailableLesson, isLessonDeveloping, lessonPath } from './lessonAvailability.js'

test('lesson without steps is treated as developing', () => {
  assert.equal(isLessonDeveloping({ status: 'IN_PROGRESS', stepCount: 0 }), true)
  assert.equal(isLessonDeveloping({ status: 'AVAILABLE', stepCount: 4 }), false)
})

test('fallback lesson prioritizes active learning before available lesson', () => {
  const chapters = [{ lessons: [
    { id: 1, status: 'AVAILABLE', stepCount: 4 },
    { id: 2, status: 'DEVELOPING', stepCount: 0 },
    { id: 3, status: 'IN_PROGRESS', stepCount: 5 },
  ] }]
  assert.equal(findAvailableLesson(chapters, 2)?.id, 3)
})

test('completed lesson opens in review mode', () => {
  assert.equal(lessonPath({ id: 8, status: 'COMPLETED' }), '/lessons/8?mode=review&step=1')
  assert.equal(lessonPath({ id: 9, status: 'AVAILABLE' }), '/lessons/9')
})
