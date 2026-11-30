import { fireEvent, render, screen } from '@testing-library/react'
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

  it('Read tag passes the photo on and shows the result', async () => {
    const onReadTag = vi.fn().mockResolvedValue('Photo received (1 KB).')
    render(<TagPhotoUpload onReadTag={onReadTag} />)
    const photo = fakeFile('tag.jpg', 'image/jpeg')

    pick(photo)
    fireEvent.click(screen.getByRole('button', { name: 'Read tag' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Photo received (1 KB).')
    expect(onReadTag).toHaveBeenCalledWith(photo)
  })

  it('shows the message in red when reading fails, without crashing', async () => {
    const onReadTag = vi.fn().mockRejectedValue(new Error(ERROR))
    render(<TagPhotoUpload onReadTag={onReadTag} />)

    pick(fakeFile('tag.jpg', 'image/jpeg'))
    fireEvent.click(screen.getByRole('button', { name: 'Read tag' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(ERROR)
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