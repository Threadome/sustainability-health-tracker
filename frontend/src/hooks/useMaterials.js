import { useEffect, useState } from 'react'
import { apiGet } from '../api/client'

// THREAD-9: loads the materials reference table once, for the material dropdowns.
// status is 'loading', 'ready', 'empty' (API returned no rows) or 'error' (request failed).
export default function useMaterials() {
  const [state, setState] = useState({ status: 'loading', materials: [] })

  useEffect(() => {
    let cancelled = false

    apiGet('/api/materials')
      .then((data) => {
        if (cancelled) return
        const materials = Array.isArray(data) ? data : []
        setState({ status: materials.length > 0 ? 'ready' : 'empty', materials })
      })
      .catch(() => {
        if (!cancelled) setState({ status: 'error', materials: [] })
      })

    return () => {
      cancelled = true
    }
  }, [])

  return state
}
