import { UserManager, User, WebStorageStateStore } from 'oidc-client-ts';

export interface Config { issuer: string; clientId: string; audience: string; pedidosUrl: string; reporteriaUrl: string; auditoriaUrl: string; }
export let config: Config;
let manager: UserManager | null = null;
let user: User | null = null;

/** Carga config.json y completa el flujo OAuth 2.0 / OpenID Connect (código + PKCE) con Auth0. */
export async function initAuth(): Promise<void> {
  config = await (await fetch('config.json')).json();
  if (!config.issuer || !config.clientId) return;
  manager = new UserManager({
    authority: config.issuer, client_id: config.clientId, redirect_uri: window.location.origin + '/',
    response_type: 'code', scope: 'openid profile email',
    extraQueryParams: { audience: config.audience },
    userStore: new WebStorageStateStore({ store: window.sessionStorage })
  });
  if (new URLSearchParams(window.location.search).has('code')) {
    user = await manager.signinRedirectCallback();
    window.history.replaceState({}, '', '/');
  } else {
    user = await manager.getUser();
  }
}

export const authConfigured = () => manager !== null;
export const userName = () => (user && !user.expired ? (user.profile.email ?? user.profile.sub) : null);
export const login = () => manager?.signinRedirect();
export async function logout(): Promise<void> {
  await manager?.removeUser();
  const uri = encodeURIComponent(window.location.origin + '/');
  window.location.href = `${config.issuer}v2/logout?client_id=${config.clientId}&returnTo=${uri}`;
}

/** fetch con el JWT en la cabecera Authorization. */
export async function api<T>(url: string, init: RequestInit = {}): Promise<T> {
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  if (user) headers['Authorization'] = `Bearer ${user.access_token}`;
  const res = await fetch(url, { ...init, headers });
  if (!res.ok) throw new Error(`Error ${res.status}`);
  return (res.status === 204 ? null : await res.json()) as T;
}
