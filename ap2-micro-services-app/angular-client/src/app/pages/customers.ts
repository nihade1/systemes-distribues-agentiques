import { Component, inject, signal } from '@angular/core';
import { Api, Customer, describeError } from '../api';

@Component({
  selector: 'app-customers',
  template: `
    <h1>Clients</h1>
    <p class="lead">Données de <code>customer-service</code>, via la route <code>/api/customers</code> de la passerelle.</p>
    <div class="card">
      @if (error()) {
        <p class="state error" role="alert">{{ error() }}</p>
      } @else if (customers(); as list) {
        <table>
          <thead><tr><th>Id</th><th>Nom</th><th>E-mail</th></tr></thead>
          <tbody>
            @for (customer of list; track customer.id) {
              <tr><td>{{ customer.id }}</td><td>{{ customer.name }}</td><td>{{ customer.email }}</td></tr>
            } @empty {
              <tr><td colspan="3" class="state">Aucun client.</td></tr>
            }
          </tbody>
        </table>
      } @else {
        <p class="state">Chargement…</p>
      }
    </div>
  `
})
export class Customers {
  protected readonly customers = signal<Customer[] | null>(null);
  protected readonly error = signal('');

  constructor() {
    inject(Api).customers().subscribe({
      next: list => this.customers.set(list),
      error: e => this.error.set(describeError(e))
    });
  }
}
