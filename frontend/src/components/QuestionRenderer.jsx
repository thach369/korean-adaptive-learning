import { useMemo, useState } from 'react'
import { RotateCcw, Volume2 } from 'lucide-react'

function AudioPlayer({ text }) {
  const [speaking, setSpeaking] = useState(false)
  const supported = typeof window !== 'undefined' && 'speechSynthesis' in window
  const play = () => {
    if (!supported || !text) return
    window.speechSynthesis.cancel()
    const utterance = new SpeechSynthesisUtterance(text)
    utterance.lang = 'ko-KR'; utterance.rate = 0.85
    utterance.onend = () => setSpeaking(false); utterance.onerror = () => setSpeaking(false)
    setSpeaking(true); window.speechSynthesis.speak(utterance)
  }
  return <div className="rounded-2xl bg-brand-50 p-4"><button type="button" onClick={play} disabled={!supported || speaking} className="btn-secondary"><Volume2 size={19}/>{speaking ? 'Đang phát...' : 'Phát giọng đọc tự động'}</button>{!supported && <p className="mt-2 text-sm text-amber-700">Trình duyệt không hỗ trợ giọng đọc. Bạn vẫn có thể làm câu hỏi bằng phần ngữ cảnh.</p>}</div>
}

export default function QuestionRenderer({ question, value, onChange, disabled = false }) {
  const selectedOrder = useMemo(() => value ? value.split('|') : [], [value])
  const remaining = question.type === 'SENTENCE_ORDER' ? question.options.filter(token => !selectedOrder.includes(token)) : []
  const addToken = (token) => onChange([...selectedOrder, token].join('|'))

  if (question.type === 'SENTENCE_ORDER') return <div className="space-y-4">
    <div><p className="mb-2 text-sm font-bold text-slate-600">Câu đã sắp xếp</p><div className="min-h-16 rounded-2xl border-2 border-dashed border-brand-200 bg-brand-50/50 p-3">{selectedOrder.length ? <div className="flex flex-wrap gap-2">{selectedOrder.map((item, index) => <span key={`${item}-${index}`} className="rounded-xl bg-white px-3 py-2 font-bold text-ink shadow-sm">{item}</span>)}</div> : <span className="text-sm text-slate-400">Chọn từng cụm từ theo đúng thứ tự.</span>}</div></div>
    <div className="flex flex-wrap gap-2">{remaining.map(token => <button key={token} type="button" disabled={disabled} onClick={() => addToken(token)} className="min-h-11 rounded-xl border border-slate-200 bg-white px-4 font-bold hover:border-brand-400">{token}</button>)}</div>
    <button type="button" disabled={disabled || !selectedOrder.length} onClick={() => onChange('')} className="inline-flex items-center gap-2 text-sm font-bold text-slate-500"><RotateCcw size={16}/>Làm lại thứ tự</button>
  </div>

  return <div className="space-y-4">
    {question.audioText && <AudioPlayer text={question.audioText}/>} 
    {question.context && <div className="rounded-2xl bg-slate-50 p-4 text-base leading-7 text-slate-700">{question.context}</div>}
    <fieldset disabled={disabled} className="space-y-3"><legend className="sr-only">Chọn một đáp án</legend>{question.options.map((option, index) => <label key={option} className={`flex min-h-14 cursor-pointer items-center gap-3 rounded-2xl border-2 p-4 transition ${value === option ? 'border-brand-500 bg-brand-50' : 'border-slate-200 bg-white hover:border-brand-200'}`}><input type="radio" name={`question-${question.id}`} value={option} checked={value === option} onChange={() => onChange(option)} className="h-5 w-5 accent-brand-600"/><span className="grid h-8 w-8 shrink-0 place-items-center rounded-xl bg-slate-100 text-sm font-black">{String.fromCharCode(65 + index)}</span><span className="font-semibold text-ink">{option}</span></label>)}</fieldset>
  </div>
}
