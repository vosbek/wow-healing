const BASE_URL = '/wow1/api';

export async function apiFetch<T>(path: string): Promise<T> {
  const response = await fetch(`${BASE_URL}${path}`);
  if (!response.ok) throw new Error(`API error: ${response.status}`);
  return response.json();
}

export async function apiPost(path: string): Promise<void> {
  const response = await fetch(`${BASE_URL}${path}`, { method: 'POST' });
  if (!response.ok) throw new Error(`API error: ${response.status}`);
}
