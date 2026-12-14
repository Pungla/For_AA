import { useCallback, useEffect, useRef, useState, type DependencyList } from 'react';
import { errorMessage } from '../api/client';

/**
 * Загрузка данных при открытии страницы. Если deps меняются,
 * загрузка повторяется, а ответ устаревшего запроса отбрасывается.
 */
export function useApi<T>(load: () => Promise<T>, deps: DependencyList = []) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const requestId = useRef(0);

  const reload = useCallback(async () => {
    const id = ++requestId.current;
    setLoading(true);
    try {
      const result = await load();
      if (id === requestId.current) {
        setData(result);
        setError(null);
      }
    } catch (e) {
      if (id === requestId.current) {
        setError(errorMessage(e));
      }
    } finally {
      if (id === requestId.current) {
        setLoading(false);
      }
    }
    // load пересоздаётся на каждый рендер, поэтому зависим только от deps
  }, deps);

  useEffect(() => {
    reload();
  }, [reload]);

  return { data, setData, error, loading, reload };
}
