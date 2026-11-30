import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { apiPost } from '../api/client'
import ScoreBreakdown from '../components/ScoreBreakdown'
import ScoreCard from '../components/ScoreCard'
import useSavedScan from '../hooks/useSavedScan'
import useScores from '../hooks/useScores'
import { formatDateTime } from '../utils/formatScan'

// THREAD-18: the page users see after scoring an item. It shows either
// - a new item: the entry form sends its materials in the router state
//   ({ materials: [{ material, percentage }, ...] }), or
// - a saved scan (THREAD-20): /results/:id loads the scan from GET /api/scans/:id and
//   re-scores its materials to get the written breakdown.
// THREAD-27: saving and opening saved scans need a logged-in user (the backend answers 401).
export default function ResultsPage() {
  const { id } = useParams()
  const location = useLocation()
  const navigate = useNavigate()
  const saved = useSavedScan(id)
  const materials = id ? saved.data?.materials || null : location.state?.materials || null
  const scores = useScores(materials)

  // THREAD-19: 'unsaved' | 'saving' | 'saved' | 'error'
  const [save, setSave] = useState({ status: 'unsaved', error: null })

  const saveScan = () => {
    setSave({ status: 'saving', error: null })
    apiPost('/api/scans', { materials })
      .then(() => setSave({ status: 'saved', error: null }))
      .catch((err) => setSave({ status: 'error', error: err }))
  }

  const checkAnother = (
    <button type="button" className="primary-button" onClick={() => navigate('/')}>
      Check another item
    </button>
  )

  const backToHistory = (
    <button type="button" className="secondary-button" onClick={() => navigate('/history')}>
      Back to history
    </button>
  )

  if (id && saved.status === 'error') {
    return (
      <section>
        <h2>Results</h2>
        <div className="results-error" role="alert">
          <p>We couldn&apos;t open this scan. {saved.error?.message}</p>
          {saved.error?.status === 401 && (
            <p>
              <Link to="/login">Log in</Link> to open your saved scans.
            </p>
          )}
        </div>
        <div className="results-actions">
          {backToHistory}
          {checkAnother}
        </div>
      </section>
    )
  }

  if (scores.status === 'idle' && !id) {
    return (
      <section>
        <h2>Results</h2>
        <p>No item has been scored yet. Enter an item&apos;s materials to see its scores.</p>
        {checkAnother}
      </section>
    )
  }

  // A saved scan is 'idle' here until GET /api/scans/:id has answered
  if (scores.status === 'loading' || scores.status === 'idle') {
    return (
      <section>
        <h2>Results</h2>
        <div className="loading" role="status">
          <span className="spinner" aria-hidden="true" />
          {id ? 'Loading your saved scan...' : 'Calculating your scores...'}
        </div>
      </section>
    )
  }

  if (scores.status === 'error') {
    const error = scores.error
    return (
      <section>
        <h2>Results</h2>
        <div className="results-error" role="alert">
          <p>We couldn&apos;t score this item. {error?.message}</p>
          {error?.details?.length > 0 && (
            <ul>
              {error.details.map((detail) => (
                <li key={detail}>{detail}</li>
              ))}
            </ul>
          )}
        </div>
        <div className="results-actions">
          {id && backToHistory}
          {checkAnother}
        </div>
      </section>
    )
  }

  const data = scores.data
  return (
    <section>
      <h2>Results</h2>
      {id && (
        <p className="saved-note">
          Saved scan from{' '}
          <time dateTime={saved.data.createdAt}>{formatDateTime(saved.data.createdAt)}</time>
        </p>
      )}

      <div className="score-cards">
        <ScoreCard
          title="Sustainability"
          score={data.sustainabilityScore}
          description="How kind the materials are to the planet."
        />
        <ScoreCard
          title="Health"
          score={data.healthScore}
          description="How kind the materials are to your skin and body."
        />
      </div>

      <ScoreBreakdown breakdown={data.breakdown} />

      <div className="results-actions">
        {id && backToHistory}
        {checkAnother}
        {!id && (
          <button
            type="button"
            className="secondary-button"
            onClick={saveScan}
            disabled={save.status === 'saving' || save.status === 'saved'}
          >
            {save.status === 'saving' && 'Saving...'}
            {save.status === 'saved' && 'Saved'}
            {(save.status === 'unsaved' || save.status === 'error') && 'Save'}
          </button>
        )}
      </div>

      {save.status === 'saved' && (
        <p className="save-message saved" role="status">
          Scan saved. You can find it in your <Link to="/history">history</Link>.
        </p>
      )}
      {save.status === 'error' && save.error?.status === 401 && (
        <p className="save-message failed" role="alert">
          Saved scans belong to your account. <Link to="/login">Log in</Link> or{' '}
          <Link to="/register">register</Link> to save scans to your history.
        </p>
      )}
      {save.status === 'error' && save.error?.status !== 401 && (
        <p className="save-message failed" role="alert">
          We couldn&apos;t save this scan. {save.error?.message} Please try again.
        </p>
      )}
    </section>
  )
}