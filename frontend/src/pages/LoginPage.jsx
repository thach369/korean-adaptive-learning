import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import ErrorMessage from '../components/ErrorMessage'

export default function LoginPage() {
  const { login, isAuthenticated } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (isAuthenticated) return <Navigate to="/dashboard" replace />

  const handleSubmit = async (event) => {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await login(form.email, form.password)
      navigate(location.state?.from?.pathname || '/dashboard', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthShell title="Chào mừng bạn trở lại" subtitle="Đăng nhập để tiếp tục lộ trình tiếng Hàn dành riêng cho bạn.">
      <form className="space-y-4" onSubmit={handleSubmit}>
        <ErrorMessage message={error} />
        <div>
          <label className="label" htmlFor="email">Email</label>
          <input id="email" className="field" type="email" required autoComplete="email" placeholder="ban@example.com"
            value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
        </div>
        <div>
          <label className="label" htmlFor="password">Mật khẩu</label>
          <input id="password" className="field" type="password" required autoComplete="current-password" placeholder="Tối thiểu 6 ký tự"
            value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
        </div>
        <button className="btn-primary w-full" disabled={submitting}>
          {submitting ? 'Đang đăng nhập...' : 'Đăng nhập'}
        </button>
        <p className="text-center text-sm text-slate-500">Chưa có tài khoản? <Link className="font-semibold text-brand-700 hover:underline" to="/register">Đăng ký ngay</Link></p>
      </form>
    </AuthShell>
  )
}

export function AuthShell({ title, subtitle, children }) {
  return (
    <div className="grid min-h-screen bg-white lg:grid-cols-[1.05fr_0.95fr]">
      <section className="hidden bg-ink p-12 text-white lg:flex lg:flex-col lg:justify-between">
        <div className="flex items-center gap-3">
          <div className="grid h-11 w-11 place-items-center rounded-xl bg-brand-500 font-black">한</div>
          <span className="text-lg font-bold">Haneul Learn</span>
        </div>
        <div className="max-w-lg">
          <p className="mb-5 text-sm font-bold uppercase tracking-[0.2em] text-brand-100">Học thích nghi, tiến bộ thật</p>
          <h1 className="text-5xl font-bold leading-tight">Biến từng lỗi sai thành bài học dành riêng cho bạn.</h1>
          <p className="mt-6 text-lg leading-8 text-slate-300">Phân tích kỹ năng, ôn đúng điểm yếu và xây lộ trình tiếng Hàn theo mục tiêu cá nhân.</p>
        </div>
        <p className="text-sm text-slate-500">한국어를 한 걸음씩 — Từng bước chinh phục tiếng Hàn.</p>
      </section>
      <section className="flex items-center justify-center bg-canvas px-5 py-12">
        <div className="w-full max-w-md">
          <div className="mb-8 lg:hidden">
            <div className="mb-5 grid h-11 w-11 place-items-center rounded-xl bg-ink font-black text-white">한</div>
          </div>
          <h2 className="text-3xl font-bold tracking-tight text-ink">{title}</h2>
          <p className="mb-8 mt-2 text-sm leading-6 text-slate-500">{subtitle}</p>
          <div className="card p-6 sm:p-8">{children}</div>
        </div>
      </section>
    </div>
  )
}
