import { CheckCircle2, Crown } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function PricingPage() {
  return <div className="mx-auto max-w-3xl space-y-7">
    <header className="text-center"><p className="eyebrow">Haneul Premium</p><h1 className="page-title">Học không gián đoạn</h1><p className="page-subtitle">Trang giới thiệu gói học trong MVP — chưa có thanh toán thật.</p></header>
    <section className="card overflow-hidden"><div className="bg-gradient-to-br from-brand-600 to-violet-600 p-7 text-white sm:p-9"><Crown className="text-sunny" size={42}/><p className="mt-5 text-sm font-bold uppercase tracking-widest text-white/70">TOPIK I trọn lộ trình</p><h2 className="mt-2 text-3xl font-black">Premium</h2><p className="mt-2 text-white/80">Toàn bộ bài học, bài luyện và theo dõi tiến độ thích nghi.</p></div>
      <div className="p-7 sm:p-9"><ul className="space-y-4">{['Mở khóa các bài còn lại', 'Ôn tập dựa trên lỗi sai', 'Lộ trình và tiến độ cá nhân'].map(x => <li key={x} className="flex gap-3 font-semibold text-slate-700"><CheckCircle2 className="text-mint" />{x}</li>)}</ul><button disabled className="btn-primary mt-7 w-full opacity-60">Chưa mở bán trong bản MVP</button><Link to="/roadmap" className="btn-secondary mt-3 w-full">Quay lại lộ trình</Link></div>
    </section>
  </div>
}
