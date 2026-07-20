import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  cancelReview,
  completeReview,
  getCurrentReview,
  skipReviewItem,
  startReview,
  submitReviewAnswer,
} from '../api/reviewApi'
import Loading from '../components/Loading'
import { reviewTypeLabel } from '../ux/learningUx'
import { firstUnansweredIndex, markReviewItemAnswered, nextUnansweredIndex } from '../review/reviewFlow'

const reviewTypes = [
  ['WEAK_SKILL', 'Kỹ năng cần củng cố'],
  ['ERROR_REVIEW', 'Ôn lỗi sai'],
  ['MIXED', 'Kết hợp'],
  ['DAILY_REVIEW', 'Ôn hằng ngày'],
]

export default function SmartReviewPage() {
  const [searchParams] = useSearchParams()
  const recommendationId = searchParams.get('recommendationId')
  const errorEntryId = searchParams.get('errorEntryId')
  const [session, setSession] = useState(null)
  const [index, setIndex] = useState(0)
  const [answer, setAnswer] = useState('')
  const [feedback, setFeedback] = useState(null)
  const [type, setType] = useState('MIXED')
  const [limit, setLimit] = useState(5)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [retryAction, setRetryAction] = useState(null)
  const [startedAt, setStartedAt] = useState(Date.now())

  const applySession = (value) => {
    setSession(value)
    setIndex(firstUnansweredIndex(value?.items || []))
    setAnswer('')
    setFeedback(null)
    setStartedAt(Date.now())
  }

  useEffect(() => {
    let active = true
    const focused = recommendationId || errorEntryId
    const request = focused
      ? startReview(errorEntryId ? 'ERROR_REVIEW' : 'MIXED', 5, { recommendationId, errorEntryId })
      : getCurrentReview()

    request
      .then((value) => { if (active) applySession(value) })
      .catch((err) => {
        if (!active) return
        if (!focused && err.status === 404) setSession(null)
        else setError(err.message)
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [recommendationId, errorEntryId])

  const item = session?.items?.[index]
  const allAnswered = Boolean(session?.items?.length) && session.items.every((entry) => entry.answered)

  const start = async (event) => {
    event.preventDefault()
    setBusy(true); setError(''); setRetryAction(null)
    try { applySession(await startReview(type, limit)) }
    catch (err) { setError(err.message); setRetryAction(() => () => start({ preventDefault() {} })) }
    finally { setBusy(false) }
  }

  const submit = async (event) => {
    event?.preventDefault()
    if (!item || item.answered || !answer.trim()) return
    setBusy(true); setError(''); setRetryAction(null)
    try {
      const result = await submitReviewAnswer(
        session.sessionId,
        item.itemId,
        answer,
        Math.max(1, Math.round((Date.now() - startedAt) / 1000)),
      )
      setFeedback(result)
      setSession((current) => markReviewItemAnswered(current, item.itemId, result.correct))
    } catch (err) {
      setError(err.message)
      setRetryAction(() => () => submit())
    } finally { setBusy(false) }
  }

  const next = () => {
    setIndex(nextUnansweredIndex(session.items, index))
    setAnswer('')
    setFeedback(null)
    setError('')
    setRetryAction(null)
    setStartedAt(Date.now())
  }

  const skip = async () => {
    if (!item || item.answered) return
    setBusy(true); setError(''); setRetryAction(null)
    try { applySession(await skipReviewItem(session.sessionId, item.itemId)) }
    catch (err) { setError(err.message); setRetryAction(() => skip) }
    finally { setBusy(false) }
  }

  const complete = async () => {
    setBusy(true); setError(''); setRetryAction(null)
    try { applySession(await completeReview(session.sessionId)) }
    catch (err) { setError(err.message); setRetryAction(() => complete) }
    finally { setBusy(false) }
  }

  const end = async () => {
    setBusy(true); setError(''); setRetryAction(null)
    try { applySession(await cancelReview(session.sessionId)) }
    catch (err) { setError(err.message); setRetryAction(() => end) }
    finally { setBusy(false) }
  }

  if (loading) return <Loading label="Đang kiểm tra phiên ôn hiện tại..." />
  if (!session || session.status === 'COMPLETED' || session.status === 'CANCELLED') {
    return <StartReview type={type} setType={setType} limit={limit} setLimit={setLimit} start={start} busy={busy} error={error} completed={session} retryAction={retryAction} />
  }

  const answeredCount = session.items.filter((entry) => entry.answered).length
  return <div className="mx-auto max-w-3xl space-y-6">
    <header>
      <div className="flex items-center justify-between gap-4"><div><h1 className="page-title">Smart Review</h1><p className="page-subtitle">{reviewTypeLabel(session.reviewType)} · {answeredCount}/{session.totalItems} câu đã xử lý</p></div><span className="badge">Đúng {session.correctItems || 0}</span></div>
      <div className="mt-4 h-2 overflow-hidden rounded-full bg-slate-200"><div className="h-full bg-brand-500 transition-all" style={{ width: `${session.totalItems ? answeredCount * 100 / session.totalItems : 0}%` }} /></div>
    </header>

    {error && <RetryError message={error} retryAction={retryAction} busy={busy} />}

    {allAnswered || (!item && session.items.length > 0) ? <section className="card p-7 text-center sm:p-9"><h2 className="text-2xl font-black text-ink">Bạn đã xử lý tất cả câu hỏi</h2><p className="mt-2 text-slate-600">Hoàn thành để xem kết quả của phiên ôn này.</p><div className="mt-6 flex flex-wrap justify-center gap-3"><button type="button" className="btn-secondary" onClick={end} disabled={busy}>Kết thúc phiên</button><button type="button" className="btn-primary" onClick={complete} disabled={busy}>{busy ? 'Đang hoàn thành...' : 'Xem kết quả'}</button></div></section>
      : item ? <form className="card p-6 sm:p-8" onSubmit={submit}>
        <div className="mb-5 flex items-center justify-between gap-3"><span className="badge">{item.skillNameVi || 'Kiến thức cần ôn'}</span><span className="text-xs font-bold text-slate-400">Câu {index + 1}/{session.totalItems}</span></div>
        <h2 className="text-xl font-bold leading-8">{item.promptText}</h2>
        <div className="mt-6 space-y-3">{item.options?.length ? item.options.map((option) => <label className={`flex min-h-12 cursor-pointer items-center gap-3 rounded-xl border p-4 transition ${answer === option.content ? 'border-brand-500 bg-brand-50' : 'border-slate-200 hover:border-slate-300'}`} key={option.id}><input type="radio" name="answer" value={option.content} checked={answer === option.content} onChange={(event) => setAnswer(event.target.value)} disabled={Boolean(feedback) || busy} /><span className="grid h-7 w-7 place-items-center rounded-lg bg-white text-sm font-bold">{option.label}</span><span>{option.content}</span></label>) : <input className="field" aria-label="Câu trả lời" placeholder="Nhập câu trả lời" value={answer} onChange={(event) => setAnswer(event.target.value)} disabled={Boolean(feedback) || busy} />}</div>
        {feedback && <div className={`mt-6 rounded-xl border p-4 ${feedback.correct ? 'border-emerald-200 bg-emerald-50 text-emerald-800' : 'border-rose-200 bg-rose-50 text-rose-800'}`}><strong>{feedback.correct ? 'Chính xác!' : `Chưa đúng. Đáp án: ${feedback.correctAnswer}`}</strong><p className="mt-1 text-sm leading-6">{feedback.explanationVi}</p>{feedback.updatedMasteryScore != null && <p className="mt-2 text-xs font-semibold">Mức độ thành thạo mới: {Math.round(feedback.updatedMasteryScore)}%</p>}</div>}
        <div className="mt-6 flex flex-wrap justify-between gap-3"><button type="button" className="btn-secondary" onClick={end} disabled={busy}>Kết thúc phiên</button><div className="flex flex-wrap gap-2">{!feedback && <button type="button" className="btn-secondary" onClick={skip} disabled={busy}>Bỏ qua</button>}{!feedback ? <button className="btn-primary" disabled={busy || !answer.trim()}>{busy ? 'Đang chấm...' : 'Trả lời'}</button> : session.items.every((entry) => entry.answered) ? <button className="btn-primary" type="button" onClick={complete} disabled={busy}>Xem kết quả</button> : <button className="btn-primary" type="button" onClick={next}>Câu tiếp theo</button>}</div></div>
      </form> : <section className="empty-state"><p>Hiện chưa có câu hỏi phù hợp cho phiên ôn này.</p><button className="btn-primary mt-4" onClick={complete} disabled={busy}>Hoàn thành phiên</button></section>}
  </div>
}

function RetryError({ message, retryAction, busy }) {
  return <div role="alert" className="rounded-2xl bg-rose-50 p-4 text-sm text-rose-800"><p>{message}</p>{retryAction && <button type="button" onClick={retryAction} disabled={busy} className="mt-2 font-bold underline">Thử lại</button>}</div>
}

function StartReview({ type, setType, limit, setLimit, start, busy, error, completed, retryAction }) {
  return <div className="mx-auto max-w-3xl space-y-6"><header><h1 className="page-title">Smart Review</h1><p className="page-subtitle">Tạo phiên ôn từ kỹ năng cần củng cố và các lỗi hệ thống đã ghi nhận.</p></header>
    {error && <RetryError message={error} retryAction={retryAction} busy={busy} />}
    {completed?.status === 'COMPLETED' && <div className="rounded-2xl border border-emerald-200 bg-emerald-50 p-5 text-emerald-800"><strong>Phiên ôn đã hoàn thành</strong><p className="mt-1 text-sm">Bạn trả lời đúng {completed.correctItems}/{completed.totalItems} câu.</p></div>}
    {completed?.status === 'CANCELLED' && <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 text-slate-700"><strong>Phiên ôn đã kết thúc</strong><p className="mt-1 text-sm">Bạn có thể bắt đầu một phiên mới bất cứ lúc nào.</p></div>}
    <form className="card p-6 sm:p-8" onSubmit={start}><div className="grid gap-4 sm:grid-cols-2"><div><label className="label" htmlFor="review-type">Kiểu ôn tập</label><select id="review-type" className="field" value={type} onChange={(event) => setType(event.target.value)}>{reviewTypes.map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></div><div><label className="label" htmlFor="review-limit">Số câu</label><input id="review-limit" className="field" type="number" min="1" max="20" value={limit} onChange={(event) => setLimit(event.target.value)} /></div></div><button className="btn-primary mt-6 w-full" disabled={busy}>{busy ? 'Đang tạo phiên...' : 'Bắt đầu ôn'}</button></form>
  </div>
}
