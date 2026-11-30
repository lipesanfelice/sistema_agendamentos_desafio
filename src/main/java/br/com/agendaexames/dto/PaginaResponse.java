package br.com.agendaexames.dto;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/**
 * Página de resultados com os nomes de campos do enunciado.
 * Usamos este record em vez de devolver o Page do Spring direto: o JSON do Page é detalhe interno do
 * framework (muda entre versões e expõe campos como "pageable" e "sort"), e o contrato da API fica explícito aqui.
 */
public record PaginaResponse<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas) {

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
