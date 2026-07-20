export function formatAdaptivePercent(value, emptyLabel = 'Chưa đánh giá') {
  return value == null ? emptyLabel : `${Math.round(value)}%`
}

export function recommendationLabel(type) {
  if (type === 'PRACTICE_ERROR') return 'Lỗi cần luyện'
  if (type === 'LEARN_SKILL') return 'Củng cố nền tảng'
  return 'Ôn kỹ năng'
}

export function errorReviewProgress(item) {
  const completed = item?.successfulReviewCount || 0
  const required = item?.requiredSuccessfulReviews || 2
  return Math.min(100, completed * 100 / required)
}

export function relatedLessonPath(item) {
  return item?.sourceType === 'LESSON' && item?.sourceId
    ? `/lessons/${item.sourceId}?mode=review&step=1`
    : null
}
