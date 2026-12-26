import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

/** Toutes les requêtes passent par la passerelle Spring Cloud Gateway. */
export const GATEWAY_URL = 'http://localhost:8888';

export interface Customer { id: number; name: string; email: string; }
export interface Product { id: string; name: string; price: number; quantity: number; }
export interface ProductItem { id: number; productId: string; quantity: number; unitPrice: number; amount: number; product: Product | null; }
export interface Bill { id: number; billingDate: string; customerId: number; customer: Customer | null; productItems: ProductItem[]; total: number; }
export interface ChatAnswer { conversationId: string; answer: string; }

/** Réponse HAL de Spring Data REST : les éléments sont sous « _embedded ». */
interface HalPage<K extends string, T> { _embedded?: Record<K, T[]>; }

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  customers(): Observable<Customer[]> {
    return this.http.get<HalPage<'customers', Customer>>(`${GATEWAY_URL}/api/customers`)
      .pipe(map(page => page._embedded?.customers ?? []));
  }

  products(): Observable<Product[]> {
    return this.http.get<HalPage<'products', Product>>(`${GATEWAY_URL}/api/products`)
      .pipe(map(page => page._embedded?.products ?? []));
  }

  bills(): Observable<Bill[]> {
    return this.http.get<Bill[]>(`${GATEWAY_URL}/bills`);
  }

  /** Route dynamique de la passerelle : /<nom-du-service>/... */
  chat(conversationId: string, message: string): Observable<ChatAnswer> {
    return this.http.post<ChatAnswer>(`${GATEWAY_URL}/agent-service/chat`, { conversationId, message });
  }
}

/** Message lisible à partir d'une erreur HTTP. */
export function describeError(error: unknown): string {
  const e = error as { status?: number; error?: { error?: string } };
  if (e?.error?.error) return e.error.error;
  if (e?.status === 0) return 'La passerelle est injoignable (http://localhost:8888). Les services sont-ils démarrés ?';
  return `Erreur ${e?.status ?? 'inconnue'} lors de l'appel au serveur.`;
}
