import { CheckCircle2, CircleAlert, Lightbulb, Mic, Square, XCircle } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import AudioButton from './AudioButton'
import { evaluateStep } from './lessonStepEvaluation'
import { transcriptState } from '../../learning/listeningSupport'

export default function LessonStepContent({ step, response = {}, onChange, summary }) {
  switch (step.type) {
    case 'INTRO': return <IntroStep content={step.content} />
    case 'VOCABULARY': return <VocabularyStep content={step.content} />
    case 'GRAMMAR': return <GrammarStep content={step.content} response={response} onChange={onChange} />
    case 'LISTENING': return <QuestionStep content={step.content} response={response} onChange={onChange} showAudio />
    case 'READING': return <ReadingStep content={step.content} response={response} onChange={onChange} />
    case 'SPEAKING_PRACTICE': return <SpeakingStep content={step.content} response={response} onChange={onChange} />
    case 'WRITING': return <WritingStep content={step.content} response={response} onChange={onChange} />
    case 'QUIZ': return <QuizStep content={step.content} response={response} onChange={onChange} />
    case 'SUMMARY': return <SummaryStep content={step.content} summary={summary} />
    default: return <div className="empty-state">Bước học này chưa có nội dung.</div>
  }
}

function IntroStep({ content }) {
  return <div className="space-y-6"><div className="rounded-2xl bg-brand-50 p-5"><p className="text-sm font-bold text-brand-700">Thời gian dự kiến</p><p className="mt-1 text-2xl font-black text-ink">{content.estimatedMinutes || 35} phút</p></div><div><h3 className="text-lg font-black text-ink">Sau bài này, bạn có thể</h3><ul className="mt-3 grid gap-3 sm:grid-cols-2">{content.objectives?.map((item) => <li key={item} className="flex gap-3 rounded-2xl border border-slate-200 p-4 text-sm leading-6"><CheckCircle2 className="mt-0.5 shrink-0 text-brand-600" size={18}/>{item}</li>)}</ul></div><div><h3 className="text-lg font-black text-ink">Kỹ năng sẽ luyện</h3><div className="mt-3 flex flex-wrap gap-2">{content.practiceSkills?.map((skill) => <span className="badge bg-slate-100 text-slate-700" key={skill}>{skill}</span>)}</div></div></div>
}

function VocabularyStep({ content }) {
  return <div className="grid gap-4 sm:grid-cols-2">{content.items?.map((item) => <article key={item.korean} className="rounded-2xl border border-slate-200 p-5"><div className="flex items-start justify-between gap-3"><div><p lang="ko" className="text-2xl font-black text-ink">{item.korean}</p><p className="mt-1 text-xs text-slate-400">{item.romanization}</p></div><AudioButton text={item.korean} label="Nghe" /></div><p className="mt-4 font-bold text-brand-700">{item.vietnamese}</p><p lang="ko" className="mt-2 rounded-xl bg-slate-50 p-3 text-sm">{item.example}</p></article>)}</div>
}

function GrammarStep({ content, response, onChange }) {
  const question = content.quickCheck || {}
  return <div className="space-y-6"><div className="grid gap-3 sm:grid-cols-2">{content.patterns?.map((pattern) => <p lang="ko" key={pattern} className="rounded-2xl bg-brand-50 p-5 text-xl font-black text-brand-800">{pattern}</p>)}</div><ul className="space-y-2 text-sm leading-6 text-slate-600">{content.explanation?.map((line) => <li key={line}>• {line}</li>)}</ul><div className="grid gap-3 sm:grid-cols-3">{content.examples?.map((example) => <div key={example.korean} className="rounded-2xl border border-slate-200 p-4"><p lang="ko" className="font-black">{example.korean}</p><p className="mt-2 text-sm text-slate-500">{example.vietnamese}</p></div>)}</div><p className="flex gap-3 rounded-2xl bg-amber-50 p-4 text-sm leading-6 text-amber-900"><CircleAlert className="mt-0.5 shrink-0" size={18}/><span><strong>Lỗi thường gặp:</strong> {content.commonMistake}</span></p><fieldset className="rounded-2xl border border-brand-100 p-5"><legend className="px-2 font-black text-ink">Kiểm tra nhanh</legend><p className="mb-4 text-sm text-slate-600">{question.prompt}</p><div className="space-y-2">{question.options?.map((option) => <label key={option} className="flex min-h-12 cursor-pointer items-center gap-3 rounded-xl border border-slate-200 px-4 hover:bg-slate-50"><input type="radio" name="grammar-quick-check" value={option} checked={response.answer === option} onChange={() => onChange({ ...response, answer: option })}/><span lang="ko">{option}</span></label>)}</div>{response.answer && <Feedback correct={response.answer === question.correctAnswer} explanation={question.explanation} />}</fieldset></div>
}

function QuestionStep({ content, response, onChange, showAudio = false }) {
  const answers = response.answers || {}
  const transcriptVisible = transcriptState({ hasAudio: showAudio, submitted: response.submitted, hintUsed: response.hintUsed }) !== 'HIDDEN'
  const select = (id, value) => onChange({ ...response, answers: { ...answers, [id]: value } })
  return <div className="space-y-5">{content.voiceLabel && <p className="badge bg-sky-50 text-sky-700">{content.voiceLabel}</p>}{showAudio && !transcriptVisible && <button type="button" onClick={() => onChange({ ...response, hintUsed: true })} className="inline-flex min-h-11 items-center gap-2 rounded-xl px-3 text-sm font-bold text-brand-700 hover:bg-brand-50"><Lightbulb size={17}/>Xem gợi ý transcript</button>}{content.questions?.map((question, index) => <fieldset key={question.id} className="rounded-2xl border border-slate-200 p-5"><legend className="px-2 text-sm font-black text-brand-700">Câu {index + 1}</legend>{showAudio && <div className="mb-4"><AudioButton text={question.audioText} label="Phát câu nghe" /></div>}{showAudio && transcriptVisible && <Transcript text={question.transcript || question.audioText} submitted={response.submitted}/>}<p className="mb-4 font-bold text-ink">{question.prompt}</p><div className="grid gap-2">{question.options?.map((option) => <label key={option} className="flex min-h-12 cursor-pointer items-center gap-3 rounded-xl border border-slate-200 px-4 hover:bg-slate-50"><input type="radio" name={question.id} value={option} checked={answers[question.id] === option} onChange={() => select(question.id, option)}/><span>{option}</span></label>)}</div></fieldset>)}</div>
}

function ReadingStep({ content, response, onChange }) {
  return <div className="space-y-6"><div className="rounded-2xl bg-slate-900 p-5 text-white sm:p-6" lang="ko">{content.dialogue?.map((line, index) => <p className={index ? 'mt-3' : ''} key={`${line.speaker}-${index}`}><strong className="mr-3 text-mint">{line.speaker}</strong>{line.text}</p>)}</div><QuestionStep content={content} response={response} onChange={onChange}/></div>
}

function SpeakingStep({ content, response, onChange }) {
  const recorderRef = useRef(null)
  const chunksRef = useRef([])
  const streamRef = useRef(null)
  const [recording, setRecording] = useState(false)
  const [audioUrl, setAudioUrl] = useState('')
  const [error, setError] = useState('')
  useEffect(() => () => { streamRef.current?.getTracks().forEach((track) => track.stop()); if (audioUrl) URL.revokeObjectURL(audioUrl) }, [audioUrl])
  const startRecording = async () => {
    setError('')
    if (!navigator.mediaDevices?.getUserMedia || !window.MediaRecorder) { setError('Trình duyệt chưa hỗ trợ ghi âm. Bạn có thể tự đọc thành tiếng rồi xác nhận đã luyện.'); return }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true }); streamRef.current = stream; chunksRef.current = []
      const recorder = new MediaRecorder(stream); recorderRef.current = recorder
      recorder.ondataavailable = (event) => { if (event.data.size) chunksRef.current.push(event.data) }
      recorder.onstop = () => { const blob = new Blob(chunksRef.current, { type: recorder.mimeType || 'audio/webm' }); if (audioUrl) URL.revokeObjectURL(audioUrl); setAudioUrl(URL.createObjectURL(blob)); stream.getTracks().forEach((track) => track.stop()); onChange({ ...response, practiceCount: (response.practiceCount || 0) + 1 }) }
      recorder.start(); setRecording(true)
    } catch { setError('Không thể sử dụng microphone. Bạn có thể tự đọc thành tiếng rồi xác nhận đã luyện.') }
  }
  return <div className="space-y-6"><div className="rounded-2xl bg-brand-50 p-5"><p className="text-sm font-bold text-brand-700">Câu mẫu</p><p lang="ko" className="mt-2 text-xl font-black">{content.sampleText}</p><div className="mt-4"><AudioButton text={content.sampleText} label="Nghe câu mẫu" /></div></div><ol className="space-y-2 text-sm leading-6 text-slate-600">{content.instructions?.map((item, index) => <li key={item}><strong className="mr-2 text-brand-700">{index + 1}.</strong>{item}</li>)}</ol><div className="flex flex-wrap gap-3">{recording ? <button type="button" onClick={() => { recorderRef.current?.stop(); setRecording(false) }} className="btn-secondary"><Square size={17}/>Dừng ghi âm</button> : <button type="button" onClick={startRecording} className="btn-primary"><Mic size={17}/>Bắt đầu ghi âm</button>}{audioUrl && <audio controls src={audioUrl} aria-label="Nghe lại bản ghi tự luyện" className="max-w-full" />}</div>{error && <p role="status" className="rounded-xl bg-amber-50 p-3 text-sm text-amber-800">{error}</p>}<label className="flex min-h-12 cursor-pointer items-center gap-3 rounded-2xl border border-slate-200 p-4"><input type="checkbox" checked={response.practiceCompleted === true} onChange={(event) => onChange({ ...response, practiceCompleted: event.target.checked })}/><span className="font-bold">Tôi đã tự luyện nói câu giới thiệu</span></label><p className="text-sm text-slate-500">{content.notice}</p></div>
}

function WritingStep({ content, response, onChange }) {
  const evaluation = evaluateStep({ type: 'WRITING', required: true, content }, response)
  const hasText = Boolean(String(response.text || '').trim())
  return <div className="space-y-5"><p className="text-lg font-bold text-ink">{content.prompt}</p><div className="rounded-2xl bg-slate-50 p-4"><p className="text-xs font-bold uppercase tracking-wide text-slate-400">Câu mẫu tham khảo</p><p lang="ko" className="mt-2 text-xl font-black">{content.example}</p></div><div><label htmlFor="lesson-writing" className="mb-2 block text-sm font-bold text-ink">Câu giới thiệu của bạn</label><textarea id="lesson-writing" rows="4" value={response.text || ''} onChange={(event) => onChange({ ...response, text: event.target.value })} className="field min-h-32" placeholder="저는 ...예요." /></div><div className="rounded-2xl bg-amber-50 p-4"><p className="flex items-center gap-2 font-bold text-amber-900"><Lightbulb size={18}/>Gợi ý</p><ul className="mt-2 space-y-1 text-sm text-amber-900">{content.hints?.map((hint) => <li key={hint}>• {hint}</li>)}</ul></div>{hasText && <div className={`rounded-xl p-4 text-sm ${evaluation.valid ? 'bg-emerald-50 text-emerald-800' : 'bg-amber-50 text-amber-900'}`}>{evaluation.valid ? 'Câu của bạn có cấu trúc cơ bản phù hợp. Đây là kiểm tra theo quy tắc, chưa phải chấm chính xác toàn diện.' : 'Hãy kiểm tra lại 저는 và đuôi 예요/이에요 rồi thử tiếp.'}</div>}</div>
}

function QuizStep({ content, response, onChange }) {
  const answers = response.answers || {}
  const hints = response.hintedQuestions || {}
  const setAnswer = (id, value) => onChange({ ...response, answers: { ...answers, [id]: value } })
  const reveal = (id) => onChange({ ...response, hintedQuestions: { ...hints, [id]: true } })
  return <div className="space-y-5">{content.questions?.map((question, index) => {
    const transcriptVisible = transcriptState({ hasAudio: Boolean(question.audioText), submitted: response.submitted, hintUsed: hints[question.id] }) !== 'HIDDEN'
    return <fieldset key={question.id} className="rounded-2xl border border-slate-200 p-5"><legend className="px-2 text-sm font-black text-brand-700">Câu {index + 1}</legend>{question.audioText && <div className="mb-4"><AudioButton text={question.audioText} label="Phát câu nghe" /></div>}{question.audioText && !transcriptVisible && <button type="button" onClick={() => reveal(question.id)} className="mb-4 inline-flex min-h-11 items-center gap-2 rounded-xl px-3 text-sm font-bold text-brand-700 hover:bg-brand-50"><Lightbulb size={17}/>Xem gợi ý transcript</button>}{question.audioText && transcriptVisible && <Transcript text={question.transcript || question.audioText} submitted={response.submitted}/>} {!question.audioText && question.context && <p lang="ko" className="mb-4 rounded-xl bg-slate-50 p-4">{question.context}</p>}<p className="mb-4 font-bold">{question.prompt}</p>{question.type === 'fill_text' ? <><label className="sr-only" htmlFor={question.id}>Câu trả lời</label><input id={question.id} className="field" value={answers[question.id] || ''} placeholder={question.placeholder} onChange={(event) => setAnswer(question.id, event.target.value)}/></> : <div className="grid gap-2">{question.options?.map((option) => <label key={option} className="flex min-h-12 cursor-pointer items-center gap-3 rounded-xl border border-slate-200 px-4 hover:bg-slate-50"><input type="radio" name={question.id} checked={answers[question.id] === option} onChange={() => setAnswer(question.id, option)}/><span>{option}</span></label>)}</div>}</fieldset>
  })}</div>
}

function SummaryStep({ content, summary }) {
  return <div className="space-y-6"><div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4"><SummaryMetric label="Bước đã hoàn thành" value={`${summary.completedSteps}/${summary.totalSteps - 1}`} /><SummaryMetric label="Tổng kết hoạt động" value={`${summary.correct}/${summary.total} lượt đúng`} /><SummaryMetric label="Bài kiểm tra cuối bài" value={`${summary.quizCorrect}/${summary.quizTotal} câu đúng`} /><SummaryMetric label="Từ vựng đã học" value={`${content.vocabularyCount || 0} từ`} /></div><div><h3 className="text-lg font-black">Bạn đã luyện tập</h3><div className="mt-3 flex flex-wrap gap-2">{summary.skills.map((skill) => <span className="badge bg-brand-50 text-brand-700" key={skill}>{skill}</span>)}</div></div><div><h3 className="text-lg font-black">Điểm cần ghi nhớ</h3><ul className="mt-3 space-y-2">{content.reviewPoints?.map((item) => <li className="flex gap-3 text-sm leading-6" key={item}><CheckCircle2 className="mt-0.5 shrink-0 text-emerald-600" size={18}/>{item}</li>)}</ul></div><div><h3 className="text-lg font-black">Phản hồi bài kiểm tra cuối bài ({summary.quizTotal} câu)</h3><div className="mt-3 space-y-3">{summary.quizResults.map((item, index) => <article key={item.id} className={`rounded-2xl border p-4 ${item.correct ? 'border-emerald-200 bg-emerald-50' : 'border-amber-200 bg-amber-50'}`}><div className="flex items-start gap-3">{item.correct ? <CheckCircle2 className="mt-0.5 shrink-0 text-emerald-600" size={19}/> : <XCircle className="mt-0.5 shrink-0 text-amber-700" size={19}/>}<div><p className="font-bold">Câu {index + 1}: {item.prompt}</p><p className="mt-1 text-sm">Bạn chọn: <strong>{item.selected || 'Chưa trả lời'}</strong></p>{!item.correct && <p className="mt-1 text-sm">Đáp án: <strong>{item.correctAnswer}</strong></p>}<p className="mt-2 text-sm leading-6 text-slate-600">{item.explanation}</p></div></div></article>)}</div></div>{summary.wrongQuestions.length ? <div className="rounded-2xl bg-amber-50 p-5"><h3 className="font-black text-amber-900">Cần ôn lại</h3><ul className="mt-2 space-y-1 text-sm text-amber-900">{summary.wrongQuestions.map((item) => <li key={item}>• {item}</li>)}</ul></div> : <div className="rounded-2xl bg-emerald-50 p-5 text-emerald-800"><p className="font-black">Bạn đã trả lời đúng toàn bộ phần kiểm tra cuối bài.</p></div>}</div>
}

function Transcript({ text, submitted }) { return <div className="mb-4 rounded-xl bg-amber-50 p-3"><p className="text-xs font-bold uppercase tracking-wide text-amber-700">Transcript {submitted ? 'sau khi hoàn thành' : 'đã dùng làm gợi ý'}</p><p lang="ko" className="mt-1 text-amber-950">{text}</p></div> }
function SummaryMetric({ label, value }) { return <div className="rounded-2xl bg-slate-50 p-4"><p className="text-xs font-bold uppercase tracking-wide text-slate-400">{label}</p><p className="mt-2 text-xl font-black">{value}</p></div> }
function Feedback({ correct, explanation }) { return <p role="status" className={`mt-4 rounded-xl p-3 text-sm ${correct ? 'bg-emerald-50 text-emerald-800' : 'bg-amber-50 text-amber-900'}`}>{correct ? 'Chính xác. ' : 'Chưa đúng. '}{explanation}</p> }
