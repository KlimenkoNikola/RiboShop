import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { AdminApp } from './admin';
import { AuthProvider, LangProvider, ShopProvider, useAuth } from './context';
import { AboutPage, CartPage, ContactPage, FavoritesPage, HomePage, LocationPage, LoginPage, ProductPage, ProfilePage, RegisterPage, ShopPage, WishlistPage } from './pages';

function Private() {
  const { user, ready } = useAuth();
  const location = useLocation();
  if (!ready) return null;
  if (!user) return <Navigate to={`/prijava?next=${encodeURIComponent(location.pathname)}`} replace />;
  return <Outlet />;
}

function StoreGate() {
  const { user, ready } = useAuth();
  if (!ready) return null;
  if (user?.role === 'ADMIN') return <Navigate to="/admin" replace />;
  return <Outlet />;
}

export default function App() {
  return (
    <LangProvider>
      <AuthProvider>
        <ShopProvider>
          <BrowserRouter>
            <Routes>
              <Route path="/admin" element={<AdminApp />} />
              <Route element={<StoreGate />}>
                <Route path="/" element={<HomePage />} />
                <Route path="/shop" element={<ShopPage />} />
                <Route path="/proizvod/:id" element={<ProductPage />} />
                <Route path="/o-nama" element={<AboutPage />} />
                <Route path="/kontakt" element={<ContactPage />} />
                <Route path="/lokacija" element={<LocationPage />} />
                <Route path="/prijava" element={<LoginPage />} />
                <Route path="/registracija" element={<RegisterPage />} />
                <Route element={<Private />}>
                  <Route path="/korpa" element={<CartPage />} />
                  <Route path="/omiljeno" element={<FavoritesPage />} />
                  <Route path="/lista-zelja" element={<WishlistPage />} />
                  <Route path="/profil" element={<ProfilePage />} />
                </Route>
              </Route>
            </Routes>
          </BrowserRouter>
        </ShopProvider>
      </AuthProvider>
    </LangProvider>
  );
}
