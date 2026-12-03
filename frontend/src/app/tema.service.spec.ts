import { TestBed } from '@angular/core/testing';

import { CHAVE_TEMA, CLASSE_ESCURO, TemaService } from './tema.service';

describe('TemaService', () => {
  function simularSistemaEscuro(escuro: boolean) {
    window.matchMedia = vi.fn().mockReturnValue({ matches: escuro }) as unknown as typeof window.matchMedia;
  }

  function criar(): TemaService {
    const servico = TestBed.inject(TemaService);
    TestBed.tick(); // executa o effect que aplica a classe no <html>
    return servico;
  }

  beforeEach(() => {
    localStorage.clear();
    document.documentElement.classList.remove(CLASSE_ESCURO);
  });

  it('sem escolha salva, segue o modo do sistema', () => {
    simularSistemaEscuro(true);

    expect(criar().escuro()).toBe(true);
    expect(document.documentElement.classList.contains(CLASSE_ESCURO)).toBe(true);
  });

  it('a escolha salva vale mais que o modo do sistema', () => {
    simularSistemaEscuro(true);
    localStorage.setItem(CHAVE_TEMA, 'claro');

    expect(criar().escuro()).toBe(false);
    expect(document.documentElement.classList.contains(CLASSE_ESCURO)).toBe(false);
  });

  it('alternar troca o tema, a classe do <html> e salva a escolha', () => {
    simularSistemaEscuro(false);
    const tema = criar();

    tema.alternar();
    TestBed.tick();

    expect(tema.escuro()).toBe(true);
    expect(document.documentElement.classList.contains(CLASSE_ESCURO)).toBe(true);
    expect(localStorage.getItem(CHAVE_TEMA)).toBe('escuro');

    tema.alternar();
    TestBed.tick();

    expect(document.documentElement.classList.contains(CLASSE_ESCURO)).toBe(false);
    expect(localStorage.getItem(CHAVE_TEMA)).toBe('claro');
  });
});
