export function formatSkillScore(score) {
  return score == null ? 'Chưa đánh giá' : `${Math.round(score)}%`
}

export function assessmentLabel(status, label) {
  if (label) return label
  if (status === 'INITIAL_DATA') return 'Dữ liệu ban đầu'
  if (status === 'SUFFICIENT_DATA') return 'Đủ dữ liệu đánh giá'
  if (status === 'LOW_CONFIDENCE') return 'Dữ liệu ban đầu'
  if (status === 'ASSESSED') return 'Đủ dữ liệu'
  return 'Chưa đánh giá'
}

export function assessedSkillCount(skills) {
  return (skills || []).filter((item) => item.score != null).length
}

export function calculateTopikReadiness(skills, miniTest) {
  return buildTopikReadiness(skills, miniTest)?.score ?? null
}

export function buildTopikReadiness(skills, miniTest) {
  const listening = skills?.find((item) => item.skill === 'LISTENING')
  const reading = skills?.find((item) => item.skill === 'READING')
  if (listening?.score == null || reading?.score == null || miniTest?.accuracy == null) return null

  const listeningTest = sectionAccuracy(miniTest.listeningCorrect, miniTest.listeningTotal, miniTest.accuracy)
  const readingTest = sectionAccuracy(miniTest.readingCorrect, miniTest.readingTotal, miniTest.accuracy)
  const listeningScore = Math.round((listening.score + listeningTest) / 2)
  const readingScore = Math.round((reading.score + readingTest) / 2)
  const score = Math.round((listeningScore + readingScore) / 2)
  const evidenceCount = (listening.evidenceCount || 0) + (reading.evidenceCount || 0) + (miniTest.totalQuestions || 0)

  return {
    score,
    listeningScore,
    readingScore,
    stability: evidenceCount >= 12 ? 'Đủ dữ liệu' : evidenceCount >= 5 ? 'Dữ liệu ban đầu' : 'Chưa ổn định',
    improvement: listeningScore <= readingScore ? 'Nghe' : 'Đọc',
  }
}

function sectionAccuracy(correct, total, fallback) {
  return total > 0 ? (correct * 100) / total : fallback
}
