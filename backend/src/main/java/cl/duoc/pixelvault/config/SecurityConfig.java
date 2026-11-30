package cl.duoc.pixelvault.config;

import cl.duoc.pixelvault.repository.UsuarioRepository;
import cl.duoc.pixelvault.security.JwtAuthFilter;
import cl.duoc.pixelvault.security.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Quién puede llamar a cada endpoint. Es la misma tabla de permisos del front (src/data/permisos.js):
 * Administrador = todo · Operador = órdenes y productos · Editor = blog · Repartidor = sus entregas · Cliente = sus compras.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMIN = "Administrador";
    private static final String OPERADOR = "Operador";
    private static final String EDITOR = "Editor";
    private static final String REPARTIDOR = "Repartidor";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService, UsuarioRepository usuarioRepository)
            throws Exception {
        http
                // API sin estado con JWT en el header (no cookies): CSRF no aplica
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        // Swagger (con SWAGGER_ENABLED=false estas rutas responden 404)
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // Públicos: cuenta, catálogo, blog y formulario de contacto
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/productos/**", "/api/categorias/**", "/api/blog/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/contactos").permitAll()

                        // Catálogo y contenido
                        .requestMatchers("/api/productos/**").hasAnyRole(ADMIN, OPERADOR)
                        .requestMatchers("/api/categorias/**").hasRole(ADMIN)
                        .requestMatchers("/api/blog/**").hasAnyRole(ADMIN, EDITOR)
                        .requestMatchers("/api/contactos/**").hasRole(ADMIN)

                        // Historial: cualquier usuario con sesión registra sus acciones; solo el admin lo lee
                        .requestMatchers(HttpMethod.POST, "/api/movimientos").authenticated()
                        .requestMatchers("/api/movimientos/**").hasRole(ADMIN)

                        // Usuarios: cada uno edita su perfil (UsuarioController revisa que sea el suyo)
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/**").hasAnyRole(ADMIN, OPERADOR)
                        .requestMatchers(HttpMethod.PUT, "/api/usuarios/**").authenticated()
                        .requestMatchers("/api/usuarios/**").hasRole(ADMIN)

                        // Órdenes: comprar y ver las propias requiere sesión; avanzar el estado, solo el staff
                        .requestMatchers(HttpMethod.PUT, "/api/ordenes/**").hasAnyRole(ADMIN, OPERADOR, REPARTIDOR)
                        .requestMatchers(HttpMethod.DELETE, "/api/ordenes/**").hasRole(ADMIN)

                        // Todo lo demás requiere iniciar sesión (ej: /api/auth/me, POST /api/ordenes)
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> escribirJson(res, 401, "No autenticado"))
                        .accessDeniedHandler((req, res, ex) -> escribirJson(res, 403, "No tienes permisos")))
                .addFilterBefore(new JwtAuthFilter(jwtService, usuarioRepository),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** CORS con lista blanca: solo el front configurado puede llamar a la API desde el navegador. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String origenes) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origenes.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    private static void escribirJson(HttpServletResponse res, int status, String mensaje) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"status\":" + status + ",\"message\":\"" + mensaje + "\"}");
    }
}
