import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MessageService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { DatePickerModule } from 'primeng/datepicker';
import { SelectModule } from 'primeng/select';
import { TableLazyLoadEvent, TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { Subscription } from 'rxjs';

import { AgendamentoResponse, SalaResumo, STATUS_AGENDAMENTO, StatusAgendamento } from './agenda.model';
import { TemaService } from '../tema.service';
import { AgendaService, mensagemDeErro } from './agenda.service';
import { COR_STATUS, horario, paraDataIso, ROTULO_STATUS, salasDistintas } from './formatacao';

/** Maior página que a API aceita: usada para descobrir as salas que têm agendamento no dia. */
const TAMANHO_MAXIMO = 100;

@Component({
  selector: 'app-agenda-do-dia',
  imports: [DatePipe, FormsModule, ButtonModule, DatePickerModule, SelectModule, TableModule, TagModule, ToastModule],
  providers: [MessageService],
  templateUrl: './agenda-do-dia.component.html',
  styleUrl: './agenda-do-dia.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AgendaDoDiaComponent {
  private readonly agendaService = inject(AgendaService);
  private readonly mensagens = inject(MessageService);
  readonly tema = inject(TemaService);

  // Filtros
  readonly data = signal(new Date());
  readonly salaId = signal<number | null>(null);
  readonly status = signal<StatusAgendamento | null>(null);

  // Opções dos filtros. Sem rota GET /salas, as salas vêm dos agendamentos do dia (ver carregarSalasDoDia).
  readonly salas = signal<SalaResumo[]>([]);
  readonly statusOpcoes = STATUS_AGENDAMENTO.map((valor) => ({ valor, rotulo: ROTULO_STATUS[valor] }));

  // Tabela (paginação feita pela API)
  readonly agendamentos = signal<AgendamentoResponse[]>([]);
  readonly totalRegistros = signal(0);
  readonly primeiro = signal(0);
  readonly linhas = signal(20);
  readonly carregando = signal(false);

  readonly horario = horario;

  private requisicaoAgenda?: Subscription;
  private requisicaoSalas?: Subscription;

  constructor() {
    // A agenda em si é carregada pela p-table, que dispara onLazyLoad ao aparecer.
    this.carregarSalasDoDia();
  }

  aoMudarData(data: Date | null): void {
    if (!data) {
      return;
    }
    this.data.set(data);
    this.primeiro.set(0);
    this.carregarSalasDoDia();
    this.carregarAgenda();
  }

  verDiaDeExemplo(): void {
    this.aoMudarData(new Date(2027, 11, 10)); // massa inicial do enunciado (mês começa em 0)
  }

  aoMudarSala(salaId: number | null): void {
    this.salaId.set(salaId);
    this.primeiro.set(0);
    this.carregarAgenda();
  }

  aoMudarStatus(status: StatusAgendamento | null): void {
    this.status.set(status);
    this.primeiro.set(0);
    this.carregarAgenda();
  }

  aoPaginar(evento: TableLazyLoadEvent): void {
    this.primeiro.set(evento.first ?? 0);
    this.linhas.set(evento.rows ?? this.linhas());
    this.carregarAgenda();
  }

  rotulo(status: StatusAgendamento): string {
    return ROTULO_STATUS[status];
  }

  cor(status: StatusAgendamento): 'info' | 'success' | 'secondary' | 'danger' {
    return COR_STATUS[status];
  }

  /** Busca a página atual da agenda com os filtros escolhidos. O filtro é feito pela API, não aqui. */
  private carregarAgenda(): void {
    // Cancela a requisição anterior: se o usuário trocar o filtro rápido, só a última resposta vale.
    this.requisicaoAgenda?.unsubscribe();
    this.carregando.set(true);
    const pagina = Math.floor(this.primeiro() / this.linhas());
    this.requisicaoAgenda = this.agendaService
      .listar(paraDataIso(this.data()), this.salaId() ?? undefined, this.status() ?? undefined, pagina, this.linhas())
      .subscribe({
        next: (resposta) => {
          this.agendamentos.set(resposta.conteudo);
          this.totalRegistros.set(resposta.totalElementos);
          this.carregando.set(false);
        },
        error: (erro) => {
          this.agendamentos.set([]);
          this.totalRegistros.set(0);
          this.carregando.set(false);
          this.mensagens.add({ severity: 'error', summary: 'Não foi possível carregar a agenda', detail: mensagemDeErro(erro) });
        },
      });
  }

  /**
   * Opções do filtro de sala: as salas distintas dos agendamentos do dia (a API não tem GET /salas).
   * Se a sala escolhida não tem agendamento no novo dia, o filtro volta para "Todas as salas".
   */
  private carregarSalasDoDia(): void {
    this.requisicaoSalas?.unsubscribe();
    this.requisicaoSalas = this.agendaService
      .listar(paraDataIso(this.data()), undefined, undefined, 0, TAMANHO_MAXIMO)
      .subscribe({
        next: (resposta) => {
          const salas = salasDistintas(resposta.conteudo);
          this.salas.set(salas);
          const escolhida = this.salaId();
          if (escolhida !== null && !salas.some((sala) => sala.id === escolhida)) {
            this.aoMudarSala(null);
          }
        },
        error: () => this.salas.set([]), // o erro já aparece pela carga da agenda
      });
  }
}
