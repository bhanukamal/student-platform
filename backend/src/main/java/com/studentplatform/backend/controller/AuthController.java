package com.studentplatform.backend.controller;

import com.studentplatform.backend.dto.AuthRequest;
import com.studentplatform.backend.dto.AuthResponse;
import com.studentplatform.backend.model.StudentUser;
import com.studentplatform.backend.repository.StudentUserRepository;
import com.studentplatform.backend.security.JwtService;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Objects;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final StudentUserRepository studentUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RestClient restClient;

    @Value("${app.github.client-id:}")
    private String githubClientId;

    @Value("${app.github.client-secret:}")
    private String githubClientSecret;

    @Value("${app.github.redirect-uri:http://localhost:8080/api/auth/github/callback}")
    private String githubRedirectUri;

    @Value("${app.github.frontend-callback-url:http://localhost:5173}")
    private String githubFrontendCallbackUrl;

    public AuthController(
            StudentUserRepository studentUserRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.studentUserRepository = studentUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.restClient = RestClient.builder().build();
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody AuthRequest request) {
        if (studentUserRepository.findByEmail(request.email().toLowerCase()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Email already exists");
        }

        StudentUser user = new StudentUser();
        user.setEmail(request.email().toLowerCase());
        user.setName(request.name() == null || request.name().isBlank() ? "Student" : request.name().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setCreatedAt(Instant.now());

        StudentUser saved = studentUserRepository.save(user);
        String token = jwtService.generateToken(saved.getId(), saved.getEmail(), saved.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthResponse(token, saved.getId(), saved.getName(), saved.getEmail()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest request) {
        StudentUser user = studentUserRepository.findByEmail(request.email().toLowerCase())
                .orElse(null);

        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
        }

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getName());
        return ResponseEntity.ok(new AuthResponse(token, user.getId(), user.getName(), user.getEmail()));
    }

    @GetMapping("/github/start")
    @SuppressWarnings("null")
    public ResponseEntity<Void> startGithubLogin() {
        if (!StringUtils.hasText(githubClientId) || !StringUtils.hasText(githubClientSecret)) {
            String fallback = UriComponentsBuilder.fromUriString(getFrontendCallbackUrl())
                    .queryParam("error", "GitHub OAuth is not configured")
                    .build()
                    .toUriString();
            return ResponseEntity.status(HttpStatus.FOUND)
                .location(java.net.URI.create(Objects.requireNonNull(fallback)))
                    .build();
        }

        String githubAuthorizeUrl = UriComponentsBuilder.fromUriString("https://github.com/login/oauth/authorize")
                .queryParam("client_id", githubClientId)
                .queryParam("redirect_uri", githubRedirectUri)
                .queryParam("scope", "read:user user:email")
                .build()
                .toUriString();

        return ResponseEntity.status(HttpStatus.FOUND)
            .location(java.net.URI.create(Objects.requireNonNull(githubAuthorizeUrl)))
                .build();
    }

    @GetMapping("/github/callback")
    @SuppressWarnings("null")
    public ResponseEntity<Void> githubCallback(
            @RequestParam(name = "code", required = false) String code,
            @RequestParam(name = "error", required = false) String error
    ) {
        if (StringUtils.hasText(error)) {
            return redirectToFrontendError(error);
        }

        if (!StringUtils.hasText(code)) {
            return redirectToFrontendError("Missing GitHub code");
        }

        try {
            GithubTokenResponse tokenResponse = restClient.post()
                    .uri("https://github.com/login/oauth/access_token")
                    .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                    .accept(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                    .body(new GithubTokenRequest(githubClientId, githubClientSecret, code, githubRedirectUri))
                    .retrieve()
                    .body(GithubTokenResponse.class);

            if (tokenResponse == null || !StringUtils.hasText(tokenResponse.accessToken())) {
                return redirectToFrontendError("Unable to retrieve GitHub access token");
            }

            GithubUserResponse githubUser = restClient.get()
                    .uri("https://api.github.com/user")
                    .header("Authorization", "Bearer " + tokenResponse.accessToken())
                    .header("Accept", "application/vnd.github+json")
                    .retrieve()
                    .body(GithubUserResponse.class);

            if (githubUser == null) {
                return redirectToFrontendError("Unable to read GitHub profile");
            }

            String email = resolveGithubEmail(tokenResponse.accessToken(), githubUser);
            if (!StringUtils.hasText(email)) {
                return redirectToFrontendError("GitHub account has no email address");
            }

            String normalizedEmail = email.trim().toLowerCase();
            String displayName = StringUtils.hasText(githubUser.name())
                    ? githubUser.name().trim()
                    : githubUser.login();

            StudentUser user = studentUserRepository.findByEmail(normalizedEmail)
                    .orElseGet(() -> {
                        StudentUser newUser = new StudentUser();
                        newUser.setEmail(normalizedEmail);
                        newUser.setCreatedAt(Instant.now());
                        return newUser;
                    });

            user.setName(StringUtils.hasText(displayName) ? displayName : "Student");
            if (!StringUtils.hasText(user.getPasswordHash())) {
                user.setPasswordHash(passwordEncoder.encode("oauth-github-user"));
            }

            StudentUser saved = studentUserRepository.save(user);
            String jwt = jwtService.generateToken(saved.getId(), saved.getEmail(), saved.getName());

            String frontendUrl = UriComponentsBuilder.fromUriString(getFrontendCallbackUrl())
                    .queryParam("token", jwt)
                    .queryParam("name", saved.getName())
                    .queryParam("email", saved.getEmail())
                    .build()
                    .toUriString();

            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(java.net.URI.create(Objects.requireNonNull(frontendUrl)))
                    .build();
        } catch (RestClientResponseException ex) {
            return redirectToFrontendError("GitHub API error: " + ex.getStatusCode().value());
        } catch (Exception ex) {
            return redirectToFrontendError("GitHub login failed");
        }
    }

    private String resolveGithubEmail(String accessToken, GithubUserResponse githubUser) {
        if (StringUtils.hasText(githubUser.email())) {
            return githubUser.email();
        }

        try {
            GithubEmailResponse[] emails = restClient.get()
                    .uri("https://api.github.com/user/emails")
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Accept", "application/vnd.github+json")
                    .retrieve()
                    .body(GithubEmailResponse[].class);

            if (emails == null || emails.length == 0) {
                return null;
            }

            for (GithubEmailResponse email : emails) {
                if (email != null && email.primary() && email.verified() && StringUtils.hasText(email.email())) {
                    return email.email();
                }
            }

            for (GithubEmailResponse email : emails) {
                if (email != null && StringUtils.hasText(email.email())) {
                    return email.email();
                }
            }
        } catch (Exception ignored) {
            // Fallback to generated noreply email below.
        }

        if (StringUtils.hasText(githubUser.id())) {
            return githubUser.id() + "+github@users.noreply.github.com";
        }

        if (StringUtils.hasText(githubUser.login())) {
            return githubUser.login() + "@users.noreply.github.com";
        }

        return null;
    }

    @SuppressWarnings("null")
    private ResponseEntity<Void> redirectToFrontendError(String message) {
        String frontendUrl = UriComponentsBuilder.fromUriString(getFrontendCallbackUrl())
                .queryParam("error", message)
                .build()
                .toUriString();

        return ResponseEntity.status(HttpStatus.FOUND)
            .location(java.net.URI.create(Objects.requireNonNull(frontendUrl)))
                .build();
    }

        private String getFrontendCallbackUrl() {
        return StringUtils.hasText(githubFrontendCallbackUrl)
            ? githubFrontendCallbackUrl
            : "http://localhost:5173";
        }

    private record GithubTokenRequest(
            String client_id,
            String client_secret,
            String code,
            String redirect_uri
    ) {
    }

        @JsonIgnoreProperties(ignoreUnknown = true)
        private record GithubTokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type") String tokenType,
            String scope
    ) {
    }

        @JsonIgnoreProperties(ignoreUnknown = true)
    private record GithubUserResponse(
            String id,
            String login,
            String name,
            String email
    ) {
    }

        @JsonIgnoreProperties(ignoreUnknown = true)
    private record GithubEmailResponse(
            String email,
            boolean primary,
            boolean verified
    ) {
    }
}
