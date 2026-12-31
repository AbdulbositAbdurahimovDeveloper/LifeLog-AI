package org.platform.life_log.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Bearer access tokenni tekshiradi va odamni har so'rovda bazadan yuklaydi (rol/blok o'zgarsa darhol ta'sir qiladi).
 * Component emas: faqat ApiSecurityConfig zanjiriga qo'shiladi. Xato bo'lsa request atributiga yoziladi,
 * javobni entry point beradi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:30
 */
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    public static final String ERROR_ATTRIBUTE = "API_AUTH_ERROR";
    // login seansi (UUID): controller @RequestAttribute bilan oladi
    public static final String SESSION_ATTRIBUTE = "API_SESSION_ID";
    private static final String BEARER = "Bearer ";

    private final JwtService jwtService;
    private final AppUserRepository userRepository;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER)) {
            try {
                JwtService.Access access = jwtService.parse(header.substring(BEARER.length()).trim());
                authenticate(access.userId());
                request.setAttribute(SESSION_ATTRIBUTE, access.sessionId());
            } catch (ErrorMessageException e) {
                request.setAttribute(ERROR_ATTRIBUTE, e);
            }
        }
        chain.doFilter(request, response);
    }

    private void authenticate(long userId) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ErrorMessageException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED));
        if (user.getRole() == Role.BLOCKED) {
            throw new ErrorMessageException("ACCOUNT_BLOCKED", HttpStatus.FORBIDDEN);
        }
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))));
    }
}
