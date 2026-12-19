import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe, DecimalPipe } from '@angular/common';
import { CreditService, CreditRequest, Dashboard, AuditEntry } from '../services/credit.service';

@Component({
  selector: 'app-advisor',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <div class="container mt-4">
      <h2>Espace conseiller</h2>
      @if (message()) { <div class="alert alert-success">{{ message() }}</div> }
      @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }

      <div class="row g-2 mb-3">
        <div class="col"><div class="card text-center p-2"><small>En attente</small><div class="fs-3 fw-bold">{{ dash()?.pending ?? 0 }}</div></div></div>
        <div class="col"><div class="card text-center p-2"><small>Acceptees</small><div class="fs-3 fw-bold text-success">{{ dash()?.accepted ?? 0 }}</div></div></div>
        <div class="col"><div class="card text-center p-2"><small>Refusees</small><div class="fs-3 fw-bold text-danger">{{ dash()?.refused ?? 0 }}</div></div></div>
        <div class="col"><div class="card text-center p-2"><small>Total</small><div class="fs-3 fw-bold">{{ dash()?.total ?? 0 }}</div></div></div>
        <div class="col"><div class="card text-center p-2"><small>Delai moyen (h)</small><div class="fs-3 fw-bold">{{ dash()?.averageDecisionDelayHours ?? 0 }}</div></div></div>
      </div>

      <div class="card mb-3">
        <div class="card-body d-flex flex-wrap gap-2 align-items-end">
          <div><label class="form-label">Depot du</label><input class="form-control" type="date" [(ngModel)]="from"></div>
          <div><label class="form-label">au</label><input class="form-control" type="date" [(ngModel)]="to"></div>
          <button class="btn btn-primary" (click)="loadDashboard()">Filtrer le tableau de bord</button>
          <button class="btn btn-outline-secondary" (click)="clearFilter()">Tout</button>
        </div>
      </div>

      <div class="card mb-3">
        <div class="card-header d-flex justify-content-between">
          <span>Toutes les demandes</span>
          <button class="btn btn-sm btn-outline-secondary" (click)="reload()">Rafraichir</button>
        </div>
        <div class="card-body table-responsive">
          <table class="table table-sm align-middle">
            <thead><tr><th>Reference</th><th>Client</th><th>Canal</th><th>Montant</th><th>Duree</th><th>Statut</th><th>Depot</th><th>Action</th></tr></thead>
            <tbody>
              @for (r of requests(); track r.reference) {
                <tr>
                  <td><code>{{ r.reference }}</code></td>
                  <td>{{ r.username }} (#{{ r.customerId }})</td>
                  <td>{{ r.channel }}</td>
                  <td>{{ r.amount | number:'1.2-2' }} MAD</td>
                  <td>{{ r.durationMonths }} mois</td>
                  <td><span class="badge" [class]="badgeClass(r.status)">{{ r.status }}</span></td>
                  <td>{{ r.createdAt | date:'short' }}</td>
                  <td>
                    @if (r.status === 'PENDING') {
                      <button class="btn btn-sm btn-primary" (click)="select(r)">Traiter</button>
                    }
                    <button class="btn btn-sm btn-outline-dark" (click)="showAudit(r.reference)">Historique</button>
                  </td>
                </tr>
              } @empty {
                <tr><td colspan="8" class="text-center text-muted">Aucune demande.</td></tr>
              }
            </tbody>
          </table>
        </div>
      </div>

      @if (selected(); as req) {
        <div class="card mb-3 border-primary">
          <div class="card-header">Decision pour {{ req.reference }}</div>
          <div class="card-body">
            <p>{{ req.username }} demande {{ req.amount | number:'1.2-2' }} MAD sur {{ req.durationMonths }} mois.</p>
            <div class="row g-2 align-items-end">
              <div class="col-md-3">
                <label class="form-label">Decision</label>
                <select class="form-select" [(ngModel)]="decision">
                  <option value="ACCEPTED">ACCEPTED</option>
                  <option value="REFUSED">REFUSED</option>
                </select>
              </div>
              <div class="col-md-6">
                <label class="form-label">Motif</label>
                <input class="form-control" [(ngModel)]="reason" placeholder="Motif obligatoire">
              </div>
              <div class="col-md-3 d-flex gap-2">
                <button class="btn btn-success" (click)="confirmDecision()">Valider</button>
                <button class="btn btn-outline-secondary" (click)="selected.set(null)">Annuler</button>
              </div>
            </div>
          </div>
        </div>
      }

      <div class="card mb-5">
        <div class="card-header">Journal d'audit par reference</div>
        <div class="card-body">
          <div class="d-flex gap-2 mb-3">
            <input class="form-control" [(ngModel)]="auditRef" placeholder="Reference (ex : CR-XXXXXXXX)">
            <button class="btn btn-primary" (click)="showAudit(auditRef)">Rechercher</button>
          </div>
          @for (a of audit(); track a.id) {
            <div class="border rounded p-2 mb-2">
              <strong>{{ a.eventType }}</strong> - {{ a.reference }} - {{ a.status }}
              <span class="text-muted">({{ a.occurredAt }})</span>
              <div><small>Canal : {{ a.channel }} | Client : {{ a.username }} | Montant : {{ a.amount }} MAD | Duree : {{ a.durationMonths }} mois @if (a.decidedBy) { | Decide par : {{ a.decidedBy }} } @if (a.reason) { | Motif : {{ a.reason }} }</small></div>
              <div><small class="text-muted">EventId : {{ a.eventId }}</small></div>
            </div>
          } @empty {
            <p class="text-muted mb-0">Aucune entree d'audit.</p>
          }
        </div>
      </div>
    </div>
  `,
})
export class Advisor implements OnInit {
  private readonly creditService = inject(CreditService);

  readonly dash = signal<Dashboard | null>(null);
  readonly requests = signal<CreditRequest[]>([]);
  readonly audit = signal<AuditEntry[]>([]);
  readonly selected = signal<CreditRequest | null>(null);
  readonly message = signal('');
  readonly error = signal('');

  from = '';
  to = '';
  decision = 'ACCEPTED';
  reason = '';
  auditRef = '';

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.error.set('');
    this.loadDashboard();
    this.creditService.allRequests().subscribe({
      next: r => this.requests.set(r),
      error: e => this.error.set(this.errText(e)),
    });
  }

  loadDashboard(): void {
    this.error.set('');
    this.creditService.dashboard(this.from || undefined, this.to || undefined).subscribe({
      next: d => this.dash.set(d),
      error: e => this.error.set(this.errText(e)),
    });
  }

  clearFilter(): void {
    this.from = '';
    this.to = '';
    this.loadDashboard();
  }

  select(r: CreditRequest): void {
    this.selected.set(r);
    this.decision = 'ACCEPTED';
    this.reason = '';
  }

  confirmDecision(): void {
    const req = this.selected();
    if (!req) {
      return;
    }
    this.message.set('');
    this.error.set('');
    if (!this.reason.trim()) {
      this.error.set('Le motif est obligatoire.');
      return;
    }
    this.creditService.decide(req.reference, this.decision as 'ACCEPTED' | 'REFUSED', this.reason.trim()).subscribe({
      next: r => {
        this.message.set('Decision enregistree pour ' + r.reference + ' : ' + r.status);
        this.selected.set(null);
        this.reload();
      },
      error: e => this.error.set(this.errText(e)),
    });
  }

  showAudit(reference: string): void {
    const ref = (reference || '').trim();
    if (!ref) {
      return;
    }
    this.auditRef = ref;
    this.error.set('');
    this.creditService.auditByReference(ref).subscribe({
      next: a => this.audit.set(a),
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
