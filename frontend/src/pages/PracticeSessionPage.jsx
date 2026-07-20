import { ArrowLeft, ArrowRight, BookOpenText, CheckCircle2, Clock3, RotateCcw, XCircle } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import {
  cancelReview,
  completeReview,
  skipReviewItem,
  startPractice,
  submitReviewAnswer,
} from '../api/reviewApi'
import AudioButton from '../components/lesson/AudioButton'
import Loading from '../components/Loading'
import { availableQuestionMessage, practiceConfig, practiceResult } from '../practice/practiceSession'
import { firstUnansweredIndex, markReviewItemAnswered, nextUnansweredIndex } from '../review/reviewFlow'

export default function PracticeSessionPage() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const query = searchParams.toString()
  const config = useMemo(() => practiceConfig(new URLSearchParams(query)), [query])
  const [session, setSession] = useState(null)
  const [stage, setStage] = useState('loading')
  const [index, setIndex] = useState(0)
  const [answer, setAnswer] = useState('')
  const [feedback, setFeedback] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [startedAt, setStartedAt] = useState(Date.now())

  const load = async () => {
    setStage('loading'); setError('')
    try {
      const value = await startPractice(config)
      setSession(value)
      setIndex(firstUnansweredIndex(value.items || []))
      setStage('intro')
    } catch (err) { setError(err.message); setStage('error') }
  }

  useEffect(() => { void load() }, [query])

  const item = session?.items?.[index]
  const allAnswered = Boolean(session?.items?.length) && session.items.every((entry) => entry.answered)

  const begin = () => {
    setIndex(firstUnansweredIndex(session.items || []))
    setAnswer(''); setFeedback(null); setStartedAt(Date.now())
    setStage(allAnswered ? 'ready-result' : 'questions')
  }

  const submit = async (event) => {
    event.preventDefault()
    if (!item || item.answered || !answer.trim()) return
    setBusy(true); setError('')
    try {
      const result = await submitReviewAnswer(session.sessionId, item.itemId, answer, Math.max(1, Math.round((Date.now() - startedAt) / 1000)))
      setFeedback(result)
      setSession((current) => markReviewItemAnswered(current, item.itemId, result.correct))
    } catch (err) { setError(err.message) } finally { setBusy(false) }
  }

  const next = () => {
    setIndex(nextUnansweredIndex(session.items, index))
    setAnswer(''); setFeedback(null); setError(''); setStartedAt(Date.now())
  }

  const skip = async () => {
    if (!item || item.answered) return
    setBusy(true); setError('')
    try {
      const value = await skipReviewItem(session.sessionId, item.itemId)
      setSession(value)
      setIndex(firstUnansweredIndex(value.items || []))
      setAnswer(''); setFeedback(null); setStartedAt(Date.now())
      if (value.items?.every((entry) => entry.answered)) setStage('ready-result')
    } catch (err) { setError(err.message) } finally { setBusy(false) }
  }

  const finish = async () => {
    setBusy(true); setError('')
    try { setSession(await completeReview(session.sessionId)); setStage('result') }
    catch (err) { setError(err.message) } finally { setBusy(false) }
  }

  const end = async () => {
    setBusy(true)
    try { await cancelReview(session.sessionId); navigate('/practice') }
    catch (err) { setError(err.message); setBusy(false) }
  }

  if (stage === 'loading') return <Loading label="Đang chuẩn bị phiên luyện tập..."/>
  if (stage === 'error') return <StateCard title="Không thể tạo phiên luyện tập" message={error} actionLabel="Thử lại" onAction={load}/>
  if (stage === 'intro') return <Intro config={config} session={session} begin={begin}/>
  if (stage === 'result') return <Result config={config} session={session} repeat={load}/>
  if (stage === 'ready-result') return <div className="mx-auto max-w-3xl"><StateCard title="Bạn đã xử lý tất cả câu hỏi" message="Hoàn thành phiên để xem kết quả và nội dung cần ôn tiếp." actionLabel={busy ? 'Đang tổng hợp...' : 'Xem kết quả'} onAction={finish} disabled={busy} error={error}/></div>

  return <div className="mx-auto max-w-3xl space-y-5">
    <header><div className="flex items-center justify-between gap-4"><div><p className="eyebrow">{config.title}</p><h1 className="page-title">Câu {index + 1}/{session.totalItems}</h1></div><span className="badge">Đúng {session.correctItems || 0}</span></div><div className="mt-4 progress-track"><div className="progress-fill" style={{ width: `${session.totalItems ? session.items.filter((entry) => entry.answered).length * 100 / session.totalItems : 0}%` }}/></div></header>
    <form className="card p-6 sm:p-8" onSubmit={submit}>
      <div className="mb-5 flex items-center justify-between gap-3"><span className="badge bg-brand-50 text-brand-700">{item.skillNameVi || 'Kiến thức cần ôn'}</span><span className="text-xs font-bold text-slate-400">{item.questionType === 'FILL_BLANK' ? 'Điền đáp án' : 'Chọn đáp án'}</span></div>
      {item.audioRequired ? <div className="space-y-4"><AudioButton text={item.promptText} label="Phát câu nghe"/><p className="font-bold text-ink">Nghe nội dung rồi chọn đáp án phù hợp. Transcript sẽ không hiển thị trước khi trả lời.</p></div> : <h2 className="text-xl font-black leading-8 text-ink">{item.promptText}</h2>}
      <div className="mt-6 space-y-3">{item.options?.length ? item.options.map((option) => <label key={option.id} className={`flex min-h-14 cursor-pointer items-center gap-3 rounded-2xl border-2 p-4 ${answer === option.content ? 'border-brand-500 bg-brand-50' : 'border-slate-200 hover:border-brand-200'}`}><input type="radio" name={`practice-${item.itemId}`} value={option.content} checked={answer === option.content} onChange={() => setAnswer(option.content)} disabled={Boolean(feedback) || busy}/><span className="grid h-8 w-8 place-items-center rounded-xl bg-white text-sm font-black">{option.label}</span><span className="font-semibold">{option.content}</span></label>) : <><label className="sr-only" htmlFor={`practice-answer-${item.itemId}`}>Câu trả lời</label><input id={`practice-answer-${item.itemId}`} className="field" value={answer} onChange={(event) => setAnswer(event.target.value)} disabled={Boolean(feedback) || busy} placeholder={item.audioRequired ? 'Nhập nội dung bạn nghe được' : 'Nhập câu trả lời'}/></>}</div>
      {feedback && <div role="status" className={`mt-6 rounded-2xl p-4 ${feedback.correct ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'}`}><p className="flex items-center gap-2 font-black">{feedback.correct ? <CheckCircle2 size={19}/> : <XCircle size={19}/>} {feedback.correct ? 'Chính xác' : `Đáp án phù hợp: ${feedback.correctAnswer}`}</p>{item.audioRequired && <p lang="ko" className="mt-2 font-semibold">{item.promptText}</p>}<p className="mt-2 text-sm leading-6">{feedback.explanationVi}</p></div>}
      {error && <p role="alert" className="mt-5 rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</p>}
      <div className="mt-6 flex flex-wrap justify-between gap-3"><button type="button" onClick={end} disabled={busy} className="btn-secondary">Kết thúc phiên</button><div className="flex gap-2">{!feedback && <button type="button" onClick={skip} disabled={busy} className="btn-secondary">Bỏ qua</button>}{!feedback ? <button className="btn-primary" disabled={busy || !answer.trim()}>{busy ? 'Đang chấm...' : 'Trả lời'}</button> : session.items.every((entry) => entry.answered) ? <button type="button" onClick={finish} disabled={busy} className="btn-primary">Xem kết quả</button> : <button type="button" onClick={next} className="btn-primary">Câu tiếp theo <ArrowRight size={17}/></button>}</div></div>
    </form>
  </div>
}

function Intro({ config, session, begin }) {
  return <div className="mx-auto max-w-3xl space-y-5"><Link className="inline-flex items-center gap-2 text-sm font-bold text-slate-600" to="/practice"><ArrowLeft size={18}/>Khu vực luyện tập</Link><section className="card overflow-hidden"><div className="bg-gradient-to-br from-brand-700 to-violet-600 p-7 text-white sm:p-10"><p className="text-xs font-bold uppercase tracking-[.2em] text-brand-100">Phiên luyện tập cá nhân hóa</p><h1 className="mt-3 text-3xl font-black">{config.title}{config.skillCode ? ` · ${config.skillCode}` : ''}</h1><p className="mt-3 max-w-xl leading-7 text-white/80">{config.reason}</p></div><div className="p-7 sm:p-10"><div className="grid gap-3 sm:grid-cols-2"><p className="rounded-2xl bg-slate-50 p-4 font-bold"><CheckCircle2 className="mb-2 text-brand-600"/> {availableQuestionMessage(session.totalItems, config.limit)}</p><p className="rounded-2xl bg-slate-50 p-4 font-bold"><Clock3 className="mb-2 text-violet-600"/>Khoảng {Math.max(2, session.totalItems || 1)} phút</p></div>{session.totalItems ? <button type="button" onClick={begin} className="btn-primary mt-6 w-full">Bắt đầu làm bài <ArrowRight size={18}/></button> : <Link className="btn-secondary mt-6 w-full" to="/practice">Chọn hoạt động khác</Link>}</div></section></div>
}

function Result({ config, session, repeat }) {
  const result = practiceResult(session.items)
  return <div className="mx-auto max-w-3xl space-y-6"><section className="card p-7 text-center sm:p-10"><span className="mx-auto grid h-16 w-16 place-items-center rounded-3xl bg-emerald-50 text-emerald-700"><CheckCircle2 size={32}/></span><p className="eyebrow mt-5">Hoàn thành</p><h1 className="mt-2 text-3xl font-black text-ink">{result.correct}/{result.total} câu đúng</h1><p className="mt-2 text-slate-600">Kết quả đã được đồng bộ vào hồ sơ năng lực và lịch ôn của bạn.</p></section><div className="grid gap-4 sm:grid-cols-2"><ResultList title="Kiến thức đã nắm" items={result.mastered} empty="Tiếp tục luyện để xác nhận kiến thức đã nắm." tone="emerald"/><ResultList title="Điểm còn yếu" items={result.weak} empty="Không có điểm yếu nổi bật trong phiên này." tone="amber"/></div><div className="card flex flex-wrap justify-center gap-3 p-5"><Link className="btn-secondary" to="/practice">Hoàn thành</Link><button type="button" className="btn-primary" onClick={repeat}><RotateCcw size={17}/>Luyện thêm</button>{config.lessonId && <Link className="btn-secondary" to={`/lessons/${config.lessonId}?mode=review&step=1`}><BookOpenText size={17}/>Ôn lại bài học</Link>}</div></div>
}

function ResultList({ title, items, empty, tone }) { return <section className="card p-5"><h2 className="section-title">{title}</h2>{items.length ? <ul className="mt-3 space-y-2">{items.map((item) => <li key={item} className={`rounded-xl p-3 text-sm font-bold ${tone === 'emerald' ? 'bg-emerald-50 text-emerald-800' : 'bg-amber-50 text-amber-900'}`}>{item}</li>)}</ul> : <p className="mt-3 text-sm leading-6 text-slate-500">{empty}</p>}</section> }
function StateCard({ title, message, actionLabel, onAction, disabled, error }) { return <section className="card p-8 text-center"><h1 className="text-2xl font-black text-ink">{title}</h1><p className="mt-3 text-slate-600">{message}</p>{error && <p className="mt-3 text-sm text-rose-700">{error}</p>}<div className="mt-6 flex justify-center gap-3"><Link className="btn-secondary" to="/practice">Quay lại</Link><button type="button" disabled={disabled} onClick={onAction} className="btn-primary">{actionLabel}</button></div></section> }
