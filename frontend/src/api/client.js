// All HTTP calls to the backend go through here.
const BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'

async function request(method, path, body) {
  // THREAD-26: credentials 'include' sends the login session cookie with every call
  const options = { method, headers: { Accept: 'application/json' }, credentials: 'include' }
  if (body instanceof FormData) {
    // File uploads: the browser sets the multipart Content-Type (with its boundary) itself
    options.body = body
  } else if (body !== undefined) {
    options.headers['Content-Type'] = 'application/json'
    options.body = JSON.stringify(body)
  }

  const response = await fetch(BASE_URL + path, options)
  const text = await response.text()
  const data = text ? JSON.parse(text) : null

  if (!response.ok) {
    // Backend errors look like {"error": "short message", "details": [...]}
    const error = new Error(data?.error || `Request failed with status ${response.status}`)
    error.status = response.status
    error.details = data?.details || []
    throw error
  }
  return data
}

export const apiGet = (path) => request('GET', path)
export const apiPost = (path, body) => request('POST', path, body)
export const apiDelete = (path) => request('DELETE', path)

// THREAD-23: send a file as a multipart form, e.g. apiUpload('/api/ocr/upload', photo)
export function apiUpload(path, file, fieldName = 'file') {
  const form = new FormData()
  form.append(fieldName, file)
  return request('POST', path, form)
}