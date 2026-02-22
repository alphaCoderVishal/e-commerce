import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { useCart } from '../contexts/CartContext';

export default function AppShell({ children }) {
  const { user, isAuthenticated, isAdmin, logout } = useAuth();
  const { cart } = useCart();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/catalog');
  }

  return (
    <div className="app-root">
      <header className="top-nav">
        <Link className="brand-block" to="/catalog">
          <span className="brand-kicker">Resume-Ready Project</span>
          <h1>Resume Commerce</h1>
        </Link>

        <nav className="menu-links">
          <NavLink to="/catalog">Catalog</NavLink>
          {isAuthenticated && <NavLink to="/cart">Cart ({cart.totalItems || 0})</NavLink>}
          {isAuthenticated && <NavLink to="/orders">Orders</NavLink>}
          {isAdmin && <NavLink to="/admin">Admin</NavLink>}
        </nav>

        <div className="auth-actions">
          {!isAuthenticated && (
            <>
              <NavLink className="button ghost" to="/login">
                Log In
              </NavLink>
              <NavLink className="button" to="/register">
                Register
              </NavLink>
            </>
          )}

          {isAuthenticated && (
            <>
              <span className="user-chip">
                {user?.email}
                <small>{user?.role}</small>
              </span>
              <button className="button ghost" onClick={handleLogout}>
                Logout
              </button>
            </>
          )}
        </div>
      </header>

      <main className="main-content">{children}</main>
    </div>
  );
}
