import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class KeycloakService {
  private keycloak: Keycloak | null = null;
  readonly authenticated = signal(false);
  readonly username = signal('');
  readonly roles = signal<string[]>([]);
  readonly customerId = signal<string | null>(null);

  async init(): Promise<void> {
    const kc = new Keycloak({
      url: 'http://localhost:8081',
      realm: 'ebank',
      clientId: 'ebank-angular',
    });
    this.keycloak = kc;
    await kc.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    this.authenticated.set(kc.authenticated ?? false);
    const claims = (kc.tokenParsed ?? {}) as Record<string, any>;
    this.username.set(claims['preferred_username'] ?? '');
    this.roles.set(claims['realm_access']?.roles ?? []);
    this.customerId.set(claims['customerId'] ?? null);
    kc.onTokenExpired = () => {
      kc.updateToken(30).catch(() => kc.login());
    };
  }

  get token(): string {
    return this.keycloak?.token ?? '';
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role);
  }

  isClient(): boolean {
    return this.hasRole('CLIENT');
  }

  isAdvisor(): boolean {
    return this.hasRole('ADVISOR');
  }

  logout(): void {
    this.keycloak?.logout({ redirectUri: window.location.origin });
  }
}
