import { ChevronRight } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function CourseBreadcrumbs({ items }) {
  return <nav aria-label="Đường dẫn khóa học" className="flex flex-wrap items-center gap-1 text-sm text-slate-500">
    {items.map((item, index) => <span key={item.label} className="flex items-center gap-1">
      {index > 0 && <ChevronRight size={15} aria-hidden="true" />}
      {item.to ? <Link className="font-semibold hover:text-brand-700" to={item.to}>{item.label}</Link> : <span aria-current="page" className="font-bold text-ink">{item.label}</span>}
    </span>)}
  </nav>
}
