import { useEffect, useState } from 'react'
import { generateDailyPlan, getPendingRecommendations } from '../api/recommendationApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'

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

function RecommendationCard({ item, index }) { return <article className="card p-5"><div className="flex items-center justify-between"><span className="grid h-9 w-9 place-items-center rounded-xl bg-brand-50 font-bold text-brand-700">{index + 1}</span><div className="flex gap-2"><span className="badge">{item.type}</span><span className="badge">{item.status}</span></div></div><h2 className="mt-4 font-bold">{item.skillNameVi || item.skillCode || 'Hoạt động được đề xuất'}</h2><p className="mt-2 text-sm leading-6 text-slate-600">{item.reasonText}</p><div className="mt-4 grid grid-cols-3 gap-2 text-center text-xs"><Score label="Ưu tiên" value={item.priorityScore} /><Score label="Điểm yếu" value={item.weaknessScore} /><Score label="Nguy cơ quên" value={item.forgettingRisk} /></div></article> }
function Score({ label, value }) { return <div className="rounded-lg bg-slate-50 p-2"><strong className="block text-sm text-ink">{Math.round(value || 0)}%</strong><span className="text-slate-500">{label}</span></div> }
