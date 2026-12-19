import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe, DecimalPipe } from '@angular/common';
import { CreditService, CreditRequest, NotificationView, LinkCode } from '../services/credit.service';
import { KeycloakService } from '../auth/keycloak.service';

@Component({
  selector: 'app-credits',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <div class="container mt-4">
      <h2>Mes demandes de credit</h2>
      @if (keycloak.customerId()) { <p class="text-muted">Client : {{ keycloak.username() }} (ID {{ keycloak.customerId() }})</p> }
      @if (message()) { <div class="alert alert-success">{{ message() }}</div> }
      @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }

      <div class="row g-3">
        <div class="col-md-5">
          <div class="card">
            <div class="card-header">Nouvelle demande de credit</div>
            <div class="card-body">
              <form (ngSubmit)="submit()">
                <label class="form-label">Montant (MAD)</label>
                <input class="form-control mb-2" type="number" name="amount" min="100" step="0.01" [(ngModel)]="amount" required>
                <label class="form-label">Duree (mois)</label>
                <input class="form-control mb-3" type="number" name="durationMonths" min="1" max="360" [(ngModel)]="durationMonths" required>
                <button class="btn btn-primary w-100" type="submit">Envoyer la demande</button>
              </form>
            </div>
          </div>
        </div>
        <div class="col-md-7">
          <div class="card">
            <div class="card-header">Depot par Telegram</div>
            <div class="card-body">
              <p>Generez un code, puis envoyez <code>/link CODE</code> au bot Telegram. Ensuite envoyez <code>/credit</code>.</p>
              <button class="btn btn-outline-primary" (click)="generateCode()">Generer un code de liaison</button>
              @if (linkCode(); as lc) {
                <div class="alert alert-info mt-3 mb-0">
                  <div class="fs-3 fw-bold">{{ lc.code }}</div>
                  <div>{{ lc.instructions }}</div>
                  <div>Expire : {{ lc.expiresAt | date:'HH:mm:ss' }}</div>
                </div>
              }
            </div>
          </div>
        </div>
      </div>

      <div class="card mt-4">
        <div class="card-header d-flex justify-content-between">
          <span>Mes demandes</span>
          <button class="btn btn-sm btn-outline-secondary" (click)="reload()">Rafraichir</button>
        </div>
        <div class="card-body table-responsive">
          <table class="table table-sm align-middle">
            <thead><tr><th>Reference</th><th>Canal</th><th>Montant</th><th>Duree</th><th>Statut</th><th>Depot</th><th>Decision</th></tr></thead>
            <tbody>
              @for (r of requests(); track r.reference) {
                <tr>
                  <td><code>{{ r.reference }}</code></td>
                  <td>{{ r.channel }}</td>
                  <td>{{ r.amount | number:'1.2-2' }} MAD</td>
                  <td>{{ r.durationMonths }} mois</td>
                  <td><span class="badge" [class]="badgeClass(r.status)">{{ r.status }}</span></td>
                  <td>{{ r.createdAt | date:'short' }}</td>
                  <td>{{ r.decidedAt ? (r.decidedAt | date:'short') : '-' }} @if (r.reason) { <div><small>{{ r.reason }}</small></div> }</td>
                </tr>
              } @empty {
                <tr><td colspan="7" class="text-center text-muted">Aucune demande pour le moment.</td></tr>
              }
            </tbody>
          </table>
        </div>
      </div>

      <div class="card mt-4 mb-5">
        <div class="card-header">Mes notifications</div>
        <div class="card-body">
          @for (n of notifications(); track n.id) {
            <div class="alert alert-secondary py-2">
              <strong>{{ n.reference }}</strong> : {{ n.message }}
              <div><small>{{ n.receivedAt | date:'short' }}</small></div>
            </div>
          } @empty {
            <p class="text-muted mb-0">Aucune notification.</p>
          }
        </div>
      </div>
    </div>
  `,
})
export class Credits implements OnInit {
  private readonly creditService = inject(CreditService);
  protected readonly keycloak = inject(KeycloakService);

  readonly requests = signal<CreditRequest[]>([]);
  readonly notifications = signal<NotificationView[]>([]);
  readonly linkCode = signal<LinkCode | null>(null);
  readonly message = signal('');
  readonly error = signal('');

  amount = 5000;
  durationMonths = 12;

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.error.set('');
    this.creditService.myRequests().subscribe({
      next: r => this.requests.set(r),
      error: e => this.error.set(this.errText(e)),
    });
    this.creditService.myNotifications().subscribe({
      next: n => this.notifications.set(n),
      error: () => this.notifications.set([]),
    });
  }

  submit(): void {
    this.message.set('');
    this.error.set('');
    const amount = Number(this.amount);
    const duration = Number(this.durationMonths);
    if (!amount || amount < 100 || !duration || duration < 1 || duration > 360) {
      this.error.set('Montant (minimum 100 MAD) ou duree (1 a 360 mois) invalide.');
      return;
    }
    this.creditService.createRequest(amount, duration).subscribe({
      next: r => {
        this.message.set('Demande ' + r.reference + ' enregistree (statut ' + r.status + ').');
        this.reload();
      },
      error: e => this.error.set(this.errText(e)),
    });
  }

  generateCode(): void {
    this.error.set('');
    this.creditService.generateLinkCode().subscribe({
      next: lc => this.linkCode.set(lc),
      error: e => this.error.set(this.errText(e)),
    });
  }

  badgeClass(status: string): string {
    if (status === 'ACCEPTED') return 'bg-success';
    if (status === 'REFUSED') return 'bg-danger';
    return 'bg-warning text-dark';
  }

  private errText(e: any): string {
    return e?.error?.message || e?.error?.error || e?.message || 'Erreur serveur';
  }
}
