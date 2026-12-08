import { useRef, useState } from 'react'
import api, { errorMessage } from '../api'

const MAX_BYTES = 5 * 1024 * 1024

// Photo manager for one spot (FR-012, FR-013): upload JPG or PNG files, remove them, or replace one.
export default function SpotPhotos({ spotId, initial }) {
  const [photos, setPhotos] = useState(initial || [])
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [replacing, setReplacing] = useState(null) // id of the photo being replaced, or null when adding
  const inputRef = useRef(null)

  function choose(photoId) {
    setReplacing(photoId)
    setMessage('')
    setError('')
    inputRef.current.click()
  }

  async function handleFile(e) {
    const file = e.target.files[0]
    e.target.value = ''
    if (!file) return
    // The server checks again; this only gives a quicker answer.
    if (!['image/jpeg', 'image/png'].includes(file.type)) {
      setError('Only JPG or PNG images are accepted.')
      return
    }
    if (file.size > MAX_BYTES) {
      setError('The file is too large. The maximum size is 5 MB.')
      return
    }
    setBusy(true)
    try {
      const data = new FormData()
      data.append('file', file)
      let res = await api.post(`/admin/spots/${spotId}/photos`, data, { headers: { 'Content-Type': 'multipart/form-data' } })
      if (replacing) {
        // Replace = upload the new photo first, then remove the old one.
        res = await api.delete(`/admin/spots/${spotId}/photos/${replacing}`)
        setMessage('The photo was replaced.')
      } else {
        setMessage('The photo was uploaded.')
      }
      setPhotos(res.data.photos)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setBusy(false)
      setReplacing(null)
    }
  }

  async function remove(photo) {
    if (!window.confirm('Remove this photo?')) return
    setBusy(true)
    setMessage('')
    setError('')
    try {
      const res = await api.delete(`/admin/spots/${spotId}/photos/${photo.id}`)
      setPhotos(res.data.photos)
      setMessage('The photo was removed.')
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="card">
      <h2>Photos</h2>
      <p className="muted small">JPG or PNG, up to 5 MB each. The first photo is the cover shown in the directory.</p>
      {message && <div className="alert success">{message}</div>}
      {error && <div className="alert error">{error}</div>}
      {photos.length === 0 ? (
        <p className="muted">This spot has no photos yet.</p>
      ) : (
        <div className="photo-grid">
          {photos.map((p, i) => (
            <figure key={p.id} className="photo-card">
              <img src={p.thumbUrl} alt={`Spot photo ${i + 1}`} loading="lazy" />
              <figcaption>
                {i === 0 && <span className="tag">Cover</span>}
                <div className="actions">
                  <button className="small ghost" disabled={busy} onClick={() => choose(p.id)}>
                    Replace
                  </button>
                  <button className="small danger" disabled={busy} onClick={() => remove(p)}>
                    Remove
                  </button>
                </div>
              </figcaption>
            </figure>
          ))}
        </div>
      )}
      <input ref={inputRef} type="file" accept="image/jpeg,image/png" hidden onChange={handleFile} />
      <button className="small" disabled={busy} onClick={() => choose(null)}>
        {busy ? 'Working...' : 'Upload a photo'}
      </button>
    </section>
  )
}
