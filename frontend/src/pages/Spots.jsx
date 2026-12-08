import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import api, { errorMessage } from '../api'
import Pager from '../components/Pager.jsx'

export default function Spots() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') || ''
  const category = params.get('category') || ''
  const sort = params.get('sort') || 'asc'
  const page = Number(params.get('page') || 0)

  const [text, setText] = useState(q)
  const [categories, setCategories] = useState([])
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  function update(changes) {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([key, value]) => {
      if (value === '' || value === null || value === undefined) next.delete(key)
      else next.set(key, value)
    })
    setParams(next, { replace: true })
  }

  useEffect(() => {
    api
      .get('/categories')
      .then((res) => setCategories(res.data))
      .catch(() => {})
  }, [])

  // Search as the user types (with a short pause), going back to the first page.
  useEffect(() => {
    if (text === q) return
    const timer = setTimeout(() => update({ q: text, page: '' }), 300)
    return () => clearTimeout(timer)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [text])

  useEffect(() => {
    api
      .get('/spots', { params: { q, categoryId: category || undefined, sort, page } })
      .then((res) => {
        setData(res.data)
        setError('')
      })
      .catch((err) => setError(errorMessage(err)))
  }, [q, category, sort, page])

  // Jump back to the top when another page is opened, so the change is visible.
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }, [page])

  // A page number beyond the last page (for example from an old link) goes to the last page.
  useEffect(() => {
    if (data && data.totalPages > 0 && page >= data.totalPages) update({ page: data.totalPages - 1 || '' })
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [data])

  return (
    <>
      <h1>Explore Cebu</h1>
      <p className="muted">Find tourist spots by name, description, or category</p>
      <div className="toolbar">
        <input type="search" placeholder="Search spots" value={text} onChange={(e) => setText(e.target.value)} aria-label="Search spots" />
        <select value={category} onChange={(e) => update({ category: e.target.value, page: '' })} aria-label="Category filter">
          <option value="">All categories</option>
          {categories.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
        <select value={sort} onChange={(e) => update({ sort: e.target.value === 'asc' ? '' : e.target.value, page: '' })} aria-label="Sort order">
          <option value="asc">Name A to Z</option>
          <option value="desc">Name Z to A</option>
        </select>
      </div>
      {error && <div className="alert error">{error}</div>}
      {!data ? (
        <p className="center">Loading...</p>
      ) : data.items.length === 0 ? (
        <div className="card empty">No spots found.</div>
      ) : (
        <>
          <p className="muted small">
            Showing {data.page * data.pageSize + 1} to {data.page * data.pageSize + data.items.length} of {data.totalItems}{' '}
            {data.totalItems === 1 ? 'spot' : 'spots'}
          </p>
          <div className="spot-grid">
            {data.items.map((s) => (
              <Link key={s.id} to={`/spots/${s.id}`} className="spot-card">
                {s.thumbnailUrl ? (
                  <img className="thumb" src={s.thumbnailUrl} alt={s.name} />
                ) : (
                  <div className="thumb placeholder" style={{ background: s.category.markerColor }}>
                    {s.name.charAt(0)}
                  </div>
                )}
                <div className="spot-body">
                  <h2>{s.name}</h2>
                  <span className="tag" style={{ borderColor: s.category.markerColor, color: s.category.markerColor }}>
                    {s.category.name}
                  </span>
                  {s.indoor && <span className="tag indoor">Indoor</span>}
                  <p>{s.excerpt}</p>
                </div>
              </Link>
            ))}
          </div>
          <Pager page={data.page} totalPages={data.totalPages} onChange={(p) => update({ page: p === 0 ? '' : p })} />
        </>
      )}
    </>
  )
}
