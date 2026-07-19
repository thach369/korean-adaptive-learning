import { useEffect, useState } from 'react'
import { correctWriting, getWritingSubmissions } from '../api/writingApi'
import ErrorMessage from '../components/ErrorMessage'

const samples = ['저는 학교에 공부해요.', '어제 밥을 먹어어요.', '저는 학생이에요.']

export default function WritingCorrectionPage() {
  const [text, setText] = useState('')
  const [result, setResult] = useState(null)
  const [history, setHistory] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const loadHistory = () => getWritingSubmissions().then(setHistory).catch((err) => setError(err.message))
  useEffect(() => {
    void loadHistory()
  }, [])

  const submit = async (event) => {
    event.preventDefault(); setError(''); setLoading(true); setResult(null)
    try { const data = await correctWriting(text); setResult(data); setText(''); loadHistory() }
    catch (err) { setError(err.message) } finally { setLoading(false) }
  }

  return <div className="space-y-7">
    <header><h1 className="page-title">Sửa câu tiếng Hàn</h1><p className="page-subtitle">AI mock phân tích câu, giải thích bằng tiếng Việt và chuyển lỗi vào Error Notebook.</p></header>
    <div className="grid gap-6 xl:grid-cols-[1.1fr_0.9fr]">
      <form className="card p-5 sm:p-6" onSubmit={submit}>
        <label className="label" htmlFor="writing-text">Câu muốn kiểm tra</label>
        <textarea id="writing-text" className="field min-h-44 resize-y" required value={text} onChange={(e) => setText(e.target.value)} placeholder="Nhập một câu tiếng Hàn..." />
        <div className="mt-3 flex flex-wrap gap-2">{samples.map((sample) => <button className="badge hover:bg-brand-50 hover:text-brand-700" type="button" key={sample} onClick={() => setText(sample)}>{sample}</button>)}</div>
        <ErrorMessage message={error} />
        <button className="btn-primary mt-5 w-full sm:w-auto" disabled={loading || !text.trim()}>{loading ? 'Đang phân tích...' : 'Kiểm tra câu'}</button>
      </form>
      <section className="card p-5 sm:p-6">
        <h2 className="section-title">Kết quả phân tích</h2>
        {!result ? <div className="empty-state mt-4">Kết quả sẽ xuất hiện tại đây sau khi kiểm tra.</div> : <div className="mt-4 space-y-4">
          <ResultLine label="Câu gốc" value={result.originalText} tone="text-rose-700" />
          <ResultLine label="Câu sửa" value={result.correctedText} tone="text-emerald-700" />
          <div className="flex flex-wrap gap-2"><span className="badge">{result.errorType}</span>{result.skillCode && <span className="badge">{result.skillCode}</span>}<span className="badge">Tin cậy {Math.round((result.confidence || 0) * 100)}%</span></div>
          <div className="rounded-xl bg-brand-50 p-4 text-sm leading-6 text-brand-900"><strong>Giải thích:</strong> {result.explanationVi}</div>
        </div>}
      </section>
    </div>
    <section className="card p-5 sm:p-6"><h2 className="section-title">Lịch sử gần đây</h2>
      {history.length ? <div className="mt-4 divide-y divide-slate-100">{history.slice(0, 8).map((item) => <div className="py-4" key={item.id}><div className="flex flex-wrap items-center justify-between gap-2"><p className="font-semibold">{item.correctedText}</p><span className="badge">{item.errorType}</span></div><p className="mt-1 text-sm text-slate-500">{item.explanationVi}</p></div>)}</div> : <div className="empty-state mt-4">Chưa có bài viết nào.</div>}
    </section>
  </div>
}

function ResultLine({ label, value, tone }) { return <div><p className="text-xs font-bold uppercase tracking-wide text-slate-400">{label}</p><p className={`mt-1 rounded-xl bg-slate-50 p-3 text-lg font-semibold ${tone}`}>{value}</p></div> }
