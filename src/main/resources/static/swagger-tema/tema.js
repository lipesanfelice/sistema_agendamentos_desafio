/*
 * Tema do Swagger UI da Mini agenda de exames: cabeçalho próprio e botão de modo claro/escuro.
 * A escolha fica salva no navegador; sem escolha salva, segue o modo do sistema operacional.
 * Este arquivo é carregado no <head> da página (ver SwaggerTemaConfig) para aplicar o tema antes de
 * a página aparecer, sem "piscar" em branco no modo escuro.
 */
(function () {
  var CHAVE = 'agenda-exames-tema';

  function temaSalvo() {
    try { return localStorage.getItem(CHAVE); } catch (e) { return null; }
  }

  function salvarTema(tema) {
    try { localStorage.setItem(CHAVE, tema); } catch (e) { /* navegação privada: só não lembra a escolha */ }
  }

  function sistemaEscuro() {
    return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  }

  var tema = temaSalvo() || (sistemaEscuro() ? 'escuro' : 'claro');

  function aplicar() {
    document.documentElement.classList.toggle('tema-escuro', tema === 'escuro');
    var botao = document.getElementById('botao-tema');
    if (botao) {
      botao.textContent = tema === 'escuro' ? '☀  Modo claro' : '☾  Modo escuro';
      botao.setAttribute('aria-pressed', String(tema === 'escuro'));
      botao.title = tema === 'escuro' ? 'Mudar para o modo claro' : 'Mudar para o modo escuro';
    }
  }

  aplicar();

  document.addEventListener('DOMContentLoaded', function () {
    document.title = 'Mini agenda de exames · API';

    var cabecalho = document.createElement('header');
    cabecalho.className = 'cabecalho-api';
    cabecalho.innerHTML =
      '<div class="cabecalho-api__conteudo">' +
      '  <div class="cabecalho-api__marca">' +
      '    <span class="cabecalho-api__titulo">Mini agenda de exames</span>' +
      '    <span class="cabecalho-api__subtitulo">API REST · documentação interativa</span>' +
      '  </div>' +
      '  <button id="botao-tema" class="cabecalho-api__botao" type="button"></button>' +
      '</div>';
    document.body.insertBefore(cabecalho, document.body.firstChild);

    document.getElementById('botao-tema').addEventListener('click', function () {
      tema = tema === 'escuro' ? 'claro' : 'escuro';
      salvarTema(tema);
      aplicar();
    });
    aplicar();
  });
})();
