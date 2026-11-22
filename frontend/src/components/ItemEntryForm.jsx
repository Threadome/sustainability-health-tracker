import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import useMaterials from '../hooks/useMaterials'
import MaterialSelect, { MaterialsNotice } from './MaterialSelect'

const EMPTY_ROW = { material: '', percentage: '' }

function ItemEntryForm() {
  const [rows, setRows] = useState([{ ...EMPTY_ROW }])
  const navigate = useNavigate()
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

  // THREAD-18: hand the materials to the results page, which calls POST /api/scores
  // and shows a loading state while it waits.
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

      <button type="submit" disabled={!isTotalValid}>
        Get scores
      </button>
    </form>
  )
}

export default ItemEntryForm