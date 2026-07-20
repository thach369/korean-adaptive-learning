const sourceLabels = {
  'smart-review': ['Ôn tập thông minh', 'Các câu được chọn từ kỹ năng yếu và lỗi cần ôn của bạn.'],
  error: ['Luyện lại lỗi sai', 'Tập trung vào lỗi bạn vừa chọn trong Sổ tay lỗi sai.'],
  recommendation: ['Hoạt động được đề xuất', 'Nội dung này phù hợp với kế hoạch học hôm nay của bạn.'],
  skill: ['Luyện nhanh theo kỹ năng', 'Củng cố một kỹ năng bằng các câu hỏi hiện có.'],
  lesson: ['Ôn kiến thức bài học', 'Luyện lại kiến thức liên quan đến bài học đã chọn.'],
}

export function practiceConfig(searchParams) {
  const source = searchParams.get('source') || 'smart-review'
  const [title, reason] = sourceLabels[source] || sourceLabels['smart-review']
  const limit = Math.min(20, Math.max(1, Number(searchParams.get('limit') || 5)))
  return {
    source,
    title: searchParams.get('title') || title,
    reason: searchParams.get('reason') || reason,
    limit,
    errorEntryId: numberOrNull(searchParams.get('errorEntryId')),
    recommendationId: numberOrNull(searchParams.get('recommendationId')),
    lessonId: numberOrNull(searchParams.get('lessonId')),
    skillCode: searchParams.get('skill') || null,
    topic: searchParams.get('topic') || null,
  }
}

export function availableQuestionMessage(total, requested) {
  if (!total) return 'Hiện chưa có câu hỏi phù hợp.'
  return total < requested
    ? `Hiện có ${total} câu phù hợp, hệ thống không lặp câu để đủ số lượng.`
    : `${total} câu · khoảng ${Math.max(2, total)} phút`
}

export function practiceResult(items) {
  const answered = (items || []).filter((item) => item.answered)
  const correct = answered.filter((item) => item.correct)
  const mastered = uniqueNames(correct)
  const weak = uniqueNames(answered.filter((item) => !item.correct))
  return { total: answered.length, correct: correct.length, mastered, weak }
}

function uniqueNames(items) {
  return [...new Set(items.map((item) => item.skillNameVi || item.skillCode).filter(Boolean))]
}

function numberOrNull(value) {
  const number = Number(value)
  return value && Number.isFinite(number) ? number : null
}
