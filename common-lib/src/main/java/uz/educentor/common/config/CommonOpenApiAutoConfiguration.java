package uz.educentor.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * OpenAPI document with a JWT "Authorize" button. The relative server URL makes "Try it out" go through
 * whichever host serves the Swagger UI (the gateway).
 */
@AutoConfiguration
@ConditionalOnClass(OpenAPI.class)
public class CommonOpenApiAutoConfiguration {

    public static final String BEARER_SCHEME = "bearerAuth";
    private static final String RELATIVE_SERVER = "/";

    @Bean
    @ConditionalOnMissingBean
    public OpenAPI serviceOpenApi(@Value("${spring.application.name}") String applicationName) {
        return new OpenAPI()
                .info(new Info().title("EDU_Centor " + applicationName).version("v1"))
                .addServersItem(new Server().url(RELATIVE_SERVER))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
