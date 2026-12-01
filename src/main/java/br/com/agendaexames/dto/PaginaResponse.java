package br.com.agendaexames.dto;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Página de resultados com os nomes de campos do enunciado.
 * Usamos este record em vez de devolver o Page do Spring direto: o JSON do Page é detalhe interno do
 * framework (muda entre versões e expõe campos como "pageable" e "sort"), e o contrato da API fica explícito aqui.
 */
@Schema(description = "Uma página de resultados.")
public record PaginaResponse<T>(
        @Schema(description = "Itens desta página.") List<T> conteudo,
        @Schema(description = "Número da página (começa em 0).", example = "0") int pagina,
        @Schema(description = "Tamanho da página pedido.", example = "20") int tamanho,
        @Schema(description = "Total de itens em todas as páginas.", example = "3") long totalElementos,
        @Schema(description = "Total de páginas.", example = "1") int totalPaginas) {

    /** Converte um Page de entidades numa página de DTOs, aplicando o mapper a cada item. */
    public static <E, T> PaginaResponse<T> de(Page<E> page, Function<E, T> mapper) {
        return new PaginaResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
