import { apiUpload } from '../api/client'
import { formatFileSize } from '../utils/tagPhoto'

// What "Read tag" on the New Scan page does with the photo. Resolves to a message for the user,
// or rejects with an Error whose message is shown in red.
//
// THREAD-23 placeholder: sends the photo to POST /api/ocr/upload, which checks it really is a JPG or
// PNG under 10 MB. THREAD-24 replaces this with Tesseract.js reading the text in the browser.
export async function readTag(file) {
  let result
  try {
    result = await apiUpload('/api/ocr/upload', file)
  } catch (err) {
    if (err.status) throw err // the backend said no, e.g. "Please upload a JPG or PNG photo under 10 MB"
    throw new Error("Couldn't reach the server. Check the backend is running, or enter the materials below.")
  }
  return `Photo received (${formatFileSize(result.sizeBytes)}). Reading the materials from the photo is coming soon, so please enter them below for now.`
}