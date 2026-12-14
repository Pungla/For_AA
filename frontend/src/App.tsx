import { lazy, Suspense, useEffect } from 'react';
import { Route, Routes, useNavigate } from 'react-router';
import { useAuth } from './auth/AuthContext';
import Layout from './components/Layout';
import { GuestOnly, RequireAdmin, RequireAuth } from './components/RequireAuth';
import { useToast } from './components/Toast';
import UpdatePrompt from './components/UpdatePrompt';
import { useOnline } from './hooks/useOnline';
import { syncPendingReviews } from './lib/offline';
import CardsPage from './pages/CardsPage';
import DictionaryPage from './pages/DictionaryPage';
import HomePage from './pages/HomePage';
import LibraryPage from './pages/LibraryPage';
import LoginPage from './pages/LoginPage';
import NotFoundPage from './pages/NotFoundPage';
import QuizPage from './pages/QuizPage';
import RegisterPage from './pages/RegisterPage';
import SettingsPage from './pages/SettingsPage';
import StudyPage from './pages/StudyPage';

// графики тянут chart.js, грузим страницу статистики отдельно
const StatsPage = lazy(() => import('./pages/StatsPage'));
// раздел администратора нужен немногим, поэтому тоже отдельным файлом
const AdminPage = lazy(() => import('./pages/AdminPage'));
const AdminDictionaryPage = lazy(() => import('./pages/AdminDictionaryPage'));

export default function App() {
  const { user } = useAuth();
  const online = useOnline();
  const navigate = useNavigate();
  const { showToast } = useToast();

  // клик по push-уведомлению, когда приложение уже открыто: service worker просит перейти на нужную страницу
  useEffect(() => {
    if (!('serviceWorker' in navigator)) return;
    function onMessage(event: MessageEvent) {
      if (event.data?.type === 'NAVIGATE') {
        const url = new URL(event.data.url, window.location.origin);
        navigate(url.pathname + url.search);
      }
      // напоминание пришло, пока приложение открыто
      if (event.data?.type === 'REMINDER') {
        showToast(`${event.data.title}: ${event.data.body}`);
      }
    }
    navigator.serviceWorker.addEventListener('message', onMessage);
    return () => navigator.serviceWorker.removeEventListener('message', onMessage);
  }, [navigate, showToast]);

  // как только появилась сеть, отправляем ответы, данные офлайн
  useEffect(() => {
    if (!user || !online) return;
    syncPendingReviews()
      .then((count) => {
        if (count > 0) showToast(`Отправлены ответы, сохранённые без сети: ${count}`);
      })
      .catch(() => undefined);
  }, [user, online, showToast]);

  return (
    <>
      <Routes>
        <Route path="/login" element={<GuestOnly><LoginPage /></GuestOnly>} />
        <Route path="/register" element={<GuestOnly><RegisterPage /></GuestOnly>} />
        <Route element={<RequireAuth><Layout /></RequireAuth>}>
          <Route index element={<HomePage />} />
          <Route path="study" element={<StudyPage />} />
          <Route path="quiz" element={<QuizPage />} />
          <Route path="cards" element={<CardsPage />} />
          <Route path="library" element={<LibraryPage />} />
          <Route path="library/:id" element={<DictionaryPage />} />
          <Route
            path="stats"
            element={
              <Suspense fallback={<div className="loader" />}>
                <StatsPage />
              </Suspense>
            }
          />
          <Route path="settings" element={<SettingsPage />} />
          <Route
            path="admin"
            element={
              <RequireAdmin>
                <Suspense fallback={<div className="loader" />}>
                  <AdminPage />
                </Suspense>
              </RequireAdmin>
            }
          />
          <Route
            path="admin/dictionaries/:id"
            element={
              <RequireAdmin>
                <Suspense fallback={<div className="loader" />}>
                  <AdminDictionaryPage />
                </Suspense>
              </RequireAdmin>
            }
          />
        </Route>
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
      <UpdatePrompt />
    </>
  );
}
