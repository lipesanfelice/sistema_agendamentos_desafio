import { hora, horario, paraDataIso } from './formatacao';

describe('formatação de datas', () => {
  it('lê a hora direto da string da API, sem converter fuso', () => {
    expect(hora('2027-12-10T08:00:00')).toBe('08:00');
    expect(horario('2027-12-10T08:00:00', '2027-12-10T08:15:00')).toBe('08:00 – 08:15');
  });

  it('converte a data do calendário usando o dia local, mesmo perto da meia-noite', () => {
    // 10/12/2027 às 23:30 no horário local: em UTC já seria dia 11 (toISOString erraria o dia).
    expect(paraDataIso(new Date(2027, 11, 10, 23, 30))).toBe('2027-12-10');
    expect(paraDataIso(new Date(2027, 0, 5))).toBe('2027-01-05');
  });
});
