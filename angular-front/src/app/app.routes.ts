import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';
import { Credits } from './credits/credits';
import { Advisor } from './advisor/advisor';
import { landingGuard, roleGuard } from './auth/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', canActivate: [landingGuard], children: [] },
  { path: 'credits', component: Credits, canActivate: [roleGuard('CLIENT')] },
  { path: 'advisor', component: Advisor, canActivate: [roleGuard('ADVISOR')] },
  { path: 'accounts', component: Accounts },
  { path: 'bot', component: BotUi },
  { path: '**', redirectTo: '' },
];
