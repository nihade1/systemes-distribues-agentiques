import { Component, inject, signal } from '@angular/core';
import { Api, describeError } from '../api';

interface Message { from: 'user' | 'agent' | 'error'; text: string; }

@Component({
  selector: 'app-chat',
  template: `
    <h1>Assistant IA</h1>
    <p class="lead">
      L'agent utilise les outils MCP des micro-services (clients, comptes, opérations) pour répondre et agir.
    </p>

    <div class="card chat">
      <div class="messages" aria-live="polite">
        @for (message of messages(); track $index) {
          <p class="message" [class]="message.from">{{ message.text }}</p>
        } @empty {
          <p class="state">
            Exemples : « Quels sont les comptes de Youssef Alami ? », « Crédite le compte courant de Salma de 500 MAD. »
          </p>
        }
        @if (waiting()) {
          <p class="message agent pending">L'assistant réfléchit…</p>
        }
      </div>

      <form (submit)="send($event, input)">
        <label class="sr-only" for="question">Votre question</label>
        <input #input id="question" type="text" autocomplete="off" placeholder="Posez votre question" [disabled]="waiting()" />
        <button type="submit" [disabled]="waiting()">Envoyer</button>
      </form>
    </div>
  `,
  styles: `
    .chat { display: flex; flex-direction: column; }
    .messages { display: flex; flex-direction: column; gap: 0.6rem; padding: 1rem; min-height: 16rem; max-height: 60vh; overflow-y: auto; }
    .message { margin: 0; padding: 0.55rem 0.85rem; border-radius: 12px; max-width: 80%; white-space: pre-wrap; overflow-wrap: anywhere; }
    .message.user { align-self: flex-end; background: var(--accent); color: light-dark(#fff, #0b1220); }
    .message.agent { align-self: flex-start; background: var(--hover); }
    .message.error { align-self: flex-start; color: var(--ko); background: color-mix(in srgb, var(--ko) 12%, transparent); }
    .message.pending { color: var(--muted); font-style: italic; }
    form { display: flex; gap: 0.5rem; padding: 0.75rem; border-top: 1px solid var(--line); }
    form input { flex: 1; min-width: 0; }
    .sr-only { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); white-space: nowrap; }
  `
})
export class Chat {
  private readonly api = inject(Api);
  /** Une conversation par onglet : l'agent garde le fil des échanges précédents. */
  private readonly conversationId = 'web-' + crypto.randomUUID();

  protected readonly messages = signal<Message[]>([]);
  protected readonly waiting = signal(false);

  protected send(event: Event, input: HTMLInputElement): void {
    event.preventDefault();
    const text = input.value.trim();
    if (!text || this.waiting()) return;

    input.value = '';
    this.messages.update(list => [...list, { from: 'user', text }]);
    this.waiting.set(true);

    this.api.chat(this.conversationId, text).subscribe({
      next: reply => {
        this.messages.update(list => [...list, { from: 'agent', text: reply.answer }]);
        this.waiting.set(false);
        input.focus();
      },
      error: e => {
        this.messages.update(list => [...list, { from: 'error', text: describeError(e) }]);
        this.waiting.set(false);
        input.focus();
      }
    });
  }
}
