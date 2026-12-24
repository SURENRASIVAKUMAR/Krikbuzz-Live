import { Outlet, useLocation } from 'react-router-dom';
import Navbar from '../components/Navbar';
import Footer from '../components/Footer';

const FULL_BLEED_ROUTES = ['/', '/login', '/signup'];
const STANDALONE_AUTH_ROUTES = ['/login', '/signup'];

export default function MainLayout() {
  const location = useLocation();
  const isFullBleed = FULL_BLEED_ROUTES.includes(location.pathname);
  const isStandaloneAuth = STANDALONE_AUTH_ROUTES.includes(location.pathname);

  return (
    <div className="app-shell">
      {!isStandaloneAuth && <Navbar />}
      <main className={`main-content ${isFullBleed ? 'full-bleed' : ''}`}>
        <div key={location.pathname} className="page-enter">
          <Outlet />
        </div>
      </main>
      {!isStandaloneAuth && <Footer />}
    </div>
  );
}
