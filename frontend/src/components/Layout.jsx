import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'
import { roleLabel } from '../auth/paths.js'

// The menu depends on the role of the logged-in user. Visitors who are not logged in only see the directory.
const MENUS = {
  TOURIST: [
    { to: '/tourist/dashboard', label: 'Dashboard' },
    { to: '/spots', label: 'Explore Spots' },
    { to: '/itineraries', label: 'My Itineraries' },
    { to: '/profile', label: 'My Profile' },
    { to: '/change-password', label: 'Change Password' },
  ],
  ADMIN: [
    { to: '/admin/dashboard', label: 'Dashboard' },
    { to: '/admin/spots', label: 'Spots' },
    { to: '/admin/categories', label: 'Categories' },
    { to: '/admin/users', label: 'Users' },
    { to: '/spots', label: 'Explore Spots' },
    { to: '/profile', label: 'My Profile' },
    { to: '/change-password', label: 'Change Password' },
  ],
}
const GUEST_MENU = [{ to: '/spots', label: 'Explore Spots' }]

export default function Layout() {
  const { user, loading, logout } = useAuth()
  const navigate = useNavigate()

  async function handleLogout() {
    await logout()
    navigate('/login', { replace: true })
  }

  if (loading) return <p className="center">Loading...</p>
  const items = user ? MENUS[user.role] : GUEST_MENU

  return (
    <>
      <header className="topbar">
        <span className="brand">CebuGuide</span>
        <nav>
          {items.map((item) => (
            <NavLink key={item.to} to={item.to} className={({ isActive }) => (isActive ? 'active' : undefined)}>
              {item.label}
            </NavLink>
          ))}
        </nav>
        <div className="who">
          {user ? (
            <>
              <span>{user.name}</span>
              <span className={`badge ${user.role.toLowerCase()}`}>{roleLabel(user.role)}</span>
              <button className="secondary" onClick={handleLogout}>
                Log out
              </button>
            </>
          ) : (
            <>
              <Link className="guest-link" to="/login">
                Log in
              </Link>
              <Link className="guest-link" to="/register">
                Register
              </Link>
            </>
          )}
        </div>
      </header>
      <main className="page">
        <Outlet />
      </main>
    </>
  )
}
