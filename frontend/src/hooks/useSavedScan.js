import { useEffect, useState } from 'react'
import { apiGet } from '../api/client'

// THREAD-20: loads one saved scan from GET /api/scans/:id.
// status is 'idle' (no id given), 'loading', 'ready' or 'error'.
// When ready, data is { id, materials, sustainabilityScore, healthScore, createdAt }.
export default function useSavedScan(id) {
  const [state, setState] = useState({ status: id ? 'loading' : 'idle', data: null, error: null })

  useEffect(() => {
    if (!id) {
      setState({ status: 'idle', data: null, error: null })
      return undefined
    }
    let cancelled = false
    setState({ status: 'loading', data: null, error: null })

    apiGet(`/api/scans/${encodeURIComponent(id)}`)
      .then((data) => {
        if (!cancelled) setState({ status: 'ready', data, error: null })
      })
      .catch((err) => {
        if (!cancelled) setState({ status: 'error', data: null, error: err })
      })

    return () => {
      cancelled = true
    }
  }, [id])

  return state
}
