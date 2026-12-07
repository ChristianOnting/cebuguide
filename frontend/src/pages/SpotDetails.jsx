import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import api, { errorMessage } from '../api'
import { useAuth } from '../auth/AuthContext.jsx'
import AddToItinerary from '../components/AddToItinerary.jsx'

// Big photo with small previews; a colored tile when the spot has no photos yet.
function Gallery({ spot }) {
  const [active, setActive] = useState(0)
  const photos = spot.photos || []
  if (photos.length === 0) {
    return (
      <div className="thumb placeholder wide" style={{ background: spot.category.markerColor }}>
        {spot.name.charAt(0)}
      </div>
    )
  }
  return (
    <div className="gallery">
      <img className="gallery-main" src={photos[Math.min(active, photos.length - 1)].url} alt={spot.name} />
      {photos.length > 1 && (
        <div className="gallery-thumbs">
          {photos.map((p, i) => (
            <button key={p.id} className={`gallery-thumb ${i === active ? 'current' : ''}`} onClick={() => setActive(i)} aria-label={`Show photo ${i + 1}`}>
              <img src={p.thumbUrl} alt="" loading="lazy" />
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

export default function SpotDetails() {
  const { id } = useParams()
  const { user } = useAuth()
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
        <Gallery spot={spot} />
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
      {user?.role === 'TOURIST' && <AddToItinerary spot={spot} />}
      {!user && (
        <p className="muted">
          <Link to="/login">Log in</Link> as a tourist to add this spot to an itinerary.
        </p>
      )}
    </>
  )
}
