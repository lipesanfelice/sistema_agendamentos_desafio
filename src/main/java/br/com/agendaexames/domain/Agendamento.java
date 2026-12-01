package br.com.agendaexames.domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;

import br.com.agendaexames.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "agendamento")
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LAZY: o relacionamento só é carregado do banco quando acessado.
    // optional = false: todo agendamento tem paciente, sala e tipo de exame (colunas NOT NULL).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sala_id", nullable = false)
    private Sala sala;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_exame_id", nullable = false)
    private TipoExame tipoExame;

    @Column(name = "inicio", nullable = false)
    private LocalDateTime inicio;

    /** Calculado: início + duração do tipo de exame. Nunca vem do cliente. */
    @Column(name = "fim", nullable = false)
    private LocalDateTime fim;

    // STRING grava o nome do enum ("AGENDADO"), e não a posição (0, 1, 2...):
    // reordenar ou incluir valores no enum não corrompe os dados já gravados.
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusAgendamento status;

    @Column(name = "motivo_cancelamento", length = 500)
    private String motivoCancelamento;

    /** Exigido pelo JPA. */
    protected Agendamento() {
    }

    private Agendamento(Paciente paciente, Sala sala, TipoExame tipoExame, LocalDateTime inicio, LocalDateTime fim) {
        this.paciente = paciente;
        this.sala = sala;
        this.tipoExame = tipoExame;
        this.inicio = inicio;
        this.fim = fim;
        this.status = StatusAgendamento.AGENDADO;
    }

    /**
     * Único jeito de criar um agendamento novo. Garante as regras de formação:
     * - o início é truncado para minutos (segundos e frações são descartados);
     * - o fim é calculado: início + duração do tipo de exame (o cliente nunca informa o fim);
     * - todo agendamento nasce AGENDADO (o status inicial não pode ser escolhido de fora).
     * As regras que dependem de outros dados (sala ativa, passado, conflitos) ficam no service.
     */
    public static Agendamento agendar(Paciente paciente, Sala sala, TipoExame tipoExame, LocalDateTime inicio) {
        LocalDateTime inicioEmMinutos = inicio.truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime fim = inicioEmMinutos.plusMinutes(tipoExame.getDuracaoMinutos());
        return new Agendamento(paciente, sala, tipoExame, inicioEmMinutos, fim);
    }

    /**
     * Muda o status respeitando a máquina de estados (ver StatusAgendamento). A regra mora aqui, na entidade,
     * para que nenhum código consiga deixar um agendamento num estado inválido: o service só orquestra.
     *
     * A ordem das verificações importa: um status final é informado como tal ("CANCELADO é um status final"),
     * e não como uma transição inválida genérica. Se alguma verificação falhar, nada é alterado.
     */
    public void alterarStatus(StatusAgendamento novo, String motivo) {
        if (novo == null) {
            // O DTO já exige o status (400); aqui é só proteção contra uso indevido no código.
            throw new IllegalArgumentException("O novo status é obrigatório.");
        }
        if (status.isFinal()) {
            throw new RegraNegocioException("STATUS_FINAL",
                    "Não é possível alterar o status: " + status + " é um status final.");
        }
        if (!status.podeTransicionarPara(novo)) {
            String permitidos = status.transicoesPermitidas().stream()
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));
            throw new RegraNegocioException("TRANSICAO_INVALIDA", "Transição de status inválida: " + status
                    + " -> " + novo + ". A partir de " + status + " são permitidos: " + permitidos + ".");
        }

        boolean temMotivo = motivo != null && !motivo.isBlank();
        if (novo == StatusAgendamento.CANCELADO && !temMotivo) {
            throw new RegraNegocioException("MOTIVO_OBRIGATORIO", "O cancelamento exige um motivo.");
        }
        if (novo != StatusAgendamento.CANCELADO && temMotivo) {
            throw new RegraNegocioException("MOTIVO_NAO_PERMITIDO", "O motivo só pode ser informado ao cancelar.");
        }

        this.status = novo;
        if (novo == StatusAgendamento.CANCELADO) {
            this.motivoCancelamento = motivo.trim();
        }
    }

    public Long getId() {
        return id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public Sala getSala() {
        return sala;
    }

    public TipoExame getTipoExame() {
        return tipoExame;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public LocalDateTime getFim() {
        return fim;
    }

    public StatusAgendamento getStatus() {
        return status;
    }

    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }
}
