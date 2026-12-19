import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface CreditRequest {
  reference: string;
  customerId: number;
  username: string;
  channel: 'ANGULAR' | 'TELEGRAM';
  amount: number;
  durationMonths: number;
  status: 'PENDING' | 'ACCEPTED' | 'REFUSED';
  reason: string | null;
  createdAt: string;
  decidedAt: string | null;
  decidedBy: string | null;
}

export interface Dashboard {
  pending: number;
  accepted: number;
  refused: number;
  total: number;
  treated: number;
  averageDecisionDelayHours: number;
  averageDecisionDelaySeconds: number;
  from: string | null;
  to: string | null;
}

export interface NotificationView {
  id: number;
  eventId: string;
  reference: string;
  customerId: number;
  username: string;
  channel: string;
  status: string;
  reason: string;
  decidedAt: string;
  receivedAt: string;
  message: string;
}

export interface LinkCode {
  code: string;
  expiresAt: string;
  instructions: string;
}

export interface AuditEntry {
  id: number;
  eventId: string;
  eventType: string;
  reference: string;
  customerId: number;
  username: string;
  channel: string;
  amount: number;
  durationMonths: number;
  status: string;
  reason: string | null;
  decidedBy: string | null;
  occurredAt: string;
  recordedAt: string;
}

@Injectable({ providedIn: 'root' })
export class CreditService {
  private readonly http = inject(HttpClient);
  private readonly base = 'http://localhost:9999';

  createRequest(amount: number, durationMonths: number): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.base}/credits`, { amount, durationMonths });
  }

  myRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.base}/credits/my`);
  }

  allRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.base}/credits`);
  }

  decide(reference: string, decision: 'ACCEPTED' | 'REFUSED', reason: string): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.base}/credits/${reference}/decision`, { decision, reason });
  }

  dashboard(from?: string, to?: string): Observable<Dashboard> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<Dashboard>(`${this.base}/credits/dashboard`, { params });
  }

  generateLinkCode(): Observable<LinkCode> {
    return this.http.post<LinkCode>(`${this.base}/credits/telegram/link-code`, {});
  }

  myNotifications(): Observable<NotificationView[]> {
    return this.http.get<NotificationView[]>(`${this.base}/notifications/my`);
  }

  auditByReference(reference: string): Observable<AuditEntry[]> {
    return this.http.get<AuditEntry[]>(`${this.base}/audit/${encodeURIComponent(reference)}`);
  }
}
