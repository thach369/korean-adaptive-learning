export function dashboardPrimaryAction(plan, roadmap) {
  const task = plan?.items?.[0]
  if (task) {
    return {
      path: task.actionPath || `/practice/session?source=recommendation&recommendationId=${task.recommendationId}`,
      label: task.actionLabel || 'Bắt đầu nhiệm vụ',
      detail: task.skillNameVi || recommendationTitle(task.type),
    }
  }

  const currentDay = roadmap?.days?.find((day) => day.dayNumber === roadmap?.plan?.currentDay)
  if (roadmap?.plan && roadmap.plan.status !== 'COMPLETED' && currentDay) {
    return {
      path: `/roadmap/days/${currentDay.dayNumber}`,
      label: `Tiếp tục Ngày ${currentDay.dayNumber}`,
      detail: currentDay.title,
    }
  }
  if (roadmap?.plan?.status === 'COMPLETED') {
    return { path: '/profile', label: 'Xem kết quả', detail: 'Bạn đã hoàn thành lộ trình TOPIK I 7 ngày.' }
  }
  return { path: '/roadmap', label: 'Bắt đầu lộ trình', detail: 'Khởi động lộ trình TOPIK I 7 ngày.' }
}

export function recommendationTitle(type) {
  if (type === 'PRACTICE_ERROR') return 'Ôn một lỗi gần đây'
  if (type === 'LEARN_SKILL') return 'Củng cố kỹ năng nền tảng'
  return 'Ôn lại kỹ năng'
}

export function errorTypeLabel(type) {
  const labels = {
    PARTICLE_ERROR: 'Dùng trợ từ',
    VOCABULARY_ERROR: 'Dùng từ vựng',
    GRAMMAR_ERROR: 'Ngữ pháp',
    WORD_ORDER_ERROR: 'Trật tự câu',
    SPELLING_ERROR: 'Chính tả',
    TENSE_ERROR: 'Thì của động từ',
    LISTENING_ERROR: 'Nghe hiểu',
    OTHER: 'Điểm cần chú ý',
  }
  return labels[type] || 'Điểm cần chú ý'
}

export function severityLabel(severity) {
  return { HIGH: 'Cần ưu tiên', MEDIUM: 'Cần ôn', LOW: 'Nhắc lại' }[severity] || 'Cần ôn'
}
