export function isLessonDeveloping(lesson) {
  return lesson?.status === 'DEVELOPING' || lesson?.stepCount === 0
}

export function findAvailableLesson(chapters, currentLessonId) {
  const lessons = (chapters || []).flatMap((chapter) => chapter.lessons || [])
    .filter((lesson) => String(lesson.id) !== String(currentLessonId) && !isLessonDeveloping(lesson))
  const priority = ['IN_PROGRESS', 'AVAILABLE', 'COMPLETED']
  return priority.map((status) => lessons.find((lesson) => lesson.status === status)).find(Boolean) || null
}

export function lessonPath(lesson) {
  if (!lesson?.id) return null
  return lesson.status === 'COMPLETED'
    ? `/lessons/${lesson.id}?mode=review&step=1`
    : `/lessons/${lesson.id}`
}
