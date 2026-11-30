import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import ItemEntryForm from './ItemEntryForm'

const MATERIALS = [
  { id: 1, name: 'Cotton', sustainabilityScore: 70, healthScore: 70 },
  { id: 2, name: 'Polyester', sustainabilityScore: 35, healthScore: 40 },
  { id: 3, name: 'Linen', sustainabilityScore: 95, healthScore: 90 },
]

afterEach(() => {
  vi.unstubAllGlobals()
})

function stubMaterials(impl) {
  vi.stubGlobal('fetch', vi.fn(impl))
}

const okJson = (body) => async () => new Response(JSON.stringify(body), { status: 200 })

// The form navigates to /results on submit, so it needs a router around it.
function ResultsProbe() {
  const location = useLocation()
  return <pre data-testid="results-state">{JSON.stringify(location.state)}</pre>
}

function renderForm(props = {}) {
  return render(
    <MemoryRouter>
      <Routes>
        <Route path="/" element={<ItemEntryForm {...props} />} />
        <Route path="/results" element={<ResultsProbe />} />
      </Routes>
    </MemoryRouter>,
  )
}

describe('ItemEntryForm material dropdown (THREAD-9)', () => {
  it('fills the dropdown from GET /api/materials on load', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm()

    expect(await screen.findByRole('option', { name: 'Cotton' })).toBeInTheDocument()
    const select = screen.getByRole('combobox', { name: 'Material' })
    expect(select).toBeEnabled()
    expect(within(select).getAllByRole('option').map((o) => o.textContent)).toEqual([
      'Select a material',
      'Cotton',
      'Polyester',
      'Linen',
    ])
    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/materials', expect.anything())
  })

  it('does not let a material picked in one row be picked again in another row', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm()
    await screen.findByRole('option', { name: 'Cotton' })

    fireEvent.change(screen.getByRole('combobox', { name: 'Material' }), { target: { value: 'Cotton' } })
    fireEvent.click(screen.getByRole('button', { name: '+ Add material' }))

    const [first, second] = screen.getAllByRole('combobox', { name: 'Material' })
    expect(within(second).getByRole('option', { name: 'Cotton (already added)' })).toBeDisabled()
    expect(within(second).getByRole('option', { name: 'Polyester' })).toBeEnabled()
    // The row that owns Cotton can still keep it.
    expect(within(first).getByRole('option', { name: 'Cotton' })).toBeEnabled()
  })

  it('shows a fallback message instead of a broken dropdown when the API returns no materials', async () => {
    stubMaterials(okJson([]))

    renderForm()

    expect(await screen.findByRole('alert')).toHaveTextContent('No materials are available yet')
    const select = screen.getByRole('combobox', { name: 'Material' })
    expect(select).toBeDisabled()
    expect(within(select).getAllByRole('option')).toHaveLength(1)
  })

  it('shows a fallback message when the request fails', async () => {
    stubMaterials(async () => {
      throw new TypeError('Failed to fetch')
    })

    renderForm()

    expect(await screen.findByRole('alert')).toHaveTextContent("Couldn't load materials")
    expect(screen.getByRole('combobox', { name: 'Material' })).toBeDisabled()
  })

  it('shows a fallback message when the API answers with a server error', async () => {
    stubMaterials(async () => new Response(JSON.stringify({ error: 'Boom' }), { status: 500 }))

    renderForm()

    expect(await screen.findByRole('alert')).toHaveTextContent("Couldn't load materials")
    expect(screen.getByRole('combobox', { name: 'Material' })).toBeDisabled()
  })
})

describe('ItemEntryForm submit (THREAD-18)', () => {
  it('sends the materials to the results page when the total is 100%', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm()
    await screen.findByRole('option', { name: 'Cotton' })

    fireEvent.change(screen.getByRole('combobox', { name: 'Material' }), { target: { value: 'Cotton' } })
    fireEvent.change(screen.getByPlaceholderText('%'), { target: { value: '90' } })
    fireEvent.click(screen.getByRole('button', { name: '+ Add material' }))
    fireEvent.change(screen.getAllByRole('combobox', { name: 'Material' })[1], { target: { value: 'Linen' } })
    fireEvent.change(screen.getAllByPlaceholderText('%')[1], { target: { value: '10' } })
    fireEvent.click(screen.getByRole('button', { name: 'Get scores' }))

    const state = JSON.parse((await screen.findByTestId('results-state')).textContent)
    expect(state).toEqual({
      materials: [
        { material: 'Cotton', percentage: 90 },
        { material: 'Linen', percentage: 10 },
      ],
    })
  })

  it('keeps the Get scores button disabled until the total is 100%', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm()
    await screen.findByRole('option', { name: 'Cotton' })

    fireEvent.change(screen.getByPlaceholderText('%'), { target: { value: '60' } })
    expect(screen.getByRole('button', { name: 'Get scores' })).toBeDisabled()
  })
})
describe('ItemEntryForm pre-filled from a tag photo (THREAD-25)', () => {
  const PREFILL = {
    initialRows: [
      { material: 'Cotton', percentage: '60', check: 'Please check this one: the tag said “COTTN”.' },
      { material: 'Polyester', percentage: '40' },
    ],
    prefillWarnings: ['We read "COTTN" as Cotton. Please check it.'],
  }

  it('puts the materials and percentages in the form fields, with the banner and warnings', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm(PREFILL)
    await screen.findByRole('option', { name: 'Cotton' })

    expect(screen.getByText('We filled this in from your photo. Please check it before calculating.')).toBeInTheDocument()
    expect(screen.getByText('We read "COTTN" as Cotton. Please check it.')).toBeInTheDocument()
    const selects = screen.getAllByRole('combobox', { name: 'Material' })
    expect(selects.map((s) => s.value)).toEqual(['Cotton', 'Polyester'])
    expect(screen.getAllByPlaceholderText('%').map((i) => i.value)).toEqual(['60', '40'])
    expect(screen.getByText('Total: 100% ✓')).toBeInTheDocument()
  })

  it('shows a flagged row in amber until the user picks the material', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm(PREFILL)
    await screen.findByRole('option', { name: 'Cotton' })
    const flag = screen.getByText('Please check this one: the tag said “COTTN”.')
    expect(flag.closest('.entry-row')).toHaveClass('check')

    fireEvent.change(screen.getAllByRole('combobox', { name: 'Material' })[0], { target: { value: 'Linen' } })

    expect(screen.queryByText('Please check this one: the tag said “COTTN”.')).not.toBeInTheDocument()
    expect(document.querySelector('.entry-row.check')).toBeNull()
  })

  it('keeps every field editable and submits the corrected values like manual entry', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm(PREFILL)
    await screen.findByRole('option', { name: 'Cotton' })
    const [first, second] = screen.getAllByPlaceholderText('%')
    fireEvent.change(first, { target: { value: '70' } })
    fireEvent.change(second, { target: { value: '30' } })
    fireEvent.change(screen.getAllByRole('combobox', { name: 'Material' })[1], { target: { value: 'Linen' } })
    fireEvent.click(screen.getByRole('button', { name: '+ Add material' }))
    fireEvent.click(screen.getAllByRole('button', { name: 'Remove' })[2])
    fireEvent.click(screen.getByRole('button', { name: 'Get scores' }))

    expect(JSON.parse(screen.getByTestId('results-state').textContent)).toEqual({
      materials: [
        { material: 'Cotton', percentage: 70 },
        { material: 'Linen', percentage: 30 },
      ],
    })
  })

  it('leaves an unknown material empty so it must be chosen before submitting', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm({
      initialRows: [
        { material: '', percentage: '100', check: "Please check this one: we didn't recognise “QIVIUT”." },
      ],
    })
    await screen.findByRole('option', { name: 'Cotton' })

    const select = screen.getByRole('combobox', { name: 'Material' })
    expect(select.value).toBe('')
    expect(select).toBeRequired()
    expect(screen.getByText("Please check this one: we didn't recognise “QIVIUT”.")).toBeInTheDocument()
  })

  it('shows no banner for normal manual entry', async () => {
    stubMaterials(okJson(MATERIALS))

    renderForm()
    await screen.findByRole('option', { name: 'Cotton' })

    expect(screen.queryByText(/We filled this in from your photo/)).not.toBeInTheDocument()
    expect(screen.getAllByRole('combobox', { name: 'Material' })).toHaveLength(1)
  })
})