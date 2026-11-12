import { useEffect, useState } from 'react'
import { apiGet } from '../api/client'
import ItemEntryForm from '../components/ItemEntryForm'

export default function NewScanPage() {
  const [backendStatus, setBackendStatus] = useState('checking')

  useEffect(() => {
    apiGet('/api/health')
      .then((data) => setBackendStatus(data?.status === 'ok' ? 'connected' : 'offline'))
      .catch(() => setBackendStatus('offline'))
  }, [])

  return (
    <section>
      <h2>New Scan</h2>
      <p className={`backend-status ${backendStatus}`}>
        {backendStatus === 'checking' && 'Checking backend...'}
        {backendStatus === 'connected' && 'Backend connected'}
        {backendStatus === 'offline' && 'Backend offline'}
      </p>
      <ItemEntryForm />
    </section>
  )
}