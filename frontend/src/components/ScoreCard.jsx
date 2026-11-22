import { ratingBand } from '../scoring/ratingBand'

// THREAD-18: one big score (0-100) with its rubric label, e.g. "65 / 100 Good".
export default function ScoreCard({ title, score, description }) {
  const band = ratingBand(score)

  return (
    <article className={`score-card tone-${band.tone}`} aria-label={`${title} score`}>
      <h3>{title}</h3>
      <p className="score-value">
        <span className="score-number">{score}</span>
        <span className="score-max"> / 100</span>
      </p>
      <p className="score-band">{band.label}</p>
      {description && <p className="score-description">{description}</p>}
    </article>
  )
}