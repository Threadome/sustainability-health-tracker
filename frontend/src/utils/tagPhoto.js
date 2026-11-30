// THREAD-23: rules for tag photos. Keep in sync with TagPhotoValidator on the backend.
export const MAX_TAG_PHOTO_BYTES = 10 * 1024 * 1024 // 10 MB
export const ACCEPTED_TAG_PHOTO_TYPES = ['image/jpeg', 'image/png']
export const TAG_PHOTO_ERROR = 'Please upload a JPG or PNG photo under 10 MB'

// Returns null when the file is fine, otherwise the message to show the user.
export function validateTagPhoto(file) {
  if (!file) return TAG_PHOTO_ERROR
  if (!ACCEPTED_TAG_PHOTO_TYPES.includes(file.type)) return TAG_PHOTO_ERROR
  if (file.size === 0 || file.size > MAX_TAG_PHOTO_BYTES) return TAG_PHOTO_ERROR
  return null
}

// 2400000 -> "2.3 MB", 52000 -> "51 KB"
export function formatFileSize(bytes) {
  if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
  return `${Math.max(1, Math.round(bytes / 1024))} KB`
}