package com.hrmspro.modules.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.auth.controller.AuthController;
import com.hrmspro.modules.auth.domain.PasswordResetToken;
import com.hrmspro.modules.auth.domain.RefreshToken;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.AuthService;
import com.hrmspro.modules.auth.service.PasswordResetNotifier;
import com.hrmspro.modules.auth.service.PasswordResetService;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.user.controller.UserController;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.mapper.UserMapper;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.modules.user.service.UserService;
import com.hrmspro.shared.security.CustomUserDetailsService;
import com.hrmspro.shared.security.JwtProperties;
import com.hrmspro.shared.security.JwtService;
import com.hrmspro.shared.security.RestAccessDeniedHandler;
import com.hrmspro.shared.security.RestAuthenticationEntryPoint;
import com.hrmspro.shared.security.SecurityConfig;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {AuthController.class, UserController.class})
@ActiveProfiles("test")
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    AuthService.class,
    RefreshTokenService.class,
    PasswordResetService.class,
    TokenHashService.class,
    UserService.class,
    UserMapper.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class,
    AuthModuleIntegrationTest.TestNotifierConfig.class
})
class AuthModuleIntegrationTest {

    private static final String TEST_SECRET = "test-only-jwt-signing-secret-with-more-than-32-bytes";
    private static final String TEST_PASSWORD = "TestPassword!123";

    @TestConfiguration
    static class TestNotifierConfig {
        @Bean
        @Primary
        RecordingResetNotifier recordingResetNotifier() {
            return new RecordingResetNotifier();
        }
    }

    static class RecordingResetNotifier implements PasswordResetNotifier {
        final AtomicReference<String> lastRawToken = new AtomicReference<>();

        @Override
        public void sendPasswordReset(User user, String rawResetToken, OffsetDateTime expiresAt) {
            lastRawToken.set(rawResetToken);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private TokenHashService tokenHashService;

    @Autowired
    private RecordingResetNotifier resetNotifier;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockBean
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Map<UUID, User> usersById = new ConcurrentHashMap<>();
    private final Map<String, RefreshToken> refreshByHash = new ConcurrentHashMap<>();
    private final Map<String, PasswordResetToken> resetByHash = new ConcurrentHashMap<>();
    private final AtomicLong tokenIdSeq = new AtomicLong(1);

    private User superAdmin;
    private User hrAdmin;
    private User manager;
    private User employee;
    private User suspended;

    @BeforeEach
    void setUp() {
        usersById.clear();
        refreshByHash.clear();
        resetByHash.clear();
        resetNotifier.lastRawToken.set(null);

        String encoded = encoder.encode(TEST_PASSWORD);
        superAdmin = createUser("Riya", "Shah", "superadmin@test.local", Role.SUPER_ADMIN, AccountStatus.ACTIVE, "EMP-1", encoded);
        hrAdmin = createUser("Kabir", "Mehta", "hradmin@test.local", Role.HR_ADMIN, AccountStatus.ACTIVE, "EMP-2", encoded);
        manager = createUser("Ananya", "Rao", "manager@test.local", Role.SENIOR_MANAGER, AccountStatus.ACTIVE, "EMP-3", encoded);
        employee = createUser("Dev", "Khanna", "employee@test.local", Role.EMPLOYEE, AccountStatus.ACTIVE, "EMP-4", encoded);
        suspended = createUser("Inactive", "User", "suspended@test.local", Role.EMPLOYEE, AccountStatus.SUSPENDED, "EMP-5", encoded);

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersById.values().stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(email))
                .findFirst();
        });
        when(userRepository.findById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(usersById.get(inv.getArgument(0, UUID.class)))
        );
        when(userRepository.findAll()).thenAnswer(inv -> new ArrayList<>(usersById.values()));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0, User.class);
            usersById.put(u.getId(), u);
            return u;
        });

        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> {
            RefreshToken rt = inv.getArgument(0, RefreshToken.class);
            if (rt.getId() == null) {
                rt.setId(tokenIdSeq.getAndIncrement());
            }
            if (rt.getCreatedAt() == null) {
                rt.setCreatedAt(OffsetDateTime.now());
            }
            refreshByHash.put(rt.getTokenHash(), rt);
            return rt;
        });
        when(refreshTokenRepository.findByTokenHash(anyString())).thenAnswer(inv ->
            Optional.ofNullable(refreshByHash.get(inv.getArgument(0, String.class)))
        );
        when(refreshTokenRepository.revokeIfActive(anyString(), any(OffsetDateTime.class))).thenAnswer(inv -> {
            String hash = inv.getArgument(0, String.class);
            OffsetDateTime now = inv.getArgument(1, OffsetDateTime.class);
            RefreshToken rt = refreshByHash.get(hash);
            if (rt == null) {
                return 0;
            }
            synchronized (rt) {
                if (rt.getRevokedAt() == null && rt.getExpiresAt().isAfter(now)) {
                    rt.setRevokedAt(now);
                    return 1;
                }
                return 0;
            }
        });
        when(refreshTokenRepository.revokeAllActiveByUser(any(User.class), any(OffsetDateTime.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0, User.class);
            OffsetDateTime now = inv.getArgument(1, OffsetDateTime.class);
            int count = 0;
            for (RefreshToken rt : refreshByHash.values()) {
                if (rt.getUser().getId().equals(user.getId()) && rt.getRevokedAt() == null) {
                    rt.setRevokedAt(now);
                    count++;
                }
            }
            return count;
        });

        when(passwordResetTokenRepository.save(any(PasswordResetToken.class))).thenAnswer(inv -> {
            PasswordResetToken prt = inv.getArgument(0, PasswordResetToken.class);
            if (prt.getId() == null) {
                prt.setId(tokenIdSeq.getAndIncrement());
            }
            if (prt.getCreatedAt() == null) {
                prt.setCreatedAt(OffsetDateTime.now());
            }
            resetByHash.put(prt.getTokenHash(), prt);
            return prt;
        });
        when(passwordResetTokenRepository.findByTokenHash(anyString())).thenAnswer(inv ->
            Optional.ofNullable(resetByHash.get(inv.getArgument(0, String.class)))
        );
        doAnswer(inv -> {
            User user = inv.getArgument(0, User.class);
            resetByHash.values().removeIf(prt -> prt.getUser().getId().equals(user.getId()));
            return null;
        }).when(passwordResetTokenRepository).deleteByUser(any(User.class));
        when(passwordResetTokenRepository.markUsedIfUsable(anyString(), any(OffsetDateTime.class))).thenAnswer(inv -> {
            String hash = inv.getArgument(0, String.class);
            OffsetDateTime now = inv.getArgument(1, OffsetDateTime.class);
            PasswordResetToken prt = resetByHash.get(hash);
            if (prt == null) {
                return 0;
            }
            synchronized (prt) {
                if (prt.getUsedAt() == null && prt.getExpiresAt().isAfter(now)) {
                    prt.setUsedAt(now);
                    return 1;
                }
                return 0;
            }
        });
    }

    private User createUser(
        String firstName,
        String lastName,
        String email,
        Role role,
        AccountStatus status,
        String employeeId,
        String passwordHash
    ) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPhone("+91 90000 00000");
        user.setRole(role);
        user.setDepartment("Engineering");
        user.setDesignation("Staff");
        user.setEmployeeId(employeeId);
        user.setStatus(status);
        user.setPasswordHash(passwordHash);
        user.setCreatedDate(OffsetDateTime.now());
        user.setUpdatedDate(OffsetDateTime.now());
        usersById.put(user.getId(), user);
        return user;
    }

    private JsonNode login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    @Test
    void successfulLoginReturnsSessionWithoutPasswordHash() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", superAdmin.getEmail(),
                    "password", TEST_PASSWORD
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.expiresAt").isNotEmpty())
            .andExpect(jsonPath("$.user.email").value(superAdmin.getEmail()))
            .andExpect(jsonPath("$.user.role").value("SUPER_ADMIN"))
            .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void invalidLoginAndSuspendedAccountReturn401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", superAdmin.getEmail(),
                    "password", "WrongPassword!"
                ))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", suspended.getEmail(),
                    "password", TEST_PASSWORD
                ))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void missingExpiredAndInvalidJwtReturn401() throws Exception {
        // Missing JWT
        mockMvc.perform(get("/api/v1/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Authentication is required."));

        mockMvc.perform(get("/api/v1/users"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));

        // Expired JWT
        String expiredToken = Jwts.builder()
            .issuer(jwtProperties.getIssuer())
            .subject(superAdmin.getEmail())
            .issuedAt(Date.from(OffsetDateTime.now().minusHours(2).toInstant()))
            .expiration(Date.from(OffsetDateTime.now().minusMinutes(1).toInstant()))
            .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)))
            .compact();

        mockMvc.perform(get("/api/v1/auth/me")
                .header("Authorization", "Bearer " + expiredToken))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Access token has expired."));

        // Invalid JWT
        mockMvc.perform(get("/api/v1/auth/me")
                .header("Authorization", "Bearer invalid.jwt.token"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Access token is invalid."));
    }

    @Test
    void validRefreshRotatesTokensAndRejectsReuse() throws Exception {
        JsonNode initial = login(superAdmin.getEmail(), TEST_PASSWORD);
        String oldRefresh = initial.get("refreshToken").asText();

        // Even if caller sends an expired Bearer header on /refresh, refresh still works
        String expiredAccess = Jwts.builder()
            .issuer(jwtProperties.getIssuer())
            .subject(superAdmin.getEmail())
            .issuedAt(Date.from(OffsetDateTime.now().minusHours(2).toInstant()))
            .expiration(Date.from(OffsetDateTime.now().minusMinutes(1).toInstant()))
            .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)))
            .compact();

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                .header("Authorization", "Bearer " + expiredAccess)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", oldRefresh))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.user.email").value(superAdmin.getEmail()))
            .andReturn();

        JsonNode rotated = objectMapper.readTree(refreshResult.getResponse().getContentAsString());
        String newRefresh = rotated.get("refreshToken").asText();
        assertThat(newRefresh).isNotEqualTo(oldRefresh);

        // Reusing rotated token fails with 401 and revokes user's active tokens
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", oldRefresh))))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", newRefresh))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredAndRevokedRefreshTokensReturn401() throws Exception {
        String expiredRaw = "expired-refresh-token";
        RefreshToken expiredToken = new RefreshToken();
        expiredToken.setId(tokenIdSeq.getAndIncrement());
        expiredToken.setUser(employee);
        expiredToken.setTokenHash(tokenHashService.hash(expiredRaw));
        expiredToken.setCreatedAt(OffsetDateTime.now().minusDays(15));
        expiredToken.setExpiresAt(OffsetDateTime.now().minusMinutes(1));
        refreshByHash.put(expiredToken.getTokenHash(), expiredToken);

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", expiredRaw))))
            .andExpect(status().isUnauthorized());

        String revokedRaw = "revoked-refresh-token";
        RefreshToken revokedToken = new RefreshToken();
        revokedToken.setId(tokenIdSeq.getAndIncrement());
        revokedToken.setUser(employee);
        revokedToken.setTokenHash(tokenHashService.hash(revokedRaw));
        revokedToken.setCreatedAt(OffsetDateTime.now().minusHours(1));
        revokedToken.setExpiresAt(OffsetDateTime.now().plusDays(1));
        revokedToken.setRevokedAt(OffsetDateTime.now().minusMinutes(10));
        refreshByHash.put(revokedToken.getTokenHash(), revokedToken);

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", revokedRaw))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesRefreshToken() throws Exception {
        JsonNode session = login(employee.getEmail(), TEST_PASSWORD);
        String refreshToken = session.get("refreshToken").asText();

        mockMvc.perform(post("/api/v1/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
            .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void forgotAndResetPasswordFlowWorksSingleUseAndRevokesSessions() throws Exception {
        JsonNode activeSession = login(employee.getEmail(), TEST_PASSWORD);
        String oldRefresh = activeSession.get("refreshToken").asText();

        MvcResult forgotResult = mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", employee.getEmail()))))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.message").value(containsString("reset link")))
            .andReturn();

        String rawToken = resetNotifier.lastRawToken.get();
        assertThat(rawToken).isNotBlank();
        // Token must never be exposed in API response or stored unhashed
        assertThat(forgotResult.getResponse().getContentAsString()).doesNotContain(rawToken);
        assertThat(resetByHash).doesNotContainKey(rawToken);
        assertThat(resetByHash).containsKey(tokenHashService.hash(rawToken));

        // Reset with short password fails validation (400)
        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("token", rawToken, "password", "short"))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.password").isNotEmpty());

        // Reset with valid new password succeeds
        String newPassword = "UpdatedPassword!987";
        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("token", rawToken, "password", newPassword))))
            .andExpect(status().isOk());

        // Reuse of reset token is rejected
        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("token", rawToken, "password", "AnotherPass!123"))))
            .andExpect(status().isBadRequest());

        // Old refresh token was revoked on password reset
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", oldRefresh))))
            .andExpect(status().isUnauthorized());

        // New password works for login; old password does not
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", employee.getEmail(), "password", TEST_PASSWORD))))
            .andExpect(status().isUnauthorized());

        login(employee.getEmail(), newPassword);
    }

    @Test
    void rbacEnforces403ForInsufficientRolesAnd200ForAdmins() throws Exception {
        String superAdminToken = login(superAdmin.getEmail(), TEST_PASSWORD).get("accessToken").asText();
        String hrAdminToken = login(hrAdmin.getEmail(), TEST_PASSWORD).get("accessToken").asText();
        String managerToken = login(manager.getEmail(), TEST_PASSWORD).get("accessToken").asText();
        String employeeToken = login(employee.getEmail(), TEST_PASSWORD).get("accessToken").asText();

        // /auth/me works for all authenticated roles
        for (String token : new String[]{superAdminToken, hrAdminToken, managerToken, employeeToken}) {
            mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", not(containsString("password"))));
        }

        // /users allows SUPER_ADMIN and HR_ADMIN
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + superAdminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(5)));

        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + hrAdminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(5)));

        // /users denies SENIOR_MANAGER and EMPLOYEE with 403 (not 500)
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/users/" + employee.getId()).header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void concurrentRefreshAllowsOnlyOneWinner() throws Exception {
        JsonNode initial = login(superAdmin.getEmail(), TEST_PASSWORD);
        String refreshToken = initial.get("refreshToken").asText();
        String payload = objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken));

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Integer> call = () -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                    .andReturn()
                    .getResponse()
                    .getStatus();
            };

            Future<Integer> f1 = pool.submit(call);
            Future<Integer> f2 = pool.submit(call);
            ready.await();
            start.countDown();

            int s1 = f1.get();
            int s2 = f2.get();
            assertThat(new int[]{s1, s2}).containsExactlyInAnyOrder(200, 401);
        } finally {
            pool.shutdownNow();
        }
    }
}
