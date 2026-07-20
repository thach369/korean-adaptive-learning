import { useEffect, useState } from 'react'
import { generateDailyPlan, getPendingRecommendations } from '../api/recommendationApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import { ArrowRight, Clock3, Sparkles } from 'lucide-react'
import { Link } from 'react-router-dom'
import { recommendationLabel } from '../adaptive/adaptivePresentation'

export default function RecommendationPage() {
  const [items, setItems] = useState([])
  const [minutes, setMinutes] = useState(30)
  const [limit, setLimit] = useState(5)
  const [loading, setLoading] = useState(true)
  const [generating, setGenerating] = useState(false)
  const [error, setError] = useState('')

  const load = () => getPendingRecommendations().then(setItems).catch((err) => setError(err.message)).finally(() => setLoading(false))
  useEffect(() => {
    void load()
  }, [])
  const generate = async (event) => { event.preventDefault(); setError(''); setGenerating(true); try { const data = await generateDailyPlan(minutes, limit); setItems(data.recommendations || []) } catch (err) { setError(err.message) } finally { setGenerating(false) } }

  return <div className="space-y-6">
    <header><h1 className="page-title">Đề xuất cá nhân hóa</h1><p className="page-subtitle">Ưu tiên được tính từ điểm yếu, nguy cơ quên, mục tiêu và thời gian bạn có.</p></header>
    <form className="card flex flex-col gap-4 p-5 sm:flex-row sm:items-end" onSubmit={generate}>
      <div className="flex-1"><label className="label" htmlFor="recommendation-minutes">Thời gian hôm nay (phút)</label><input id="recommendation-minutes" className="field" type="number" min="1" required value={minutes} onChange={(e) => setMinutes(e.target.value)} /></div>
      <div className="flex-1"><label className="label" htmlFor="recommendation-limit">Số đề xuất tối đa</label><input id="recommendation-limit" className="field" type="number" min="1" max="20" required value={limit} onChange={(e) => setLimit(e.target.value)} /></div>
      <button className="btn-primary" disabled={generating}>{generating ? 'Đang tạo...' : 'Tạo kế hoạch hôm nay'}</button>
    </form>
    <ErrorMessage message={error} />
    {loading ? <Loading /> : items.length ? <div className="grid gap-4 lg:grid-cols-2">{items.map((item, index) => <RecommendationCard key={item.id} item={item} index={index} />)}</div> : <div className="empty-state">Chưa có đề xuất. Hãy tạo kế hoạch dựa trên thời gian của bạn.</div>}
  </div>
}

function RecommendationCard({ item, index }) { return <article className="card-interactive flex flex-col p-5"><div className="flex items-center justify-between"><span className="grid h-10 w-10 place-items-center rounded-xl bg-brand-50 font-black text-brand-700">{index + 1}</span><span className="badge bg-violet-50 text-violet-700"><Sparkles size={14}/>{recommendationLabel(item.type)}</span></div><h2 className="mt-4 text-lg font-black">{item.skillNameVi || item.skillCode || 'Hoạt động được đề xuất'}</h2><p className="mt-2 flex-1 text-sm leading-6 text-slate-600">{item.reasonText}</p><div className="mt-4 grid grid-cols-3 gap-2 text-center text-xs"><Score label="Ưu tiên" value={item.priorityScore} /><Score label="Điểm yếu" value={item.weaknessScore} /><Score label="Nguy cơ quên" value={item.forgettingRisk} /></div><div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4"><span className="inline-flex items-center gap-1 text-xs font-bold text-slate-500"><Clock3 size={15}/>{item.estimatedMinutes || 10} phút</span><Link className="btn-primary" to={item.actionPath || `/practice/session?source=recommendation&recommendationId=${item.id}`}>{item.actionLabel || 'Luyện ngay'}<ArrowRight size={16}/></Link></div></article> }
function Score({ label, value }) { return <div className="rounded-lg bg-slate-50 p-2"><strong className="block text-sm text-ink">{Math.round(value || 0)}%</strong><span className="text-slate-500">{label}</span></div> }
