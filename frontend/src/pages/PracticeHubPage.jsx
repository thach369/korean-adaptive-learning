import { ArrowUpRight, BookCheck, BookOpenText, Headphones, NotebookPen, PenLine, SpellCheck } from 'lucide-react'
import { Link } from 'react-router-dom'

const tools = [
  ['/practice/session?source=smart-review', 'Ôn tập thông minh', 'Hệ thống chọn câu theo kỹ năng yếu và lịch sử học của bạn.', BookCheck, 'from-brand-100 to-violet-50'],
  ['/practice/session?source=skill&skill=LISTENING&title=Luyện nghe nhanh', 'Luyện nghe nhanh', 'Nghe và xử lý các câu hỏi phù hợp với năng lực hiện tại.', Headphones, 'from-sky-100 to-cyan-50'],
  ['/practice/session?source=skill&skill=READING&title=Luyện đọc nhanh', 'Luyện đọc nhanh', 'Củng cố khả năng hiểu từ vựng và câu tiếng Hàn.', BookOpenText, 'from-mint/20 to-emerald-50'],
  ['/practice/session?source=skill&skill=GRAMMAR&title=Luyện ngữ pháp nhanh', 'Luyện ngữ pháp nhanh', 'Tập trung vào cấu trúc và trợ từ bạn còn nhầm.', SpellCheck, 'from-sunny/30 to-amber-50'],
  ['/errors', 'Luyện từ sổ lỗi', 'Chọn một lỗi đã mắc để tạo phiên luyện đúng điểm yếu.', NotebookPen, 'from-coral/20 to-orange-50'],
  ['/writing', 'Sửa câu viết', 'Nhận góp ý và lưu lỗi ngữ pháp vào sổ tay.', PenLine, 'from-violet-100 to-fuchsia-50'],
]

export default function PracticeHubPage() {
  return <div className="space-y-7">
    <header><p className="eyebrow">Khu vực luyện tập</p><h1 className="page-title">Chọn một cách để tiến bộ</h1><p className="page-subtitle">Các bài luyện dùng chung một quy trình và luôn đồng bộ vào hồ sơ năng lực.</p></header>
    <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">{tools.map(([to, title, description, Icon, color]) => <Link to={to} key={to} className={`card-interactive bg-gradient-to-br ${color} p-5`}>
      <div className="flex items-start justify-between"><span className="grid h-12 w-12 place-items-center rounded-2xl bg-white text-brand-700 shadow-sm"><Icon /></span><ArrowUpRight className="text-slate-400" /></div>
      <h2 className="mt-6 text-lg font-black text-ink">{title}</h2><p className="mt-2 text-sm leading-6 text-slate-600">{description}</p>
    </Link>)}</section>
  </div>
}
