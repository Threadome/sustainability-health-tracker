import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import TagPhotoUpload from './TagPhotoUpload'

const ERROR = 'Please upload a JPG or PNG photo under 10 MB'

function fakeFile(name, type, size = 1000) {
  const file = new File(['x'], name, { type })
  Object.defineProperty(file, 'size', { value: size })
  return file
}

function pick(file) {
  fireEvent.change(screen.getByLabelText('Choose a tag photo'), { target: { files: [file] } })
}

beforeEach(() => {
  // jsdom has no object URLs, so fake them
  URL.createObjectURL = vi.fn(() => 'blob:preview')
  URL.revokeObjectURL = vi.fn()
})

describe('TagPhotoUpload', () => {
  it('shows the tips and a file input for JPG/PNG that opens the camera on phones', () => {
    render(<TagPhotoUpload onReadTag={vi.fn()} />)

    expect(screen.getByRole('heading', { name: 'Scan a tag photo' })).toBeInTheDocument()
    expect(screen.getByText('Use good light, keep the tag flat and fill the frame with the text.')).toBeInTheDocument()
    const input = screen.getByLabelText('Choose a tag photo')
    expect(input).toHaveAttribute('type', 'file')
    expect(input).toHaveAttribute('accept', 'image/jpeg,image/png')
    expect(input).toHaveAttribute('capture', 'environment')
  })

  it('shows a preview and a Read tag button for a JPG', () => {
    render(<TagPhotoUpload onReadTag={vi.fn()} />)

    pick(fakeFile('tag.jpg', 'image/jpeg', 2_400_000))

    expect(screen.getByAltText('Preview of the selected tag photo')).toHaveAttribute('src', 'blob:preview')
    expect(screen.getByText('tag.jpg')).toBeInTheDocument()
    expect(screen.getByText('(2.3 MB)')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Read tag' })).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('shows the error and no preview for an unsupported file type', () => {
    render(<TagPhotoUpload onReadTag={vi.fn()} />)

    pick(fakeFile('notes.pdf', 'application/pdf'))

    expect(screen.getByRole('alert')).toHaveTextContent(ERROR)
    expect(screen.queryByAltText('Preview of the selected tag photo')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Read tag' })).not.toBeInTheDocument()
  })

  it('shows the error for a photo over 10 MB', () => {
    render(<TagPhotoUpload onReadTag={vi.fn()} />)

    pick(fakeFile('huge.jpg', 'image/jpeg', 11 * 1024 * 1024))

    expect(screen.getByRole('alert')).toHaveTextContent(ERROR)
  })

  it('clears the error once a good photo is chosen', () => {
    render(<TagPhotoUpload onReadTag={vi.fn()} />)

    pick(fakeFile('notes.pdf', 'application/pdf'))
    pick(fakeFile('tag.png', 'image/png'))

    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    expect(screen.getByAltText('Preview of the selected tag photo')).toBeInTheDocument()
  })

  it('accepts a photo dragged onto the drop area', () => {
    render(<TagPhotoUpload onReadTag={vi.fn()} />)

    fireEvent.drop(screen.getByTestId('tag-dropzone'), {
      dataTransfer: { files: [fakeFile('dragged.png', 'image/png')] },
    })

    expect(screen.getByText('dragged.png')).toBeInTheDocument()
  })

  it('rejects a dragged file that is not a photo', () => {
    render(<TagPhotoUpload onReadTag={vi.fn()} />)

    fireEvent.drop(screen.getByTestId('tag-dropzone'), {
      dataTransfer: { files: [fakeFile('doc.txt', 'text/plain')] },
    })

    expect(screen.getByRole('alert')).toHaveTextContent(ERROR)
  })

  it('Read tag passes the photo on and shows what was found', async () => {
    const onReadTag = vi.fn().mockResolvedValue({
      text: '80% WOOL / LAINE\n20% POLYAMIDE',
      items: [
        { material: 'Wool', percentage: 80, matchedText: 'WOOL', confidence: 'EXACT' },
        { material: 'Nylon', percentage: 20, matchedText: 'POLYAMIDE', confidence: 'ALIAS' },
      ],
      total: 100,
      section: 'SHELL',
      warnings: [],
    })
    render(<TagPhotoUpload onReadTag={onReadTag} />)
    const photo = fakeFile('tag.jpg', 'image/jpeg')

    pick(photo)
    fireEvent.click(screen.getByRole('button', { name: 'Read tag' }))

    expect(await screen.findByText('We found 2 materials (shell):')).toBeInTheDocument()
    expect(screen.getByText('Wool')).toBeInTheDocument()
    expect(screen.getByText('(the tag said “POLYAMIDE”)', { exact: false })).toBeInTheDocument()
    expect(screen.getByText('Total: 100%')).toBeInTheDocument()
    expect(screen.getByText('What we read')).toBeInTheDocument()
    expect(onReadTag).toHaveBeenCalledWith(photo, expect.objectContaining({ onProgress: expect.any(Function) }))
  })

  // THREAD-25
  it('passes the result to onResult so the form can be filled in', async () => {
    const result = { text: '100% COTTON', items: [], total: 0, section: null, warnings: [] }
    const onResult = vi.fn()
    render(<TagPhotoUpload onReadTag={vi.fn().mockResolvedValue(result)} onResult={onResult} />)

    pick(fakeFile('tag.jpg', 'image/jpeg'))
    fireEvent.click(screen.getByRole('button', { name: 'Read tag' }))

    await waitFor(() => expect(onResult).toHaveBeenCalledWith(result))
  })

  it('flags guesses and unknown materials for the user to check', async () => {
    const onReadTag = vi.fn().mockResolvedValue({
      text: '60% COTTN 40% QIVIUT',
      items: [
        { material: 'Cotton', percentage: 60, matchedText: 'COTTN', confidence: 'FUZZY' },
        { material: 'Other / Unknown', percentage: 40, matchedText: 'QIVIUT', confidence: 'UNKNOWN' },
      ],
      total: 100,
      section: null,
      warnings: ['We read "COTTN" as Cotton. Please check it.', 'We didn\'t recognise "QIVIUT". Please choose the right material.'],
    })
    render(<TagPhotoUpload onReadTag={onReadTag} />)

    pick(fakeFile('tag.jpg', 'image/jpeg'))
    fireEvent.click(screen.getByRole('button', { name: 'Read tag' }))

    expect(await screen.findByText('Please check this one: the tag said “COTTN”.')).toBeInTheDocument()
    expect(screen.getByText('We don\'t know this one. Please choose it yourself.')).toBeInTheDocument()
    expect(screen.getByText("We've filled in the form below. Please check it before calculating.")).toBeInTheDocument()
  })

  it('says so when nothing could be read, and still shows the raw text', async () => {
    const onReadTag = vi.fn().mockResolvedValue({
      text: 'as corto\ngLAST AN',
      items: [],
      total: 0,
      section: null,
      warnings: ["We couldn't find any materials with percentages in this text."],
    })
    render(<TagPhotoUpload onReadTag={onReadTag} />)

    pick(fakeFile('tag.jpg', 'image/jpeg'))
    fireEvent.click(screen.getByRole('button', { name: 'Read tag' }))

    expect(
      await screen.findByText("We couldn't read this tag. Try another photo or enter the materials below."),
    ).toBeInTheDocument()
    expect(screen.getByText(/as corto/)).toBeInTheDocument()
  })

  it('shows progress while reading, and Cancel stops it', async () => {
    let report
    const onReadTag = vi.fn(
      (file, { onProgress, signal }) =>
        new Promise((resolve, reject) => {
          report = onProgress
          signal.addEventListener('abort', () => reject(Object.assign(new Error('Cancelled'), { name: 'AbortError' })))
        }),
    )
    render(<TagPhotoUpload onReadTag={onReadTag} />)

    pick(fakeFile('tag.jpg', 'image/jpeg'))
    fireEvent.click(screen.getByRole('button', { name: 'Read tag' }))
    expect(screen.getByText('Getting the reader ready...')).toBeInTheDocument()

    act(() => report('reading', 0.42))
    expect(screen.getByText('Reading the tag... 42%')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    await waitFor(() => expect(screen.getByRole('button', { name: 'Read tag' })).toBeEnabled())
    expect(screen.queryByText(/Reading the tag/)).not.toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('shows the message in red when reading fails, without crashing', async () => {
    const onReadTag = vi.fn().mockRejectedValue(new Error("We couldn't read this tag."))
    render(<TagPhotoUpload onReadTag={onReadTag} />)

    pick(fakeFile('tag.jpg', 'image/jpeg'))
    fireEvent.click(screen.getByRole('button', { name: 'Read tag' }))

    expect(await screen.findByRole('alert')).toHaveTextContent("We couldn't read this tag.")
    expect(screen.getByRole('button', { name: 'Read tag' })).toBeEnabled()
  })

  it('Remove photo clears the preview', () => {
    render(<TagPhotoUpload onReadTag={vi.fn()} />)

    pick(fakeFile('tag.jpg', 'image/jpeg'))
    fireEvent.click(screen.getByRole('button', { name: 'Remove photo' }))

    expect(screen.queryByAltText('Preview of the selected tag photo')).not.toBeInTheDocument()
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:preview')
  })
})