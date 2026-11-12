import { useState } from 'react'
import useMaterials from '../hooks/useMaterials'
import MaterialSelect, { MaterialsNotice } from './MaterialSelect'

const EMPTY_ROW = { material: '', percentage: '' }

function ItemEntryForm() {
  const [rows, setRows] = useState([{ ...EMPTY_ROW }])
  const [submitState, setSubmitState] = useState({ status: 'idle', message: '' })
  const materials = useMaterials()

  const total = rows.reduce((sum, row) => {
    const val = parseFloat(row.percentage)
    return sum + (isNaN(val) ? 0 : val)
  }, 0)

  const isTotalValid = Math.abs(total - 100) < 0.01

  function updateRow(index, field, value) {
    const next = [...rows]
    next[index] = { ...next[index], [field]: value }
    setRows(next)
  }

  function addRow() {
    setRows([...rows, { ...EMPTY_ROW }])
  }

  function removeRow(index) {
    if (rows.length === 1) return
    setRows(rows.filter((_, i) => i !== index))
  }

  async function handleSubmit(e) {
    e.preventDefault()
    if (!isTotalValid) return

    setSubmitState({ status: 'loading', message: '' })

    const payload = {
      materials: rows.map((row) => ({
        material: row.material,
        percentage: parseFloat(row.percentage),
      })),
    }

    try {
      const res = await fetch('http://localhost:8080/api/items', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      })

      const data = await res.json()

      if (!res.ok) {
        const detail = data.details ? data.details.join(', ') : data.error
        throw new Error(detail || 'Submission failed')
      }

      setSubmitState({ status: 'success', message: 'Item submitted successfully.' })
    } catch (err) {
      setSubmitState({ status: 'error', message: err.message })
    }
  }

  return (
    <form onSubmit={handleSubmit} style={{ fontFamily: 'sans-serif', maxWidth: 480 }}>
      <h2>Enter fabric materials</h2>
      <MaterialsNotice status={materials.status} />

      {rows.map((row, index) => (
        <div key={index} style={{ display: 'flex', gap: '0.5rem', marginBottom: '0.5rem' }}>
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
      ))}

      <button type="button" onClick={addRow} style={{ marginBottom: '1rem' }}>
        + Add material
      </button>

      <p style={{ color: isTotalValid ? 'green' : 'orange' }}>
        Total: {total}% {isTotalValid ? '✓' : '(must equal 100%)'}
      </p>

      <button type="submit" disabled={!isTotalValid || submitState.status === 'loading'}>
        {submitState.status === 'loading' ? 'Submitting...' : 'Submit'}
      </button>

      {submitState.status === 'success' && <p style={{ color: 'green' }}>{submitState.message}</p>}
      {submitState.status === 'error' && <p style={{ color: 'red' }}>{submitState.message}</p>}
    </form>
  )
}

export default ItemEntryForm