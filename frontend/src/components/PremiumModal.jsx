import { CheckCircle2, Crown } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import Modal from './Modal'

export default function PremiumModal({ open, onClose }) {
  const navigate = useNavigate()
  return (
    <Modal open={open} onClose={onClose} title="Mở khóa toàn bộ lộ trình TOPIK I">
      <div className="rounded-3xl bg-gradient-to-br from-brand-600 to-violet-600 p-5 text-white">
        <Crown className="mb-4 text-sunny" size={36} />
        <p className="text-lg font-black">Học liền mạch, luyện đúng điểm yếu</p>
        <p className="mt-1 text-sm text-white/80">Bản demo chưa thực hiện thanh toán thật.</p>
      </div>
      <ul className="mt-5 space-y-3 text-sm text-slate-700">
        {['Mở tất cả bài học trong chương', 'Bài luyện và ôn tập theo tiến độ', 'Theo dõi năng lực và lỗi sai cá nhân'].map((item) => <li key={item} className="flex gap-3"><CheckCircle2 className="shrink-0 text-mint" size={20} />{item}</li>)}
      </ul>
      <div className="mt-6 grid gap-3 sm:grid-cols-2">
        <button className="btn-primary" onClick={() => { onClose(); navigate('/pricing') }}>Xem gói học</button>
        <button className="btn-secondary" onClick={onClose}>Tiếp tục học miễn phí</button>
      </div>
    </Modal>
  )
}
