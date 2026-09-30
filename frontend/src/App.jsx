import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import NewScanPage from './pages/NewScanPage'
import ResultsPage from './pages/ResultsPage'
import HistoryPage from './pages/HistoryPage'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<NewScanPage />} />
        <Route path="/results/:id?" element={<ResultsPage />} />
        <Route path="/history" element={<HistoryPage />} />
      </Route>
    </Routes>
  )
}
