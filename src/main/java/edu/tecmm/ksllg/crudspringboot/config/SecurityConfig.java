package edu.tecmm.ksllg.crudspringboot.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Configuración de Spring Security.
 *
 * Flujo:
 *  1. POST /api/v0/auth/login valida usuario/contraseña y devuelve un JWT firmado (HS256).
 *  2. El cliente manda "Authorization: Bearer <token>" en cada petición.
 *  3. El resource server de Spring valida firma, emisor y expiración; después
 *     DatabaseJwtAuthenticationConverter carga al usuario y sus roles ACTUALES desde la base
 *     de datos (si fue eliminado o deshabilitado -> 401) y se aplican las reglas por ruta.
 *  El claim "roles" del token es solo informativo para el cliente (p. ej. mostrar menús).
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties({ JwtProperties.class, AdminProperties.class })
public class SecurityConfig {

    public static final String ROLES_CLAIM = "roles";

    private static final String CUSTOMERS = "/api/v0/customers/**";
    private static final String USERS = "/api/v0/users/**";

    /** Rutas públicas: se usan en las reglas de acceso y para ignorar cualquier token que traigan. */
    private static final RequestMatcher PUBLIC_ENDPOINTS = new OrRequestMatcher(
            PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/api/v0/auth/register"),
            PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/api/v0/auth/login"));

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            DatabaseJwtAuthenticationConverter jwtConverter) throws Exception {
        http
                // API REST sin estado: no hay sesión ni cookies, por eso CSRF no aplica.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                // ---------- Reglas de acceso por ruta (se evalúan en orden) ----------
                .authorizeHttpRequests(auth -> auth
                        // Públicas
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers("/error").permitAll()
                        // Cualquier usuario autenticado
                        .requestMatchers(HttpMethod.GET, "/api/v0/auth/me").authenticated()
                        // Customers: lectura para USER y ADMIN; escritura solo ADMIN
                        .requestMatchers(HttpMethod.GET, CUSTOMERS).hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, CUSTOMERS).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, CUSTOMERS).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, CUSTOMERS).hasRole("ADMIN")
                        // Administración de usuarios: solo ADMIN
                        .requestMatchers(USERS).hasRole("ADMIN")
                        // Todo lo demás se rechaza (denegar por defecto)
                        .anyRequest().denyAll())

                // ---------- Validación del JWT ----------
                // jwtConverter vuelve a cargar al usuario y sus roles desde la base de datos.
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(bearerTokenResolver())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint(jsonAuthenticationEntryPoint()))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jsonAuthenticationEntryPoint())
                        .accessDeniedHandler(jsonAccessDeniedHandler()));

        return http.build();
    }

    // ---------- Contraseñas y autenticación ----------

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Lo usa AuthService para validar usuario y contraseña en el login. */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    // ---------- JWT ----------

    @Bean
    public SecretKey jwtSecretKey(JwtProperties properties) {
        return new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, JwtProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // Valida expiración (exp/nbf) y además que el emisor sea el nuestro.
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        return decoder;
    }

    /**
     * Lee el token del encabezado Authorization, excepto en login/registro: ahí se ignora,
     * para que un token viejo o vencido no impida volver a iniciar sesión.
     */
    private static BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();
        return request -> PUBLIC_ENDPOINTS.matches(request) ? null : defaultResolver.resolve(request);
    }

    // ---------- Respuestas JSON para 401 y 403 ----------

    private static AuthenticationEntryPoint jsonAuthenticationEntryPoint() {
        return (request, response, ex) -> {
            response.setHeader("WWW-Authenticate", "Bearer");
            writeProblem(response, HttpStatus.UNAUTHORIZED, "No autenticado",
                    "Se requiere un token válido en el encabezado Authorization: Bearer <token>");
        };
    }

    private static AccessDeniedHandler jsonAccessDeniedHandler() {
        return (request, response, ex) -> writeProblem(response, HttpStatus.FORBIDDEN, "Acceso denegado",
                "Tu rol no tiene permiso para acceder a este recurso");
    }

    private static void writeProblem(HttpServletResponse response, HttpStatus status, String title, String detail)
            throws java.io.IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        // Los textos son constantes (sin comillas), por eso se puede armar el JSON directamente.
        response.getWriter().write("{\"status\":" + status.value()
                + ",\"title\":\"" + title + "\",\"detail\":\"" + detail + "\"}");
    }
}
