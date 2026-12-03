package br.com.agendaexames.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.webmvc.ui.SwaggerIndexPageTransformer;
import org.springdoc.webmvc.ui.SwaggerIndexTransformer;
import org.springdoc.webmvc.ui.SwaggerWelcomeCommon;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.ResourceTransformerChain;
import org.springframework.web.servlet.resource.TransformedResource;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Tema visual do Swagger UI: cabeçalho próprio e modo claro/escuro.
 *
 * O Swagger UI não tem modo escuro. Por isso, ao servir a página do Swagger UI (index.html), acrescentamos
 * um CSS e um JS nossos (em src/main/resources/static/swagger-tema). O resto do comportamento do springdoc
 * (configuração, URL da documentação) continua com a classe original, que estendemos.
 */
@Configuration
public class SwaggerTemaConfig {

    private static final String TEMA = """
            <link rel="stylesheet" href="../swagger-tema/tema.css">
            <script src="../swagger-tema/tema.js"></script>
            </head>""";

    @Bean
    public SwaggerIndexTransformer swaggerIndexTransformer(SwaggerUiConfigProperties configuracao,
            SwaggerUiOAuthProperties oauth, SwaggerWelcomeCommon boasVindas, ObjectMapperProvider objectMapper) {
        return new SwaggerIndexPageTransformer(configuracao, oauth, boasVindas, objectMapper) {

            @Override
            public Resource transform(HttpServletRequest request, Resource resource, ResourceTransformerChain cadeia)
                    throws IOException {
                Resource transformado = super.transform(request, resource, cadeia);
                if (!"index.html".equals(resource.getFilename())) {
                    return transformado;
                }
                String html = new String(transformado.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                return new TransformedResource(transformado,
                        html.replace("</head>", TEMA).getBytes(StandardCharsets.UTF_8));
            }
        };
    }
}
