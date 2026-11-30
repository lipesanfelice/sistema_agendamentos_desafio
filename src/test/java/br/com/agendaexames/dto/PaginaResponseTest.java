package br.com.agendaexames.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PaginaResponseTest {

    @Test
    void converteOPageAplicandoOMapperECopiandoOsDadosDePaginacao() {
        // Segunda página (índice 1), de tamanho 2, de um total de 5 elementos.
        var page = new PageImpl<>(List.of("c", "d"), PageRequest.of(1, 2), 5);

        PaginaResponse<String> pagina = PaginaResponse.de(page, String::toUpperCase);

        assertThat(pagina.conteudo()).containsExactly("C", "D");
        assertThat(pagina.pagina()).isEqualTo(1);
        assertThat(pagina.tamanho()).isEqualTo(2);
        assertThat(pagina.totalElementos()).isEqualTo(5);
        assertThat(pagina.totalPaginas()).isEqualTo(3);
    }

    @Test
    void paginaVaziaTemZeroElementos() {
        var page = new PageImpl<String>(List.of(), PageRequest.of(0, 20), 0);

        PaginaResponse<String> pagina = PaginaResponse.de(page, String::toUpperCase);

        assertThat(pagina.conteudo()).isEmpty();
        assertThat(pagina.pagina()).isZero();
        assertThat(pagina.tamanho()).isEqualTo(20);
        assertThat(pagina.totalElementos()).isZero();
        assertThat(pagina.totalPaginas()).isZero();
    }
}
