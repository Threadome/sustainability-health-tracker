import { prefillFromResult } from './prefill'

describe('prefillFromResult', () => {
  it('turns each item into a form row with the percentage as text', () => {
    const filled = prefillFromResult({
      items: [
        { material: 'Polyester', percentage: 65, matchedText: 'POLYESTER', confidence: 'EXACT' },
        { material: 'Nylon', percentage: 35.5, matchedText: 'POLYAMIDE', confidence: 'ALIAS' },
      ],
      warnings: [],
    })

    expect(filled.rows).toEqual([
      { material: 'Polyester', percentage: '65' },
      { material: 'Nylon', percentage: '35.5' },
    ])
    expect(filled.warnings).toEqual([])
  })

  it('flags guesses, and leaves unknown materials empty for the user to choose', () => {
    const filled = prefillFromResult({
      items: [
        { material: 'Cotton', percentage: 60, matchedText: 'COTTN', confidence: 'FUZZY' },
        { material: 'Other / Unknown', percentage: 40, matchedText: 'QIVIUT', confidence: 'UNKNOWN' },
      ],
      warnings: ['We read "COTTN" as Cotton. Please check it.'],
    })

    expect(filled.rows[0]).toEqual({
      material: 'Cotton',
      percentage: '60',
      check: 'Please check this one: the tag said “COTTN”.',
    })
    expect(filled.rows[1]).toEqual({
      material: '',
      percentage: '40',
      check: "Please check this one: we didn't recognise “QIVIUT”. Choose the material yourself.",
    })
    expect(filled.warnings).toEqual(['We read "COTTN" as Cotton. Please check it.'])
  })

  it('returns null when nothing was read', () => {
    expect(prefillFromResult({ items: [], warnings: ['nothing'] })).toBeNull()
    expect(prefillFromResult(undefined)).toBeNull()
  })
})