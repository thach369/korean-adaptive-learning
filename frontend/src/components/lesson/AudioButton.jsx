import { Volume2 } from 'lucide-react'
import { useState } from 'react'

export default function AudioButton({ text, label = 'Nghe phát âm' }) {
  const [speaking, setSpeaking] = useState(false)
  const [unsupported, setUnsupported] = useState(false)

  const play = () => {
    if (!('speechSynthesis' in window)) {
      setUnsupported(true)
      return
    }
    window.speechSynthesis.cancel()
    const utterance = new SpeechSynthesisUtterance(text)
    utterance.lang = 'ko-KR'
    utterance.rate = 0.85
    utterance.onstart = () => setSpeaking(true)
    utterance.onend = () => setSpeaking(false)
    utterance.onerror = () => setSpeaking(false)
    window.speechSynthesis.speak(utterance)
  }

  return <div>
    <button type="button" onClick={play} disabled={speaking} aria-label={`${label}: ${text}`} className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-brand-50 px-3 text-sm font-bold text-brand-700 hover:bg-brand-100 disabled:opacity-60">
      <Volume2 size={17} /> {speaking ? 'Đang phát...' : label}
    </button>
    {unsupported && <p role="status" className="mt-2 text-xs text-amber-700">Trình duyệt chưa hỗ trợ giọng đọc tự động. Bạn có thể tự đọc nội dung hiển thị.</p>}
  </div>
}
