import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { AccountOperation, Api, BankAccount, describeError, isUnavailable } from '../api';

@Component({
  selector: 'app-accounts',
  imports: [DatePipe, DecimalPipe],
  template: `
    <h1>Comptes bancaires</h1>
    <p class="lead">
      Données de <code>ebank-service</code>. Le titulaire de chaque compte est récupéré auprès de
      <code>customer-service</code> avec OpenFeign, sous la protection d'un disjoncteur Resilience4J.
    </p>

    @if (degraded()) {
      <p class="notice ko" role="status">
        Le service clients ne répond pas : les titulaires sont affichés comme « indisponibles »,
        mais les soldes et les opérations restent fiables.
      </p>
    }
    @if (notice(); as n) {
      <p class="notice" [class]="n.kind" role="status">{{ n.text }}</p>
    }

    <div class="card">
      @if (error()) {
        <p class="state error" role="alert">{{ error() }}</p>
      } @else if (accounts(); as list) {
        <table>
          <thead><tr><th>Compte</th><th>Type</th><th>Titulaire</th><th class="num">Solde</th></tr></thead>
          <tbody>
            @for (account of list; track account.id) {
              <tr class="clickable" [class.selected]="selected()?.id === account.id" (click)="select(account)"
                  tabindex="0" (keydown.enter)="select(account)">
                <td><code class="id">{{ account.id.slice(0, 8) }}</code></td>
                <td>{{ account.type === 'CURRENT_ACCOUNT' ? 'Courant' : 'Épargne' }}</td>
                <td>
                  @if (unavailable(account)) {
                    <span class="badge ko">Indisponible</span>
                  } @else {
                    {{ account.customer?.firstName }} {{ account.customer?.lastName }}
                  }
                </td>
                <td class="num">{{ account.balance | number: '1.2-2' }} {{ account.currency }}</td>
              </tr>
            } @empty {
              <tr><td colspan="4" class="state">Aucun compte.</td></tr>
            }
          </tbody>
        </table>
      } @else {
        <p class="state">Chargement…</p>
      }
    </div>

    @if (selected(); as account) {
      <h2>Opérations du compte <code class="id">{{ account.id }}</code></h2>
      <div class="card">
        <form class="inline" (submit)="$event.preventDefault()">
          <label>Montant ({{ account.currency }}) <input #amount type="number" min="0.01" step="0.01" value="100" /></label>
          <label>Libellé <input #description type="text" placeholder="Facultatif" /></label>
          <button type="button" [disabled]="busy()" (click)="operate('credit', amount.value, description)">Créditer</button>
          <button type="button" class="secondary" [disabled]="busy()" (click)="operate('debit', amount.value, description)">Débiter</button>
        </form>
        <table>
          <thead><tr><th>Date</th><th>Type</th><th>Libellé</th><th class="num">Montant</th></tr></thead>
          <tbody>
            @for (operation of operations(); track operation.id) {
              <tr>
                <td>{{ operation.operationDate | date: 'dd/MM/yyyy HH:mm:ss' }}</td>
                <td [class]="operation.type">{{ operation.type === 'CREDIT' ? 'Crédit' : 'Débit' }}</td>
                <td>{{ operation.description }}</td>
                <td class="num" [class]="operation.type">
                  {{ operation.type === 'CREDIT' ? '+' : '−' }}{{ operation.amount | number: '1.2-2' }}
                </td>
              </tr>
            } @empty {
              <tr><td colspan="4" class="state">Aucune opération.</td></tr>
            }
          </tbody>
        </table>
      </div>
    }
  `
})
export class Accounts {
  private readonly api = inject(Api);

  protected readonly accounts = signal<BankAccount[] | null>(null);
  protected readonly error = signal('');
  protected readonly selected = signal<BankAccount | null>(null);
  protected readonly operations = signal<AccountOperation[]>([]);
  protected readonly busy = signal(false);
  protected readonly notice = signal<{ kind: 'ok' | 'ko'; text: string } | null>(null);
  protected readonly degraded = computed(() => (this.accounts() ?? []).some(account => isUnavailable(account.customer)));

  constructor() {
    this.loadAccounts();
  }

  protected unavailable(account: BankAccount): boolean {
    return isUnavailable(account.customer);
  }

  protected select(account: BankAccount): void {
    this.selected.set(account);
    this.notice.set(null);
    this.loadOperations(account.id);
  }

  protected operate(kind: 'credit' | 'debit', rawAmount: string, description: HTMLInputElement): void {
    const account = this.selected();
    const amount = Number(rawAmount);
    if (!account) return;
    if (!(amount > 0)) {
      this.notice.set({ kind: 'ko', text: 'Le montant doit être strictement positif.' });
      return;
    }
    this.busy.set(true);
    this.api.operate(account.id, kind, amount, description.value).subscribe({
      next: () => {
        this.notice.set({ kind: 'ok', text: `${kind === 'credit' ? 'Crédit' : 'Débit'} de ${amount} ${account.currency} enregistré.` });
        description.value = '';
        this.busy.set(false);
        this.loadAccounts();
        this.loadOperations(account.id);
      },
      error: e => {
        this.notice.set({ kind: 'ko', text: describeError(e) });
        this.busy.set(false);
      }
    });
  }

  private loadAccounts(): void {
    this.api.accounts().subscribe({
      next: list => {
        this.accounts.set(list);
        this.error.set('');
        // garde la sélection à jour (solde après une opération)
        const current = this.selected();
        if (current) this.selected.set(list.find(account => account.id === current.id) ?? null);
      },
      error: e => this.error.set(describeError(e))
    });
  }

  private loadOperations(accountId: string): void {
    this.api.operations(accountId).subscribe({
      next: list => this.operations.set(list),
      error: e => this.notice.set({ kind: 'ko', text: describeError(e) })
    });
  }
}
