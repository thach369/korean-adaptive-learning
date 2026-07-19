export default function StatCard({ label, value, hint, tone = 'brand' }) {
  const tones = {
    brand: 'bg-brand-50 text-brand-700',
    blue: 'bg-blue-50 text-blue-700',
    amber: 'bg-amber-50 text-amber-700',
    violet: 'bg-violet-50 text-violet-700',
  }
  return (
    <article className="card p-5">
      <div className={`mb-4 inline-flex rounded-lg px-2.5 py-1 text-xs font-bold uppercase tracking-wide ${tones[tone]}`}>
        {label}
      </div>
      <p className="text-3xl font-bold tracking-tight text-ink">{value}</p>
      {hint && <p className="mt-1 text-sm text-slate-500">{hint}</p>}
    </article>
  )
}
