package br.com.agendaexames.controller;

/**
 * Exemplos de resposta de erro usados na documentação OpenAPI (interfaces *Api): o corpo real que a API
 * devolve em cada caso, para o Swagger mostrar em cada código (400, 404, 409, 422) um exemplo do próprio código.
 * O OpenApiIT confere que cada exemplo tem o status da resposta em que aparece.
 */
final class ExemplosDeErro {

    private ExemplosDeErro() {
    }

    static final String PACIENTE_VALIDACAO = """
            {
              "type": "https://agenda-exames/erros/validacao",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "Um ou mais campos são inválidos.",
              "instance": "/pacientes",
              "codigo": "VALIDACAO",
              "timestamp": "2026-12-01T10:00:00-03:00",
              "erros": [
                {
                  "campo": "cpf",
                  "mensagem": "CPF inválido."
                }
              ]
            }""";

    static final String PACIENTE_CPF_DUPLICADO = """
            {
              "type": "https://agenda-exames/erros/cpf_duplicado",
              "title": "Conflito com dados existentes",
              "status": 409,
              "detail": "Já existe paciente com este CPF.",
              "instance": "/pacientes",
              "codigo": "CPF_DUPLICADO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String PACIENTE_ID_INVALIDO = """
            {
              "type": "https://agenda-exames/erros/parametro_invalido",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "Valor 'abc' inválido para o parâmetro 'id'.",
              "instance": "/pacientes/abc",
              "codigo": "PARAMETRO_INVALIDO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String PACIENTE_NAO_ENCONTRADO = """
            {
              "type": "https://agenda-exames/erros/paciente_nao_encontrado",
              "title": "Recurso não encontrado",
              "status": 404,
              "detail": "Paciente 99 não encontrado.",
              "instance": "/pacientes/99",
              "codigo": "PACIENTE_NAO_ENCONTRADO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String SALA_VALIDACAO = """
            {
              "type": "https://agenda-exames/erros/validacao",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "Um ou mais campos são inválidos.",
              "instance": "/salas",
              "codigo": "VALIDACAO",
              "timestamp": "2026-12-01T10:00:00-03:00",
              "erros": [
                {
                  "campo": "nome",
                  "mensagem": "O nome é obrigatório."
                }
              ]
            }""";

    static final String SALA_DUPLICADA = """
            {
              "type": "https://agenda-exames/erros/sala_duplicada",
              "title": "Conflito com dados existentes",
              "status": 409,
              "detail": "Já existe sala com o nome 'Sala RX 1'.",
              "instance": "/salas",
              "codigo": "SALA_DUPLICADA",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String TIPO_EXAME_VALIDACAO = """
            {
              "type": "https://agenda-exames/erros/validacao",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "Um ou mais campos são inválidos.",
              "instance": "/tipos-exame",
              "codigo": "VALIDACAO",
              "timestamp": "2026-12-01T10:00:00-03:00",
              "erros": [
                {
                  "campo": "duracaoMinutos",
                  "mensagem": "A duração deve ser maior que zero."
                }
              ]
            }""";

    static final String AGENDAMENTO_VALIDACAO = """
            {
              "type": "https://agenda-exames/erros/validacao",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "Um ou mais campos são inválidos.",
              "instance": "/agendamentos",
              "codigo": "VALIDACAO",
              "timestamp": "2026-12-01T10:00:00-03:00",
              "erros": [
                {
                  "campo": "pacienteId",
                  "mensagem": "O paciente é obrigatório."
                }
              ]
            }""";

    static final String AGENDAMENTO_INICIO_INVALIDO = """
            {
              "type": "https://agenda-exames/erros/corpo_invalido",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "Valor '10/12/2027 08:30' inválido para inicio. Formato esperado: yyyy-MM-dd'T'HH:mm:ss.",
              "instance": "/agendamentos",
              "codigo": "CORPO_INVALIDO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDAMENTO_PACIENTE_NAO_ENCONTRADO = """
            {
              "type": "https://agenda-exames/erros/paciente_nao_encontrado",
              "title": "Recurso não encontrado",
              "status": 404,
              "detail": "Paciente 99 não encontrado.",
              "instance": "/agendamentos",
              "codigo": "PACIENTE_NAO_ENCONTRADO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDAMENTO_SALA_NAO_ENCONTRADA = """
            {
              "type": "https://agenda-exames/erros/sala_nao_encontrada",
              "title": "Recurso não encontrado",
              "status": 404,
              "detail": "Sala 9 não encontrada.",
              "instance": "/agendamentos",
              "codigo": "SALA_NAO_ENCONTRADA",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDAMENTO_TIPO_EXAME_NAO_ENCONTRADO = """
            {
              "type": "https://agenda-exames/erros/tipo_exame_nao_encontrado",
              "title": "Recurso não encontrado",
              "status": 404,
              "detail": "Tipo de exame 9 não encontrado.",
              "instance": "/agendamentos",
              "codigo": "TIPO_EXAME_NAO_ENCONTRADO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDAMENTO_CONFLITO_SALA = """
            {
              "type": "https://agenda-exames/erros/conflito_sala",
              "title": "Conflito com dados existentes",
              "status": 409,
              "detail": "A Sala RX 1 já tem um exame entre 08:00 e 08:15.",
              "instance": "/agendamentos",
              "codigo": "CONFLITO_SALA",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDAMENTO_CONFLITO_PACIENTE = """
            {
              "type": "https://agenda-exames/erros/conflito_paciente",
              "title": "Conflito com dados existentes",
              "status": 409,
              "detail": "O paciente Carla Mendes Souza já tem um exame entre 09:00 e 09:30 na Sala US 1.",
              "instance": "/agendamentos",
              "codigo": "CONFLITO_PACIENTE",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDAMENTO_CONFLITO_SIMULTANEO = """
            {
              "type": "https://agenda-exames/erros/conflito",
              "title": "Conflito com dados existentes",
              "status": 409,
              "detail": "A sala já tem um exame nesse horário.",
              "instance": "/agendamentos",
              "codigo": "CONFLITO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDAMENTO_SALA_INATIVA = """
            {
              "type": "https://agenda-exames/erros/sala_inativa",
              "title": "Regra de negócio violada",
              "status": 422,
              "detail": "A Sala RX 2 está inativa.",
              "instance": "/agendamentos",
              "codigo": "SALA_INATIVA",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDAMENTO_NO_PASSADO = """
            {
              "type": "https://agenda-exames/erros/agendamento_no_passado",
              "title": "Regra de negócio violada",
              "status": 422,
              "detail": "Não é permitido agendar no passado.",
              "instance": "/agendamentos",
              "codigo": "AGENDAMENTO_NO_PASSADO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String STATUS_INEXISTENTE = """
            {
              "type": "https://agenda-exames/erros/corpo_invalido",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "Valor 'XPTO' inválido para status. Valores aceitos: AGENDADO, CONFIRMADO, REALIZADO, CANCELADO.",
              "instance": "/agendamentos/1/status",
              "codigo": "CORPO_INVALIDO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String STATUS_AGENDAMENTO_NAO_ENCONTRADO = """
            {
              "type": "https://agenda-exames/erros/agendamento_nao_encontrado",
              "title": "Recurso não encontrado",
              "status": 404,
              "detail": "Agendamento 99 não encontrado.",
              "instance": "/agendamentos/99/status",
              "codigo": "AGENDAMENTO_NAO_ENCONTRADO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String STATUS_FINAL = """
            {
              "type": "https://agenda-exames/erros/status_final",
              "title": "Regra de negócio violada",
              "status": 422,
              "detail": "Não é possível alterar o status: CANCELADO é um status final.",
              "instance": "/agendamentos/4/status",
              "codigo": "STATUS_FINAL",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String STATUS_TRANSICAO_INVALIDA = """
            {
              "type": "https://agenda-exames/erros/transicao_invalida",
              "title": "Regra de negócio violada",
              "status": 422,
              "detail": "Transição de status inválida: AGENDADO -> REALIZADO. A partir de AGENDADO são permitidos: CONFIRMADO, CANCELADO.",
              "instance": "/agendamentos/1/status",
              "codigo": "TRANSICAO_INVALIDA",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String STATUS_MOTIVO_OBRIGATORIO = """
            {
              "type": "https://agenda-exames/erros/motivo_obrigatorio",
              "title": "Regra de negócio violada",
              "status": 422,
              "detail": "O cancelamento exige um motivo.",
              "instance": "/agendamentos/3/status",
              "codigo": "MOTIVO_OBRIGATORIO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String STATUS_MOTIVO_NAO_PERMITIDO = """
            {
              "type": "https://agenda-exames/erros/motivo_nao_permitido",
              "title": "Regra de negócio violada",
              "status": 422,
              "detail": "O motivo só pode ser informado ao cancelar.",
              "instance": "/agendamentos/1/status",
              "codigo": "MOTIVO_NAO_PERMITIDO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDA_DATA_AUSENTE = """
            {
              "type": "https://agenda-exames/erros/parametro_obrigatorio",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "O parâmetro 'data' é obrigatório.",
              "instance": "/agendamentos",
              "codigo": "PARAMETRO_OBRIGATORIO",
              "timestamp": "2026-12-01T10:00:00-03:00"
            }""";

    static final String AGENDA_PAGINACAO_INVALIDA = """
            {
              "type": "https://agenda-exames/erros/parametro_invalido",
              "title": "Requisição inválida",
              "status": 400,
              "detail": "Um ou mais parâmetros são inválidos.",
              "instance": "/agendamentos",
              "codigo": "PARAMETRO_INVALIDO",
              "timestamp": "2026-12-01T10:00:00-03:00",
              "erros": [
                {
                  "campo": "size",
                  "mensagem": "O tamanho da página deve ser no máximo 100."
                }
              ]
            }""";
}
