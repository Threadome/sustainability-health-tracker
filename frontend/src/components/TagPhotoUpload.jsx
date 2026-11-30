import { useEffect, useRef, useState } from 'react'
import { formatFileSize, validateTagPhoto } from '../utils/tagPhoto'
import TagReadResult from './TagReadResult'

// THREAD-23: "Scan a tag photo" section on the New Scan page.
// Pick a photo (or take one on a phone, or drag one in on a laptop), see a preview, then click
// "Read tag". Manual entry below keeps working whatever happens here.
//
// THREAD-24: onReadTag(file, { onProgress, signal }) reads the tag and resolves to
// { text, items, total, section, warnings } (see ocr/readTag.js). While it runs we show a progress bar
// and a Cancel button. If it rejects, the error's message is shown in red.
//
// THREAD-25: onResult(result) is called with the same result when reading finishes, so the page can
// fill in the entry form.
export default function TagPhotoUpload({ onReadTag, onResult }) {
  const [file, setFile] = useState(null)
  const [previewUrl, setPreviewUrl] = useState(null)
  const [error, setError] = useState(null)
  const [dragging, setDragging] = useState(false)
  // status: idle | reading | done | failed
  const [reading, setReading] = useState({ status: 'idle' })
  const [progress, setProgress] = useState({ stage: 'preparing', fraction: 0 })
  const abortRef = useRef(null)

  // Stop reading if the page closes mid-way
  useEffect(() => () => abortRef.current?.abort(), [])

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

  function cancelReading() {
    abortRef.current?.abort()
    abortRef.current = null
  }

  function choose(picked) {
    cancelReading()
    setReading({ status: 'idle' })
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
    cancelReading()
    setFile(null)
    setError(null)
    setReading({ status: 'idle' })
  }

  async function handleRead() {
    if (!file || !onReadTag) return
    const controller = new AbortController()
    abortRef.current = controller
    setProgress({ stage: 'preparing', fraction: 0 })
    setReading({ status: 'reading' })
    try {
      const result = await onReadTag(file, {
        signal: controller.signal,
        onProgress: (stage, fraction) => setProgress({ stage, fraction: fraction || 0 }),
      })
      if (controller.signal.aborted) return
      setReading({ status: 'done', result })
      onResult?.(result)
    } catch (err) {
      if (controller.signal.aborted || err.name === 'AbortError') {
        setReading({ status: 'idle' })
        return
      }
      setReading({ status: 'failed', message: err.message || 'Something went wrong. Please try again.' })
    } finally {
      if (abortRef.current === controller) abortRef.current = null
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

      {reading.status === 'reading' && (
        <div className="ocr-progress">
          <label htmlFor="ocr-progress-bar">
            {progress.stage === 'reading'
              ? `Reading the tag... ${Math.round(progress.fraction * 100)}%`
              : 'Getting the reader ready...'}
          </label>
          <progress id="ocr-progress-bar" max="1" value={progress.stage === 'reading' ? progress.fraction : undefined} />
          <button type="button" className="secondary-button" onClick={cancelReading}>
            Cancel
          </button>
        </div>
      )}

      {reading.status === 'done' && <TagReadResult result={reading.result} />}
      {reading.status === 'failed' && (
        <p className="tag-upload-error" role="alert">
          {reading.message}
        </p>
      )}
    </section>
  )
}