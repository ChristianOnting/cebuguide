import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import api, { errorMessage } from '../api'
import { formatDate, formatRange } from '../format.js'

function StopRow({ stop, index, count, day, days, onAction }) {
  const [note, setNote] = useState(stop.note || '')
  const changed = note.trim() !== (stop.note || '')

  return (
    <li className="stop-row">
      <div className="stop-main">
        <span className="stop-number">{stop.order}</span>
        <div className="stop-info">
          <div>
            <Link to={`/spots/${stop.spot.id}`}>
              <strong>{stop.spot.name}</strong>
            </Link>{' '}
            <span className="tag" style={{ borderColor: stop.spot.category.markerColor, color: stop.spot.category.markerColor }}>
              {stop.spot.category.name}
            </span>
            {!stop.spot.active && <span className="tag unavailable">No longer available</span>}
          </div>
          <div className="muted small">{stop.spot.address}</div>
          <div className="note-line">
            <input value={note} onChange={(e) => setNote(e.target.value)} maxLength={200} placeholder="Add a note (optional)" aria-label="Note" />
            <button className="small ghost" disabled={!changed} onClick={() => onAction(() => api.put(`/itineraries/${day.itineraryId}/stops/${stop.id}/note`, { note }))}>
              Save note
            </button>
          </div>
        </div>
      </div>
      <div className="stop-actions">
        <button className="small ghost" disabled={index === 0} onClick={() => onAction(() => day.reorder(index, index - 1))}>
          Up
        </button>
        <button className="small ghost" disabled={index === count - 1} onClick={() => onAction(() => day.reorder(index, index + 1))}>
          Down
        </button>
        {days.length > 1 && (
          <select
            aria-label="Move to day"
            value=""
            onChange={(e) => e.target.value && onAction(() => api.post(`/itineraries/${day.itineraryId}/stops/${stop.id}/move`, { dayId: Number(e.target.value) }))}
          >
            <option value="">Move to...</option>
            {days
              .filter((d) => d.id !== day.id)
              .map((d) => (
                <option key={d.id} value={d.id}>
                  Day {d.dayNumber}
                </option>
              ))}
          </select>
        )}
        <button className="small danger" onClick={() => window.confirm(`Remove "${stop.spot.name}" from this day?`) && onAction(() => api.delete(`/itineraries/${day.itineraryId}/stops/${stop.id}`))}>
          Remove
        </button>
      </div>
    </li>
  )
}

function DayCard({ itineraryId, day, days, options, onAction }) {
  const [choice, setChoice] = useState('')

  // Moves the stop at index "from" to index "to" and sends the complete new order (FR-030).
  const reorder = (from, to) => {
    const ids = day.stops.map((s) => s.id)
    const [moved] = ids.splice(from, 1)
    ids.splice(to, 0, moved)
    return api.put(`/itineraries/${itineraryId}/days/${day.id}/order`, { stopIds: ids })
  }
  const dayApi = { itineraryId, id: day.id, reorder }

  return (
    <section className="card day-card">
      <h2>
        Day {day.dayNumber} <span className="muted small">{formatDate(day.date)}</span>
      </h2>
      {day.stops.length === 0 ? (
        <p className="muted">No stops yet. Add a spot below or from the spot directory.</p>
      ) : (
        <ol className="stop-list">
          {day.stops.map((s, i) => (
            <StopRow key={s.id} stop={s} index={i} count={day.stops.length} day={dayApi} days={days} onAction={onAction} />
          ))}
        </ol>
      )}
      <div className="toolbar">
        <select value={choice} onChange={(e) => setChoice(e.target.value)} aria-label={`Spot to add to day ${day.dayNumber}`}>
          <option value="">Choose a spot to add</option>
          {options.map((o) => (
            <option key={o.id} value={o.id}>
              {o.name}
            </option>
          ))}
        </select>
        <button
          className="small"
          disabled={!choice}
          onClick={() => {
            onAction(() => api.post(`/itineraries/${itineraryId}/stops`, { dayId: day.id, spotId: Number(choice) }))
            setChoice('')
          }}
        >
          Add to day {day.dayNumber}
        </button>
      </div>
    </section>
  )
}

export default function ItineraryDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [itinerary, setItinerary] = useState(null)
  const [options, setOptions] = useState([])
  const [error, setError] = useState('')
  const [fatal, setFatal] = useState('')

  const load = useCallback(() => {
    api
      .get(`/itineraries/${id}`)
      .then((res) => setItinerary(res.data))
      .catch((err) => setFatal(errorMessage(err)))
  }, [id])

  useEffect(() => {
    load()
    api
      .get('/spots/options')
      .then((res) => setOptions(res.data))
      .catch(() => {})
  }, [load])

  // Runs a change on the server; every change endpoint returns the updated itinerary.
  async function act(request) {
    setError('')
    try {
      const res = await request()
      if (res?.data?.days) setItinerary(res.data)
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  async function removeItinerary() {
    if (!window.confirm(`Delete "${itinerary.title}"? Its days and stops will be removed too.`)) return
    try {
      await api.delete(`/itineraries/${id}`)
      navigate('/itineraries', { replace: true, state: { message: `"${itinerary.title}" was deleted.` } })
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  if (fatal)
    return (
      <>
        <div className="alert error">{fatal}</div>
        <Link to="/itineraries">Back to my itineraries</Link>
      </>
    )
  if (!itinerary) return <p className="center">Loading...</p>

  return (
    <>
      <p>
        <Link to="/itineraries">Back to my itineraries</Link>
      </p>
      <div className="title-row">
        <div>
          <h1>{itinerary.title}</h1>
          <p className="muted">
            {formatRange(itinerary.startDate, itinerary.endDate)} ({itinerary.numDays} {itinerary.numDays === 1 ? 'day' : 'days'})
          </p>
        </div>
        <div className="actions">
          <Link className="link-button small-link" to={`/itineraries/${id}/edit`}>
            Edit
          </Link>
          <button className="small danger" onClick={removeItinerary}>
            Delete
          </button>
        </div>
      </div>
      {error && <div className="alert error">{error}</div>}
      {itinerary.days.map((d) => (
        <DayCard key={d.id} itineraryId={itinerary.id} day={d} days={itinerary.days} options={options} onAction={act} />
      ))}
    </>
  )
}
