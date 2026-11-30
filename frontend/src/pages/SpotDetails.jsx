import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import api, { errorMessage } from '../api'

export default function SpotDetails() {
  const { id } = useParams()
  const [spot, setSpot] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api
      .get(`/spots/${id}`)
      .then((res) => setSpot(res.data))
      .catch((err) => setError(err.response?.status === 404 ? 'This spot was not found or is no longer available.' : errorMessage(err)))
  }, [id])

  if (error)
    return (
      <>
        <div className="alert error">{error}</div>
        <Link to="/spots">Back to all spots</Link>
      </>
    )
  if (!spot) return <p className="center">Loading...</p>

  return (
    <>
      <p>
        <Link to="/spots">Back to all spots</Link>
      </p>
      <section className="card detail">
        <div className="thumb placeholder wide" style={{ background: spot.category.markerColor }}>
          {spot.name.charAt(0)}
        </div>
        <h1>{spot.name}</h1>
        <p>
          <span className="tag" style={{ borderColor: spot.category.markerColor, color: spot.category.markerColor }}>
            {spot.category.name}
          </span>
          {spot.indoor && <span className="tag indoor">Indoor</span>}
        </p>
        <p className="description">{spot.description}</p>
        <dl>
          <dt>Address</dt>
          <dd>{spot.address}</dd>
          <dt>Coordinates</dt>
          <dd>
            {spot.latitude}, {spot.longitude}
          </dd>
        </dl>
      </section>
    </>
  )
}
