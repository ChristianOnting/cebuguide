import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import api, { errorMessage, fieldErrors } from '../api'
import { todayIso } from '../format.js'

export default function ItineraryForm() {
  const { id } = useParams()
  const editing = Boolean(id)
  const navigate = useNavigate()
  const [form, setForm] = useState({ title: '', startDate: todayIso(), numDays: 3 })
  const [errors, setErrors] = useState({})
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(editing)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!editing) return
    api
      .get(`/itineraries/${id}`)
      .then((res) => setForm({ title: res.data.title, startDate: res.data.startDate, numDays: res.data.numDays }))
      .catch((err) => setError(errorMessage(err)))
      .finally(() => setLoading(false))
  }, [id, editing])

  const update = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  function validate() {
    const found = {}
    if (!form.title.trim()) found.title = 'Title is required.'
    if (!form.startDate) found.startDate = 'Start date is required.'
    const days = Number(form.numDays)
    if (!Number.isInteger(days) || days < 1 || days > 14) found.numDays = 'Enter a number of days from 1 to 14.'
    return found
  }

  async function save(confirmRemoval) {
    const payload = { title: form.title, startDate: form.startDate, numDays: Number(form.numDays), confirmRemoval }
    const res = editing ? await api.put(`/itineraries/${id}`, payload) : await api.post('/itineraries', payload)
    navigate(`/itineraries/${res.data.id}`, { replace: true })
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    const found = validate()
    setErrors(found)
    if (Object.keys(found).length) return
    setBusy(true)
    try {
      await save(false)
    } catch (err) {
      // Fewer days would delete stops: ask first, then send the request again with the confirmation.
      if (err.response?.status === 409 && err.response.data?.fieldErrors?.numDays) {
        if (window.confirm(`${err.response.data.message}\n\nContinue?`)) {
          try {
            await save(true)
            return
          } catch (err2) {
            setErrors(fieldErrors(err2))
            setError(errorMessage(err2))
          }
        }
      } else {
        setErrors(fieldErrors(err))
        setError(errorMessage(err))
      }
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <p className="center">Loading...</p>

  return (
    <>
      <h1>{editing ? 'Edit itinerary' : 'New itinerary'}</h1>
      <p className="muted">
        <Link to={editing ? `/itineraries/${id}` : '/itineraries'}>Back</Link>
      </p>
      <section className="card" style={{ maxWidth: 560 }}>
        {error && <div className="alert error">{error}</div>}
        <form onSubmit={handleSubmit} noValidate>
          <label htmlFor="title">Title</label>
          <input id="title" value={form.title} onChange={update('title')} maxLength={100} placeholder="e.g. Cebu City weekend" />
          {errors.title && <span className="field-error">{errors.title}</span>}
          <label htmlFor="startDate">Start date</label>
          <input id="startDate" type="date" value={form.startDate} min={editing ? undefined : todayIso()} onChange={update('startDate')} />
          {errors.startDate && <span className="field-error">{errors.startDate}</span>}
          <label htmlFor="numDays">Number of days (1 to 14)</label>
          <input id="numDays" type="number" min={1} max={14} value={form.numDays} onChange={update('numDays')} />
          {errors.numDays && <span className="field-error">{errors.numDays}</span>}
          <button type="submit" disabled={busy}>
            {busy ? 'Saving...' : editing ? 'Save changes' : 'Create itinerary'}
          </button>
        </form>
      </section>
    </>
  )
}
