import { AgendamentoResponse, SalaResumo, StatusAgendamento } from './agenda.model';

/*
 * Datas sem fuso: a API devolve "2027-12-10T08:00:00", que já é o horário local da clínica.
 * Por isso NÃO convertemos para Date: new Date("2027-12-10T08:00:00") seria interpretado no fuso do
 * navegador (que pode não ser o da clínica), e new Date("2027-12-10") seria meia-noite em UTC, que no
 * Brasil vira 21:00 do dia anterior. Lendo a própria string, o horário exibido é sempre o da API.
 */

/** "2027-12-10T08:00:00" -> "08:00". */
export function hora(dataHora: string): string {
  return dataHora.substring(11, 16);
}

/** "08:00 – 08:15". */
export function horario(inicio: string, fim: string): string {
  return `${hora(inicio)} – ${hora(fim)}`;
}

/**
 * Date escolhida no calendário -> "2027-12-10", usando o dia, mês e ano locais. toISOString() converteria
 * para UTC e, à noite no Brasil, já estaria no dia seguinte.
 */
export function paraDataIso(data: Date): string {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}

/** Salas que aparecem nos agendamentos, sem repetição e em ordem alfabética (opções do filtro). */
export function salasDistintas(agendamentos: AgendamentoResponse[]): SalaResumo[] {
  const porId = new Map<number, SalaResumo>();
  for (const agendamento of agendamentos) {
    porId.set(agendamento.sala.id, { id: agendamento.sala.id, nome: agendamento.sala.nome });
  }
  return [...porId.values()].sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR'));
}

export const ROTULO_STATUS: Record<StatusAgendamento, string> = {
  AGENDADO: 'Agendado',
  CONFIRMADO: 'Confirmado',
  REALIZADO: 'Realizado',
  CANCELADO: 'Cancelado',
};

export const COR_STATUS: Record<StatusAgendamento, 'info' | 'success' | 'secondary' | 'danger'> = {
  AGENDADO: 'info',
  CONFIRMADO: 'success',
  REALIZADO: 'secondary',
  CANCELADO: 'danger',
};
