import { createWorker } from 'tesseract.js'
import { apiPost } from '../api/client'
import { preprocessImage } from './preprocess'

// THREAD-24: photo -> text (Tesseract.js, in the browser) -> materials (POST /api/ocr/parse on our backend).
// See docs/ocr-decision.md for why Tesseract.js.

export const READ_FAILED_MESSAGE = "We couldn't read this tag. Try another photo or enter the materials below."
export const LOAD_FAILED_MESSAGE =
  "We couldn't load the tag reader. It downloads the first time you use it, so check your internet connection and try again."

// Reads the text on the photo. onProgress(stage, fraction) reports 'preparing' / 'reading' with 0..1.
// Pass an AbortSignal to cancel; the promise then rejects with an error named 'AbortError'.
export async function readTagText(file, { onProgress, signal } = {}) {
  throwIfAborted(signal)
  onProgress?.('preparing', 0)

  let image = file
  try {
    image = await preprocessImage(file)
  } catch {
    image = file // clean-up isn't essential; read the original photo instead
  }
  throwIfAborted(signal)

  // The first time, this downloads the reader and the English language file (about 6 MB, then cached)
  let worker
  try {
    worker = await createWorker('eng', 1, {
      logger: (m) => {
        if (m.status === 'recognizing text') onProgress?.('reading', m.progress)
        else onProgress?.('preparing', m.progress ?? 0)
      },
    })
  } catch {
    throw new Error(LOAD_FAILED_MESSAGE)
  }
  if (signal?.aborted) {
    worker.terminate()
    throw abortError()
  }

  const cancelled = new Promise((_, reject) => {
    signal?.addEventListener('abort', () => reject(abortError()), { once: true })
  })
  try {
    const { data } = await Promise.race([worker.recognize(image), cancelled])
    return data.text || ''
  } catch (err) {
    if (err.name === 'AbortError') throw err
    throw new Error(READ_FAILED_MESSAGE)
  } finally {
    worker.terminate()
  }
}

// Sends the raw text to the backend, which finds the materials and percentages.
// Resolves to { items: [{ material, percentage, matchedText, confidence }], total, section, warnings }.
export async function parseTagText(text) {
  try {
    return await apiPost('/api/ocr/parse', { text })
  } catch (err) {
    if (err.status) throw err
    throw new Error("Couldn't reach the server. Check the backend is running, or enter the materials below.")
  }
}

// What "Read tag" does: both steps. Resolves to { text, items, total, section, warnings }.
export async function readTag(file, options = {}) {
  const text = await readTagText(file, options)
  throwIfAborted(options.signal)
  const parsed = await parseTagText(text)
  return { text, ...parsed }
}

function abortError() {
  const err = new Error('Cancelled')
  err.name = 'AbortError'
  return err
}

function throwIfAborted(signal) {
  if (signal?.aborted) throw abortError()
}