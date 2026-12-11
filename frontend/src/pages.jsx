import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { api, media, money, nameOf, textOf } from './api';
import { CategorySidebar, Logo, ProductCard, StoreLayout } from './components';
import { useAuth, useLang, useShop } from './context';
import { site } from './site';

function useCategories() {
  const [tree, setTree] = useState([]);
  useEffect(() => { api('/api/categories').then(setTree).catch(() => setTree([])); }, []);
  return tree;
}

function Shell({ shop = false, children }) {
  const tree = useCategories();
  return <StoreLayout shop={shop} sidebar={<CategorySidebar tree={tree} />}>{children}</StoreLayout>;
}

function ErrorNote({ error }) {
  if (!error) return null;
  return <p className="error">{error.message}</p>;
}

export function HomePage() {
  const { t, lang } = useLang();
  const tree = useCategories();
  return (
    <Shell>
      <section className="hero">
        <div>
          <h1>{t('heroTitle')}</h1>
          <p>{t('heroText')}</p>
          <Link className="btn light" to="/shop">{t('browse')}</Link>
        </div>
        <Logo light />
      </section>
      <div className="grid">
        {tree.map((category) => (
          <Link key={category.id} className="cat-card" to={`/shop?category=${category.slug}`}>
            <strong>{nameOf(category, lang)}</strong>
            <span>{textOf(category, lang, 'description')}</span>
          </Link>
        ))}
      </div>
    </Shell>
  );
}

export function ShopPage() {
  const { t, lang } = useLang();
  const [params, setParams] = useSearchParams();
  const [data, setData] = useState({ items: [], page: 0, total: 0, size: 12 });
  const [q, setQ] = useState(params.get('q') || '');
  const category = params.get('category') || '';
  const page = Number(params.get('page') || 0);
  useEffect(() => {
    const query = new URLSearchParams();
    if (category) query.set('category', category);
    if (params.get('q')) query.set('q', params.get('q'));
    query.set('page', String(page));
    query.set('size', '12');
    api(`/api/products?${query}`).then(setData).catch(() => setData({ items: [], page: 0, total: 0, size: 12 }));
  }, [category, page, params]);
  const submit = (event) => {
    event.preventDefault();
    const next = new URLSearchParams(params);
    if (q) next.set('q', q); else next.delete('q');
    next.delete('page');
    setParams(next);
  };
  const pages = Math.max(1, Math.ceil(data.total / (data.size || 12)));
  return (
    <Shell shop>
      <form className="toolbar" onSubmit={submit}>
        <input value={q} onChange={(event) => setQ(event.target.value)} placeholder={t('searchPh')} aria-label={t('search')} />
        <button className="btn" type="submit">{t('search')}</button>
      </form>
      {data.items.length === 0 ? <p className="empty">{t('emptyShop')}</p> : (
        <div className="grid">{data.items.map((product) => <ProductCard key={product.id} product={product} />)}</div>
      )}
      {data.total > (data.size || 12) && (
        <div className="pager" style={{ marginTop: 16 }}>
          <button className="btn-ghost" type="button" disabled={page <= 0} onClick={() => setParams((prev) => { const n = new URLSearchParams(prev); n.set('page', String(page - 1)); return n; })}>{t('prev')}</button>
          <span>{t('page')} {page + 1} / {pages}</span>
          <button className="btn-ghost" type="button" disabled={page + 1 >= pages} onClick={() => setParams((prev) => { const n = new URLSearchParams(prev); n.set('page', String(page + 1)); return n; })}>{t('next')}</button>
        </div>
      )}
      <span className="muted" hidden>{lang}</span>
    </Shell>
  );
}

export function ProductPage() {
  const { id } = useParams();
  const { t, lang } = useLang();
  const { user } = useAuth();
  const { refresh } = useShop();
  const navigate = useNavigate();
  const [product, setProduct] = useState(null);
  const [error, setError] = useState(null);
  const [photo, setPhoto] = useState(0);
  const load = () => api(`/api/products/${id}`).then(setProduct).catch(setError);
  useEffect(() => { load(); }, [id]);
  if (error) return <Shell shop><ErrorNote error={error} /></Shell>;
  if (!product) return <Shell shop><p className="muted">...</p></Shell>;
  const ensureUser = () => {
    if (!user) {
      navigate(`/prijava?next=/proizvod/${id}`);
      return false;
    }
    return true;
  };
  const addToCart = async () => {
    if (!ensureUser()) return;
    try {
      await api('/api/cart', { method: 'POST', body: { productId: product.id, quantity: 1 } });
      await load();
      refresh();
    } catch (err) { setError(err); }
  };
  const toggleFavorite = async () => {
    if (!ensureUser()) return;
    try {
      await api(`/api/favorites/${product.id}`, { method: 'POST' });
      await load();
      refresh();
    } catch (err) { setError(err); }
  };
  const toggleWishlist = async () => {
    if (!ensureUser()) return;
    try {
      if (product.wishlist) await api(`/api/wishlist/${product.id}`, { method: 'DELETE' });
      else await api(`/api/wishlist/${product.id}`, { method: 'POST', body: {} });
      await load();
      refresh();
    } catch (err) { setError(err); }
  };
  const title = nameOf(product, lang);
  const image = product.images?.[photo];
  return (
    <Shell shop>
      <div className="product-layout">
        <div className="gallery">
          {image ? <img src={media(image)} alt="" /> : <div className="ph">{title.slice(0, 1)}</div>}
          <div className="thumbs">
            {(product.images || []).map((item, index) => (
              <button type="button" key={item} onClick={() => setPhoto(index)}><img src={media(item)} alt="" /></button>
            ))}
          </div>
        </div>
        <div>
          <h1 className="page-title">{title}</h1>
          <p className="muted">{nameOf({ nameBs: product.categoryNameBs, nameEn: product.categoryNameEn }, lang)}</p>
          <p className="price">
            {product.discountActive && <s>{money(product.price)}</s>}
            <strong>{money(product.effectivePrice)}</strong>
          </p>
          <p>{product.stock > 0 ? `${t('inStock')}: ${product.stock}` : t('outStock')}</p>
          <p>{textOf(product, lang, 'description')}</p>
          <div className="row-actions">
            <button className="btn" type="button" disabled={product.stock < 1} onClick={addToCart}>{t('addCart')}</button>
            <button className="btn-ghost" type="button" onClick={toggleFavorite}>{product.favorite ? '♥' : '♡'} {t('addFav')}</button>
            <button className="btn-ghost" type="button" onClick={toggleWishlist}>{t('addWish')}</button>
          </div>
          <ErrorNote error={error} />
        </div>
      </div>
    </Shell>
  );
}

export function AboutPage() {
  const { t } = useLang();
  return <Shell><h1 className="page-title">{t('aboutTitle')}</h1><p>{t('aboutText')}</p></Shell>;
}

export function ContactPage() {
  const { t } = useLang();
  const [form, setForm] = useState({ name: '', email: '', message: '' });
  const [notice, setNotice] = useState('');
  const [error, setError] = useState(null);
  const set = (key) => (event) => setForm({ ...form, [key]: event.target.value });
  const submit = async (event) => {
    event.preventDefault();
    setError(null);
    try {
      await api('/api/contact', { method: 'POST', body: form, auth: false });
      setNotice(t('sent'));
      setForm({ name: '', email: '', message: '' });
    } catch (err) { setError(err); }
  };
  return (
    <Shell>
      <h1 className="page-title">{t('contactTitle')}</h1>
      <p>{site.email} · {site.phone}</p>
      <form className="form-grid" onSubmit={submit}>
        <label>{t('name')}<input value={form.name} onChange={set('name')} required /></label>
        <label>{t('email')}<input type="email" value={form.email} onChange={set('email')} required /></label>
        <label className="wide">{t('message')}<textarea value={form.message} onChange={set('message')} required minLength={10} /></label>
        <button className="btn" type="submit">{t('send')}</button>
      </form>
      {notice && <p className="notice">{notice}</p>}
      <ErrorNote error={error} />
    </Shell>
  );
}

export function LocationPage() {
  const { t, lang } = useLang();
  return (
    <Shell>
      <h1 className="page-title">{t('locationTitle')}</h1>
      <p>{site.address}, {site.city}</p>
      <p>{t('hours')}: {lang === 'en' ? site.hoursEn : site.hoursBs}</p>
      <p>{site.phone}</p>
      <iframe className="map" title="mapa" src={site.map} />
    </Shell>
  );
}

export function CartPage() {
  const { t, lang } = useLang();
  const { user, setUser } = useAuth();
  const { refresh } = useShop();
  const [cart, setCart] = useState(null);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState('');
  const [form, setForm] = useState({
    customerName: `${user?.firstName || ''} ${user?.lastName || ''}`.trim() || user?.username || '',
    email: user?.email || '',
    phone: user?.phone || '',
    address: user?.address || '',
    city: user?.city || '',
    postalCode: user?.postalCode || '',
    note: '',
  });
  const load = () => api('/api/cart').then(setCart).catch(setError);
  useEffect(() => { load(); }, []);
  const set = (key) => (event) => setForm({ ...form, [key]: event.target.value });
  const checkout = async (event) => {
    event.preventDefault();
    setError(null);
    try {
      const order = await api('/api/orders', { method: 'POST', body: form });
      setNotice(`${t('order')} ${order.orderNumber}`);
      await load();
      refresh();
    } catch (err) { setError(err); }
  };
  return (
    <Shell>
      <h1 className="page-title">{t('cart')}</h1>
      <ErrorNote error={error} />
      {notice && <p className="notice">{notice}</p>}
      {!cart || cart.items.length === 0 ? <p className="empty">{t('emptyCart')}</p> : (
        <>
          {cart.items.map((item) => (
            <div className="cart-line" key={item.id}>
              {item.product.images?.[0] ? <img src={media(item.product.images[0])} alt="" /> : <div className="thumb" />}
              <div>
                <strong>{nameOf(item.product, lang)}</strong>
                <div className="row-actions">
                  <label>{t('qty')}
                    <input style={{ width: 70 }} type="number" min="1" value={item.quantity} onChange={(event) => api(`/api/cart/${item.id}`, { method: 'PUT', body: { quantity: Number(event.target.value) } }).then(setCart).then(refresh).catch(setError)} />
                  </label>
                  <button className="btn-ghost" type="button" onClick={() => api(`/api/cart/${item.id}`, { method: 'DELETE' }).then(setCart).then(refresh)}>{t('remove')}</button>
                </div>
              </div>
              <strong>{money(item.lineTotal)}</strong>
            </div>
          ))}
          <h2>{t('total')}: {money(cart.total)}</h2>
          <form className="form-grid" onSubmit={checkout}>
            <label>{t('name')}<input value={form.customerName} onChange={set('customerName')} required /></label>
            <label>{t('email')}<input type="email" value={form.email} onChange={set('email')} required /></label>
            <label>{t('phone')}<input value={form.phone} onChange={set('phone')} /></label>
            <label>{t('city')}<input value={form.city} onChange={set('city')} /></label>
            <label className="wide">{t('address')}<input value={form.address} onChange={set('address')} required /></label>
            <label>{t('postal')}<input value={form.postalCode} onChange={set('postalCode')} /></label>
            <label>{t('note')}<input value={form.note} onChange={set('note')} /></label>
            <button className="btn" type="submit">{t('checkout')}</button>
          </form>
        </>
      )}
      <span hidden>{setUser ? '' : ''}</span>
    </Shell>
  );
}

export function FavoritesPage() {
  const { t } = useLang();
  const { refresh } = useShop();
  const [items, setItems] = useState([]);
  useEffect(() => { api('/api/favorites').then(setItems).catch(() => setItems([])); }, []);
  return (
    <Shell>
      <h1 className="page-title">{t('favorites')}</h1>
      {items.length === 0 ? <p className="empty">{t('emptyFav')}</p> : (
        <div className="grid">
          {items.map((product) => (
            <div key={product.id}>
              <ProductCard product={product} />
              <button className="btn-ghost" type="button" onClick={() => api(`/api/favorites/${product.id}`, { method: 'POST' }).then(() => api('/api/favorites')).then(setItems).then(refresh)}>{t('remove')}</button>
            </div>
          ))}
        </div>
      )}
    </Shell>
  );
}

export function WishlistPage() {
  const { t, lang } = useLang();
  const { refresh } = useShop();
  const [items, setItems] = useState([]);
  const load = () => api('/api/wishlist').then(setItems);
  useEffect(() => { load(); }, []);
  return (
    <Shell>
      <h1 className="page-title">{t('wishlist')}</h1>
      {items.length === 0 ? <p className="empty">{t('emptyWish')}</p> : items.map((item) => (
        <div className="cart-line" key={item.id}>
          <div className="thumb" />
          <div>
            <strong>{nameOf(item.product, lang)}</strong>
            {item.note && <p className="muted">{item.note}</p>}
            <button className="btn-ghost" type="button" onClick={() => api(`/api/wishlist/${item.product.id}`, { method: 'DELETE' }).then(load).then(refresh)}>{t('remove')}</button>
          </div>
          <strong>{money(item.product.effectivePrice)}</strong>
        </div>
      ))}
    </Shell>
  );
}

export function LoginPage() {
  const { t } = useLang();
  const { login } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [form, setForm] = useState({ username: '', password: '' });
  const [error, setError] = useState(null);
  const submit = async (event) => {
    event.preventDefault();
    try {
      const user = await login(form.username, form.password);
      if (user.role === 'ADMIN') navigate('/admin');
      else navigate(params.get('next') || '/');
    } catch (err) { setError(err); }
  };
  return (
    <Shell>
      <h1 className="page-title">{t('login')}</h1>
      <form className="form-grid" onSubmit={submit}>
        <label className="wide">{t('username')}<input value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} required /></label>
        <label className="wide">{t('password')}<input type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required /></label>
        <button className="btn" type="submit">{t('login')}</button>
      </form>
      <ErrorNote error={error} />
      <p>{t('noAccount')} <Link to="/registracija">{t('register')}</Link></p>
    </Shell>
  );
}

export function RegisterPage() {
  const { t } = useLang();
  const { register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ username: '', email: '', password: '', firstName: '', lastName: '' });
  const [error, setError] = useState(null);
  const set = (key) => (event) => setForm({ ...form, [key]: event.target.value });
  const submit = async (event) => {
    event.preventDefault();
    try { await register(form); navigate('/'); } catch (err) { setError(err); }
  };
  return (
    <Shell>
      <h1 className="page-title">{t('register')}</h1>
      <form className="form-grid" onSubmit={submit}>
        <label>{t('username')}<input value={form.username} onChange={set('username')} required minLength={3} /></label>
        <label>{t('email')}<input type="email" value={form.email} onChange={set('email')} required /></label>
        <label>{t('password')}<input type="password" value={form.password} onChange={set('password')} required minLength={5} /></label>
        <label>{t('firstName')}<input value={form.firstName} onChange={set('firstName')} /></label>
        <label>{t('lastName')}<input value={form.lastName} onChange={set('lastName')} /></label>
        <button className="btn" type="submit">{t('register')}</button>
      </form>
      <ErrorNote error={error} />
      <p>{t('hasAccount')} <Link to="/prijava">{t('login')}</Link></p>
    </Shell>
  );
}

export function ProfilePage() {
  const { t } = useLang();
  const { user, setUser } = useAuth();
  const [form, setForm] = useState(user || {});
  const [password, setPassword] = useState({ currentPassword: '', newPassword: '' });
  const [orders, setOrders] = useState({ items: [] });
  const [notice, setNotice] = useState('');
  const [error, setError] = useState(null);
  useEffect(() => { api('/api/orders').then(setOrders).catch(() => {}); }, []);
  const set = (key) => (event) => setForm({ ...form, [key]: event.target.value });
  const save = async (event) => {
    event.preventDefault();
    try {
      const updated = await api('/api/profile', { method: 'PUT', body: form });
      localStorage.setItem('user', JSON.stringify(updated));
      setUser(updated);
      setNotice(t('saved'));
    } catch (err) { setError(err); }
  };
  const changePassword = async (event) => {
    event.preventDefault();
    try {
      await api('/api/profile/password', { method: 'PUT', body: password });
      setPassword({ currentPassword: '', newPassword: '' });
      setNotice(t('saved'));
    } catch (err) { setError(err); }
  };
  return (
    <Shell>
      <h1 className="page-title">{t('profile')}</h1>
      {notice && <p className="notice">{notice}</p>}
      <ErrorNote error={error} />
      <form className="form-grid" onSubmit={save}>
        <label>{t('email')}<input type="email" value={form.email || ''} onChange={set('email')} required /></label>
        <label>{t('phone')}<input value={form.phone || ''} onChange={set('phone')} /></label>
        <label>{t('firstName')}<input value={form.firstName || ''} onChange={set('firstName')} /></label>
        <label>{t('lastName')}<input value={form.lastName || ''} onChange={set('lastName')} /></label>
        <label className="wide">{t('address')}<input value={form.address || ''} onChange={set('address')} /></label>
        <label>{t('city')}<input value={form.city || ''} onChange={set('city')} /></label>
        <label>{t('postal')}<input value={form.postalCode || ''} onChange={set('postalCode')} /></label>
        <button className="btn" type="submit">{t('save')}</button>
      </form>
      <h2>{t('password')}</h2>
      <form className="form-grid" onSubmit={changePassword}>
        <label>{t('currentPassword')}<input type="password" value={password.currentPassword} onChange={(e) => setPassword({ ...password, currentPassword: e.target.value })} required /></label>
        <label>{t('newPassword')}<input type="password" value={password.newPassword} onChange={(e) => setPassword({ ...password, newPassword: e.target.value })} required minLength={5} /></label>
        <button className="btn" type="submit">{t('save')}</button>
      </form>
      <h2>{t('orders')}</h2>
      {(orders.items || []).length === 0 ? <p className="empty">{t('orders')}</p> : (orders.items || []).map((order) => (
        <p key={order.id}><strong>{order.orderNumber}</strong> · {order.status} · {money(order.total)}</p>
      ))}
    </Shell>
  );
}
