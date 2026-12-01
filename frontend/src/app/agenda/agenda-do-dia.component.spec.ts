import { TestBed } from '@angular/core/testing';
import { providePrimeNG } from 'primeng/config';
import { of } from 'rxjs';

import { AgendaDoDiaComponent } from './agenda-do-dia.component';
import { AgendamentoResponse, PaginaResponse } from './agenda.model';
import { AgendaService } from './agenda.service';

function agendamento(id: number, sala: { id: number; nome: string }): AgendamentoResponse {
  return {
    id,
    paciente: { id, nome: `Paciente ${id}` },
    sala,
    tipoExame: { id: 1, nome: 'Raio-X de tórax', duracaoMinutos: 15 },
    inicio: '2027-12-10T08:00:00',
    fim: '2027-12-10T08:15:00',
    status: 'AGENDADO',
    motivoCancelamento: null,
  };
}

describe('AgendaDoDiaComponent', () => {
  const salaRx1 = { id: 1, nome: 'Sala RX 1' };
  const salaUs1 = { id: 2, nome: 'Sala US 1' };
  const salaTc1 = { id: 3, nome: 'Sala TC 1' };
  // A Sala RX 1 aparece três vezes, e as salas não vêm em ordem alfabética.
  const pagina: PaginaResponse<AgendamentoResponse> = {
    conteudo: [agendamento(1, salaRx1), agendamento(2, salaUs1), agendamento(4, salaRx1), agendamento(5, salaTc1),
      agendamento(6, salaRx1)],
    pagina: 0,
    tamanho: 100,
    totalElementos: 5,
    totalPaginas: 1,
  };

  let listar: ReturnType<typeof vi.fn>;
  let componente: AgendaDoDiaComponent;

  beforeEach(async () => {
    listar = vi.fn(() => of(pagina));
    await TestBed.configureTestingModule({
      imports: [AgendaDoDiaComponent],
      providers: [providePrimeNG(), { provide: AgendaService, useValue: { listar } }],
    }).compileComponents();

    const fixture = TestBed.createComponent(AgendaDoDiaComponent);
    componente = fixture.componentInstance;
    componente.verDiaDeExemplo();
    await fixture.whenStable();
  });

  it('monta o filtro com as salas distintas do dia, em ordem alfabética', () => {
    expect(componente.salas()).toEqual([salaRx1, salaTc1, salaUs1]);
  });

  it('busca as salas do dia sem filtro de sala e com a maior página aceita pela API', () => {
    expect(listar).toHaveBeenCalledWith('2027-12-10', undefined, undefined, 0, 100);
  });

  it('ao escolher uma sala, pede à API a agenda filtrada (o filtro não é feito no front)', () => {
    listar.mockClear();

    componente.aoMudarSala(2);

    expect(listar).toHaveBeenCalledWith('2027-12-10', 2, undefined, 0, 20);
  });
});
