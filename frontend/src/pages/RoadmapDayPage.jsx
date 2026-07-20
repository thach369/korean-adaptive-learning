import { useEffect, useRef, useState } from 'react'
import { ArrowLeft, ArrowRight, CheckCircle2, Clock3, LockKeyhole, Map, XCircle } from 'lucide-react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { completeRoadmapDay, getRoadmapQuestions, getSevenDayRoadmap, startRoadmapDay, submitMiniTest, submitRoadmapAnswer } from '../api/roadmapApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import Modal from '../components/Modal'
import QuestionRenderer from '../components/QuestionRenderer'
import { getRoadmapDayAccess } from '../ux/learningUx'

const minutesSince = (startedAt) => Math.max(1, Math.round((Date.now() - startedAt) / 60000))

export default function RoadmapDayPage() {
  const dayNumber = Number(useParams().dayNumber)
  const navigate = useNavigate()
  const startedAt = useRef(Date.now())
  const [day, setDay] = useState(null); const [questions, setQuestions] = useState([]); const [index, setIndex] = useState(0)
  const [answers, setAnswers] = useState({}); const [feedback, setFeedback] = useState({}); const [loading, setLoading] = useState(true)
  const [error, setError] = useState(''); const [saving, setSaving] = useState(false); const [confirmOpen, setConfirmOpen] = useState(false)
  const [result, setResult] = useState(null); const [secondsLeft, setSecondsLeft] = useState(20 * 60)
  const [access, setAccess] = useState(null)
  const isMiniTest = dayNumber === 7

  useEffect(() => {
    let active = true
    setLoading(true); setError(''); startedAt.current = Date.now()
    getSevenDayRoadmap()
      .then(async overview => {
        const dayAccess = getRoadmapDayAccess(overview, dayNumber)
        if (!active) return
        setAccess(dayAccess)
        if (dayAccess.state !== 'ACCESSIBLE') return
        const loadedDay = await startRoadmapDay(dayNumber)
        const loadedQuestions = await getRoadmapQuestions(dayNumber)
        if (active) { setDay(loadedDay); setQuestions(loadedQuestions) }
      })
      .catch(err => { if (active) setError(err.message) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [dayNumber])

  useEffect(() => {
    if (!isMiniTest || result || loading) return undefined
    const timer = window.setInterval(() => setSecondsLeft(value => Math.max(0, value - 1)), 1000)
    return () => window.clearInterval(timer)
  }, [isMiniTest, result, loading])

  if (loading) return <Loading label={`Đang mở Ngày ${dayNumber}...`}/>
  if (access?.state === 'LOCKED') return <LockedDayState dayNumber={dayNumber} prerequisite={access.prerequisiteDay}/>
  if (access?.state === 'NOT_STARTED') return <RoadmapNotStartedState />
  if (error && !day) return <ErrorMessage message={error}/>
  if (!questions.length) return <div className="empty-state">Ngày này chưa có câu hỏi phù hợp.</div>
  const question = questions[index]
  const currentFeedback = feedback[question.id]
  const unanswered = questions.filter(item => !answers[item.id]).length
  const timerText = `${String(Math.floor(secondsLeft / 60)).padStart(2, '0')}:${String(secondsLeft % 60).padStart(2, '0')}`

  const submitCurrent = async () => {
    if (!answers[question.id]) return
    setSaving(true); setError('')
    try {
      const answerFeedback = await submitRoadmapAnswer(dayNumber, { questionId: question.id, selectedAnswer: answers[question.id] })
      setFeedback(old => ({ ...old, [question.id]: answerFeedback }))
    }
    catch (err) { setError(err.message) } finally { setSaving(false) }
  }
  const nextRegular = async () => {
    if (index < questions.length - 1) return setIndex(value => value + 1)
    setSaving(true); setError('')
    try { await completeRoadmapDay(dayNumber, minutesSince(startedAt.current)); navigate('/roadmap') }
    catch (err) { setError(err.message); setSaving(false) }
  }
  const submitTest = async () => {
    if (unanswered) return
    setSaving(true); setError(''); setConfirmOpen(false)
    try { setResult(await submitMiniTest(questions.map(item => ({ questionId: item.id, selectedAnswer: answers[item.id] })), minutesSince(startedAt.current))) }
    catch (err) { setError(err.message) } finally { setSaving(false) }
  }

  if (result) return <div className="mx-auto max-w-4xl space-y-6"><section className="card overflow-hidden"><div className="bg-gradient-to-br from-brand-700 to-violet-600 p-8 text-center text-white"><p className="text-sm font-bold uppercase tracking-widest text-brand-100">Đã hoàn thành</p><h1 className="mt-2 text-3xl font-black">Mini Test tổng kết lộ trình TOPIK I</h1><p className="mt-6 text-6xl font-black">{result.totalCorrect}/{result.totalQuestions}</p><p className="mt-2 text-lg">Độ chính xác {Math.round(result.accuracy)}%</p></div><div className="grid gap-4 p-6 sm:grid-cols-2 sm:p-8"><div className="rounded-2xl bg-sky-50 p-5"><p className="text-sm font-bold text-sky-700">Nghe hiểu</p><p className="mt-2 text-3xl font-black">{result.listeningCorrect}/{result.listeningTotal}</p></div><div className="rounded-2xl bg-emerald-50 p-5"><p className="text-sm font-bold text-emerald-700">Đọc hiểu</p><p className="mt-2 text-3xl font-black">{result.readingCorrect}/{result.readingTotal}</p></div><div><h2 className="font-black">Làm tốt</h2><p className="mt-2 text-sm text-slate-600">{result.strengths.length ? result.strengths.join(', ') : 'Tiếp tục luyện để xây điểm mạnh.'}</p></div><div><h2 className="font-black">Cần cải thiện</h2><p className="mt-2 text-sm text-slate-600">{result.needsImprovement.length ? result.needsImprovement.join(', ') : 'Bạn đã làm tốt cả hai phần.'}</p></div></div></section><section className="card p-6"><h2 className="section-title">Các câu cần xem lại</h2><div className="mt-4 space-y-3">{result.answers.filter(item => !item.correct).map(item => <div key={item.questionId} className="rounded-2xl bg-rose-50 p-4 text-sm"><p className="font-bold text-rose-700">Đáp án của bạn: {item.selectedAnswer}</p><p className="mt-1 text-emerald-700">Đáp án đúng: {item.correctAnswer}</p><p className="mt-2 text-slate-600">{item.explanation}</p></div>)}{result.answers.every(item => item.correct) && <p className="text-sm text-slate-500">Bạn không có câu sai trong Mini Test này.</p>}</div><div className="mt-6 flex flex-wrap gap-3"><Link className="btn-primary" to="/reviews">Ôn lại câu sai</Link><Link className="btn-secondary" to="/roadmap">Quay lại lộ trình</Link></div></section></div>

  return <div className="mx-auto max-w-5xl space-y-5"><div className="flex items-center justify-between gap-3"><Link to="/roadmap" className="inline-flex min-h-11 items-center gap-2 text-sm font-bold text-slate-600"><ArrowLeft size={18}/>Lộ trình</Link>{isMiniTest && <span className={`inline-flex items-center gap-2 rounded-2xl px-4 py-2 font-black ${secondsLeft < 300 ? 'bg-rose-50 text-rose-700' : 'bg-white text-ink'}`}><Clock3 size={18}/>{timerText}</span>}</div>
    <section className="card p-5 sm:p-8"><div className="mb-6"><div className="flex flex-wrap items-center justify-between gap-2"><p className="eyebrow">Ngày {dayNumber} · Câu {index + 1}/{questions.length}</p><span className="badge">{question.skill}</span></div><div className="mt-3 h-2 overflow-hidden rounded-full bg-slate-100"><div className="h-full rounded-full bg-brand-500" style={{ width: `${((index + 1) / questions.length) * 100}%` }}/></div><h1 className="mt-6 text-2xl font-black leading-tight text-ink">{question.question}</h1></div>
      <QuestionRenderer question={question} value={answers[question.id] || ''} onChange={value => setAnswers(old => ({ ...old, [question.id]: value }))} disabled={Boolean(currentFeedback)}/>
      {currentFeedback && <div role="status" className={`mt-5 rounded-2xl p-4 ${currentFeedback.correct ? 'bg-emerald-50' : 'bg-rose-50'}`}><p className={`flex items-center gap-2 font-black ${currentFeedback.correct ? 'text-emerald-700' : 'text-rose-700'}`}>{currentFeedback.correct ? <CheckCircle2/> : <XCircle/>}{currentFeedback.correct ? 'Chính xác!' : `Đáp án đúng: ${currentFeedback.correctAnswer}`}</p><p className="mt-2 text-sm leading-6 text-slate-600">{currentFeedback.explanation}</p></div>}
      {error && <p role="alert" className="mt-4 rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</p>}
      <div className="mt-6 flex flex-wrap justify-end gap-3">{isMiniTest ? <><button type="button" disabled={index === 0} onClick={() => setIndex(value => value - 1)} className="btn-secondary">Câu trước</button>{index < questions.length - 1 ? <button onClick={() => setIndex(value => value + 1)} className="btn-primary">Câu tiếp <ArrowRight size={18}/></button> : <button onClick={() => setConfirmOpen(true)} className="btn-primary">Nộp Mini Test</button>}</> : !currentFeedback ? <button onClick={submitCurrent} disabled={!answers[question.id] || saving} className="btn-primary">{saving ? 'Đang kiểm tra...' : 'Kiểm tra đáp án'}</button> : <button onClick={nextRegular} disabled={saving} className="btn-primary">{index === questions.length - 1 ? 'Hoàn thành ngày' : 'Câu tiếp theo'} <ArrowRight size={18}/></button>}</div>
    </section>
    {isMiniTest && <nav aria-label="Danh sách câu hỏi Mini Test" className="card flex flex-wrap gap-2 p-4">{questions.map((item, questionIndex) => <button key={item.id} onClick={() => setIndex(questionIndex)} aria-label={`Đi đến câu ${questionIndex + 1}${answers[item.id] ? ', đã trả lời' : ', chưa trả lời'}`} className={`grid h-11 w-11 place-items-center rounded-xl font-black ${questionIndex === index ? 'bg-brand-600 text-white' : answers[item.id] ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-500'}`}>{questionIndex + 1}</button>)}</nav>}
    <Modal open={confirmOpen} onClose={() => setConfirmOpen(false)} title="Xác nhận nộp Mini Test"><p className="text-slate-600">{unanswered ? `Bạn còn ${unanswered} câu chưa trả lời. Hãy hoàn thành trước khi nộp.` : 'Sau khi nộp, hệ thống mới hiển thị kết quả và lời giải.'}</p><div className="mt-6 flex flex-wrap justify-end gap-3"><button onClick={() => setConfirmOpen(false)} className="btn-secondary">{unanswered ? 'Quay lại làm tiếp' : 'Kiểm tra lại'}</button><button onClick={submitTest} disabled={unanswered > 0 || saving} className="btn-primary">Nộp bài</button></div></Modal>
  </div>
}

function LockedDayState({ dayNumber, prerequisite }) {
  const prerequisitePath = prerequisite ? `/roadmap/days/${prerequisite.dayNumber}` : '/roadmap'
  return <div className="mx-auto max-w-3xl">
    <section className="card overflow-hidden text-center">
      <div className="bg-gradient-to-br from-slate-800 to-brand-900 px-6 py-9 text-white sm:px-10">
        <span className="mx-auto grid h-16 w-16 place-items-center rounded-3xl bg-white/10"><LockKeyhole size={30}/></span>
        <p className="mt-5 text-xs font-bold uppercase tracking-[.2em] text-brand-100">Nội dung đang khóa</p>
        <h1 className="mt-2 text-3xl font-black">Ngày {dayNumber} chưa được mở</h1>
      </div>
      <div className="p-6 sm:p-9">
        <p className="text-slate-600">Hãy hoàn thành nhiệm vụ trước để tiếp tục đúng thứ tự của kế hoạch.</p>
        {prerequisite && <div className="mx-auto mt-5 max-w-xl rounded-2xl bg-brand-50 p-5 text-left"><p className="text-xs font-bold uppercase tracking-widest text-brand-600">Cần hoàn thành</p><p className="mt-2 font-black text-ink">Ngày {prerequisite.dayNumber} — {prerequisite.title}</p></div>}
        <div className="mt-7 flex flex-col justify-center gap-3 sm:flex-row"><Link className="btn-primary justify-center" to={prerequisitePath}>Tiếp tục Ngày {prerequisite?.dayNumber || 'trước'} <ArrowRight size={18}/></Link><Link className="btn-secondary justify-center" to="/roadmap"><Map size={18}/>Quay lại lộ trình</Link></div>
      </div>
    </section>
  </div>
}

function RoadmapNotStartedState() {
  return <div className="mx-auto max-w-3xl"><section className="card p-7 text-center sm:p-10"><Map className="mx-auto text-brand-600" size={38}/><h1 className="mt-5 text-2xl font-black text-ink">Bạn chưa bắt đầu lộ trình</h1><p className="mt-2 text-slate-600">Bắt đầu kế hoạch TOPIK I trong 7 ngày trước khi mở nội dung từng ngày.</p><Link className="btn-primary mt-6 justify-center" to="/roadmap">Bắt đầu lộ trình <ArrowRight size={18}/></Link></section></div>
}
