export function formatSkillScore(score) {
  return score == null ? 'Chưa đánh giá' : `${Math.round(score)}%`
}

export function assessmentLabel(status) {
  if (status === 'LOW_CONFIDENCE') return 'Dữ liệu ban đầu'
  if (status === 'ASSESSED') return 'Đã đánh giá'
  return 'Cần làm bài đánh giá'
}

export function calculateTopikReadiness(skills, miniTest) {
  const listening = skills?.find((item) => item.skill === 'LISTENING')?.score
  const reading = skills?.find((item) => item.skill === 'READING')?.score
  if (listening == null || reading == null || miniTest?.accuracy == null) return null
  return Math.round((listening + reading + miniTest.accuracy) / 3)
}
