package br.edu.ipog.tarefas.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Estratégia de versionamento: VERSÃO NA URL (/api/v1, /api/v2).
 *
 * <ul>
 *   <li>Toda resposta de /api/** leva o cabeçalho {@code API-Version} com a versão atendida.</li>
 *   <li>O caminho antigo sem versão (/api/tarefas, das unidades 1 e 2) continua funcionando
 *       como v1, mas responde com {@code Deprecation: true} e {@code Link} para o sucessor,
 *       avisando o cliente que deve migrar — sem quebrar quem ainda usa.</li>
 * </ul>
 */
@Configuration
public class VersionamentoConfig implements WebMvcConfigurer {

    public static final String CABECALHO_VERSAO = "API-Version";

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
                String uri = req.getRequestURI();
                if (uri.startsWith("/api/v2/")) {
                    res.setHeader(CABECALHO_VERSAO, "2");
                } else if (uri.startsWith("/api/v1/")) {
                    res.setHeader(CABECALHO_VERSAO, "1");
                } else if (uri.equals("/api/tarefas") || uri.startsWith("/api/tarefas/")) {
                    res.setHeader(CABECALHO_VERSAO, "1");
                    res.setHeader("Deprecation", "true");
                    res.setHeader("Link", "<" + uri.replaceFirst("^/api/", "/api/v1/") + ">; rel=\"successor-version\"");
                }
                return true;
            }
        }).addPathPatterns("/api/**");
    }
}
