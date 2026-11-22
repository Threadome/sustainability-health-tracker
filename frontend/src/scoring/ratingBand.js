// THREAD-18: the rating bands from docs/scoring-rubric.md ("shown in the app next to every score").
const BANDS = [
  { min: 80, label: 'Excellent', tone: 'excellent' },
  { min: 60, label: 'Good', tone: 'good' },
  { min: 40, label: 'Fair', tone: 'fair' },
  { min: 20, label: 'Poor', tone: 'poor' },
  { min: 0, label: 'Very poor', tone: 'very-poor' },
]

// Returns { label, tone } for a 0-100 score. tone is used as a CSS class suffix.
export function ratingBand(score) {
  return BANDS.find((band) => score >= band.min) || BANDS[BANDS.length - 1]
}

// 90 -> "90", 33.333 -> "33.3"
export function formatNumber(value) {
  return Number.isInteger(value) ? String(value) : value.toFixed(1)
}