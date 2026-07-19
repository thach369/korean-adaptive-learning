import { ArrowRight, BookOpen, Clock3 } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function CoursesPage() {
  return <div className="space-y-7"><header><p className="eyebrow">Thư viện khóa học</p><h1 className="page-title">Chọn mục tiêu TOPIK</h1><p className="page-subtitle">Học theo cấp độ với bài học ngắn, rõ ràng và có tiến độ riêng.</p></header>
    <section className="grid gap-5 lg:grid-cols-2">
      <Link to="/courses/topik-i" className="card-interactive bg-gradient-to-br from-brand-50 to-white p-6 sm:p-8"><span className="grid h-14 w-14 place-items-center rounded-2xl bg-brand-600 text-white shadow-lift"><BookOpen/></span><span className="badge mt-6 bg-emerald-50 text-emerald-700">Đang hoạt động</span><h2 className="mt-3 text-2xl font-black text-ink">TOPIK I</h2><p className="mt-2 leading-7 text-slate-600">Xây nền tiếng Hàn sơ cấp và chuẩn bị cho TOPIK I.</p><span className="mt-6 flex items-center gap-2 font-black text-brand-700">Xem cấp độ <ArrowRight size={18}/></span></Link>
      <div className="card border-dashed bg-slate-50/80 p-6 opacity-75 sm:p-8"><span className="grid h-14 w-14 place-items-center rounded-2xl bg-slate-200 text-slate-500"><Clock3/></span><span className="badge mt-6">Sắp ra mắt</span><h2 className="mt-3 text-2xl font-black text-ink">TOPIK II</h2><p className="mt-2 leading-7 text-slate-600">Lộ trình trung cấp và cao cấp đang được phát triển.</p></div>
    </section>
  </div>
}
