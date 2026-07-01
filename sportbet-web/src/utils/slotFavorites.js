const STORAGE_KEY = 'sportbet_slot_favorites'

function readIds() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    const parsed = raw ? JSON.parse(raw) : []
    return Array.isArray(parsed) ? parsed.filter((id) => id != null) : []
  } catch {
    return []
  }
}

export function getFavoriteGameIds() {
  return readIds()
}

export function isFavoriteGame(gameId) {
  return readIds().includes(Number(gameId))
}

export function toggleFavoriteGame(gameId) {
  const id = Number(gameId)
  const ids = readIds()
  const next = ids.includes(id) ? ids.filter((item) => item !== id) : [...ids, id]
  localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
  return next
}
