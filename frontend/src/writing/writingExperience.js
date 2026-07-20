export const writingModes = [
  { id: 'DAILY', title: 'Đề bài hôm nay', description: 'Đề xuất dựa trên lỗi và kỹ năng cần củng cố.' },
  { id: 'TOPIC', title: 'Chọn chủ đề', description: 'Luyện một chủ đề quen thuộc ở trình độ TOPIK I.' },
  { id: 'FREE', title: 'Viết tự do', description: 'Tự viết câu hoặc yêu cầu một gợi ý khi cần.' },
]

export function analysisPresentation(status) {
  if (status === 'CORRECT') return { title: 'Câu phù hợp', description: 'Bạn đã dùng cấu trúc nằm trong phạm vi kiểm tra đúng cách.', tone: 'success' }
  if (status === 'ERROR_DETECTED') return { title: 'Có điểm cần sửa', description: 'Xem góp ý rồi tự viết lại để củng cố kiến thức.', tone: 'error' }
  return { title: 'Chưa thể phân tích chắc chắn', description: 'Hệ thống không kết luận câu đúng hay sai và không tạo điểm năng lực.', tone: 'uncertain' }
}

export function writingErrorLabel(type) {
  return {
    PARTICLE_ERROR: 'Cách dùng trợ từ',
    TENSE_ERROR: 'Thì của động từ',
    WORD_ORDER_ERROR: 'Trật tự câu',
    VOCABULARY_ERROR: 'Cách dùng từ',
    GRAMMAR_ERROR: 'Ngữ pháp',
    SPELLING_ERROR: 'Chính tả',
    NO_ERROR: 'Không phát hiện lỗi',
  }[type] || 'Cần kiểm tra thêm'
}

export function relatedPracticePath(result) {
  if (result?.errorEntryId) return `/practice/session?source=error&errorEntryId=${result.errorEntryId}`
  if (result?.skillCode) return `/practice/session?source=skill&skill=${encodeURIComponent(result.skillCode)}`
  return '/practice'
}
