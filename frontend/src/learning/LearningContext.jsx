import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { getLearningLevel, selectLearningLevel } from '../api/learningApi'

const LearningContext = createContext(null)

export function LearningProvider({ children }) {
  const [level, setLevel] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const refreshLevel = useCallback(async () => {
    setLoading(true)
    setError('')
    try { setLevel(await getLearningLevel()) }
    catch (err) { setError(err.message) }
    finally { setLoading(false) }
  }, [])

  useEffect(() => { refreshLevel() }, [refreshLevel])

  const chooseLevel = useCallback(async (topikLevel) => {
    setError('')
    const result = await selectLearningLevel(topikLevel)
    setLevel(result)
    return result
  }, [])

  const value = useMemo(() => ({ level, loading, error, chooseLevel, refreshLevel }), [level, loading, error, chooseLevel, refreshLevel])
  return <LearningContext.Provider value={value}>{children}</LearningContext.Provider>
}

export function useLearning() {
  const context = useContext(LearningContext)
  if (!context) throw new Error('useLearning phải được dùng trong LearningProvider')
  return context
}
