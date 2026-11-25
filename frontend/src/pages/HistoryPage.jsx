import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { apiGet } from '../api/client'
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
export default function HistoryPage() {
  const [state, setState] = useState({ status: 'loading', scans: [], error: null })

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

  return (
    <section>
      <h2>History</h2>

      {state.status === 'loading' && (
        <div className="loading" role="status">
          <span className="spinner" aria-hidden="true" />
          Loading your saved scans...
        </div>
      )}

      {state.status === 'error' && (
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
          {state.scans.map((scan) => (
            <li key={scan.id}>
              <Link to={`/results/${scan.id}`} className="history-item">
                <span className="history-materials">{materialsSummary(scan.materials)}</span>
                <time className="history-date" dateTime={scan.createdAt}>
                  {formatDateTime(scan.createdAt)}
                </time>
                <span className="history-scores">
                  <ScoreBadge label="Sustainability" score={scan.sustainabilityScore} />
                  <ScoreBadge label="Health" score={scan.healthScore} />
                </span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
