import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { ApiError, errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Field from '../components/Field';
import { LANGUAGES } from '../lib/languages';
import AuthLayout from './AuthLayout';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [targetLanguage, setTargetLanguage] = useState('en');
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (password.length < 6) {
      setFieldErrors({ password: 'Пароль должен быть не короче 6 символов' });
      return;
    }
    setLoading(true);
    setError(null);
    setFieldErrors({});
    try {
      await register({
        email: email.trim(),
        password,
        name: name.trim() || undefined,
        nativeLanguage: 'ru',
        targetLanguage,
        // по часовому поясу сервер решает, когда присылать напоминания
        timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
      });
      navigate('/', { replace: true });
    } catch (e) {
      setError(errorMessage(e));
      if (e instanceof ApiError) setFieldErrors(e.errors);
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthLayout title="Регистрация">
      <form onSubmit={handleSubmit} noValidate>
        <Field label="Как к вам обращаться" hint="Необязательно" error={fieldErrors.name}>
          <input className="input" autoComplete="given-name" value={name} onChange={(e) => setName(e.target.value)} />
        </Field>
        <Field label="Email" error={fieldErrors.email}>
          <input
            className="input"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
        </Field>
        <Field label="Пароль" hint="Не короче 6 символов" error={fieldErrors.password}>
          <input
            className="input"
            type="password"
            autoComplete="new-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        </Field>
        <Field label="Какой язык изучаете">
          <select className="select" value={targetLanguage} onChange={(e) => setTargetLanguage(e.target.value)}>
            {LANGUAGES.filter((language) => language.code !== 'ru').map((language) => (
              <option key={language.code} value={language.code}>
                {language.name}
              </option>
            ))}
          </select>
        </Field>
        {error && <p className="form-error">{error}</p>}
        <button className="btn btn--primary btn--block btn--lg" disabled={loading}>
          {loading ? 'Создаём аккаунт...' : 'Зарегистрироваться'}
        </button>
      </form>
      <p className="auth__switch">
        Уже есть аккаунт? <Link to="/login">Войти</Link>
      </p>
    </AuthLayout>
  );
}
