// Dates arrive as "2026-12-05". Adding a time keeps the browser from shifting the day for time zones.
export function formatDate(iso) {
  return new Date(`${iso}T00:00:00`).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })
}

export function formatRange(start, end) {
  return start === end ? formatDate(start) : `${formatDate(start)} to ${formatDate(end)}`
}

// Today as YYYY-MM-DD in the browser's time zone (used as the earliest start date).
export function todayIso() {
  return new Date().toLocaleDateString('en-CA')
}
