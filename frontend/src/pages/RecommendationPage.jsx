import { useEffect, useState } from 'react'
import { ArrowRight, Clock3, Sparkles } from 'lucide-react'
import { Link } from 'react-router-dom'
import { generateDailyPlan, getPendingRecommendations } from '../api/recommendationApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import { recommendationTitle } from '../dashboard/dashboardPresentation'

export default function RecommendationPage() {
  const [items, setItems] = useState([])
  const [minutes, setMinutes] = useState(30)
  const [limit, setLimit] = useState(5)
  const [loading, setLoading] = useState(true)
  const [generating, setGenerating] = useState(false)
  const [error, setError] = useState('')

  const load = () => getPendingRecommendations().then(setItems).catch((err) => setError(err.message)).finally(() => setLoading(false))
  useEffect(() => { void load() }, [])

  const generate = async (event) => {
    event.preventDefault(); setError(''); setGenerating(true)
    try { const data = await generateDailyPlan(minutes, limit); setItems(data.recommendations || []) }
    catch (err) { setError(err.message) }
    finally { setGenerating(false) }
  }

  return <div className="space-y-6">
    <header><p className="eyebrow">Kế hoạch cá nhân</p><h1 className="page-title">Toàn bộ kế hoạch học tập</h1><p className="page-subtitle">Mỗi nhiệm vụ dẫn thẳng tới hoạt động có thể bắt đầu ngay.</p></header>
    <form className="card flex flex-col gap-4 p-5 sm:flex-row sm:items-end" onSubmit={generate}>
      <div className="flex-1"><label className="label" htmlFor="recommendation-minutes">Thời gian bạn có hôm nay</label><select id="recommendation-minutes" className="field" value={minutes} onChange={(event) => setMinutes(Number(event.target.value))}><option value="15">15 phút</option><option value="30">30 phút</option><option value="45">45 phút</option><option value="60">60 phút</option></select></div>
      <div className="flex-1"><label className="label" htmlFor="recommendation-limit">Số nhiệm vụ tối đa</label><select id="recommendation-limit" className="field" value={limit} onChange={(event) => setLimit(Number(event.target.value))}><option value="3">3 nhiệm vụ</option><option value="5">5 nhiệm vụ</option></select></div>
      <button className="btn-primary" disabled={generating}>{generating ? 'Đang tạo kế hoạch...' : 'Tạo kế hoạch'}</button>
    </form>
    <ErrorMessage message={error}/>
    {loading ? <Loading label="Đang tải kế hoạch..."/> : items.length ? <div className="grid gap-4 lg:grid-cols-2">{items.map((item, index) => <RecommendationCard key={item.id} item={item} index={index}/>)}</div> : <div className="empty-state"><p>Chưa có hoạt động phù hợp với dữ liệu học hiện tại.</p><Link className="btn-secondary mt-4" to="/practice">Mở khu vực luyện tập</Link></div>}
  </div>
}

function RecommendationCard({ item, index }) {
  return <article className="card-interactive flex flex-col p-5">
    <div className="flex items-center justify-between"><span className="grid h-10 w-10 place-items-center rounded-xl bg-brand-50 font-black text-brand-700">{index + 1}</span><span className="badge bg-violet-50 text-violet-700"><Sparkles size={14}/>Phù hợp với bạn</span></div>
    <h2 className="mt-4 text-lg font-black">{item.skillNameVi || recommendationTitle(item.type)}</h2>
    <p className="mt-2 flex-1 text-sm leading-6 text-slate-600">{item.reasonText}</p>
    <div className="mt-5 flex items-center justify-between gap-3 border-t border-slate-100 pt-4"><span className="inline-flex items-center gap-1 text-xs font-bold text-slate-500"><Clock3 size={15}/>{item.estimatedMinutes || 5} phút</span><Link className="btn-primary" to={item.actionPath}>{item.actionLabel || 'Bắt đầu nhiệm vụ'}<ArrowRight size={16}/></Link></div>
  </article>
}
