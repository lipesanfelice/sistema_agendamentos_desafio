import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { AgendamentoResponse, PaginaResponse, StatusAgendamento } from './agenda.model';

@Injectable({ providedIn: 'root' })
export class AgendaService {
  private readonly http = inject(HttpClient);

  /**
   * GET /agendamentos (agenda do dia). Só envia os filtros preenchidos: sem salaId ou status, a API
   * devolve todas as salas e todos os status. A URL é relativa: em desenvolvimento, o proxy do
   * "npm start" a encaminha para o backend em http://localhost:8080.
   */
  listar(
    data: string,
    salaId?: number,
    status?: StatusAgendamento,
    page = 0,
    size = 20,
  ): Observable<PaginaResponse<AgendamentoResponse>> {
    let params = new HttpParams().set('data', data).set('page', page).set('size', size);
    if (salaId != null) {
      params = params.set('salaId', salaId);
    }
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<PaginaResponse<AgendamentoResponse>>('/agendamentos', { params });
  }
}

/** Texto para o usuário a partir de um erro HTTP: o "detail" do ProblemDetail da API, quando existe. */
export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof HttpErrorResponse) {
    const detail = (erro.error as { detail?: unknown } | null)?.detail;
    if (typeof detail === 'string') {
      return detail;
    }
    return `Não foi possível falar com a API (HTTP ${erro.status}). Ela está rodando em http://localhost:8080?`;
  }
  return 'Erro inesperado ao carregar a agenda.';
}
