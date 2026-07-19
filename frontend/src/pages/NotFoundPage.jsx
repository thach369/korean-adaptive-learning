import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return <div className="grid min-h-[60vh] place-items-center text-center"><div><p className="text-7xl font-black text-brand-100">404</p><h1 className="mt-3 text-2xl font-bold">Không tìm thấy trang</h1><p className="mt-2 text-slate-500">Đường dẫn bạn mở không tồn tại.</p><Link className="btn-primary mt-6" to="/dashboard">Về Dashboard</Link></div></div>
}
