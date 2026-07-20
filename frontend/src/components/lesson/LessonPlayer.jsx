import { ArrowLeft, ArrowRight, Check, LoaderCircle } from 'lucide-react'
import { useMemo, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { completeLesson, updateLessonProgress } from '../../api/learningApi'
import LessonStepContent from './LessonStepContent'
import { evaluateStep } from './lessonStepEvaluation'

const chapterPath = '/courses/topik-i/level-1/chapters/1'
const skillLabels = { listening: 'Nghe', speaking: 'Nói tự luyện', reading: 'Đọc', writing: 'Viết', vocabulary: 'Từ vựng', grammar: 'Ngữ pháp', pronunciation: 'Phát âm' }

export default function LessonPlayer({ lesson, onProgressChange, mode = 'learn', initialStep = 0, onReviewStepChange }) {
  const steps = lesson.steps || []
  const reviewMode = mode === 'review'
  const [reviewIndex, setReviewIndex] = useState(() => clamp(initialStep, steps.length))
  const [responses, setResponses] = useState(() => restoreResponses(lesson.progress))
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [retryAction, setRetryAction] = useState(null)
  const operationInFlight = useRef(false)
  const progress = lesson.progress
  const currentIndex = reviewMode ? reviewIndex : clamp(progress?.currentStep || 0, steps.length)
  const currentStep = steps[currentIndex]
  const currentResponse = currentStep ? responses[currentStep.id] || {} : {}
  const evaluation = currentStep ? evaluateStep(currentStep, currentResponse) : { valid: false }
  const summary = useMemo(() => buildSummary(steps, responses, lesson.progress), [steps, responses, lesson.progress])

  if (!steps.length) return <div className="empty-state">Nội dung bài học đang được phát triển.</div>

  const moveReview = (nextIndex) => {
    const value = clamp(nextIndex, steps.length)
    setReviewIndex(value); setError(''); onReviewStepChange?.(value)
  }

  const persist = async ({ nextIndex, step = null, markCompleted = false }) => {
    const totals = buildScore(steps, responses)
    const updated = await updateLessonProgress(lesson.id, {
      currentStep: nextIndex,
      correctAnswers: totals.correct,
      totalQuestions: totals.total,
      lessonStepId: step?.id || null,
      responseJson: step ? JSON.stringify({ ...(responses[step.id] || {}), submitted: markCompleted }) : null,
      stepCompleted: markCompleted,
      stepCorrectAnswers: step ? evaluateStep(step, responses[step.id] || {}).correct : null,
      stepTotalQuestions: step ? evaluateStep(step, responses[step.id] || {}).total : null,
    })
    if (step && markCompleted) {
      setResponses((current) => ({
        ...current,
        [step.id]: { ...(current[step.id] || {}), submitted: true },
      }))
    }
    onProgressChange(updated)
  }

  const runOperation = async (operation, retry) => {
    if (operationInFlight.current) return
    operationInFlight.current = true; setSaving(true); setError(''); setRetryAction(null)
    try { await operation() }
    catch (err) { setError(err.message); setRetryAction(() => retry) }
    finally { operationInFlight.current = false; setSaving(false) }
  }

  const next = () => {
    if (reviewMode) { moveReview(currentIndex + 1); return }
    if (!evaluation.valid) return
    return runOperation(
      () => persist({ nextIndex: Math.min(currentIndex + 1, steps.length - 1), step: currentStep, markCompleted: true }),
      next,
    )
  }

  const back = () => {
    if (currentIndex === 0) return
    if (reviewMode) { moveReview(currentIndex - 1); return }
    return runOperation(() => persist({ nextIndex: currentIndex - 1 }), back)
  }

  const finish = () => {
    if (reviewMode || progress?.status === 'COMPLETED') return
    return runOperation(async () => {
      const totals = buildScore(steps, responses)
      onProgressChange(await completeLesson(lesson.id, { correctAnswers: totals.correct, totalQuestions: totals.total }))
    }, finish)
  }

  const progressPercent = steps.length <= 1 ? 100 : currentIndex * 100 / (steps.length - 1)
  return <div className="mx-auto max-w-5xl space-y-5 pb-24 sm:pb-8">
    <header className="card p-5 sm:p-6"><div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-[.18em] text-brand-600">{lesson.title}</p><h1 className="mt-2 text-2xl font-black text-ink">{currentStep.title}</h1></div><div className="flex flex-wrap gap-2">{reviewMode && <span className="badge bg-violet-50 text-violet-700">Đang xem lại</span>}<span className="badge bg-brand-50 text-brand-700">Bước {currentIndex + 1}/{steps.length}</span></div></div><div className="mt-5 progress-track" aria-label={`Tiến độ bài học ${Math.round(progressPercent)} phần trăm`}><div className="progress-fill" style={{ width: `${progressPercent}%` }} /></div><div className="mt-4 flex gap-1 overflow-x-auto pb-1" aria-label="Các bước bài học">{steps.map((step, index) => <button type="button" disabled={!reviewMode || saving} onClick={() => moveReview(index)} key={step.id} title={reviewMode ? `Xem ${step.title}` : step.title} className={`h-2 min-w-8 flex-1 rounded-full ${index < currentIndex ? 'bg-emerald-400' : index === currentIndex ? 'bg-brand-500' : 'bg-slate-200'} ${reviewMode ? 'cursor-pointer' : 'cursor-default'}`} />)}</div></header>
    <main className="card p-5 sm:p-8" aria-busy={saving}>
      <LessonStepContent step={currentStep} response={currentResponse} onChange={(value) => setResponses((current) => ({ ...current, [currentStep.id]: value }))} summary={summary} />
      {reviewMode && <p className="mt-6 rounded-xl bg-violet-50 p-4 text-sm text-violet-800">Chế độ xem lại không thay đổi kết quả hoặc tiến độ đã hoàn thành.</p>}
      {error && <div role="alert" className="mt-6 rounded-2xl bg-rose-50 p-4 text-sm text-rose-800"><p>{error}</p>{retryAction && <button type="button" disabled={saving} onClick={retryAction} className="mt-2 font-bold underline">Thử lại</button>}</div>}
      {!reviewMode && !evaluation.valid && currentStep.required && <p className="mt-6 text-sm text-amber-700">Hãy hoàn thành hoạt động bắt buộc ở bước này để tiếp tục.</p>}
    </main>
    <nav className="fixed inset-x-0 bottom-16 z-20 border-t border-slate-200 bg-white/95 p-3 backdrop-blur md:static md:border-0 md:bg-transparent md:p-0" aria-label="Điều hướng bài học"><div className="mx-auto flex max-w-5xl items-center justify-between gap-3">
      {currentIndex > 0 ? <button type="button" onClick={back} disabled={saving} className="btn-secondary min-h-12"><ArrowLeft size={18}/>Quay lại</button> : <Link to={chapterPath} className="btn-secondary min-h-12"><ArrowLeft size={18}/>Chương 1</Link>}
      {reviewMode ? currentIndex < steps.length - 1 ? <button type="button" disabled={saving} onClick={next} className="btn-primary min-h-12">Bước tiếp theo<ArrowRight size={18}/></button> : <Link className="btn-primary min-h-12" to={chapterPath}><Check size={18}/>Về Chương 1</Link> : currentStep.type === 'SUMMARY' ? progress?.status === 'COMPLETED' ? <Link className="btn-primary min-h-12" to={chapterPath}>Quay lại Chương 1</Link> : <button type="button" onClick={finish} disabled={saving} className="btn-primary min-h-12">{saving ? <LoaderCircle className="animate-spin" size={18}/> : <Check size={18}/>}Hoàn thành bài học</button> : <button type="button" onClick={next} disabled={!evaluation.valid || saving} className="btn-primary min-h-12">{saving ? <LoaderCircle className="animate-spin" size={18}/> : <>Tiếp tục<ArrowRight size={18}/></>}</button>}
    </div></nav>
  </div>
}

function clamp(index, length) { return Math.min(Math.max(Number(index) || 0, 0), Math.max(length - 1, 0)) }
function restoreResponses(progress) { return (progress?.stepProgresses || []).reduce((result, item) => ({ ...result, [item.lessonStepId]: item.response || {} }), {}) }
function buildScore(steps, responses) { return steps.reduce((total, step) => { const result = evaluateStep(step, responses[step.id] || {}); return { correct: total.correct + result.correct, total: total.total + result.total } }, { correct: 0, total: 0 }) }
function buildSummary(steps, responses, progress) {
  const score = buildScore(steps, responses)
  const quiz = steps.find((step) => step.type === 'QUIZ')
  const quizAnswers = responses[quiz?.id]?.answers || {}
  const quizResults = (quiz?.content?.questions || []).map((question) => {
    const selected = String(quizAnswers[question.id] || '').trim()
    const correct = question.acceptedAnswers ? question.acceptedAnswers.some((answer) => answer.toLowerCase() === selected.toLowerCase()) : selected === question.correctAnswer
    return { id: question.id, prompt: question.prompt, selected, correct, correctAnswer: question.correctAnswer, explanation: question.explanation }
  })
  return {
    correct: score.correct,
    total: score.total,
    quizCorrect: quizResults.filter((item) => item.correct).length,
    quizTotal: quizResults.length,
    completedSteps: progress?.stepProgresses?.filter((item) => item.completed).length || 0,
    totalSteps: steps.length,
    wrongQuestions: quizResults.filter((item) => !item.correct).map((item) => item.prompt),
    quizResults,
    skills: [...new Set(steps.flatMap((step) => (step.skillTags || []).map((tag) => skillLabels[tag.skill] || tag.skill)))],
  }
}
