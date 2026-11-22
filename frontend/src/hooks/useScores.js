import { useEffect, useState } from 'react'
import { apiPost } from '../api/client'

// THREAD-18: sends the item's materials to POST /api/scores (THREAD-16/17).
// status is 'idle' (no materials given), 'loading', 'ready' or 'error'.
// When ready, data is { sustainabilityScore, healthScore, breakdown: [...] }.
export default function useScores(materials) {
  const [state, setState] = useState({ status: materials ? 'loading' : 'idle', data: null, error: null })

  useEffect(() => {
    if (!materials) return undefined
    let cancelled = false
    setState({ status: 'loading', data: null, error: null })

    apiPost('/api/scores', { materials })
      .then((data) => {
        if (!cancelled) setState({ status: 'ready', data, error: null })
      })
      .catch((err) => {
        if (!cancelled) setState({ status: 'error', data: null, error: err })
      })

    return () => {
      cancelled = true
    }
  }, [materials])

  return state
}