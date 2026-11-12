// THREAD-9: one material dropdown row. Materials already picked in other rows
// (takenNames) stay visible but can't be selected again.
export default function MaterialSelect({ value, onChange, materials, takenNames = [], disabled = false }) {
  return (
    <select
      aria-label="Material"
      value={value}
      onChange={(e) => onChange(e.target.value)}
      disabled={disabled}
      required
      style={{ flex: 2 }}
    >
      <option value="">{disabled ? 'Materials unavailable' : 'Select a material'}</option>
      {materials.map((material) => {
        const taken = takenNames.includes(material.name)
        return (
          <option key={material.id} value={material.name} disabled={taken}>
            {taken ? `${material.name} (already added)` : material.name}
          </option>
        )
      })}
    </select>
  )
}

// Shown once above the rows when the dropdown has nothing to offer.
export function MaterialsNotice({ status }) {
  if (status === 'loading') return <p role="status">Loading materials...</p>
  if (status === 'empty') {
    return <p role="alert">No materials are available yet. Please try again later.</p>
  }
  if (status === 'error') {
    return <p role="alert">Couldn&apos;t load materials. Check the backend is running and refresh the page.</p>
  }
  return null
}
