import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { apiDelete, apiGet } from '../api/client'
import { ratingBand } from '../scoring/ratingBand'
import { formatDateTime, materialsSummary } from '../utils/formatScan'

function ScoreBadge({ label, score }) {
  const band = ratingBand(score)
  return (
    <span className={`score-badge tone-${band.tone}`}>
      {label} <strong>{score}</strong> {band.label}
    </span>
  )
}

// THREAD-20: saved scans from GET /api/scans, newest first (the backend does the ordering).
// Clicking one reopens it on the results page at /results/:id.
// THREAD-21: each scan has a Delete button, which asks for confirmation before calling
// DELETE /api/scans/:id.
// THREAD-27: history is private, so the backend answers 401 when nobody is logged in.
export default function HistoryPage() {
  const [state, setState] = useState({ status: 'loading', scans: [], error: null })
  // THREAD-21: the scan being confirmed or deleted, and the last delete error
  const [deleting, setDeleting] = useState({ id: null, status: 'idle', error: null })

  useEffect(() => {
    let cancelled = false
    apiGet('/api/scans')
      .then((scans) => {
        if (!cancelled) setState({ status: 'ready', scans, error: null })
      })
      .catch((error) => {
        if (!cancelled) setState({ status: 'error', scans: [], error })
      })
    return () => {
      cancelled = true
    }
  }, [])

  const removeFromList = (id) =>
    setState((current) => ({ ...current, scans: current.scans.filter((scan) => scan.id !== id) }))

  const askToDelete = (id) => setDeleting({ id, status: 'confirming', error: null })
  const cancelDelete = () => setDeleting({ id: null, status: 'idle', error: null })

  const confirmDelete = (id) => {
    setDeleting({ id, status: 'deleting', error: null })
    apiDelete(`/api/scans/${id}`)
      .then(() => {
        removeFromList(id)
        setDeleting({ id: null, status: 'idle', error: null })
      })
      .catch((error) => {
        if (error.status === 404) {
          // Already gone (e.g. deleted in another tab), so just drop it from the list
          removeFromList(id)
          setDeleting({ id: null, status: 'idle', error: null })
        } else {
          setDeleting({ id, status: 'error', error })
        }
      })
  }

  return (
    <section>
      <h2>History</h2>

      {state.status === 'loading' && (
        <div className="loading" role="status">
          <span className="spinner" aria-hidden="true" />
          Loading your saved scans...
        </div>
      )}

      {state.status === 'error' && state.error?.status === 401 && (
        <p className="login-needed">
          Your saved scans are private to your account. <Link to="/login">Log in</Link> or{' '}
          <Link to="/register">create an account</Link> to see them.
        </p>
      )}

      {state.status === 'error' && state.error?.status !== 401 && (
        <div className="results-error" role="alert">
          <p>We couldn&apos;t load your saved scans. {state.error?.message}</p>
        </div>
      )}

      {state.status === 'ready' && state.scans.length === 0 && (
        <p>
          You haven&apos;t saved any scans yet. <Link to="/">Score an item</Link> and press Save to
          see it here.
        </p>
      )}

      {state.status === 'ready' && state.scans.length > 0 && (
        <ul className="history-list" aria-label="Saved scans">
          {state.scans.map((scan) => {
            const summary = materialsSummary(scan.materials)
            const isThis = deleting.id === scan.id
            return (
              <li key={scan.id} className="history-row">
                <Link to={`/results/${scan.id}`} className="history-item">
                  <span className="history-materials">{summary}</span>
                  <time className="history-date" dateTime={scan.createdAt}>
                    {formatDateTime(scan.createdAt)}
                  </time>
                  <span className="history-scores">
                    <ScoreBadge label="Sustainability" score={scan.sustainabilityScore} />
                    <ScoreBadge label="Health" score={scan.healthScore} />
                  </span>
                </Link>

                {!isThis && (
                  <button
                    type="button"
                    className="delete-button"
                    aria-label={`Delete scan: ${summary}`}
                    onClick={() => askToDelete(scan.id)}
                  >
                    Delete
                  </button>
                )}

                {isThis && (
                  <div className="delete-confirm" role="group" aria-label="Confirm delete">
                    <p>
                      {deleting.status === 'error'
                        ? `We couldn't delete this scan. ${deleting.error?.message}`
                        : 'Delete this scan? This can’t be undone.'}
                    </p>
                    <button
                      type="button"
                      className="danger-button"
                      onClick={() => confirmDelete(scan.id)}
                      disabled={deleting.status === 'deleting'}
                    >
                      {deleting.status === 'deleting' && 'Deleting...'}
                      {deleting.status === 'confirming' && 'Yes, delete'}
                      {deleting.status === 'error' && 'Try again'}
                    </button>
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={cancelDelete}
                      disabled={deleting.status === 'deleting'}
                    >
                      Cancel
                    </button>
                  </div>
                )}
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}