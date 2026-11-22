import { formatNumber, ratingBand } from '../scoring/ratingBand'

// THREAD-18: the written breakdown from THREAD-17. One entry per material, showing its
// part of both scores. A reason is only sent by the backend when that score is below 50.
export default function ScoreBreakdown({ breakdown }) {
  return (
    <section className="breakdown" aria-labelledby="breakdown-heading">
      <h3 id="breakdown-heading">Why these scores?</h3>
      <p className="breakdown-intro">
        Each material counts in proportion to how much of the item it makes up.
      </p>
      <ul className="breakdown-list">
        {breakdown.map((row) => (
          <li key={row.material} className="breakdown-item">
            <h4>
              {row.material} <span className="breakdown-percentage">{formatNumber(row.percentage)}%</span>
            </h4>
            {!row.known && (
              <p className="breakdown-unknown">
                We don&apos;t have data on this material yet, so it was given a neutral score.
              </p>
            )}
            <ScoreLine
              label="Sustainability"
              score={row.sustainabilityScore}
              contribution={row.sustainabilityContribution}
              reason={row.sustainabilityReason}
            />
            <ScoreLine
              label="Health"
              score={row.healthScore}
              contribution={row.healthContribution}
              reason={row.healthReason}
            />
          </li>
        ))}
      </ul>
    </section>
  )
}

function ScoreLine({ label, score, contribution, reason }) {
  return (
    <div className="breakdown-line">
      <p>
        <strong>{label}:</strong> {score}/100 ({ratingBand(score).label}), adds{' '}
        {formatNumber(contribution)} points
      </p>
      {reason && <p className="breakdown-reason">{reason}</p>}
    </div>
  )
}