package org.platform.life_log.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Plan;
import org.platform.life_log.enums.Role;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.mapper.AuthMapper;
import org.platform.life_log.payload.api.AuthDTO;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.auth.GoogleIdTokenVerifier;
import org.platform.life_log.service.auth.GoogleIdTokenVerifier.GoogleIdentity;
import org.platform.life_log.service.auth.RateLimiter;
import org.platform.life_log.service.contract.JwtService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionOperations;

class AuthServiceGoogleTest {

    private static final GoogleIdentity G = new GoogleIdentity("sub-1", "ali@gmail.com", "Ali", "https://pic");

    private AppUserRepository users;
    private GoogleIdTokenVerifier google;
    private AuthServiceImpl service;
    private RefreshTokenService refresh;

    @BeforeEach
    void setUp() {
        users = mock(AppUserRepository.class);
        google = mock(GoogleIdTokenVerifier.class);
        PlanService plans = mock(PlanService.class);
        when(plans.free()).thenReturn(new Plan());
        JwtService jwt = mock(JwtService.class);
        when(jwt.accessToken(any(), any())).thenReturn("access");
        refresh = mock(RefreshTokenService.class);
        when(refresh.issue(any(), any())).thenReturn("refresh");
        AuthMapper mapper = mock(AuthMapper.class);
        when(mapper.toDTO(any(), any(), org.mockito.ArgumentMatchers.anyLong()))
                .thenAnswer(i -> new AuthDTO.TokenDTO(i.getArgument(0), i.getArgument(1), i.getArgument(2)));
        when(users.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(users.findByGoogleId(any())).thenReturn(Optional.empty());
        when(users.findByEmail(any())).thenReturn(Optional.empty());
        service = new AuthServiceImpl(users, null, jwt, refresh, null, null, google, null, plans, null,
                null, mock(RateLimiter.class), mapper, null, new AppProp(), Clock.systemUTC(),
                TransactionOperations.withoutTransaction(), null, null, null);
    }

    @Test
    void newUserIsCreated() {
        when(google.verify("t")).thenReturn(G);
        assertThat(service.loginGoogle(dto("t"), "1.1.1.1").getAccessToken()).isEqualTo("access");
        verify(users).saveAndFlush(org.mockito.ArgumentMatchers.argThat(u ->
                "sub-1".equals(u.getGoogleId()) && "ali@gmail.com".equals(u.getEmail())
                        && u.getPasswordHash() == null && u.getRole() == Role.USER && u.isEmailVerified()));
    }

    @Test
    void existingGoogleIdLogsIn() {
        AppUser u = user();
        u.setGoogleId("sub-1");
        when(google.verify("t")).thenReturn(G);
        when(users.findByGoogleId("sub-1")).thenReturn(Optional.of(u));
        service.loginGoogle(dto("t"), "ip");
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void existingEmailGetsGoogleLinked() {
        AppUser u = user();
        u.setPasswordHash("bcrypt-hash");
        when(google.verify("t")).thenReturn(G);
        when(users.findByEmail("ali@gmail.com")).thenReturn(Optional.of(u));
        service.loginGoogle(dto("t"), "ip");
        assertThat(u.getPasswordHash()).isNull();
        assertThat(u.isEmailVerified()).isTrue();
        verify(refresh).revokeAll(1L);
        assertThat(u.getGoogleId()).isEqualTo("sub-1");
        assertThat(u.getAvatarUrl()).isEqualTo("https://pic");
    }

    @Test
    void invalidTokenIsRejected() {
        when(google.verify("bad")).thenThrow(new ErrorMessageException("INVALID_GOOGLE_LOGIN", HttpStatus.UNAUTHORIZED));
        assertThatThrownBy(() -> service.loginGoogle(dto("bad"), "ip"))
                .isInstanceOfSatisfying(ErrorMessageException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void linkConflictWhenGoogleBelongsToAnotherUser() {
        AppUser me = user();
        when(google.verify("t")).thenReturn(G);
        when(users.findByIdOrElseThrow(1L)).thenReturn(me);
        when(users.findByGoogleId("sub-1")).thenReturn(Optional.of(new AppUser()));
        assertThatThrownBy(() -> service.linkGoogle(me, dto("t")))
                .isInstanceOfSatisfying(ErrorMessageException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    private static AppUser user() {
        AppUser u = new AppUser();
        u.setId(1L);
        u.setRole(Role.USER);
        return u;
    }

    private static AuthDTO.GoogleLoginDTO dto(String token) {
        AuthDTO.GoogleLoginDTO d = new AuthDTO.GoogleLoginDTO();
        d.setIdToken(token);
        return d;
    }
}
