// THREAD-25: turns what was read from a tag photo into rows for the entry form.
// Every row stays a normal, editable form row. Rows we're not sure about get a "check" message,
// which the form shows in amber until the user picks the material.

export function prefillFromResult(result) {
  const items = result?.items ?? []
  if (items.length === 0) return null // nothing read: leave the form as it is

  const rows = items.map((item) => {
    const percentage = String(item.percentage)
    if (item.confidence === 'UNKNOWN') {
      // Leave the material empty so it can't be submitted by accident
      return {
        material: '',
        percentage,
        check: `Please check this one: we didn't recognise “${item.matchedText}”. Choose the material yourself.`,
      }
    }
    if (item.confidence === 'FUZZY') {
      return { material: item.material, percentage, check: `Please check this one: the tag said “${item.matchedText}”.` }
    }
    return { material: item.material, percentage }
  })

  return { rows, warnings: result.warnings ?? [] }
}