import { useParams } from 'react-router-dom'

export default function ResultsPage() {
  const { id } = useParams()

  return (
    <section>
      <h2>Results</h2>
      <p>{id ? `Scores for scan ${id} will appear here.` : 'Scores will appear here after a scan.'}</p>
    </section>
  )
}
