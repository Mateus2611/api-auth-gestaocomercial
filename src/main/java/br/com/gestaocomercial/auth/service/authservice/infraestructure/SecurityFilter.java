package br.com.gestaocomercial.auth.service.authservice.infraestructure;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import br.com.gestaocomercial.auth.service.authservice.model.User;
import br.com.gestaocomercial.auth.service.authservice.repository.IUserRepository;
import br.com.gestaocomercial.auth.service.authservice.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component 
public class SecurityFilter extends OncePerRequestFilter {

    private static final String PREFIX_JWT_TOKEN = "jwt_token=";
    private static final String PREFIX_BEARER = "Bearer ";

    @Autowired 
    private JwtService jwtService;

    @Autowired 
    private IUserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) 
        throws ServletException, IOException {

        var token = this.recoverToken(request);

        if (token != null && !token.isBlank()) {
            try {
                String email = jwtService.validateToken(token);
                if (email != null && !email.isBlank()) {
                    User user = userRepository.findByEmail(email);

                    if (user != null && Boolean.TRUE.equals(user.getIsActive())) {
                        var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    } else {
                        SecurityContextHolder.clearContext();
                    }
                }
            } catch (Exception e) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private String recoverToken(HttpServletRequest request) {
        var authHeader = request.getHeader("Authorization");
        if (authHeader != null) {
            if (authHeader.startsWith(PREFIX_JWT_TOKEN)) {
                return authHeader.substring(PREFIX_JWT_TOKEN.length()).trim();
            }
            if (authHeader.startsWith(PREFIX_BEARER)) {
                return authHeader.substring(PREFIX_BEARER.length()).trim();
            }
        }

        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("jwt_token".equals(cookie.getName())) {
                    return cookie.getValue().trim();
                }
            }
        }

        return null;
    }
}