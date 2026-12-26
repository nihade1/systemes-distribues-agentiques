import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Api, Bill, describeError } from '../api';

@Component({
  selector: 'app-bills',
  imports: [DatePipe, DecimalPipe],
  template: `
    <h1>Factures</h1>
    <p class="lead">
      Données de <code>billing-service</code> : chaque facture est complétée par le client et les produits,
      récupérés auprès des autres services avec OpenFeign.
    </p>
    <div class="card">
      @if (error()) {
        <p class="state error" role="alert">{{ error() }}</p>
      } @else if (bills(); as list) {
        <table>
          <thead><tr><th>N°</th><th>Date</th><th>Client</th><th class="num">Lignes</th><th class="num">Total (MAD)</th><th></th></tr></thead>
          <tbody>
            @for (bill of list; track bill.id) {
              <tr>
                <td>{{ bill.id }}</td>
                <td>{{ bill.billingDate | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ bill.customer?.name ?? ('Client ' + bill.customerId) }}</td>
                <td class="num">{{ bill.productItems.length }}</td>
                <td class="num">{{ bill.total | number: '1.2-2' }}</td>
                <td>
                  <button class="link" type="button" (click)="toggle(bill.id)" [attr.aria-expanded]="opened() === bill.id">
                    {{ opened() === bill.id ? 'Masquer' : 'Détails' }}
                  </button>
                </td>
              </tr>
              @if (opened() === bill.id) {
                <tr>
                  <td colspan="6">
                    <table>
                      <thead><tr><th>Produit</th><th class="num">Prix unitaire</th><th class="num">Quantité</th><th class="num">Montant</th></tr></thead>
                      <tbody>
                        @for (item of bill.productItems; track item.id) {
                          <tr>
                            <td>{{ item.product?.name ?? item.productId }}</td>
                            <td class="num">{{ item.unitPrice | number: '1.2-2' }}</td>
                            <td class="num">{{ item.quantity }}</td>
                            <td class="num">{{ item.amount | number: '1.2-2' }}</td>
                          </tr>
                        }
                      </tbody>
                    </table>
                  </td>
                </tr>
              }
            } @empty {
              <tr><td colspan="6" class="state">Aucune facture.</td></tr>
            }
          </tbody>
        </table>
      } @else {
        <p class="state">Chargement…</p>
      }
    </div>
  `
})
export class Bills {
  protected readonly bills = signal<Bill[] | null>(null);
  protected readonly error = signal('');
  protected readonly opened = signal<number | null>(null);

  constructor() {
    inject(Api).bills().subscribe({
      next: list => this.bills.set(list),
      error: e => this.error.set(describeError(e))
    });
  }

  protected toggle(id: number): void {
    this.opened.update(current => (current === id ? null : id));
  }
}
