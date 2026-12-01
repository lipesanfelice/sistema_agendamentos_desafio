/** Espelho dos DTOs da API (mesmos nomes de campos do JSON). */

export type StatusAgendamento = 'AGENDADO' | 'CONFIRMADO' | 'REALIZADO' | 'CANCELADO';

export const STATUS_AGENDAMENTO: readonly StatusAgendamento[] = ['AGENDADO', 'CONFIRMADO', 'REALIZADO', 'CANCELADO'];

export interface PacienteResumo {
  id: number;
  nome: string;
}

export interface SalaResumo {
  id: number;
  nome: string;
}

export interface TipoExameResumo {
  id: number;
  nome: string;
  duracaoMinutos: number;
}

export interface AgendamentoResponse {
  id: number;
  paciente: PacienteResumo;
  sala: SalaResumo;
  tipoExame: TipoExameResumo;
  /** "2027-12-10T08:00:00": data e hora local da clínica, sem fuso. */
  inicio: string;
  fim: string;
  status: StatusAgendamento;
  motivoCancelamento: string | null;
}

export interface PaginaResponse<T> {
  conteudo: T[];
  pagina: number;
  tamanho: number;
  totalElementos: number;
  totalPaginas: number;
}
