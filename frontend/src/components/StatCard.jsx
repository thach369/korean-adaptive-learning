import { Link } from 'react-router-dom'

export default function StatCard({ label, value, hint, tone = 'brand', to }) {
  const tones = {
    brand: 'bg-brand-50 text-brand-700',
    blue: 'bg-blue-50 text-blue-700',
    amber: 'bg-amber-50 text-amber-700',
    violet: 'bg-violet-50 text-violet-700',
  }
  const content = <>
    <div className={`mb-4 inline-flex rounded-lg px-2.5 py-1 text-xs font-bold uppercase tracking-wide ${tones[tone]}`}>
      {label}
    </div>
    <p className="text-3xl font-bold tracking-tight text-ink">{value}</p>
    {hint && <p className="mt-1 text-sm text-slate-500">{hint}</p>}
  </>

  return to
    ? <Link to={to} className="card block p-5 transition hover:-translate-y-0.5 hover:shadow-lift focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-500">{content}</Link>
    : <article className="card p-5">{content}</article>
}
