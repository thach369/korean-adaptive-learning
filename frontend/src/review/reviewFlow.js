export function firstUnansweredIndex(items = []) {
  const index = items.findIndex((item) => !item.answered)
  return index === -1 ? items.length : index
}

export function nextUnansweredIndex(items = [], currentIndex = -1) {
  for (let offset = 1; offset <= items.length; offset += 1) {
    const index = currentIndex + offset
    if (index < items.length && !items[index].answered) return index
  }
  return items.length
}

export function markReviewItemAnswered(session, itemId, correct) {
  return {
    ...session,
    correctItems: (session.correctItems || 0) + (correct ? 1 : 0),
    items: (session.items || []).map((item) => item.itemId === itemId
      ? { ...item, answered: true, correct }
      : item),
  }
}
