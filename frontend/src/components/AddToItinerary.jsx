import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api, { errorMessage } from '../api'
import { formatDate } from '../format.js'

// Shown on the spot details page for tourists: pick an itinerary and a day, then add the spot (FR-028).
export default function AddToItinerary({ spot }) {
  const [itineraries, setItineraries] = useState(null)
  const [itineraryId, setItineraryId] = useState('')
  const [days, setDays] = useState([])
  const [dayId, setDayId] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api
      .get('/itineraries')
      .then((res) => {
        setItineraries(res.data)
        if (res.data.length) setItineraryId(String(res.data[0].id))
      })
      .catch((err) => setError(errorMessage(err)))
  }, [])

  useEffect(() => {
    if (!itineraryId) return
    api
      .get(`/itineraries/${itineraryId}`)
      .then((res) => {
        setDays(res.data.days)
        setDayId(res.data.days.length ? String(res.data.days[0].id) : '')
      })
      .catch((err) => setError(errorMessage(err)))
  }, [itineraryId])

  async function add() {
    setMessage('')
    setError('')
    setBusy(true)
    try {
      await api.post(`/itineraries/${itineraryId}/stops`, { dayId: Number(dayId), spotId: spot.id })
      setMessage(`"${spot.name}" was added to your itinerary.`)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  if (!itineraries) return null

  return (
    <section className="card">
      <h2>Add to an itinerary</h2>
      {itineraries.length === 0 ? (
        <p>
          You have no itineraries yet. <Link to="/itineraries/new">Create one</Link> to start planning.
        </p>
      ) : (
        <>
          {message && (
            <div className="alert success">
              {message} <Link to={`/itineraries/${itineraryId}`}>View itinerary</Link>
            </div>
          )}
          {error && <div className="alert error">{error}</div>}
          <div className="toolbar">
            <select value={itineraryId} onChange={(e) => setItineraryId(e.target.value)} aria-label="Itinerary">
              {itineraries.map((it) => (
                <option key={it.id} value={it.id}>
                  {it.title}
                </option>
              ))}
            </select>
            <select value={dayId} onChange={(e) => setDayId(e.target.value)} aria-label="Day">
              {days.map((d) => (
                <option key={d.id} value={d.id}>
                  Day {d.dayNumber} ({formatDate(d.date)})
                </option>
              ))}
            </select>
            <button className="small" disabled={busy || !dayId} onClick={add}>
              {busy ? 'Adding...' : 'Add spot'}
            </button>
          </div>
        </>
      )}
    </section>
  )
}
