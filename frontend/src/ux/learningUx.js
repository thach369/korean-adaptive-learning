export function getRoadmapDayAccess(overview, dayNumber) {
  const targetDay = overview?.days?.find((day) => day.dayNumber === dayNumber)

  if (!overview?.plan) {
    return { state: 'NOT_STARTED', targetDay, prerequisiteDay: null }
  }

  if (targetDay?.status === 'LOCKED_PREREQUISITE') {
    const prerequisiteDay = overview.days.find((day) => day.dayNumber === dayNumber - 1) || null
    return { state: 'LOCKED', targetDay, prerequisiteDay }
  }

  return { state: 'ACCESSIBLE', targetDay, prerequisiteDay: null }
}

export function getChapterPresentation(chapter) {
  const lessonCount = chapter?.lessons?.length || 0

  if (lessonCount === 0) {
    return {
      state: 'DEVELOPING',
      label: 'Đang phát triển',
      actionLabel: 'Sắp ra mắt',
      lessonCount: null,
    }
  }

  if (chapter.accessType === 'PREMIUM') {
    return {
      state: 'PREMIUM',
      label: 'Premium',
      actionLabel: 'Xem thông tin',
      lessonCount,
    }
  }

  return {
    state: 'AVAILABLE',
    label: 'Miễn phí',
    actionLabel: 'Mở chương',
    lessonCount,
  }
}

export const reviewTypeLabel = (type) => ({
  WEAK_SKILL: 'Kỹ năng cần củng cố',
  ERROR_REVIEW: 'Ôn lỗi sai',
  MIXED: 'Ôn tập kết hợp',
  DAILY_REVIEW: 'Ôn tập hằng ngày',
}[type] || 'Ôn tập thông minh')
