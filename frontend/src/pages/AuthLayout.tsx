import type { ReactNode } from 'react';

export default function AuthLayout({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="auth">
      <div className="auth__box">
        <div className="auth__logo">
          <img src="/logo.svg" alt="" />
          <strong>Repetitio</strong>
          <span className="auth__motto">Повторение — мать учения</span>
        </div>
        <div className="auth__card">
          <h1>{title}</h1>
          {children}
        </div>
      </div>
    </div>
  );
}
