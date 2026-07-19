export function evaluateStep(step, response = {}) {
  const content = step.content || {}
  if (step.type === 'INTRO' || step.type === 'VOCABULARY' || step.type === 'SUMMARY') return { valid: true, correct: 0, total: 0 }
  if (step.type === 'GRAMMAR') {
    const answered = Boolean(response.answer)
    return { valid: answered, correct: answered && response.answer === content.quickCheck?.correctAnswer ? 1 : 0, total: answered ? 1 : 0 }
  }
  if (step.type === 'LISTENING' || step.type === 'READING' || step.type === 'QUIZ') {
    const questions = content.questions || []
    const answers = response.answers || {}
    const answered = questions.filter((question) => String(answers[question.id] || '').trim()).length
    const correct = questions.filter((question) => {
      const selected = String(answers[question.id] || '').trim()
      if (question.acceptedAnswers) return question.acceptedAnswers.some((answer) => answer.toLowerCase() === selected.toLowerCase())
      return selected === question.correctAnswer
    }).length
    return { valid: questions.length > 0 && answered === questions.length, correct, total: answered }
  }
  if (step.type === 'SPEAKING_PRACTICE') return { valid: response.practiceCompleted === true, correct: 0, total: 0 }
  if (step.type === 'WRITING') {
    const text = String(response.text || '').trim()
    const longEnough = text.length >= (content.minimumLength || 1)
    const hasRequired = (content.requiredTokens || []).every((token) => text.includes(token))
    const hasEnding = !(content.endingTokens || []).length || content.endingTokens.some((token) => text.includes(token))
    return { valid: longEnough && hasRequired && hasEnding, correct: 0, total: text ? 1 : 0 }
  }
  return { valid: !step.required, correct: 0, total: 0 }
}
