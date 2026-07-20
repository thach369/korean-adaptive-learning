import { ArrowUpRight, BookCheck, Lightbulb, NotebookPen, PenLine, Target } from 'lucide-react'
import { Link } from 'react-router-dom'

const tools = [
  ['/writing', 'Sửa câu viết', 'Nhận góp ý và lưu lỗi ngữ pháp vào sổ tay.', PenLine, 'from-coral/20 to-orange-50'],
  ['/reviews', 'Ôn tập thông minh', 'Tạo lượt ôn theo kỹ năng đang cần củng cố.', BookCheck, 'from-brand-100 to-violet-50'],
  ['/recommendations', 'Gợi ý học tập', 'Xem hoạt động hệ thống ưu tiên cho riêng bạn.', Lightbulb, 'from-sunny/30 to-amber-50'],
  ['/errors', 'Sổ tay lỗi sai', 'Biến lỗi đã mắc thành nội dung luyện tập.', NotebookPen, 'from-mint/20 to-emerald-50'],
  ['/goals', 'Mục tiêu học', 'Điều chỉnh mục tiêu và thời lượng học mỗi ngày.', Target, 'from-sky-100 to-cyan-50'],
]

export default function PracticeHubPage() {
  return <div className="space-y-7">
    <header><p className="eyebrow">Khu vực luyện tập</p><h1 className="page-title">Chọn một cách để tiến bộ</h1><p className="page-subtitle">Mỗi hoạt động đều đóng góp vào hồ sơ năng lực của bạn.</p></header>
    <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">{tools.map(([to, title, description, Icon, color]) => <Link to={to} key={to} className={`card-interactive bg-gradient-to-br ${color} p-5`}>
      <div className="flex items-start justify-between"><span className="grid h-12 w-12 place-items-center rounded-2xl bg-white text-brand-700 shadow-sm"><Icon /></span><ArrowUpRight className="text-slate-400" /></div>
      <h2 className="mt-6 text-lg font-black text-ink">{title}</h2><p className="mt-2 text-sm leading-6 text-slate-600">{description}</p>
    </Link>)}</section>
  </div>
}
