const TOKEN_KEY = 'repetitio.token';

/** Сервер ответил ошибкой (4xx, 5xx). */
export class ApiError extends Error {
  status: number;
  errors: Record<string, string>;

  constructor(status: number, message: string, errors: Record<string, string> = {}) {
    super(message);
    this.status = status;
    this.errors = errors;
  }
}

/** Запрос вообще не дошёл до сервера: нет интернета или сервер недоступен. */
export class NetworkError extends Error {
  constructor() {
    super('Нет соединения с сервером');
  }
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

let unauthorizedHandler: (() => void) | null = null;

export function onUnauthorized(handler: () => void) {
  unauthorizedHandler = handler;
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = {};
  const token = getToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  let response: Response;
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new NetworkError();
  }

  // токен истёк - выходим из аккаунта
  if (response.status === 401 && token) {
    unauthorizedHandler?.();
  }

  if (!response.ok) {
    let message = 'Что-то пошло не так. Попробуйте ещё раз';
    let errors: Record<string, string> = {};
    try {
      const data = await response.json();
      message = data.message ?? message;
      errors = data.errors ?? {};
    } catch {
      // наш сервер всегда отвечает JSON. 5xx без него пришёл от прокси (nginx, vite),
      // значит до приложения запрос не дошёл - для пользователя это то же, что нет сети
      if (response.status >= 500) {
        throw new NetworkError();
      }
    }
    throw new ApiError(response.status, message, errors);
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

export const http = {
  get: <T>(path: string) => request<T>('GET', path),
  post: <T>(path: string, body?: unknown) => request<T>('POST', path, body),
  put: <T>(path: string, body: unknown) => request<T>('PUT', path, body),
  delete: (path: string) => request<void>('DELETE', path),
};

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError || error instanceof NetworkError) {
    return error.message;
  }
  return 'Неизвестная ошибка';
}
