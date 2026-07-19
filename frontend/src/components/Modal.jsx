import { useEffect, useId, useRef } from 'react'
import { X } from 'lucide-react'

export default function Modal({ open, onClose, title, children, dismissible = true, size = 'max-w-lg' }) {
  const titleId = useId()
  const panelRef = useRef(null)

  useEffect(() => {
    if (!open) return undefined
    const previous = document.activeElement
    const panel = panelRef.current
    panel?.querySelector('button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])')?.focus()

    const handleKeyDown = (event) => {
      if (event.key === 'Escape' && dismissible) onClose()
      if (event.key !== 'Tab') return
      const nodes = [...panel.querySelectorAll('button:not(:disabled), [href], input:not(:disabled), select:not(:disabled), textarea:not(:disabled), [tabindex]:not([tabindex="-1"])')]
      if (!nodes.length) return
      const first = nodes[0]
      const last = nodes[nodes.length - 1]
      if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus() }
      else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus() }
    }
    document.addEventListener('keydown', handleKeyDown)
    document.body.style.overflow = 'hidden'
    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      document.body.style.overflow = ''
      previous?.focus()
    }
  }, [open, onClose, dismissible])

  if (!open) return null
  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-ink/55 p-4 backdrop-blur-sm" onMouseDown={(event) => event.target === event.currentTarget && dismissible && onClose()}>
      <section ref={panelRef} role="dialog" aria-modal="true" aria-labelledby={titleId} className={`max-h-[90vh] w-full ${size} overflow-y-auto rounded-[2rem] bg-white p-6 shadow-2xl sm:p-8`}>
        <div className="flex items-start justify-between gap-4">
          <h2 id={titleId} className="text-2xl font-black tracking-tight text-ink">{title}</h2>
          {dismissible && <button type="button" onClick={onClose} aria-label="Đóng hộp thoại" className="grid h-11 w-11 shrink-0 place-items-center rounded-full bg-slate-100 text-slate-600 hover:bg-slate-200"><X size={20} /></button>}
        </div>
        <div className="mt-5">{children}</div>
      </section>
    </div>
  )
}
