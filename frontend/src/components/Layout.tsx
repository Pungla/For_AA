import { Link, NavLink, Outlet, useLocation } from 'react-router';
import { useAuth } from '../auth/AuthContext';
import { useOnline } from '../hooks/useOnline';
import { languageName } from '../lib/languages';
import Icon, { type IconName } from './Icon';

const NAV: { to: string; label: string; icon: IconName }[] = [
  { to: '/', label: 'Главная', icon: 'home' },
  { to: '/study', label: 'Учить', icon: 'play' },
  { to: '/cards', label: 'Карточки', icon: 'cards' },
  { to: '/stats', label: 'Статистика', icon: 'chart' },
  { to: '/settings', label: 'Настройки', icon: 'settings' },
];

export default function Layout() {
  const { user } = useAuth();
  const online = useOnline();
  const location = useLocation();
  // во время занятия нижнее меню только мешает
  const focusMode = location.pathname === '/study' || location.pathname === '/quiz';

  return (
    <div className={focusMode ? 'app app--focus' : 'app'}>
      <header className="topbar">
        <Link to="/" className="brand">
          <img src="/favicon.svg" alt="" />
          Repetitio
        </Link>
        <nav className="topnav" aria-label="Основное меню">
          {NAV.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.to === '/'}>
              {item.label}
            </NavLink>
          ))}
          {user?.role === 'ADMIN' && <NavLink to="/admin">Админ</NavLink>}
        </nav>
        {user && (
          <Link to="/settings" className="lang-chip" title="Изучаемый язык">
            {languageName(user.targetLanguage)}
          </Link>
        )}
      </header>

      {!online && (
        <div className="offline-bar">
          Нет подключения к интернету. Показаны сохранённые данные, ответы отправятся позже.
        </div>
      )}

      <main className="page">
        <Outlet />
      </main>

      {!focusMode && (
        <nav className="tabbar" aria-label="Основное меню">
          {NAV.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.to === '/'}>
              <Icon name={item.icon} size={22} />
              {item.label}
            </NavLink>
          ))}
        </nav>
      )}
    </div>
  );
}
