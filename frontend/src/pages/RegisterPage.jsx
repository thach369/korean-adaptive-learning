import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import ErrorMessage from '../components/ErrorMessage'
import { AuthShell } from './LoginPage'

export default function RegisterPage() {
  const { register, isAuthenticated } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ fullName: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (isAuthenticated) return <Navigate to="/dashboard" replace />

  const handleSubmit = async (event) => {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await register(form.email, form.password, form.fullName)
      navigate('/dashboard', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthShell title="Bắt đầu hành trình" subtitle="Tạo tài khoản học viên và nhận lộ trình đầu tiên của bạn.">
      <form className="space-y-4" onSubmit={handleSubmit}>
        <ErrorMessage message={error} />
        <div>
          <label className="label" htmlFor="fullName">Họ và tên</label>
          <input id="fullName" className="field" required placeholder="Nguyễn Minh"
            value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
        </div>
        <div>
          <label className="label" htmlFor="email">Email</label>
          <input id="email" className="field" type="email" required autoComplete="email" placeholder="ban@example.com"
            value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
        </div>
        <div>
          <label className="label" htmlFor="password">Mật khẩu</label>
          <input id="password" className="field" type="password" minLength={6} required autoComplete="new-password" placeholder="Tối thiểu 6 ký tự"
            value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
        </div>
        <button className="btn-primary w-full" disabled={submitting}>{submitting ? 'Đang tạo tài khoản...' : 'Tạo tài khoản'}</button>
        <p className="text-center text-sm text-slate-500">Đã có tài khoản? <Link className="font-semibold text-brand-700 hover:underline" to="/login">Đăng nhập</Link></p>
      </form>
    </AuthShell>
  )
}
