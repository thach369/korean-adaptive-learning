import assert from 'node:assert/strict'
import test from 'node:test'
import { errorReviewProgress, formatAdaptivePercent, recommendationLabel, relatedLessonPath } from './adaptivePresentation.js'

test('missing adaptive score is not formatted as zero percent', () => {
  assert.equal(formatAdaptivePercent(null), 'Chưa đánh giá')
  assert.equal(formatAdaptivePercent(0), '0%')
})

test('error progress requires two successful reviews', () => {
  assert.equal(errorReviewProgress({ successfulReviewCount: 0, requiredSuccessfulReviews: 2 }), 0)
  assert.equal(errorReviewProgress({ successfulReviewCount: 1, requiredSuccessfulReviews: 2 }), 50)
  assert.equal(errorReviewProgress({ successfulReviewCount: 2, requiredSuccessfulReviews: 2 }), 100)
})

test('recommendation types have learner-friendly labels', () => {
  assert.equal(recommendationLabel('PRACTICE_ERROR'), 'Lỗi cần luyện')
  assert.equal(recommendationLabel('LEARN_SKILL'), 'Củng cố nền tảng')
})

test('lesson error links back to the exact lesson step in review mode', () => {
  assert.equal(relatedLessonPath({ sourceType: 'LESSON', sourceId: 8 }), '/lessons/8?mode=review&step=1')
  assert.equal(relatedLessonPath({ sourceType: 'LESSON', lessonId: 8, lessonStepId: 501 }), '/lessons/8?mode=review&stepId=501')
  assert.equal(relatedLessonPath({ sourceType: 'ROADMAP', sourceId: 8 }), null)
})
