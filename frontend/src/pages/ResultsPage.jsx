import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { apiPost } from '../api/client'
import ScoreBreakdown from '../components/ScoreBreakdown'
import ScoreCard from '../components/ScoreCard'
import useScores from '../hooks/useScores'

// THREAD-18: the page users see after scoring an item. The entry form sends the item's
// materials here in the router state ({ materials: [{ material, percentage }, ...] }).
export default function ResultsPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const materials = location.state?.materials || null
  const { status, data, error } = useScores(materials)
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

  if (status === 'idle') {
    return (
      <section>
        <h2>Results</h2>
        <p>No item has been scored yet. Enter an item&apos;s materials to see its scores.</p>
        {checkAnother}
      </section>
    )
  }

  if (status === 'loading') {
    return (
      <section>
        <h2>Results</h2>
        <div className="loading" role="status">
          <span className="spinner" aria-hidden="true" />
          Calculating your scores...
        </div>
      </section>
    )
  }

  if (status === 'error') {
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
        {checkAnother}
      </section>
    )
  }

  return (
    <section>
      <h2>Results</h2>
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
        {checkAnother}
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
      </div>

      {save.status === 'saved' && (
        <p className="save-message saved" role="status">
          Scan saved. You can find it in your <Link to="/history">history</Link>.
        </p>
      )}
      {save.status === 'error' && (
        <p className="save-message failed" role="alert">
          We couldn&apos;t save this scan. {save.error?.message} Please try again.
        </p>
      )}
    </section>
  )
}