import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import api, { errorMessage } from '../api'
import { formatRange } from '../format.js'

export default function Itineraries() {
  const location = useLocation()
  const [items, setItems] = useState(null)
  const [message, setMessage] = useState(location.state?.message || '')
  const [error, setError] = useState('')

  const load = useCallback(() => {
    api
      .get('/itineraries')
      .then((res) => setItems(res.data))
      .catch((err) => setError(errorMessage(err)))
  }, [])

  useEffect(() => {
    load()
  }, [load])

  async function remove(it) {
    if (!window.confirm(`Delete "${it.title}"? Its days and stops will be removed too.`)) return
    try {
      await api.delete(`/itineraries/${it.id}`)
      setMessage(`"${it.title}" was deleted.`)
      load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  return (
    <>
      <h1>My itineraries</h1>
      <p className="muted">Plan your trips day by day</p>
      <div className="toolbar">
        <span className="spacer" />
        <Link className="link-button" to="/itineraries/new">
          New itinerary
        </Link>
      </div>
      {message && <div className="alert success">{message}</div>}
      {error && <div className="alert error">{error}</div>}
      {!items ? (
        <p className="center">Loading...</p>
      ) : items.length === 0 ? (
        <div className="card empty">
          You have no itineraries yet. <Link to="/itineraries/new">Create your first one</Link>.
        </div>
      ) : (
        <section className="card table-scroll">
          <table>
            <thead>
              <tr>
                <th>Title</th>
                <th>Dates</th>
                <th>Days</th>
                <th>Stops</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {items.map((it) => (
                <tr key={it.id}>
                  <td>
                    <Link to={`/itineraries/${it.id}`}>{it.title}</Link>
                  </td>
                  <td>{formatRange(it.startDate, it.endDate)}</td>
                  <td>{it.numDays}</td>
                  <td>{it.stopCount}</td>
                  <td>
                    <div className="actions">
                      <Link className="link-button small-link" to={`/itineraries/${it.id}`}>
                        Open
                      </Link>
                      <button className="small danger" onClick={() => remove(it)}>
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </>
  )
}
