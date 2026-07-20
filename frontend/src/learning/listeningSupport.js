export function transcriptState({ hasAudio, submitted = false, hintUsed = false }) {
  if (!hasAudio) return 'NOT_APPLICABLE'
  if (submitted) return 'AFTER_ANSWER'
  if (hintUsed) return 'HINT_USED'
  return 'HIDDEN'
}
