import { Link } from 'react-router';

export default function NotFoundPage() {
  return (
    <div className="auth">
      <div className="empty">
        <h1>Страница не найдена</h1>
        <p>Возможно, ссылка устарела или в адресе опечатка.</p>
        <Link to="/" className="btn btn--primary">
          На главную
        </Link>
      </div>
    </div>
  );
}
