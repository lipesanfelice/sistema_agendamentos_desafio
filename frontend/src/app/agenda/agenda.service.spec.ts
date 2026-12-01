import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { AgendaService } from './agenda.service';

describe('AgendaService', () => {
  let service: AgendaService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AgendaService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('envia só data, page e size quando os filtros não são informados', () => {
    service.listar('2027-12-10').subscribe();

    const requisicao = http.expectOne((r) => r.url === '/agendamentos');
    expect(requisicao.request.method).toBe('GET');
    expect(requisicao.request.params.keys().sort()).toEqual(['data', 'page', 'size']);
    expect(requisicao.request.params.get('data')).toBe('2027-12-10');
    expect(requisicao.request.params.get('page')).toBe('0');
    expect(requisicao.request.params.get('size')).toBe('20');
    requisicao.flush({ conteudo: [], pagina: 0, tamanho: 20, totalElementos: 0, totalPaginas: 0 });
  });

  it('envia salaId e status quando preenchidos', () => {
    service.listar('2027-12-10', 1, 'CANCELADO', 2, 50).subscribe();

    const requisicao = http.expectOne((r) => r.url === '/agendamentos');
    expect(requisicao.request.urlWithParams).toBe(
      '/agendamentos?data=2027-12-10&page=2&size=50&salaId=1&status=CANCELADO',
    );
    requisicao.flush({ conteudo: [], pagina: 2, tamanho: 50, totalElementos: 0, totalPaginas: 0 });
  });
});
