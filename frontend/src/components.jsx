import { Link, NavLink, useSearchParams } from 'react-router-dom';
import { media, money, nameOf } from './api';
import { useAuth, useLang, useShop } from './context';

export function Logo({ light = false }) {
  const fill = light ? '#ffffff' : '#c41230';
  const fish = light ? '#c41230' : '#ffffff';
  return (
    <svg className="brand-mark" viewBox="0 0 64 64" aria-hidden="true">
      <rect width="64" height="64" rx="16" fill={fill} />
      <path d="M14 42c10 2 16-8 20-16 3 9 9 15 18 14-9 3-13 9-15 16-3-9-10-13-23-14z" fill={fish} />
      <circle cx="24" cy="30" r="1.6" fill={fill} />
    </svg>
  );
}

function Icon({ name }) {
  const common = { width: 22, height: 22, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', strokeWidth: 1.8 };
  if (name === 'heart') return <svg {...common}><path d="M12 20s-7-4.4-7-9a4 4 0 0 1 7-2 4 4 0 0 1 7 2c0 4.6-7 9-7 9z" /></svg>;
  if (name === 'wish') return <svg {...common}><path d="M7 4h10a1 1 0 0 1 1 1v16l-6-3-6 3V5a1 1 0 0 1 1-1z" /></svg>;
  return <svg {...common}><circle cx="9" cy="19" r="1.4" /><circle cx="17" cy="19" r="1.4" /><path d="M4 5h2l2.2 9h9.3l1.8-6H8" /></svg>;
}

export function Header() {
  const { t, lang, setLang } = useLang();
  const { user } = useAuth();
  const { counts } = useShop();
  const target = (path) => (user ? path : `/prijava?next=${encodeURIComponent(path)}`);
  return (
    <header className="topbar">
      <Link to="/" className="brand">
        <Logo />
        <div className="brand-name">Ribo<span>Shop</span></div>
      </Link>
      <div className="top-actions">
        <div className="lang" aria-label={t('lang')}>
          <button type="button" className={lang === 'bs' ? 'active' : ''} onClick={() => setLang('bs')}>BS</button>
          <button type="button" className={lang === 'en' ? 'active' : ''} onClick={() => setLang('en')}>EN</button>
        </div>
        {user && <Link className="user-link" to="/profil">{user.firstName || user.username}</Link>}
        <Link className="icon-btn" to={target('/omiljeno')} aria-label={t('favorites')}>
          <Icon name="heart" />
          <span className="badge">{counts.favoriteCount || 0}</span>
        </Link>
        <Link className="icon-btn" to={target('/lista-zelja')} aria-label={t('wishlist')}>
          <Icon name="wish" />
          <span className="badge">{counts.wishlistCount || 0}</span>
        </Link>
        <Link className="icon-btn" to={target('/korpa')} aria-label={t('cart')}>
          <Icon name="cart" />
          <span className="badge">{counts.cartCount || 0}</span>
        </Link>
      </div>
    </header>
  );
}

export function NavBar() {
  const { t } = useLang();
  const items = [
    ['/', t('nav.home')],
    ['/shop', t('nav.shop')],
    ['/o-nama', t('nav.about')],
    ['/kontakt', t('nav.contact')],
    ['/lokacija', t('nav.location')],
  ];
  return (
    <nav className="nav">
      {items.map(([to, label]) => (
        <NavLink key={to} to={to} end={to === '/'} className={({ isActive }) => (isActive ? 'active' : '')}>{label}</NavLink>
      ))}
    </nav>
  );
}

export function CategorySidebar({ tree }) {
  const { t, lang } = useLang();
  const [params] = useSearchParams();
  const active = params.get('category') || '';
  return (
    <aside className="sidebar">
      <h2>{t('categories')}</h2>
      <Link className={`cat-link ${active ? '' : 'active'}`} to="/shop">{t('allCategories')}</Link>
      {tree.map((node) => (
        <div key={node.id}>
          <Link className={`cat-link ${active === node.slug ? 'active' : ''}`} to={`/shop?category=${node.slug}`}>{nameOf(node, lang)}</Link>
          {(node.children || []).map((child) => (
            <Link key={child.id} className={`cat-child ${active === child.slug ? 'active' : ''}`} to={`/shop?category=${child.slug}`}>{nameOf(child, lang)}</Link>
          ))}
        </div>
      ))}
    </aside>
  );
}

export function ProductCard({ product }) {
  const { lang, t } = useLang();
  const title = nameOf(product, lang);
  return (
    <article className="card">
      <Link to={`/proizvod/${product.id}`} className="card-media">
        {product.images?.[0] ? <img src={media(product.images[0])} alt="" /> : <span className="ph">{title.slice(0, 1)}</span>}
        {product.discountActive && <em className="sale">{t('sale')}</em>}
      </Link>
      <div className="card-body">
        <h3><Link to={`/proizvod/${product.id}`}>{title}</Link></h3>
        <p className="price">
          {product.discountActive && <s>{money(product.price)}</s>}
          <strong>{money(product.effectivePrice)}</strong>
        </p>
        <p className="stock">{product.stock > 0 ? `${t('inStock')}: ${product.stock}` : t('outStock')}</p>
      </div>
    </article>
  );
}

export function StoreLayout({ shop, sidebar, children }) {
  return (
    <div>
      <Header />
      <NavBar />
      <div className={`shell ${shop ? 'shell-shop' : ''}`}>
        <div className="shell-side">{shop ? sidebar : null}</div>
        <main className="shell-main">{children}</main>
        <div className="shell-gutter" aria-hidden="true" />
      </div>
      <footer className="footer">RiboShop</footer>
    </div>
  );
}
