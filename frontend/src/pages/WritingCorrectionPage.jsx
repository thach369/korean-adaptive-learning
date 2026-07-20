import { useEffect, useState } from 'react'
import { AlertCircle, ArrowLeft, ArrowRight, CheckCircle2, HelpCircle, Lightbulb, NotebookPen, PenLine, RotateCcw, Sparkles, Tags } from 'lucide-react'
import { Link } from 'react-router-dom'
import { correctWriting, getSuggestedWritingPrompt, getWritingPrompts, getWritingSubmissions } from '../api/writingApi'
import ErrorMessage from '../components/ErrorMessage'
import { analysisPresentation, relatedPracticePath, writingErrorLabel, writingModes } from '../writing/writingExperience'

const modeIcons = { DAILY: Sparkles, TOPIC: Tags, FREE: PenLine }

export default function WritingCorrectionPage() {
  const [stage, setStage] = useState('choose')
  const [mode, setMode] = useState(null)
  const [prompts, setPrompts] = useState([])
  const [prompt, setPrompt] = useState(null)
  const [text, setText] = useState('')
  const [rewriteText, setRewriteText] = useState('')
  const [result, setResult] = useState(null)
  const [history, setHistory] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const loadHistory = () => getWritingSubmissions().then(setHistory)

  useEffect(() => {
    let active = true
    Promise.all([getWritingPrompts(), getWritingSubmissions()])
      .then(([promptItems, submissionItems]) => {
        if (active) { setPrompts(promptItems); setHistory(submissionItems) }
      })
      .catch((err) => { if (active) setError(err.message) })
    return () => { active = false }
  }, [])

  const chooseMode = async (selectedMode) => {
    setMode(selectedMode); setError(''); setResult(null); setText('')
    if (selectedMode === 'TOPIC') { setStage('topic'); return }
    if (selectedMode === 'FREE') { setPrompt(null); setStage('write'); return }
    await loadSuggestedPrompt()
  }

  const loadSuggestedPrompt = async (topic) => {
    setLoading(true); setError('')
    try { setPrompt(await getSuggestedWritingPrompt(topic)); setStage('write') }
    catch (err) { setError(err.message) }
    finally { setLoading(false) }
  }

  const selectTopic = (topic) => {
    const selected = prompts.find((item) => item.topic === topic)
    if (selected) { setPrompt(selected); setStage('write') }
    else void loadSuggestedPrompt(topic)
  }

  const analyze = async (value, rewritten) => {
    setLoading(true); setError('')
    try {
      const data = await correctWriting(value)
      setResult({ ...data, rewritten })
      setStage('result')
      void loadHistory().catch(() => {})
    } catch (err) { setError(err.message) }
    finally { setLoading(false) }
  }

  const submit = (event) => { event.preventDefault(); void analyze(text, false) }
  const submitRewrite = (event) => { event.preventDefault(); void analyze(rewriteText, true) }

  const reset = () => {
    setStage('choose'); setMode(null); setPrompt(null); setText(''); setRewriteText(''); setResult(null); setError('')
  }

  return <div className="space-y-7">
    <header><p className="eyebrow">Trợ lý sửa câu · Chức năng thử nghiệm</p><h1 className="page-title">Luyện viết tiếng Hàn</h1><p className="page-subtitle">Chọn một cách luyện, nhận góp ý bằng tiếng Việt và tự viết lại để ghi nhớ.</p></header>
    <ErrorMessage message={error}/>

    {stage === 'choose' && <ModeSelection onChoose={chooseMode} loading={loading}/>}
    {stage === 'topic' && <TopicSelection prompts={prompts} onSelect={selectTopic} onBack={() => setStage('choose')}/>}
    {stage === 'write' && <WritingEditor mode={mode} prompt={prompt} text={text} setText={setText} submit={submit} loading={loading} onBack={() => setStage(mode === 'TOPIC' ? 'topic' : 'choose')} onSuggest={() => loadSuggestedPrompt()}/>}
    {stage === 'rewrite' && <RewriteEditor prompt={prompt} value={rewriteText} setValue={setRewriteText} submit={submitRewrite} loading={loading} onBack={() => setStage('result')}/>}
    {stage === 'result' && result && <WritingResult result={result} prompt={prompt} onRewrite={() => { setRewriteText(result.originalText); setStage('rewrite'); setError('') }} onEdit={() => { setText(result.originalText); setStage('write'); setError('') }} onAnother={() => { setText(''); setResult(null); setStage('write') }} onComplete={reset}/>}

    <History items={history}/>
  </div>
}

function ModeSelection({ onChoose, loading }) {
  return <section><h2 className="section-title">Bạn muốn luyện theo cách nào?</h2><div className="mt-4 grid gap-4 md:grid-cols-3">{writingModes.map((item) => {
    const Icon = modeIcons[item.id]
    return <button key={item.id} type="button" disabled={loading} onClick={() => onChoose(item.id)} className="card-interactive min-h-48 p-5 text-left focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-500">
      <span className="grid h-12 w-12 place-items-center rounded-2xl bg-brand-50 text-brand-700"><Icon size={23}/></span>
      <span className="mt-5 block text-lg font-black text-ink">{item.title}</span><span className="mt-2 block text-sm leading-6 text-slate-600">{item.description}</span><span className="mt-4 inline-flex items-center gap-1 font-bold text-brand-700">Chọn <ArrowRight size={16}/></span>
    </button>
  })}</div></section>
}

function TopicSelection({ prompts, onSelect, onBack }) {
  return <section className="space-y-5"><button type="button" className="inline-flex min-h-11 items-center gap-2 font-bold text-slate-600" onClick={onBack}><ArrowLeft size={18}/>Chọn cách luyện khác</button><div><h2 className="section-title">Chọn chủ đề gần gũi</h2><p className="mt-1 text-sm text-slate-500">Mỗi đề chỉ cung cấp từ gợi ý, không đưa sẵn câu trả lời.</p></div><div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">{prompts.map((item) => <button type="button" onClick={() => onSelect(item.topic)} key={item.id} className="card-interactive min-h-28 p-4 text-left"><span className="font-black text-ink">{item.topicLabel}</span><span className="mt-2 block text-sm leading-6 text-slate-500">{item.prompt}</span></button>)}</div></section>
}

function WritingEditor({ mode, prompt, text, setText, submit, loading, onBack, onSuggest }) {
  return <div className="mx-auto max-w-4xl space-y-5"><button type="button" className="inline-flex min-h-11 items-center gap-2 font-bold text-slate-600" onClick={onBack}><ArrowLeft size={18}/>Quay lại</button>{prompt ? <PromptCard prompt={prompt}/> : <section className="rounded-2xl border border-dashed border-brand-200 bg-brand-50/60 p-5"><h2 className="font-black text-brand-900">Viết tự do</h2><p className="mt-1 text-sm text-brand-800">Bạn có thể viết bất kỳ câu tiếng Hàn nào trong phạm vi đang học.</p><button type="button" disabled={loading} onClick={onSuggest} className="btn-secondary mt-4"><Lightbulb size={17}/>Gợi ý cho tôi một đề</button></section>}<form className="card p-5 sm:p-7" onSubmit={submit}><label className="label" htmlFor="writing-text">Câu của bạn</label><textarea id="writing-text" className="field min-h-44 resize-y" required value={text} onChange={(event) => setText(event.target.value)} placeholder={mode === 'FREE' ? 'Viết một câu tiếng Hàn...' : 'Viết câu trả lời cho đề bài...'}/><p className="mt-2 text-xs leading-5 text-slate-500">Trợ lý hiện kiểm tra chắc chắn một số cấu trúc MVP; câu ngoài phạm vi sẽ được báo “Chưa thể phân tích”.</p><button className="btn-primary mt-5 w-full sm:w-auto" disabled={loading || !text.trim()}>{loading ? 'Đang kiểm tra...' : 'Nhận góp ý'}</button></form></div>
}

function PromptCard({ prompt }) {
  return <section className="rounded-3xl bg-gradient-to-br from-brand-700 to-violet-600 p-6 text-white shadow-lift sm:p-8"><p className="text-xs font-bold uppercase tracking-[.18em] text-brand-100">{prompt.topicLabel} · TOPIK I</p><h2 className="mt-3 text-2xl font-black leading-9">{prompt.prompt}</h2><div className="mt-5 flex flex-wrap gap-2">{prompt.suggestedWords.map((word) => <span key={word} lang="ko" className="rounded-xl bg-white/15 px-3 py-2 text-sm font-bold">{word}</span>)}</div><p className="mt-3 text-xs text-white/70">Từ gợi ý không phải câu trả lời hoàn chỉnh.</p></section>
}

function RewriteEditor({ prompt, value, setValue, submit, loading, onBack }) {
  return <div className="mx-auto max-w-3xl space-y-5"><button type="button" className="inline-flex min-h-11 items-center gap-2 font-bold text-slate-600" onClick={onBack}><ArrowLeft size={18}/>Quay lại góp ý</button><section className="card p-6 sm:p-8"><span className="grid h-12 w-12 place-items-center rounded-2xl bg-amber-50 text-amber-700"><RotateCcw size={23}/></span><h2 className="mt-4 text-2xl font-black text-ink">Tự viết lại câu</h2><p className="mt-2 leading-7 text-slate-600">Đáp án đề xuất đã được ẩn. Hãy sửa lại bằng trí nhớ của bạn.</p>{prompt && <p className="mt-3 rounded-xl bg-slate-50 p-3 text-sm text-slate-600">Đề bài: {prompt.prompt}</p>}<form className="mt-5" onSubmit={submit}><label className="label" htmlFor="rewrite-text">Câu viết lại</label><textarea id="rewrite-text" className="field min-h-36 resize-y" required value={value} onChange={(event) => setValue(event.target.value)} placeholder="Tự sửa lại câu..."/><button className="btn-primary mt-5" disabled={loading || !value.trim()}>{loading ? 'Đang kiểm tra lại...' : 'Kiểm tra câu viết lại'}</button></form></section></div>
}

function WritingResult({ result, prompt, onRewrite, onEdit, onAnother, onComplete }) {
  const presentation = analysisPresentation(result.analysisStatus)
  const tone = { success: 'bg-emerald-50 text-emerald-700', error: 'bg-rose-50 text-rose-700', uncertain: 'bg-amber-50 text-amber-800' }[presentation.tone]
  const Icon = result.analysisStatus === 'CORRECT' ? CheckCircle2 : result.analysisStatus === 'ERROR_DETECTED' ? AlertCircle : HelpCircle
  return <div className="mx-auto max-w-4xl space-y-5"><section className="card p-6 sm:p-8"><div className={`inline-flex items-center gap-2 rounded-2xl px-4 py-2 font-black ${tone}`}><Icon size={19}/>{presentation.title}</div><h2 className="mt-5 text-2xl font-black text-ink">{result.rewritten && result.analysisStatus === 'CORRECT' ? 'Bạn đã tự sửa đúng câu' : presentation.description}</h2><ResultLine label="Câu của bạn" value={result.originalText}/>{result.analysisStatus === 'ERROR_DETECTED' && <ResultLine label="Câu đề xuất" value={result.correctedText} tone="text-emerald-700"/>}<div className="mt-4 rounded-2xl bg-brand-50 p-4 text-sm leading-7 text-brand-900"><strong>Điểm cần chú ý:</strong> {result.explanationVi}</div>{result.analysisStatus === 'ERROR_DETECTED' && <p className="mt-3 text-sm font-bold text-rose-700">{writingErrorLabel(result.errorType)}</p>}</section><div className="card flex flex-wrap gap-3 p-5">{result.analysisStatus === 'ERROR_DETECTED' && <button type="button" className="btn-primary" onClick={onRewrite}><RotateCcw size={17}/>Viết lại câu</button>}{result.analysisStatus === 'UNABLE_TO_ANALYZE' && <button type="button" className="btn-primary" onClick={onEdit}>Sửa thành câu ngắn hơn</button>}<button type="button" className="btn-secondary" onClick={onAnother}>Viết câu khác</button><button type="button" className="btn-secondary" onClick={onComplete}>Hoàn thành</button>{result.analysisStatus !== 'UNABLE_TO_ANALYZE' && <Link className="btn-secondary" to={relatedPracticePath(result)}>Luyện 5 câu liên quan</Link>}{result.errorEntryId && <Link className="btn-secondary" to="/errors"><NotebookPen size={17}/>Xem trong Sổ tay</Link>}</div>{prompt && <p className="text-center text-xs text-slate-400">Đề đã luyện: {prompt.topicLabel}</p>}</div>
}

function ResultLine({ label, value, tone = 'text-ink' }) {
  return <div className="mt-5"><p className="text-xs font-bold uppercase tracking-wide text-slate-400">{label}</p><p lang="ko" className={`mt-1 rounded-xl bg-slate-50 p-3 text-lg font-semibold ${tone}`}>{value}</p></div>
}

function History({ items }) {
  return <section className="card p-5 sm:p-6"><h2 className="section-title">Lịch sử gần đây</h2>{items.length ? <div className="mt-4 divide-y divide-slate-100">{items.slice(0, 6).map((item) => { const presentation = analysisPresentation(item.analysisStatus); return <div className="py-4" key={item.id}><div className="flex flex-wrap items-center justify-between gap-2"><p lang="ko" className="font-semibold">{item.correctedText || item.originalText}</p><span className="badge">{presentation.title}</span></div><p className="mt-1 text-sm text-slate-500">{item.explanationVi}</p></div> })}</div> : <div className="empty-state mt-4">Chưa có câu viết nào.</div>}</section>
}
