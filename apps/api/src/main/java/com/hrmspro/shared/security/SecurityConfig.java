package com.hrmspro.shared.security;

import com.hrmspro.shared.config.CorsProperties;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService userDetailsService;
    private final CorsProperties corsProperties;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
        JwtAuthenticationFilter jwtAuthenticationFilter,
        CustomUserDetailsService userDetailsService,
        CorsProperties corsProperties,
        RestAuthenticationEntryPoint authenticationEntryPoint,
        RestAccessDeniedHandler accessDeniedHandler
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.userDetailsService = userDetailsService;
        this.corsProperties = corsProperties;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password", "/api/v1/auth/logout").permitAll()
                .requestMatchers("/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/departments").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/departments/*").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/departments/*/head").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/departments/*").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/employees").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/employees").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/v1/employees/me/profile").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/v1/employees/*").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/employees/*/status").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/employees/*").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/attendance").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers(HttpMethod.GET, "/api/v1/attendance/reports").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/v1/attendance/policy").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/attendance/*").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/leaves").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers(HttpMethod.GET, "/api/v1/leaves/pending").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/v1/leaves/*/approve").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/v1/leaves/*/reject").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/v1/leave-types").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/leave-types/*").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/leave-balances").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/leave-balances/*").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/dashboard/department-distribution").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/dashboard/employee-growth").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers("/api/v1/payroll/my/**").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/v1/payroll/policy").hasRole("SUPER_ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/payroll/runs/*/approve", "/api/v1/payroll/runs/*/finalize", "/api/v1/payroll/runs/*/publish-payslips").hasRole("SUPER_ADMIN")
                .requestMatchers("/api/v1/payroll/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers("/api/v1/recruitment/interviews/my").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/recruitment/interviews/*").authenticated()
                .requestMatchers("/api/v1/recruitment/interviews/*/feedback").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/recruitment/candidates/*/resume").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers("/api/v1/recruitment/candidates/**", "/api/v1/recruitment/summary", "/api/v1/recruitment/reports/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers("/api/v1/recruitment/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER")
                .requestMatchers(HttpMethod.GET, "/api/v1/document-categories/**").authenticated()
                .requestMatchers("/api/v1/document-categories/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/document-requests/my").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/document-requests/*").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/v1/document-requests/*/submit").authenticated()
                .requestMatchers("/api/v1/document-requests/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/documents/my", "/api/v1/documents/company", "/api/v1/documents/summary", "/api/v1/documents/employee/*").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/v1/documents/my/upload").authenticated()
                .requestMatchers("/api/v1/documents/reports/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/documents", "/api/v1/documents/company", "/api/v1/documents/*/verify", "/api/v1/documents/*/reject", "/api/v1/documents/*/archive", "/api/v1/documents/*/restore", "/api/v1/documents/*/publish").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/documents/*").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/documents/*/acknowledgments", "/api/v1/documents/*/audit").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/documents").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/documents/*", "/api/v1/documents/*/download", "/api/v1/documents/*/versions", "/api/v1/documents/*/versions/*/download").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/v1/documents/*/versions", "/api/v1/documents/*/acknowledge").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/helpdesk/categories").authenticated()
                .requestMatchers("/api/v1/helpdesk/categories/**", "/api/v1/helpdesk/groups/**", "/api/v1/helpdesk/sla-policies/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers("/api/v1/helpdesk/escalations/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers("/api/v1/helpdesk/**").authenticated()
                .requestMatchers("/api/v1/reports/**").authenticated()
                .requestMatchers("/api/v1/settings/preferences/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/settings", "/api/v1/settings/company", "/api/v1/settings/holidays").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/v1/settings/company", "/api/v1/settings/general").hasRole("SUPER_ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/settings/users/*/role").hasRole("SUPER_ADMIN")
                .requestMatchers("/api/v1/settings/**").hasAnyRole("SUPER_ADMIN", "HR_ADMIN")
                .requestMatchers("/api/v1/team/**").hasAnyRole("SENIOR_MANAGER", "HR_ADMIN", "SUPER_ADMIN")
                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(corsProperties.getAllowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
