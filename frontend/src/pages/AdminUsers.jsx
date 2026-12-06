import { useEffect, useState } from 'react'
import api, { errorMessage } from '../api'
import Pager from '../components/Pager.jsx'

export default function AdminUsers() {
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const [error, setError] = useState('')

  useEffect(() => {
    api
      .get('/admin/users', { params: { page } })
      .then((res) => setData(res.data))
      .catch((err) => setError(errorMessage(err)))
  }, [page])

  if (error) return <div className="alert error">{error}</div>
  if (!data) return <p className="center">Loading...</p>

  return (
    <>
      <h1>Users</h1>
      <p className="muted">{data.totalItems} registered accounts</p>
      <section className="card table-scroll">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Name</th>
              <th>Email</th>
              <th>Role</th>
              <th>Registered</th>
            </tr>
          </thead>
          <tbody>
            {data.items.map((u) => (
              <tr key={u.id}>
                <td>{u.id}</td>
                <td>{u.name}</td>
                <td>{u.email}</td>
                <td>{u.role}</td>
                <td>{new Date(u.createdAt).toLocaleString()}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
      <Pager page={data.page} totalPages={data.totalPages} onChange={setPage} />
    </>
  )
}
