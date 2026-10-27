package br.edu.mackenzie.auditoriointeligente.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Libera chamadas do front-end para a API quando eles rodam em origens diferentes
 * (ex.: front local em http://localhost:5173, ou hospedado em outro domínio).
 *
 * Sem isso, o navegador bloqueia as requisições por segurança (CORS), mesmo que a
 * API esteja funcionando normalmente — o erro aparece só no console do navegador,
 * nunca chega a virar um erro do lado do backend.
 *
 * Se o front-end acabar sendo servido pelo próprio Spring Boot (pasta
 * src/main/resources/static), isso nem é necessário, já que aí front e API dividem
 * a mesma origem. Mantido mesmo assim para não travar caso o time termine o Figma
 * e hospede o front separadamente.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
