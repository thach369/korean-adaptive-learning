import { useEffect, useMemo, useState } from 'react'
import { completeReview, getCurrentReview, startReview, submitReviewAnswer } from '../api/reviewApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import { useSearchParams } from 'react-router-dom'
import { reviewTypeLabel } from '../ux/learningUx'

const reviewTypes = [['WEAK_SKILL', 'Kỹ năng yếu'], ['ERROR_REVIEW', 'Ôn lỗi sai'], ['MIXED', 'Kết hợp'], ['DAILY_REVIEW', 'Ôn hằng ngày']]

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
  const startedAt = useMemo(() => Date.now(), [session?.sessionId, index])

  useEffect(() => {
    let active = true
    getCurrentReview()
      .then((value) => { if (active) setSession(value) })
      .catch(async (err) => {
        if (!active) return
        if (err.status !== 404) { setError(err.message); return }
        if (recommendationId || errorEntryId) {
          try {
            const focused = await startReview(
              errorEntryId ? 'ERROR_REVIEW' : 'MIXED',
              5,
              { recommendationId, errorEntryId },
            )
            if (active) setSession(focused)
          } catch (startError) { if (active) setError(startError.message) }
        }
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [recommendationId, errorEntryId])
  const item = session?.items?.[index]

  const start = async (event) => { event.preventDefault(); setBusy(true); setError(''); try { setSession(await startReview(type, limit)); setIndex(0); setFeedback(null) } catch (err) { setError(err.message) } finally { setBusy(false) } }
  const submit = async (event) => { event.preventDefault(); setBusy(true); setError(''); try { setFeedback(await submitReviewAnswer(session.sessionId, item.itemId, answer, Math.round((Date.now() - startedAt) / 1000))) } catch (err) { setError(err.message) } finally { setBusy(false) } }
  const next = () => { setIndex((value) => value + 1); setAnswer(''); setFeedback(null) }
  const complete = async () => { setBusy(true); setError(''); try { setSession(await completeReview(session.sessionId)); setFeedback(null) } catch (err) { setError(err.message) } finally { setBusy(false) } }

  if (loading) return <Loading label="Đang kiểm tra phiên ôn hiện tại..." />
  if (!session || session.status === 'COMPLETED' || session.status === 'CANCELLED') return <StartReview type={type} setType={setType} limit={limit} setLimit={setLimit} start={start} busy={busy} error={error} completed={session} />

  const isLast = index >= session.items.length - 1
  return <div className="mx-auto max-w-3xl space-y-6">
    <header><div className="flex items-center justify-between gap-4"><div><h1 className="page-title">Smart Review</h1><p className="page-subtitle">{reviewTypeLabel(session.reviewType)} · Câu {index + 1}/{session.totalItems}</p></div><span className="badge">Đúng {session.correctItems || 0}</span></div><div className="mt-4 h-2 overflow-hidden rounded-full bg-slate-200"><div className="h-full bg-brand-500 transition-all" style={{ width: `${((index + (feedback ? 1 : 0)) / session.totalItems) * 100}%` }} /></div></header>
    <ErrorMessage message={error} />
    {item ? <form className="card p-6 sm:p-8" onSubmit={submit}>
      <div className="mb-5 flex items-center justify-between gap-3"><span className="badge">{item.skillNameVi || item.skillCode}</span>{item.answered && <span className="badge">Đã trả lời</span>}</div>
      <h2 className="text-xl font-bold leading-8">{item.promptText}</h2>
      <div className="mt-6 space-y-3">{item.options?.length ? item.options.map((option) => <label className={`flex cursor-pointer items-center gap-3 rounded-xl border p-4 transition ${answer === option.content ? 'border-brand-500 bg-brand-50' : 'border-slate-200 hover:border-slate-300'}`} key={option.id}><input type="radio" name="answer" value={option.content} checked={answer === option.content} onChange={(e) => setAnswer(e.target.value)} disabled={!!feedback} /><span className="grid h-7 w-7 place-items-center rounded-lg bg-white text-sm font-bold">{option.label}</span><span>{option.content}</span></label>) : <input className="field" aria-label="Câu trả lời" placeholder="Nhập câu trả lời" value={answer} onChange={(e) => setAnswer(e.target.value)} disabled={!!feedback} />}</div>
      {feedback && <div className={`mt-6 rounded-xl border p-4 ${feedback.correct ? 'border-emerald-200 bg-emerald-50 text-emerald-800' : 'border-rose-200 bg-rose-50 text-rose-800'}`}><strong>{feedback.correct ? 'Chính xác!' : `Chưa đúng. Đáp án: ${feedback.correctAnswer}`}</strong><p className="mt-1 text-sm leading-6">{feedback.explanationVi}</p>{feedback.updatedMasteryScore != null && <p className="mt-2 text-xs font-semibold">Mức độ thành thạo mới: {Math.round(feedback.updatedMasteryScore)}%</p>}</div>}
      <div className="mt-6 flex justify-end">{!feedback ? <button className="btn-primary" disabled={busy || !answer.trim()}>{busy ? 'Đang chấm...' : 'Trả lời'}</button> : isLast ? <button className="btn-primary" type="button" onClick={complete} disabled={busy}>Hoàn thành phiên ôn</button> : <button className="btn-primary" type="button" onClick={next}>Câu tiếp theo</button>}</div>
    </form> : <div className="empty-state"><p>Phiên ôn không có câu hỏi khả dụng.</p><button className="btn-primary mt-4" onClick={complete} disabled={busy}>Kết thúc phiên</button></div>}
  </div>
}

function StartReview({ type, setType, limit, setLimit, start, busy, error, completed }) {
  return <div className="mx-auto max-w-3xl space-y-6"><header><h1 className="page-title">Smart Review</h1><p className="page-subtitle">Tạo phiên ôn từ kỹ năng yếu và các lỗi hệ thống đã ghi nhận.</p></header><ErrorMessage message={error} />
    {completed?.status === 'COMPLETED' && <div className="rounded-2xl border border-emerald-200 bg-emerald-50 p-5 text-emerald-800"><strong>Phiên ôn đã hoàn thành</strong><p className="mt-1 text-sm">Bạn trả lời đúng {completed.correctItems}/{completed.totalItems} câu.</p></div>}
    <form className="card p-6 sm:p-8" onSubmit={start}><div className="grid gap-4 sm:grid-cols-2"><div><label className="label" htmlFor="review-type">Kiểu ôn tập</label><select id="review-type" className="field" value={type} onChange={(e) => setType(e.target.value)}>{reviewTypes.map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></div><div><label className="label" htmlFor="review-limit">Số câu</label><input id="review-limit" className="field" type="number" min="1" max="20" value={limit} onChange={(e) => setLimit(e.target.value)} /></div></div><button className="btn-primary mt-6 w-full" disabled={busy}>{busy ? 'Đang tạo phiên...' : 'Bắt đầu ôn'}</button></form>
  </div>
}
