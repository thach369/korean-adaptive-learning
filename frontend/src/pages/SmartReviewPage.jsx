import { Navigate, useSearchParams } from 'react-router-dom'

export default function SmartReviewPage() {
  const [searchParams] = useSearchParams()
  const next = new URLSearchParams()
  const recommendationId = searchParams.get('recommendationId')
  const errorEntryId = searchParams.get('errorEntryId')

  if (errorEntryId) {
    next.set('source', 'error')
    next.set('errorEntryId', errorEntryId)
  } else if (recommendationId) {
    next.set('source', 'recommendation')
    next.set('recommendationId', recommendationId)
  } else {
    next.set('source', 'smart-review')
  }

  return <Navigate replace to={`/practice/session?${next.toString()}`} />
}
