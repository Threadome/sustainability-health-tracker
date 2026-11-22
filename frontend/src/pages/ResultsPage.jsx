import { useLocation, useNavigate } from 'react-router-dom'
import SaveScanButton from '../components/SaveScanButton'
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
        <SaveScanButton materials={materials} />
      </div>
    </section>
  )
}