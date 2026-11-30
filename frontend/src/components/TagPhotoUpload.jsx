import { useEffect, useState } from 'react'
import { formatFileSize, validateTagPhoto } from '../utils/tagPhoto'

// THREAD-23: "Scan a tag photo" section on the New Scan page.
// Pick a photo (or take one on a phone, or drag one in on a laptop), see a preview, then click
// "Read tag". onReadTag(file) does the reading and resolves to a message to show; it rejects with
// an Error whose message is shown in red. Manual entry below keeps working whatever happens here.
export default function TagPhotoUpload({ onReadTag }) {
  const [file, setFile] = useState(null)
  const [previewUrl, setPreviewUrl] = useState(null)
  const [error, setError] = useState(null)
  const [dragging, setDragging] = useState(false)
  const [reading, setReading] = useState({ status: 'idle', message: null })

  // Make a temporary URL for the preview, and free it when the photo changes or the page closes
  useEffect(() => {
    if (!file) {
      setPreviewUrl(null)
      return undefined
    }
    const url = URL.createObjectURL(file)
    setPreviewUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [file])

  function choose(picked) {
    setReading({ status: 'idle', message: null })
    const problem = validateTagPhoto(picked)
    if (problem) {
      setFile(null)
      setError(problem)
      return
    }
    setError(null)
    setFile(picked)
  }

  function handleInputChange(e) {
    const picked = e.target.files?.[0]
    if (picked) choose(picked)
    // Clear the input so choosing the same file again still triggers a change
    e.target.value = ''
  }

  function handleDragOver(e) {
    e.preventDefault()
    setDragging(true)
  }

  function handleDrop(e) {
    e.preventDefault()
    setDragging(false)
    const dropped = e.dataTransfer?.files?.[0]
    if (dropped) choose(dropped)
  }

  function removePhoto() {
    setFile(null)
    setError(null)
    setReading({ status: 'idle', message: null })
  }

  async function handleRead() {
    if (!file || !onReadTag) return
    setReading({ status: 'reading', message: null })
    try {
      const message = await onReadTag(file)
      setReading({ status: 'done', message })
    } catch (err) {
      setReading({ status: 'failed', message: err.message || 'Something went wrong. Please try again.' })
    }
  }

  return (
    <section className="tag-upload" aria-labelledby="tag-upload-title">
      <h3 id="tag-upload-title">Scan a tag photo</h3>
      <p className="tag-upload-tips">Use good light, keep the tag flat and fill the frame with the text.</p>

      <label
        className={`tag-dropzone${dragging ? ' dragging' : ''}`}
        onDragOver={handleDragOver}
        onDragEnter={handleDragOver}
        onDragLeave={() => setDragging(false)}
        onDrop={handleDrop}
        data-testid="tag-dropzone"
      >
        <input
          className="visually-hidden"
          type="file"
          accept="image/jpeg,image/png"
          capture="environment"
          onChange={handleInputChange}
          aria-label="Choose a tag photo"
        />
        <span className="tag-dropzone-main">Take or choose a photo</span>
        <span className="tag-dropzone-hint">or drag one here · JPG or PNG, up to 10 MB</span>
      </label>

      {error && (
        <p className="tag-upload-error" role="alert">
          {error}
        </p>
      )}

      {file && previewUrl && (
        <div className="tag-preview">
          <img src={previewUrl} alt="Preview of the selected tag photo" />
          <div className="tag-preview-info">
            <p className="tag-preview-name">
              {file.name} <span>({formatFileSize(file.size)})</span>
            </p>
            <div className="tag-preview-actions">
              <button
                type="button"
                className="primary-button"
                onClick={handleRead}
                disabled={reading.status === 'reading'}
              >
                {reading.status === 'reading' ? 'Reading...' : 'Read tag'}
              </button>
              <button type="button" className="secondary-button" onClick={removePhoto}>
                Remove photo
              </button>
            </div>
          </div>
        </div>
      )}

      {reading.status === 'done' && reading.message && (
        <p className="tag-upload-message" role="status">
          {reading.message}
        </p>
      )}
      {reading.status === 'failed' && (
        <p className="tag-upload-error" role="alert">
          {reading.message}
        </p>
      )}
    </section>
  )
}