package com.sirius.DevMate.config.security.handler;

import com.sirius.DevMate.config.security.jwt.service.JwtTokenService;
import com.sirius.DevMate.config.security.jwt.service.OAuthLoginExchange;
import com.sirius.DevMate.domain.common.sys.OAuth2Provider;
import com.sirius.DevMate.repository.user.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private final UserRepository users;
    private final JwtTokenService tokens;
    private final OAuthLoginExchange exchange;

    @Value("${app.frontend.success-redirect:http://localhost:5173/}")
    private String frontendRedirect;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        var oauth = (OAuth2AuthenticationToken) authentication;
        String registration = oauth.getAuthorizedClientRegistrationId();
        var provider = OAuth2Provider.valueOf(registration.toUpperCase(Locale.ROOT));
        Object providerId = oauth.getPrincipal().getAttribute("google".equals(registration) ? "sub" : "id");
        if (providerId == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        var user = users.findByProviderAndProviderId(provider, providerId.toString()).orElse(null);
        if (user == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String code = exchange.issue(tokens.issueAccessToken(user.getUserId(), user.getRole()));
        String target = UriComponentsBuilder.fromUriString(frontendRedirect)
                .fragment("login_code=" + code).build().toUriString();
        response.setHeader("Cache-Control", "no-store");
        clearAuthenticationAttributes(request);
        getRedirectStrategy().sendRedirect(request, response, target);
    }
}
