import { formatNumber } from '../scoring/ratingBand'

// THREAD-20: [{ material: 'Cotton', percentage: 90 }, ...] -> "90% Cotton, 10% Elastane"
export function materialsSummary(materials) {
  return materials.map((m) => `${formatNumber(m.percentage)}% ${m.material}`).join(', ')
}

// "2026-11-24T10:15:30Z" -> e.g. "24 Nov 2026, 10:15" in the user's locale and time zone
export function formatDateTime(iso) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(
    new Date(iso),
  )
}
