import { Injectable, effect, signal } from '@angular/core';

/** Chave do localStorage com a escolha do usuário ("claro" ou "escuro"). */
export const CHAVE_TEMA = 'agenda-exames-tema';

/** Classe no <html> que ativa o modo escuro do PrimeNG (ver darkModeSelector em app.config.ts). */
export const CLASSE_ESCURO = 'tema-escuro';

/**
 * Modo claro/escuro da tela. A escolha fica salva no navegador; sem escolha salva, segue o modo do
 * sistema operacional. O index.html aplica a mesma regra antes de o Angular iniciar, para a tela não
 * "piscar" em branco ao abrir no modo escuro.
 */
@Injectable({ providedIn: 'root' })
export class TemaService {
  readonly escuro = signal(this.temaInicial() === 'escuro');

  constructor() {
    effect(() => document.documentElement.classList.toggle(CLASSE_ESCURO, this.escuro()));
  }

  alternar(): void {
    this.escuro.update((escuro) => !escuro);
    try {
      localStorage.setItem(CHAVE_TEMA, this.escuro() ? 'escuro' : 'claro');
    } catch {
      // Navegação privada ou armazenamento bloqueado: o tema muda, só não fica salvo.
    }
  }

  private temaInicial(): 'claro' | 'escuro' {
    try {
      const salvo = localStorage.getItem(CHAVE_TEMA);
      if (salvo === 'claro' || salvo === 'escuro') {
        return salvo;
      }
    } catch {
      // Sem acesso ao armazenamento: segue o sistema.
    }
    const sistemaEscuro = typeof window.matchMedia === 'function'
      && window.matchMedia('(prefers-color-scheme: dark)').matches;
    return sistemaEscuro ? 'escuro' : 'claro';
  }
}
