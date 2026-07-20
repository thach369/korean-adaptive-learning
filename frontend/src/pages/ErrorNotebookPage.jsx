import { useEffect, useState } from 'react'
import { getErrors } from '../api/errorApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import { ArrowRight, BookOpenText, CheckCircle2 } from 'lucide-react'
import { Link } from 'react-router-dom'
import { errorReviewProgress, relatedLessonPath } from '../adaptive/adaptivePresentation'

const filters = [['ALL', 'Tất cả'], ['NEED_REVIEW', 'Cần ôn'], ['PRACTICING', 'Đang luyện'], ['RESOLVED', 'Đã xử lý'], ['IGNORED', 'Bỏ qua']]

export default function ErrorNotebookPage() {
  const [status, setStatus] = useState('ALL')
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => { setLoading(true); setError(''); getErrors(status).then(setItems).catch((err) => setError(err.message)).finally(() => setLoading(false)) }, [status])

  return <div className="space-y-6">
    <header><h1 className="page-title">Sổ tay lỗi sai</h1><p className="page-subtitle">Mỗi lỗi được chuẩn hóa để hệ thống theo dõi tần suất và tạo bài luyện đúng điểm yếu.</p></header>
    <div className="flex flex-wrap gap-2">{filters.map(([key, label]) => <button key={key} className={status === key ? 'btn-primary' : 'btn-secondary'} onClick={() => setStatus(key)}>{label}</button>)}</div>
    {loading ? <Loading label="Đang tải lỗi sai..." /> : error ? <ErrorMessage message={error} /> : items.length ? <div className="grid gap-4 lg:grid-cols-2">{items.map((item) => <ErrorCard item={item} key={item.id} />)}</div> : <div className="empty-state">Không có lỗi nào trong trạng thái này.</div>}
  </div>
}

function ErrorCard({ item }) {
  const severity = { HIGH: 'bg-rose-50 text-rose-700', MEDIUM: 'bg-amber-50 text-amber-700', LOW: 'bg-blue-50 text-blue-700' }
  const lessonPath = relatedLessonPath(item)
  return <article className="card p-5">
    <div className="flex flex-wrap items-center justify-between gap-2"><div className="flex gap-2"><span className="badge">{item.errorType}</span><span className={`badge ${severity[item.severity] || ''}`}>{item.severity}</span></div><span className="text-xs font-semibold text-slate-400">Lặp {item.repeatedCount} lần</span></div>
    <p className="mt-4 text-sm text-rose-600 line-through">{item.originalText}</p><p className="mt-1 font-semibold text-emerald-700">{item.correctedText}</p>
    <p className="mt-3 text-sm leading-6 text-slate-600">{item.explanationVi}</p>
    <div className="mt-4 rounded-2xl bg-slate-50 p-3"><div className="flex items-center justify-between gap-3 text-xs"><span className="font-bold text-slate-600">Tiến độ xử lý</span><span className="font-black text-brand-700">{item.successfulReviewCount || 0}/{item.requiredSuccessfulReviews || 2} lượt đúng</span></div><div className="mt-2 progress-track"><div className="progress-fill" style={{ width: `${errorReviewProgress(item)}%` }} /></div></div>
    <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3"><div><span className="block text-xs font-semibold text-brand-700">{item.skillNameVi || item.skillCode || 'Kiến thức cần ôn'}</span>{item.lastOccurredAt && <time className="mt-1 block text-xs text-slate-400">Gần nhất: {new Date(item.lastOccurredAt).toLocaleString('vi-VN')}</time>}</div><div className="flex flex-wrap gap-2">{lessonPath && <Link className="btn-secondary" to={lessonPath}><BookOpenText size={16}/>Học lại kiến thức</Link>}{item.status === 'RESOLVED' ? <span className="badge bg-emerald-50 text-emerald-700"><CheckCircle2 size={14}/>Đã xử lý</span> : <Link className="btn-secondary" to={`/practice/session?source=error&errorEntryId=${item.id}`}>Luyện lỗi này <ArrowRight size={16}/></Link>}</div></div>
  </article>
}
