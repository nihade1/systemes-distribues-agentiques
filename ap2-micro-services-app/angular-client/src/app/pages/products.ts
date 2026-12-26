import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Api, Product, describeError } from '../api';

@Component({
  selector: 'app-products',
  imports: [DecimalPipe],
  template: `
    <h1>Produits</h1>
    <p class="lead">Données de <code>inventory-service</code>, via la route <code>/api/products</code> de la passerelle.</p>
    <div class="card">
      @if (error()) {
        <p class="state error" role="alert">{{ error() }}</p>
      } @else if (products(); as list) {
        <table>
          <thead><tr><th>Réf.</th><th>Désignation</th><th class="num">Prix (MAD)</th><th class="num">Stock</th><th>Disponibilité</th></tr></thead>
          <tbody>
            @for (product of list; track product.id) {
              <tr>
                <td>{{ product.id }}</td>
                <td>{{ product.name }}</td>
                <td class="num">{{ product.price | number: '1.2-2' }}</td>
                <td class="num">{{ product.quantity }}</td>
                <td>
                  @if (product.quantity > 0) {
                    <span class="badge ok">En stock</span>
                  } @else {
                    <span class="badge ko">Rupture</span>
                  }
                </td>
              </tr>
            } @empty {
              <tr><td colspan="5" class="state">Aucun produit.</td></tr>
            }
          </tbody>
        </table>
      } @else {
        <p class="state">Chargement…</p>
      }
    </div>
  `
})
export class Products {
  protected readonly products = signal<Product[] | null>(null);
  protected readonly error = signal('');

  constructor() {
    inject(Api).products().subscribe({
      next: list => this.products.set(list),
      error: e => this.error.set(describeError(e))
    });
  }
}
