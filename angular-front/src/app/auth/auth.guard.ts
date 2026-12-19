import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { KeycloakService } from './keycloak.service';

/** Autorise une route seulement si l'utilisateur a le role demande. */
export function roleGuard(role: string): CanActivateFn {
  return () => {
    const keycloak = inject(KeycloakService);
    const router = inject(Router);
    if (keycloak.hasRole(role)) {
      return true;
    }
    return router.parseUrl(keycloak.isAdvisor() ? '/advisor' : '/credits');
  };
}

/** Redirige vers l'espace adapte au role apres connexion. */
export const landingGuard: CanActivateFn = () => {
  const keycloak = inject(KeycloakService);
  const router = inject(Router);
  return router.parseUrl(keycloak.isAdvisor() ? '/advisor' : '/credits');
};
