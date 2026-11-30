package br.com.agendaexames.exception;

import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.Nullable;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;

import br.com.agendaexames.config.FormatoDatasJsonModule;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;

/**
 * Traduz toda exceção em uma resposta ProblemDetail (RFC 9457) com o mesmo formato:
 * type, title, status, detail, instance + "codigo", "timestamp" e, nas validações, "erros".
 *
 * Estende ResponseEntityExceptionHandler, que já trata as exceções do Spring MVC (corpo ilegível,
 * parâmetro ausente, rota inexistente...). Sobrescrevemos só as que precisam de mensagem em português.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String TIPO_BASE = "https://agenda-exames/erros/";

    /** Constraints do banco que sabemos traduzir. Os nomes vêm da migration V1. */
    private static final Map<String, String> MENSAGENS_POR_CONSTRAINT = Map.of(
            "uk_paciente_cpf", "Já existe paciente com este CPF.",
            "uk_sala_nome", "Já existe sala com este nome.",
            "ex_agendamento_sala_sobreposicao", "A sala já tem um exame nesse horário.",
            "ex_agendamento_paciente_sobreposicao", "O paciente já tem um exame nesse horário.");

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    // ---------------------------------------------------------------------------------------------
    // Exceções da aplicação
    // ---------------------------------------------------------------------------------------------

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<Object> handleNegocio(NegocioException ex, WebRequest request) {
        // NegocioException é sealed: o compilador garante que o switch cobre todas as filhas.
        HttpStatus status = switch (ex) {
            case RecursoNaoEncontradoException e -> HttpStatus.NOT_FOUND;
            case ConflitoException e -> HttpStatus.CONFLICT;
            case RegraNegocioException e -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return responder(ex, status, ex.getCodigo(), ex.getMessage(), new HttpHeaders(), request);
    }

    /**
     * Rede de segurança para concorrência: o service valida antes e dá a mensagem detalhada, mas se
     * duas requisições passarem juntas pela validação, quem barra é a constraint do banco.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleIntegridade(DataIntegrityViolationException ex, WebRequest request) {
        String origem = nomeOuMensagemDaConstraint(ex);
        String mensagem = MENSAGENS_POR_CONSTRAINT.entrySet().stream()
                .filter(entrada -> origem.contains(entrada.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("A operação conflita com dados existentes.");
        return responder(ex, HttpStatus.CONFLICT, "CONFLITO", mensagem, new HttpHeaders(), request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex, WebRequest request) {
        Stream<ErroCampo> erros = ex.getConstraintViolations().stream()
                .map(v -> new ErroCampo(ultimoNo(v), v.getMessage()));
        return responderComErros(ex, "PARAMETRO_INVALIDO", "Um ou mais parâmetros são inválidos.",
                erros, new HttpHeaders(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleInesperado(Exception ex, WebRequest request) {
        // Nada da exceção vai para a resposta: detalhes internos ficam só no log (ver registrarLog).
        return responder(ex, HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO",
                "Erro inesperado. Tente novamente mais tarde.", new HttpHeaders(), request);
    }

    // ---------------------------------------------------------------------------------------------
    // Exceções do Spring MVC (sobrescritas de ResponseEntityExceptionHandler)
    // ---------------------------------------------------------------------------------------------

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Stream<ErroCampo> erros = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> new ErroCampo(erro.getField(), erro.getDefaultMessage()));
        return responderComErros(ex, "VALIDACAO", "Um ou mais campos são inválidos.", erros, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Stream<ErroCampo> erros = ex.getParameterValidationResults().stream().flatMap(resultado -> {
            // Erros de um objeto validado (ex.: @Valid num body) vêm por campo do objeto.
            if (resultado instanceof ParameterErrors errosDoObjeto) {
                return errosDoObjeto.getFieldErrors().stream()
                        .map(erro -> new ErroCampo(erro.getField(), erro.getDefaultMessage()));
            }
            // Erros de um parâmetro simples (ex.: @Max(100) no size) vêm com o nome do parâmetro.
            String parametro = resultado.getMethodParameter().getParameterName();
            return resultado.getResolvableErrors().stream()
                    .map(MessageSourceResolvable::getDefaultMessage)
                    .map(mensagem -> new ErroCampo(parametro, mensagem));
        });
        return responderComErros(ex, "PARAMETRO_INVALIDO", "Um ou mais parâmetros são inválidos.",
                erros, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String mensagem = "Corpo da requisição ausente ou malformado.";
        if (ex.getCause() instanceof InvalidFormatException formato) {
            String campo = formato.getPath().stream()
                    .map(JsonMappingException.Reference::getFieldName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
            mensagem = "Valor '" + formato.getValue() + "' inválido para " + campo + "."
                    + complementoDoTipo(formato.getTargetType());
        }
        return responder(ex, HttpStatus.BAD_REQUEST, "CORPO_INVALIDO", mensagem, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return responder(ex, HttpStatus.BAD_REQUEST, "PARAMETRO_OBRIGATORIO",
                "O parâmetro '" + ex.getParameterName() + "' é obrigatório.", headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String parametro = ex instanceof MethodArgumentTypeMismatchException argumento
                ? argumento.getName()
                : ex.getPropertyName();
        String mensagem = "Valor '" + ex.getValue() + "' inválido para o parâmetro '" + parametro + "'."
                + complementoDoTipo(ex.getRequiredType());
        return responder(ex, HttpStatus.BAD_REQUEST, "PARAMETRO_INVALIDO", mensagem, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return responder(ex, HttpStatus.NOT_FOUND, "ROTA_NAO_ENCONTRADA",
                "A rota " + ex.getHttpMethod() + " " + caminho(request) + " não existe.", headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Set<HttpMethod> suportados = ex.getSupportedHttpMethods();
        String aceitos = suportados == null ? "" : suportados.stream()
                .map(HttpMethod::name)
                .sorted()
                .collect(Collectors.joining(", "));
        // Os headers recebidos já trazem "Allow" com os métodos aceitos, como o HTTP pede para o 405.
        return responder(ex, HttpStatus.METHOD_NOT_ALLOWED, "METODO_NAO_PERMITIDO",
                "O método " + ex.getMethod() + " não é suportado nesta rota. Métodos aceitos: " + aceitos + ".",
                headers, request);
    }

    /**
     * Ponto final de TODAS as respostas de erro (as nossas e as que o ResponseEntityExceptionHandler trata
     * sem sobrescrita, como 415). Completa o ProblemDetail que ainda não tem nosso formato e registra o log.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, @Nullable Object body,
            HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ProblemDetail problema;
        if (body instanceof ProblemDetail corpo) {
            problema = corpo;
        } else if (ex instanceof ErrorResponse erroDoSpring) {
            problema = erroDoSpring.getBody();
        } else {
            problema = ProblemDetail.forStatus(statusCode);
        }
        if (problema.getProperties() == null || !problema.getProperties().containsKey("codigo")) {
            String codigoPadrao = statusCode.is5xxServerError() ? "ERRO_INTERNO" : "REQUISICAO_INVALIDA";
            preencher(problema, statusCode, codigoPadrao, request);
        }
        registrarLog(ex, statusCode, problema, request);
        return super.handleExceptionInternal(ex, problema, headers, statusCode, request);
    }

    // ---------------------------------------------------------------------------------------------
    // Montagem da resposta
    // ---------------------------------------------------------------------------------------------

    private ResponseEntity<Object> responder(Exception ex, HttpStatusCode status, String codigo, String detalhe,
            HttpHeaders headers, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        preencher(problema, status, codigo, request);
        return handleExceptionInternal(ex, problema, headers, status, request);
    }

    private ResponseEntity<Object> responderComErros(Exception ex, String codigo, String detalhe,
            Stream<ErroCampo> erros, HttpHeaders headers, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalhe);
        preencher(problema, HttpStatus.BAD_REQUEST, codigo, request);
        problema.setProperty("erros", agruparPorCampo(erros));
        return handleExceptionInternal(ex, problema, headers, HttpStatus.BAD_REQUEST, request);
    }

    private void preencher(ProblemDetail problema, HttpStatusCode status, String codigo, WebRequest request) {
        problema.setType(URI.create(TIPO_BASE + codigo.toLowerCase()));
        problema.setTitle(titulo(status));
        problema.setInstance(URI.create(caminho(request)));
        problema.setProperty("codigo", codigo);
        problema.setProperty("timestamp", OffsetDateTime.now(clock));
    }

    private static String titulo(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Requisição inválida";
            case 404 -> "Recurso não encontrado";
            case 405 -> "Método não permitido";
            case 409 -> "Conflito com dados existentes";
            case 422 -> "Regra de negócio violada";
            case 500 -> "Erro interno";
            default -> {
                HttpStatus conhecido = HttpStatus.resolve(status.value());
                yield conhecido != null ? conhecido.getReasonPhrase() : "Erro";
            }
        };
    }

    /** Um item por campo, em ordem alfabética; se o campo tiver mais de um erro, as mensagens são unidas. */
    private static List<ErroCampo> agruparPorCampo(Stream<ErroCampo> erros) {
        Map<String, Set<String>> mensagensPorCampo = new TreeMap<>();
        erros.forEach(erro -> mensagensPorCampo
                .computeIfAbsent(erro.campo(), campo -> new TreeSet<>())
                .add(erro.mensagem()));
        return mensagensPorCampo.entrySet().stream()
                .map(entrada -> new ErroCampo(entrada.getKey(), String.join(" ", entrada.getValue())))
                .toList();
    }

    /** Para enums, lista os valores aceitos; para datas, diz o formato esperado. */
    private static String complementoDoTipo(@Nullable Class<?> tipo) {
        if (tipo == null) {
            return "";
        }
        if (tipo.isEnum()) {
            String aceitos = Stream.of(tipo.getEnumConstants())
                    .map(String::valueOf)
                    .collect(Collectors.joining(", "));
            return " Valores aceitos: " + aceitos + ".";
        }
        if (tipo == LocalDate.class) {
            return " Formato esperado: " + FormatoDatasJsonModule.FORMATO_DATA + ".";
        }
        if (tipo == LocalDateTime.class) {
            return " Formato esperado: " + FormatoDatasJsonModule.FORMATO_DATA_HORA + ".";
        }
        return "";
    }

    /**
     * O Hibernate informa o nome da constraint para UNIQUE, FK, NOT NULL e CHECK, mas não para EXCLUDE
     * (SQLState 23P01). Nesse caso usamos a mensagem do PostgreSQL, que traz o nome entre aspas.
     */
    private static String nomeOuMensagemDaConstraint(DataIntegrityViolationException ex) {
        for (Throwable causa = ex.getCause(); causa != null; causa = causa.getCause()) {
            if (causa instanceof org.hibernate.exception.ConstraintViolationException violacao
                    && violacao.getConstraintName() != null) {
                return violacao.getConstraintName().toLowerCase();
            }
        }
        String mensagem = ex.getMostSpecificCause().getMessage();
        return mensagem == null ? "" : mensagem.toLowerCase();
    }

    /** "listar.size" -> "size": o nome do método não interessa para quem consome a API. */
    private static String ultimoNo(ConstraintViolation<?> violacao) {
        String campo = null;
        for (Path.Node no : violacao.getPropertyPath()) {
            campo = no.getName();
        }
        return campo;
    }

    private static String caminho(WebRequest request) {
        if (request instanceof ServletWebRequest servlet) {
            return servlet.getRequest().getRequestURI();
        }
        return "";
    }

    /** 4xx é erro de quem chamou: WARN de uma linha, sem stack trace. 5xx é nosso: ERROR com stack trace. */
    private static void registrarLog(Exception ex, HttpStatusCode status, ProblemDetail problema, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Erro inesperado em {}", caminho(request), ex);
        } else {
            log.warn("{} {} em {}: {}", status.value(), problema.getProperties().get("codigo"),
                    caminho(request), problema.getDetail());
        }
    }
}
