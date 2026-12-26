import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

/** Toutes les requêtes passent par la passerelle Spring Cloud Gateway. */
export const GATEWAY_URL = 'http://localhost:8888';

export interface Customer { id: number; firstName: string; lastName: string; email: string; }
export interface NewCustomer { firstName: string; lastName: string; email: string; }
export interface BankAccount {
  id: string; balance: number; createdAt: string; currency: string;
  type: 'CURRENT_ACCOUNT' | 'SAVING_ACCOUNT'; customerId: number; customer: Customer | null;
}
export interface AccountOperation { id: number; operationDate: string; amount: number; type: 'CREDIT' | 'DEBIT'; description: string; }
export interface ChatAnswer { conversationId: string; answer: string; }

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  customers(keyword = ''): Observable<Customer[]> {
    return this.http.get<Customer[]>(`${GATEWAY_URL}/customers`, { params: keyword ? { keyword } : {} });
  }

  createCustomer(customer: NewCustomer): Observable<Customer> {
    return this.http.post<Customer>(`${GATEWAY_URL}/customers`, customer);
  }

  accounts(): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${GATEWAY_URL}/accounts`);
  }

  operations(accountId: string): Observable<AccountOperation[]> {
    return this.http.get<AccountOperation[]>(`${GATEWAY_URL}/accounts/${accountId}/operations`);
  }

  operate(accountId: string, kind: 'credit' | 'debit', amount: number, description: string): Observable<AccountOperation> {
    return this.http.post<AccountOperation>(`${GATEWAY_URL}/accounts/${accountId}/${kind}`, { amount, description });
  }

  /** Route dynamique de la passerelle : /<nom-du-service>/... */
  chat(conversationId: string, message: string): Observable<ChatAnswer> {
    return this.http.post<ChatAnswer>(`${GATEWAY_URL}/agent-service/chat`, { conversationId, message });
  }
}

/** Le client de repli renvoyé par ebank-service quand customer-service est en panne. */
export function isUnavailable(customer: Customer | null): boolean {
  return customer?.email === 'indisponible';
}

/** Message lisible à partir d'une erreur HTTP. */
export function describeError(error: unknown): string {
  const e = error as { status?: number; error?: { error?: string; timestamp?: string } };
  const status = e?.status ?? -1;
  // Les micro-services répondent { "error": "message métier" } ; la passerelle et Spring y ajoutent un horodatage
  if (typeof e?.error?.error === 'string' && !e.error.timestamp) return e.error.error;
  if (status === 0) return 'La passerelle est injoignable (http://localhost:8888). Les services sont-ils démarrés ?';
  if (status >= 500) return 'Le service demandé est momentanément indisponible. Réessayez dans quelques instants.';
  return `Erreur ${status} lors de l'appel au serveur.`;
}
