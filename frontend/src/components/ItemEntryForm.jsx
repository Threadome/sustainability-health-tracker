import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import useMaterials from '../hooks/useMaterials'
import MaterialSelect, { MaterialsNotice } from './MaterialSelect'

const EMPTY_ROW = { material: '', percentage: '' }

// THREAD-25: initialRows (optional) pre-fills the form from a tag photo. Each row is
// { material, percentage, check? }. A row with "check" is shown in amber with that message until the
// user changes its material. prefillWarnings are the notes from reading the tag, shown above the rows.
// Everything stays editable, and submitting works exactly like manual entry.
function ItemEntryForm({ initialRows, prefillWarnings = [] }) {
  const prefilled = Boolean(initialRows?.length)
  const [rows, setRows] = useState(() => (prefilled ? initialRows.map((row) => ({ ...row })) : [{ ...EMPTY_ROW }]))
  const navigate = useNavigate()
  const materials = useMaterials()
  const formRef = useRef(null)

  // Bring the filled-in form into view so the user sees it straight after reading the tag
  useEffect(() => {
    if (prefilled) formRef.current?.scrollIntoView?.({ behavior: 'smooth', block: 'start' })
  }, [prefilled])

  const total = rows.reduce((sum, row) => {
    const value = parseFloat(row.percentage)
    return sum + (isNaN(value) ? 0 : value)
  }, 0)

  const isTotalValid = Math.abs(total - 100) < 0.01

  function updateRow(index, field, value) {
    setRows((prev) =>
      prev.map((row, i) => {
        if (i !== index) return row
        const updated = { ...row, [field]: value }
        // Choosing the material means the user has checked it
        if (field === 'material') delete updated.check
        return updated
      }),
    )
  }

  function addRow() {
    setRows((prev) => [...prev, { ...EMPTY_ROW }])
  }

  function removeRow(index) {
    if (rows.length === 1) return
    setRows((prev) => prev.filter((_, i) => i !== index))
  }

  function handleSubmit(e) {
    e.preventDefault()
    if (!isTotalValid) return

    const materials = rows.map((row) => ({
      material: row.material,
      percentage: parseFloat(row.percentage),
    }))

    navigate('/results', { state: { materials } })
  }

  return (
    <form ref={formRef} onSubmit={handleSubmit} style={{ fontFamily: 'sans-serif', maxWidth: 480 }}>
      <h2>Enter fabric materials</h2>
      <MaterialsNotice status={materials.status} />

      {prefilled && (
        <div className="prefill-banner" role="status">
          <p>We filled this in from your photo. Please check it before calculating.</p>
          {prefillWarnings.length > 0 && (
            <ul aria-label="Things to check">
              {prefillWarnings.map((warning, i) => (
                <li key={i}>{warning}</li>
              ))}
            </ul>
          )}
        </div>
      )}

      {rows.map((row, index) => (
        <div key={index} className={`entry-row${row.check ? ' check' : ''}`}>
          <div style={{ display: 'flex', gap: '0.5rem' }}>
            <MaterialSelect
              value={row.material}
              onChange={(value) => updateRow(index, 'material', value)}
              materials={materials.materials}
              takenNames={rows.filter((_, i) => i !== index).map((r) => r.material)}
              disabled={materials.status !== 'ready'}
            />
            <input
              type="number"
              placeholder="%"
              min="0"
              max="100"
              value={row.percentage}
              onChange={(e) => updateRow(index, 'percentage', e.target.value)}
              style={{ flex: 1 }}
            />
            <button type="button" onClick={() => removeRow(index)} disabled={rows.length === 1}>
              Remove
            </button>
          </div>
          {row.check && <p className="entry-row-flag">{row.check}</p>}
        </div>
      ))}

      <button type="button" onClick={addRow} style={{ marginBottom: '1rem' }}>
        + Add material
      </button>

      <p style={{ color: isTotalValid ? 'green' : 'orange' }}>
        Total: {total}% {isTotalValid ? '✓' : '(must equal 100%)'}
      </p>

      <button type="submit" disabled={!isTotalValid}>
        Get scores
      </button>
    </form>
  )
}

export default ItemEntryForm