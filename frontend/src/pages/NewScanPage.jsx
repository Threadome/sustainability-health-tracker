import { useEffect, useState } from 'react'
import { apiGet } from '../api/client'
import ItemEntryForm from '../components/ItemEntryForm'
import TagPhotoUpload from '../components/TagPhotoUpload'
import { prefillFromResult } from '../ocr/prefill'
import { readTag } from '../ocr/readTag'

export default function NewScanPage() {
  const [backendStatus, setBackendStatus] = useState('checking')
  // THREAD-25: rows read from a tag photo. A new key gives the form a fresh start for each photo.
  const [prefill, setPrefill] = useState({ key: 0, rows: null, warnings: [] })

  useEffect(() => {
    apiGet('/api/health')
      .then((data) => setBackendStatus(data?.status === 'ok' ? 'connected' : 'offline'))
      .catch(() => setBackendStatus('offline'))
  }, [])

  function handleTagResult(result) {
    const filled = prefillFromResult(result)
    if (filled) {
      setPrefill((prev) => ({ key: prev.key + 1, ...filled }))
      return
    }
    // Nothing read: clear rows from an earlier photo, but keep anything the user typed by hand
    setPrefill((prev) => (prev.rows ? { key: prev.key + 1, rows: null, warnings: [] } : prev))
  }

  return (
    <section>
      <h2>New Scan</h2>
      <p className={`backend-status ${backendStatus}`}>
        {backendStatus === 'checking' && 'Checking backend...'}
        {backendStatus === 'connected' && 'Backend connected'}
        {backendStatus === 'offline' && 'Backend offline'}
      </p>
      <TagPhotoUpload onReadTag={readTag} onResult={handleTagResult} />
      <ItemEntryForm key={prefill.key} initialRows={prefill.rows} prefillWarnings={prefill.warnings} />
    </section>
  )
}