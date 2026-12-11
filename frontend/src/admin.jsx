import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api, media, money, nameOf } from './api';
import { useAuth, useLang } from './context';

const labels = {
  bs: {
    categories: 'Kategorije', products: 'Proizvodi', orders: 'Narudžbe', users: 'Korisnici',
    messages: 'Poruke', logs: 'Logovi', password: 'Lozinka', logout: 'Odjava',
    parent: 'Nadkategorija', none: 'Bez nadkategorije', active: 'Aktivno',
    save: 'Sačuvaj', remove: 'Obriši', image: 'Slika', images: 'Slike', newItem: 'Novo',
    sku: 'Šifra', price: 'Cijena', percent: 'Popust %', amount: 'Popust KM',
    start: 'Popust od', end: 'Popust do', stock: 'Stanje', read: 'Pročitano',
    audit: 'Aktivnost', prices: 'Cijene', discounts: 'Popusti', statuses: 'Statusi',
    onlyAdmin: 'Ova stranica je samo za administratora.',
  },
  en: {
    categories: 'Categories', products: 'Products', orders: 'Orders', users: 'Users',
    messages: 'Messages', logs: 'Logs', password: 'Password', logout: 'Sign out',
    parent: 'Parent', none: 'No parent', active: 'Active',
    save: 'Save', remove: 'Delete', image: 'Image', images: 'Images', newItem: 'New',
    sku: 'SKU', price: 'Price', percent: 'Discount %', amount: 'Discount KM',
    start: 'Discount from', end: 'Discount until', stock: 'Stock', read: 'Read',
    audit: 'Activity', prices: 'Prices', discounts: 'Discounts', statuses: 'Statuses',
    onlyAdmin: 'This page is for the administrator only.',
  },
};

function flatten(nodes, depth = 0, acc = []) {
  nodes.forEach((node) => {
    acc.push({ ...node, depth });
    flatten(node.children || [], depth + 1, acc);
  });
  return acc;
}

function toLocal(value) {
  if (!value) return '';
  const date = new Date(value);
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function toIso(value) {
  if (!value) return null;
  return new Date(value).toISOString();
}

export function AdminApp() {
  const { user, ready, login, logout } = useAuth();
  const { lang, setLang, t } = useLang();
  const L = labels[lang] || labels.bs;
  const [section, setSection] = useState('categories');
  const [form, setForm] = useState({ username: 'admin', password: '' });
  const [error, setError] = useState(null);
  if (!ready) return null;
  if (!user) {
    return (
      <main className="admin-main">
        <form className="admin-card form-grid" style={{ maxWidth: 460, margin: '10vh auto' }} onSubmit={async (event) => {
          event.preventDefault();
          try { await login(form.username, form.password); } catch (err) { setError(err); }
        }}>
          <h1>RiboShop admin</h1>
          <label className="wide">{t('username')}<input value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} /></label>
          <label className="wide">{t('password')}<input type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></label>
          {error && <p className="error wide">{error.message}</p>}
          <button className="btn" type="submit">{t('login')}</button>
        </form>
      </main>
    );
  }
  if (user.role !== 'ADMIN') return <main className="admin-main"><p>{L.onlyAdmin}</p></main>;
  const sections = ['categories', 'products', 'orders', 'users', 'messages', 'logs', 'password'];
  return (
    <div className="admin">
      <aside className="admin-side">
        <strong>RiboShop</strong>
        {sections.map((key) => (
          <button key={key} className={section === key ? 'active' : ''} type="button" onClick={() => setSection(key)}>{L[key]}</button>
        ))}
        <button type="button" onClick={() => setLang(lang === 'bs' ? 'en' : 'bs')}>{lang.toUpperCase()}</button>
        <button type="button" onClick={logout}>{L.logout}</button>
      </aside>
      <main className="admin-main">
        {section === 'categories' && <Categories L={L} lang={lang} />}
        {section === 'products' && <Products L={L} lang={lang} />}
        {section === 'orders' && <Orders L={L} />}
        {section === 'users' && <Users L={L} />}
        {section === 'messages' && <Messages L={L} />}
        {section === 'logs' && <Logs L={L} />}
        {section === 'password' && <PasswordForm t={t} />}
      </main>
    </div>
  );
}

function Categories({ L, lang }) {
  const [tree, setTree] = useState([]);
  const [form, setForm] = useState({ nameBs: '', nameEn: '', descriptionBs: '', descriptionEn: '', sortOrder: 0, active: true, parentId: '' });
  const [editing, setEditing] = useState(null);
  const [error, setError] = useState(null);
  const load = () => api('/api/admin/categories').then(setTree);
  useEffect(() => { load().catch(setError); }, []);
  const flat = flatten(tree);
  const save = async (event) => {
    event.preventDefault();
    const body = { ...form, parentId: form.parentId ? Number(form.parentId) : null, sortOrder: Number(form.sortOrder || 0), active: Boolean(form.active) };
    try {
      const saved = editing ? await api(`/api/admin/categories/${editing}`, { method: 'PUT', body }) : await api('/api/admin/categories', { method: 'POST', body });
      const file = event.target.image.files[0];
      if (file) {
        const data = new FormData();
        data.append('file', file);
        await api(`/api/admin/categories/${saved.id}/image`, { method: 'POST', body: data });
      }
      setEditing(null);
      setForm({ nameBs: '', nameEn: '', descriptionBs: '', descriptionEn: '', sortOrder: 0, active: true, parentId: '' });
      event.target.reset();
      load();
    } catch (err) { setError(err); }
  };
  return (
    <div className="admin-card">
      <h1>{L.categories}</h1>
      {error && <p className="error">{error.message}</p>}
      {flat.map((item) => (
        <div className={`tree-item depth-${Math.min(item.depth, 2)}`} key={item.id}>
          <span>{nameOf(item, lang)} {!item.active && '(off)'}</span>
          <span>
            <button className="btn-ghost" type="button" onClick={() => { setEditing(item.id); setForm({ ...item, parentId: item.parentId || '' }); }}>Edit</button>
            <button className="btn-ghost" type="button" onClick={() => api(`/api/admin/categories/${item.id}`, { method: 'DELETE' }).then(load).catch(setError)}>{L.remove}</button>
          </span>
        </div>
      ))}
      <form className="form-grid" onSubmit={save} style={{ marginTop: 16 }}>
        <label>{L.parent}
          <select value={form.parentId || ''} onChange={(e) => setForm({ ...form, parentId: e.target.value })}>
            <option value="">{L.none}</option>
            {flat.filter((item) => item.id !== editing).map((item) => <option key={item.id} value={item.id}>{'— '.repeat(item.depth)}{nameOf(item, lang)}</option>)}
          </select>
        </label>
        <label>BS<input value={form.nameBs || ''} onChange={(e) => setForm({ ...form, nameBs: e.target.value })} required /></label>
        <label>EN<input value={form.nameEn || ''} onChange={(e) => setForm({ ...form, nameEn: e.target.value })} /></label>
        <label className="wide">Opis BS<textarea value={form.descriptionBs || ''} onChange={(e) => setForm({ ...form, descriptionBs: e.target.value })} /></label>
        <label className="wide">Description EN<textarea value={form.descriptionEn || ''} onChange={(e) => setForm({ ...form, descriptionEn: e.target.value })} /></label>
        <label>Redoslijed<input type="number" value={form.sortOrder || 0} onChange={(e) => setForm({ ...form, sortOrder: e.target.value })} /></label>
        <label>{L.active}<input type="checkbox" checked={form.active !== false} onChange={(e) => setForm({ ...form, active: e.target.checked })} /></label>
        <label>{L.image}<input name="image" type="file" accept="image/png,image/jpeg,image/webp,image/gif" /></label>
        <button className="btn" type="submit">{L.save}</button>
      </form>
    </div>
  );
}

const emptyProduct = { categoryId: '', sku: '', nameBs: '', nameEn: '', descriptionBs: '', descriptionEn: '', price: '', discountPercent: 0, discountAmount: 0, discountStartsAt: '', discountEndsAt: '', stock: 0, active: true };

function Products({ L, lang }) {
  const [tree, setTree] = useState([]);
  const [list, setList] = useState({ items: [] });
  const [form, setForm] = useState(emptyProduct);
  const [editing, setEditing] = useState(null);
  const [error, setError] = useState(null);
  const [q, setQ] = useState('');
  const flat = flatten(tree);
  const load = (query = q) => api(`/api/admin/products?size=50${query ? `&q=${encodeURIComponent(query)}` : ''}`).then(setList);
  useEffect(() => { api('/api/admin/categories').then(setTree); load(''); }, []);
  const set = (key) => (event) => setForm({ ...form, [key]: event.target.type === 'checkbox' ? event.target.checked : event.target.value });
  const save = async (event) => {
    event.preventDefault();
    const body = {
      ...form,
      categoryId: Number(form.categoryId),
      price: Number(form.price),
      discountPercent: Number(form.discountPercent || 0),
      discountAmount: Number(form.discountAmount || 0),
      stock: Number(form.stock || 0),
      discountStartsAt: toIso(form.discountStartsAt),
      discountEndsAt: toIso(form.discountEndsAt),
      sku: form.sku || null,
    };
    try {
      const saved = editing
        ? await api(`/api/admin/products/${editing}`, { method: 'PUT', body })
        : await api('/api/admin/products', { method: 'POST', body });
      const files = [...event.target.images.files];
      if (files.length) {
        const data = new FormData();
        files.forEach((file) => data.append('files', file));
        await api(`/api/admin/products/${saved.id}/images`, { method: 'POST', body: data });
      }
      setEditing(null);
      setForm(emptyProduct);
      event.target.reset();
      load();
    } catch (err) { setError(err); }
  };
  return (
    <div className="admin-card">
      <h1>{L.products}</h1>
      {error && <p className="error">{error.message}</p>}
      <form className="toolbar" onSubmit={(event) => { event.preventDefault(); load(q); }}>
        <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="SKU / naziv" />
        <button className="btn" type="submit">OK</button>
      </form>
      {list.items.map((product) => (
        <div className="tree-item" key={product.id}>
          <span>{product.images?.[0] && <img src={media(product.images[0])} alt="" style={{ width: 42, height: 42, objectFit: 'cover', display: 'inline-block', marginRight: 8 }} />}{nameOf(product, lang)} · {money(product.effectivePrice)}</span>
          <span>
            <button className="btn-ghost" type="button" onClick={() => { setEditing(product.id); setForm({ ...product, discountStartsAt: toLocal(product.discountStartsAt), discountEndsAt: toLocal(product.discountEndsAt) }); }}>Edit</button>
            <button className="btn-ghost" type="button" onClick={() => api(`/api/admin/products/${product.id}`, { method: 'DELETE' }).then(() => load()).catch(setError)}>{L.remove}</button>
          </span>
        </div>
      ))}
      {editing && (list.items.find((item) => item.id === editing)?.imageIds || []).map((imageId, index) => (
        <button key={imageId} className="btn-ghost" type="button" onClick={() => api(`/api/admin/products/${editing}/images/${imageId}`, { method: 'DELETE' }).then(() => load())}>{L.remove} {index + 1}</button>
      ))}
      <form className="form-grid" onSubmit={save} style={{ marginTop: 16 }}>
        <label className="wide">{L.categories}
          <select value={form.categoryId || ''} onChange={set('categoryId')} required>
            <option value="" />
            {flat.map((item) => <option key={item.id} value={item.id}>{'— '.repeat(item.depth)}{nameOf(item, lang)}</option>)}
          </select>
        </label>
        <label>{L.sku}<input value={form.sku || ''} onChange={set('sku')} /></label>
        <label>{L.stock}<input type="number" min="0" value={form.stock} onChange={set('stock')} required /></label>
        <label>BS<input value={form.nameBs || ''} onChange={set('nameBs')} required /></label>
        <label>EN<input value={form.nameEn || ''} onChange={set('nameEn')} /></label>
        <label className="wide">Opis BS<textarea value={form.descriptionBs || ''} onChange={set('descriptionBs')} /></label>
        <label className="wide">Description EN<textarea value={form.descriptionEn || ''} onChange={set('descriptionEn')} /></label>
        <label>{L.price}<input type="number" min="0" step="0.01" value={form.price} onChange={set('price')} required /></label>
        <label>{L.percent}<input type="number" min="0" max="100" step="0.01" value={form.discountPercent} onChange={set('discountPercent')} /></label>
        <label>{L.amount}<input type="number" min="0" step="0.01" value={form.discountAmount} onChange={set('discountAmount')} /></label>
        <label>{L.start}<input type="datetime-local" value={form.discountStartsAt || ''} onChange={set('discountStartsAt')} /></label>
        <label>{L.end}<input type="datetime-local" value={form.discountEndsAt || ''} onChange={set('discountEndsAt')} /></label>
        <label>{L.active}<input type="checkbox" checked={form.active !== false} onChange={set('active')} /></label>
        <label className="wide">{L.images}<input name="images" type="file" accept="image/png,image/jpeg,image/webp,image/gif" multiple /></label>
        <button className="btn" type="submit">{L.save}</button>
      </form>
    </div>
  );
}

function Orders({ L }) {
  const [data, setData] = useState({ items: [] });
  const [open, setOpen] = useState(null);
  const [error, setError] = useState(null);
  const load = () => api('/api/admin/orders?size=40').then(setData);
  useEffect(() => { load().catch(setError); }, []);
  const statuses = ['NEW', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED'];
  return (
    <div className="admin-card">
      <h1>{L.orders}</h1>
      {error && <p className="error">{error.message}</p>}
      <table>
        <tbody>
          {data.items.map((order) => (
            <tr key={order.id}>
              <td>{order.orderNumber}<br />{order.customerName}</td>
              <td>{money(order.total)}</td>
              <td>
                <select value={order.status} onChange={(event) => api(`/api/admin/orders/${order.id}/status`, { method: 'PATCH', body: { status: event.target.value } }).then(load).catch(setError)}>
                  {statuses.map((status) => <option key={status}>{status}</option>)}
                </select>
              </td>
              <td><button className="btn-ghost" type="button" onClick={() => api(`/api/admin/orders/${order.id}`).then(setOpen)}>...</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      {open && (
        <div className="notice">
          <strong>{open.orderNumber}</strong>
          <p>{open.address}, {open.city} {open.postalCode}</p>
          {(open.items || []).map((item) => <p key={item.id}>{item.productName} × {item.quantity} = {money(item.lineTotal)}</p>)}
        </div>
      )}
    </div>
  );
}

function Users({ L }) {
  const [users, setUsers] = useState([]);
  const [error, setError] = useState(null);
  const load = () => api('/api/admin/users').then(setUsers);
  useEffect(() => { load().catch(setError); }, []);
  return (
    <div className="admin-card">
      <h1>{L.users}</h1>
      {error && <p className="error">{error.message}</p>}
      {users.map((person) => (
        <div className="tree-item" key={person.id}>
          <span>{person.username} · {person.email} · {person.role}</span>
          <label>{L.active}
            <input type="checkbox" checked={person.active} onChange={(event) => api(`/api/admin/users/${person.id}/active`, { method: 'PATCH', body: { active: event.target.checked } }).then(load).catch(setError)} />
          </label>
        </div>
      ))}
    </div>
  );
}

function Messages({ L }) {
  const [data, setData] = useState({ items: [] });
  useEffect(() => { api('/api/admin/messages').then(setData); }, []);
  return (
    <div className="admin-card">
      <h1>{L.messages}</h1>
      {data.items.map((message) => (
        <article key={message.id} style={{ borderBottom: '1px solid #f0d5da', padding: '8px 0' }}>
          <strong>{message.name}</strong> · {message.email}
          <p>{message.message}</p>
          <button className="btn-ghost" type="button" onClick={() => api(`/api/admin/messages/${message.id}/read?read=${!message.read}`, { method: 'PATCH' }).then(() => api('/api/admin/messages')).then(setData)}>{message.read ? L.read : '—'}</button>
        </article>
      ))}
    </div>
  );
}

function Logs({ L }) {
  const [tab, setTab] = useState('audit');
  const [data, setData] = useState({ items: [] });
  useEffect(() => { api(`/api/admin/logs/${tab}`).then(setData); }, [tab]);
  return (
    <div className="admin-card">
      <div className="row-actions">
        {['audit', 'prices', 'discounts', 'orders'].map((key) => <button key={key} className="btn-ghost" type="button" onClick={() => setTab(key)}>{L[key] || key}</button>)}
      </div>
      <table>
        <tbody>
          {data.items.map((row) => <tr key={row.id}><td>{new Date(row.createdAt).toLocaleString()}</td><td>{JSON.stringify(row)}</td></tr>)}
        </tbody>
      </table>
    </div>
  );
}

function PasswordForm({ t }) {
  const [form, setForm] = useState({ currentPassword: '', newPassword: '' });
  const [notice, setNotice] = useState('');
  const [error, setError] = useState(null);
  return (
    <form className="admin-card form-grid" onSubmit={async (event) => {
      event.preventDefault();
      try {
        await api('/api/profile/password', { method: 'PUT', body: form });
        setNotice(t('saved'));
        setForm({ currentPassword: '', newPassword: '' });
      } catch (err) { setError(err); }
    }}>
      <h1>{t('password')}</h1>
      <label>{t('currentPassword')}<input type="password" value={form.currentPassword} onChange={(e) => setForm({ ...form, currentPassword: e.target.value })} required /></label>
      <label>{t('newPassword')}<input type="password" value={form.newPassword} onChange={(e) => setForm({ ...form, newPassword: e.target.value })} required minLength={5} /></label>
      <button className="btn" type="submit">{t('save')}</button>
      {notice && <p className="notice">{notice}</p>}
      {error && <p className="error">{error.message}</p>}
    </form>
  );
}

export function Guard({ children }) {
  const { user, ready } = useAuth();
  const navigate = useNavigate();
  useEffect(() => {
    if (ready && user?.role === 'ADMIN') navigate('/admin', { replace: true });
  }, [ready, user, navigate]);
  if (!ready) return null;
  if (user?.role === 'ADMIN') return null;
  return children;
}
