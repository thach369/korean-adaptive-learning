import { Component } from 'react'

export default class ErrorBoundary extends Component {
  constructor(props) {
    super(props)
    this.state = { hasError: false }
  }

  static getDerivedStateFromError() {
    return { hasError: true }
  }

  componentDidCatch(error, info) {
    if (import.meta.env.DEV) {
      console.error('Frontend render error:', error, info)
    }
  }

  render() {
    if (!this.state.hasError) return this.props.children

    return (
      <main className="grid min-h-screen place-items-center bg-canvas p-5">
        <section className="card w-full max-w-lg p-7 text-center">
          <div className="mx-auto grid h-12 w-12 place-items-center rounded-xl bg-rose-50 text-xl font-bold text-rose-700">!</div>
          <h1 className="mt-5 text-2xl font-bold text-ink">Trang gặp sự cố</h1>
          <p className="mt-2 text-sm leading-6 text-slate-500">
            Đã xảy ra lỗi khi hiển thị nội dung. Bạn có thể thử tải lại hoặc quay về Dashboard.
          </p>
          <div className="mt-6 flex flex-col justify-center gap-3 sm:flex-row">
            <button className="btn-primary" type="button" onClick={() => window.location.reload()}>
              Tải lại trang
            </button>
            <a className="btn-secondary" href="/dashboard">Về Dashboard</a>
          </div>
        </section>
      </main>
    )
  }
}
