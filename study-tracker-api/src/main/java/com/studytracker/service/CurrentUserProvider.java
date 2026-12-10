package com.studytracker.service;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Fornece o usuario autenticado da requisicao atual: o id vem do "subject" do JWT validado pelo
 * Spring Security. Todos os servicos usam esta classe, entao cada usuario so enxerga seus proprios dados.
 */
@Component
public class CurrentUserProvider {

    public Long getUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            try {
                return Long.valueOf(jwtAuthentication.getToken().getSubject());
            } catch (NumberFormatException e) {
                throw new AuthenticationCredentialsNotFoundException("Token inválido");
            }
        }
        throw new AuthenticationCredentialsNotFoundException("Usuário não autenticado");
    }
}
