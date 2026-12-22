export type Item = { id: string };

export class ApiError extends Error {
  constructor(readonly status: number) {
    super(`Request failed with status ${status}`);
  }
}

export function csrfToken(cookies: string): string | undefined {
  const match = cookies.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
  return match ? decodeURIComponent(match[1]) : undefined;
}

async function request(path: string, init: RequestInit = {}): Promise<Response> {
  const response = await fetch(path, init);
  if (!response.ok) {
    throw new ApiError(response.status);
  }
  return response;
}

async function change(path: string, method: "POST" | "DELETE", body?: BodyInit, type?: string) {
  if (!csrfToken(document.cookie)) {
    // Any response sets the token cookie, including a 401.
    await fetch("/api/auth/me");
  }
  const headers: Record<string, string> = { "X-XSRF-TOKEN": csrfToken(document.cookie) ?? "" };
  if (type) {
    headers["Content-Type"] = type;
  }
  return request(path, { method, body, headers });
}

export async function currentEmail(): Promise<string> {
  const response = await request("/api/auth/me");
  return (await response.json()).email;
}

export async function register(email: string, password: string) {
  await change("/api/auth/register", "POST", JSON.stringify({ email, password }), "application/json");
}

export async function logIn(email: string, password: string) {
  await change("/api/auth/login", "POST", new URLSearchParams({ email, password }));
}

export async function logOut() {
  await change("/api/auth/logout", "POST");
}

export async function listItems(): Promise<Item[]> {
  return (await request("/api/items")).json();
}

export async function uploadItem(file: File) {
  const form = new FormData();
  form.append("file", file);
  await change("/api/items", "POST", form);
}

export async function deleteItem(id: string) {
  await change(`/api/items/${id}`, "DELETE");
}
