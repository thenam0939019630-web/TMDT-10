package com.group4.ecommerceplatform.config;

import com.group4.ecommerceplatform.security.CustomAuthenticationFailureHandler;
import com.group4.ecommerceplatform.security.CustomAuthenticationSuccessHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.DelegatingSecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private CustomAuthenticationSuccessHandler authenticationSuccessHandler;

    @Autowired
    private CustomAuthenticationFailureHandler authenticationFailureHandler;

    @Autowired
    private com.group4.ecommerceplatform.repositories.UserRepository users;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new DelegatingSecurityContextRepository(
                new RequestAttributeSecurityContextRepository(), new HttpSessionSecurityContextRepository());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, com.group4.ecommerceplatform.repositories.UserRepository users) throws Exception {
        http
                .addFilterAfter(new com.group4.ecommerceplatform.security.SessionVersionFilter(users), org.springframework.security.web.context.SecurityContextHolderFilter.class)
                .addFilterBefore(new com.group4.ecommerceplatform.security.StaffGuard(users),
                        org.springframework.security.web.access.intercept.AuthorizationFilter.class)
                .securityContext(context -> context.securityContextRepository(securityContextRepository()))
                .csrf(csrf -> csrf
                        // SockJS POST transports use WebSocketConfig's strict same-origin checks.
                        .ignoringRequestMatchers("/ws-chat/**")
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixation -> fixation.migrateSession())
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/payment/bank-transfer/**").hasRole("USER")
                        .requestMatchers("/staff/**").hasRole("STAFF")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // Tài nguyên tĩnh
                        .requestMatchers(
                                "/client/**",
                                "/admin/assets/**",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/favicon.ico"
                        ).permitAll()
                        // Trang công khai, xác thực, xem sản phẩm, Build PC công khai, thông tin & review công khai
                        .requestMatchers(
                                "/",
                                "/products",
                                "/products/**",
                                "/about",
                                "/contact",
                                "/policies/**",
                                "/reviews/product/**",
                                "/auth/login",
                                "/auth/register",
                                "/auth/verify-email", "/auth/verify-email/resend",
                                "/auth/forgot-password", "/auth/reset-password", "/auth/reset-password/resend",
                                "/api/user/current",
                                "/error",
                                "/error/**"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/pc-builder", "/competitive", "/competitive/combo", "/competitive/upgrade", "/competitive/battle/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/pc-builder/check-compatibility").permitAll()
                        // AI Chatbot công khai cho khách hỏi tư vấn sản phẩm (có CSRF)
                        .requestMatchers(HttpMethod.POST, "/chat").permitAll()
                        // Khu vực quản trị: chỉ ADMIN
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // Khu vực khách hàng / người dùng đã đăng nhập
                        .requestMatchers(
                                "/account/**",
                                "/cart/**",
                                "/orders/**",
                                "/pc-builder/save",
                                "/pc-builder/my-builds",
                                "/pc-builder/my-builds/**",
                                "/pc-builder/delete/**",
                                "/pc-builder/add-to-cart",
                                "/reviews/can-review/**",
                                "/reviews/status/**",
                                "/reviews/submit",
                                "/api/chat/**",
                                "/ws-chat/**",
                                "/auth/logout"
                        ).authenticated()
                        // Mặc định chặn mọi đường dẫn khác chưa khai báo
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/auth/login")
                        .loginProcessingUrl("/auth/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(authenticationSuccessHandler)
                        .failureHandler(authenticationFailureHandler)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessUrl("/auth/login?logout=true")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            if (isApiRequest(request)) {
                                writeJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục");
                            } else {
                                response.sendRedirect("/auth/login");
                            }
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            if (isApiRequest(request)) {
                                writeJsonError(response, HttpServletResponse.SC_FORBIDDEN, "Bạn không có quyền thực hiện thao tác này");
                            } else {
                                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                                request.setAttribute("errorMessage", "Bạn không có quyền truy cập trang này.");
                                request.getRequestDispatcher("/error/403").forward(request, response);
                            }
                        })
                );

        return http.build();
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        String xrw = request.getHeader("X-Requested-With");
        return uri.startsWith("/api/")
                || uri.startsWith("/admin/messages/api/")
                || uri.startsWith("/reviews/")
                || uri.equals("/cart/count")
                || uri.equals("/cart/checkout/save-address")
                || uri.equals("/cart/checkout/apply-coupon")
                || uri.equals("/pc-builder/check-compatibility")
                || uri.equals("/pc-builder/save")
                || uri.equals("/pc-builder/add-to-cart")
                || uri.equals("/chat")
                || (accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE))
                || "XMLHttpRequest".equalsIgnoreCase(xrw);
    }

    private void writeJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"success\":false,\"error\":\"" + message.replace("\"", "\\\"") + "\"}");
    }
}
