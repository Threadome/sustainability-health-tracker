import { useState } from 'react'
import { Link } from 'react-router-dom'
import { apiPost } from '../api/client'

// THREAD-19: saves the scored item with POST /api/scans. The backend works the scores out
// again from the materials, so only the materials are sent. The button is disabled while
// saving and after a successful save, so one click can't create two scans.
export default function SaveScanButton({ materials }) {
  const [state, setState] = useState({ status: 'idle', error: null })

  async function save() {
    setState({ status: 'saving', error: null })
    try {
      await apiPost('/api/scans', { materials })
      setState({ status: 'saved', error: null })
    } catch (err) {
      setState({ status: 'error', error: err })
    }
  }

  const { status, error } = state
  const label = { saving: 'Saving...', saved: 'Saved' }[status] || 'Save scan'

  return (
    <div className="save-scan">
      <button
        type="button"
        className="primary-button"
        onClick={save}
        disabled={status === 'saving' || status === 'saved'}
      >
        {label}
      </button>
      {status === 'saved' && (
        <p className="save-confirmation" role="status">
          Scan saved! You can find it in your <Link to="/history">history</Link>.
        </p>
      )}
      {status === 'error' && (
        <p className="save-error" role="alert">
          We couldn&apos;t save this scan. {error?.message}
        </p>
      )}
    </div>
  )
}
