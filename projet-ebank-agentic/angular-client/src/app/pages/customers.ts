import { Component, inject, signal } from '@angular/core';
import { Api, Customer, describeError } from '../api';

@Component({
  selector: 'app-customers',
  template: `
    <h1>Clients</h1>
    <p class="lead">Données de <code>customer-service</code>, via la route <code>/customers</code> de la passerelle.</p>

    @if (notice(); as n) {
      <p class="notice" [class]="n.kind" role="status">{{ n.text }}</p>
    }

    <div class="card">
      <form class="inline" (submit)="add($event, firstName, lastName, email)">
        <label>Prénom <input #firstName type="text" required /></label>
        <label>Nom <input #lastName type="text" required /></label>
        <label>E-mail <input #email type="email" required /></label>
        <button type="submit" [disabled]="saving()">Ajouter le client</button>
      </form>
      <form class="inline" (submit)="search($event, keyword.value)">
        <label>Recherche <input #keyword type="text" placeholder="Nom, prénom ou e-mail" /></label>
        <button type="submit" class="secondary">Chercher</button>
      </form>

      @if (error()) {
        <p class="state error" role="alert">{{ error() }}</p>
      } @else if (customers(); as list) {
        <table>
          <thead><tr><th>Id</th><th>Prénom</th><th>Nom</th><th>E-mail</th></tr></thead>
          <tbody>
            @for (customer of list; track customer.id) {
              <tr><td>{{ customer.id }}</td><td>{{ customer.firstName }}</td><td>{{ customer.lastName }}</td><td>{{ customer.email }}</td></tr>
            } @empty {
              <tr><td colspan="4" class="state">Aucun client ne correspond.</td></tr>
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
  private readonly api = inject(Api);
  private keyword = '';

  protected readonly customers = signal<Customer[] | null>(null);
  protected readonly error = signal('');
  protected readonly saving = signal(false);
  protected readonly notice = signal<{ kind: 'ok' | 'ko'; text: string } | null>(null);

  constructor() {
    this.load();
  }

  protected search(event: Event, keyword: string): void {
    event.preventDefault();
    this.keyword = keyword.trim();
    this.load();
  }

  protected add(event: Event, firstName: HTMLInputElement, lastName: HTMLInputElement, email: HTMLInputElement): void {
    event.preventDefault();
    this.saving.set(true);
    this.api.createCustomer({ firstName: firstName.value, lastName: lastName.value, email: email.value }).subscribe({
      next: created => {
        this.notice.set({ kind: 'ok', text: `Client ${created.firstName} ${created.lastName} ajouté (n° ${created.id}).` });
        firstName.value = lastName.value = email.value = '';
        this.saving.set(false);
        this.load();
      },
      error: e => {
        this.notice.set({ kind: 'ko', text: describeError(e) });
        this.saving.set(false);
      }
    });
  }

  private load(): void {
    this.api.customers(this.keyword).subscribe({
      next: list => { this.customers.set(list); this.error.set(''); },
      error: e => this.error.set(describeError(e))
    });
  }
}
