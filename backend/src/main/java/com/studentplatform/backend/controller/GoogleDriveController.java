package com.studentplatform.backend.controller;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.studentplatform.backend.model.StudentUser;
import com.studentplatform.backend.repository.StudentUserRepository;
import com.studentplatform.backend.security.StudentPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/drive")
public class GoogleDriveController {

    private static final String GOOGLE_AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String GOOGLE_TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String GOOGLE_USERINFO_URL = "https://openidconnect.googleapis.com/v1/userinfo";
    private static final String GOOGLE_DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files";
    private static final String DRIVE_SCOPE = "openid email profile https://www.googleapis.com/auth/drive.file";

    private final StudentUserRepository studentUserRepository;
    private final RestClient restClient;

    @Value("${app.google.client-id:}")
    private String googleClientId;

    @Value("${app.google.client-secret:}")
    private String googleClientSecret;

    @Value("${app.google.redirect-uri:http://localhost:8080/api/drive/connect/callback}")
    private String googleRedirectUri;

    @Value("${app.google.frontend-callback-url:http://localhost:5173}")
    private String googleFrontendCallbackUrl;

    @Value("${app.google.classroom-root-folder-name:Student Platform Classrooms}")
    private String classroomRootFolderName;

    public GoogleDriveController(StudentUserRepository studentUserRepository) {
        this.studentUserRepository = studentUserRepository;
        this.restClient = RestClient.builder().build();
    }

    @GetMapping("/connect-url")
    public ResponseEntity<?> getConnectUrl(Authentication authentication) {
        StudentPrincipal principal = extractPrincipal(authentication);
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        if (!StringUtils.hasText(googleClientId) || !StringUtils.hasText(googleClientSecret)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Google Drive OAuth is not configured"));
        }

        String state = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString((principal.userId() + ":" + Instant.now().getEpochSecond()).getBytes());

        String url = UriComponentsBuilder.fromUriString(GOOGLE_AUTH_URL)
                .queryParam("client_id", googleClientId)
                .queryParam("redirect_uri", googleRedirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope", DRIVE_SCOPE)
                .queryParam("access_type", "offline")
                .queryParam("prompt", "consent")
                .queryParam("state", state)
                .build()
                .toUriString();

        return ResponseEntity.ok(Map.of("url", url));
    }

    @GetMapping("/connect/callback")
    @SuppressWarnings("null")
    public ResponseEntity<Void> connectCallback(
            @RequestParam(name = "code", required = false) String code,
            @RequestParam(name = "state", required = false) String state,
            @RequestParam(name = "error", required = false) String error
    ) {
        if (StringUtils.hasText(error)) {
            return redirectWithDriveStatus("error", error, null);
        }

        if (!StringUtils.hasText(code) || !StringUtils.hasText(state)) {
            return redirectWithDriveStatus("error", "Missing code or state", null);
        }

        String userId = decodeUserId(state);
        if (!StringUtils.hasText(userId)) {
            return redirectWithDriveStatus("error", "Invalid callback state", null);
        }

        StudentUser user = studentUserRepository.findById(userId).orElse(null);
        if (user == null) {
            return redirectWithDriveStatus("error", "User not found", null);
        }

        try {
            GoogleTokenResponse tokenResponse = exchangeCodeForToken(code);
            if (tokenResponse == null || !StringUtils.hasText(tokenResponse.accessToken())) {
                return redirectWithDriveStatus("error", "Unable to fetch Google access token", null);
            }

            GoogleUserInfo userInfo = restClient.get()
                    .uri(GOOGLE_USERINFO_URL)
                    .header("Authorization", "Bearer " + tokenResponse.accessToken())
                    .retrieve()
                    .body(GoogleUserInfo.class);

            String driveEmail = userInfo != null && StringUtils.hasText(userInfo.email())
                    ? userInfo.email().trim().toLowerCase()
                    : user.getEmail();

            user.setGoogleDriveConnected(true);
            user.setGoogleDriveEmail(driveEmail);
            user.setGoogleDriveAccessToken(tokenResponse.accessToken());
            if (StringUtils.hasText(tokenResponse.refreshToken())) {
                user.setGoogleDriveRefreshToken(tokenResponse.refreshToken());
            }

            int expiresIn = tokenResponse.expiresIn() == null ? 3600 : tokenResponse.expiresIn();
            user.setGoogleDriveAccessTokenExpiresAt(Instant.now().plusSeconds(Math.max(300, expiresIn - 60)));

            studentUserRepository.save(user);
            return redirectWithDriveStatus("connected", null, driveEmail);
        } catch (Exception exception) {
            return redirectWithDriveStatus("error", "Google Drive connection failed", null);
        }
    }

    @GetMapping("/status")
    public ResponseEntity<?> getStatus(Authentication authentication) {
        StudentPrincipal principal = extractPrincipal(authentication);
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        StudentUser user = studentUserRepository.findById(Objects.requireNonNull(principal.userId())).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "User not found"));
        }

        return ResponseEntity.ok(Map.of(
                "connected", Boolean.TRUE.equals(user.getGoogleDriveConnected()),
                "email", user.getGoogleDriveEmail() == null ? "" : user.getGoogleDriveEmail()
        ));
    }

    @PostMapping("/classrooms/folder")
    public ResponseEntity<?> createClassroomFolder(
            @RequestParam String roomId,
            Authentication authentication
    ) {
        StudentPrincipal principal = extractPrincipal(authentication);
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        StudentUser user = studentUserRepository.findById(Objects.requireNonNull(principal.userId())).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "User not found"));
        }

        if (!Boolean.TRUE.equals(user.getGoogleDriveConnected())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Google Drive is not connected"));
        }

        try {
            String accessToken = ensureAccessToken(user);
            if (!StringUtils.hasText(accessToken)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Unable to access Google Drive"));
            }

            String rootFolderId = ensureClassroomRootFolder(user, accessToken);
            String roomFolderName = normalizeRoom(roomId);
            GoogleDriveFileResponse roomFolder = createFolder(accessToken, roomFolderName, List.of(rootFolderId));

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "folderId", roomFolder.id() == null ? "" : roomFolder.id(),
                    "name", roomFolder.name() == null ? roomFolderName : roomFolder.name(),
                    "webViewLink", roomFolder.webViewLink() == null ? "" : roomFolder.webViewLink()
            ));
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Unable to create classroom folder in Google Drive"));
        }
    }

    private StudentPrincipal extractPrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof StudentPrincipal principal)) {
            return null;
        }
        return principal;
    }

    private GoogleTokenResponse exchangeCodeForToken(String code) {
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", googleClientId);
        form.add("client_secret", googleClientSecret);
        form.add("code", code);
        form.add("redirect_uri", googleRedirectUri);
        form.add("grant_type", "authorization_code");

        return restClient.post()
                .uri(GOOGLE_TOKEN_URL)
            .contentType(Objects.requireNonNull(MediaType.APPLICATION_FORM_URLENCODED))
            .accept(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                .body(form)
                .retrieve()
                .body(GoogleTokenResponse.class);
    }

    private String decodeUserId(String state) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(state));
            int separator = decoded.indexOf(':');
            if (separator <= 0) {
                return null;
            }
            return decoded.substring(0, separator);
        } catch (Exception exception) {
            return null;
        }
    }

    @SuppressWarnings("null")
    private ResponseEntity<Void> redirectWithDriveStatus(String status, String error, String email) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(getFrontendCallbackUrl())
                .queryParam("drive", status);

        if (StringUtils.hasText(error)) {
            builder.queryParam("drive_error", error);
        }
        if (StringUtils.hasText(email)) {
            builder.queryParam("drive_email", email);
        }

        String url = builder.build().toUriString();
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(Objects.requireNonNull(url)))
                .build();
    }

    private String ensureAccessToken(StudentUser user) {
        Instant expiresAt = user.getGoogleDriveAccessTokenExpiresAt();
        if (StringUtils.hasText(user.getGoogleDriveAccessToken())
                && expiresAt != null
                && Instant.now().isBefore(expiresAt)) {
            return user.getGoogleDriveAccessToken();
        }

        if (!StringUtils.hasText(user.getGoogleDriveRefreshToken())) {
            return null;
        }

        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", googleClientId);
        form.add("client_secret", googleClientSecret);
        form.add("refresh_token", user.getGoogleDriveRefreshToken());
        form.add("grant_type", "refresh_token");

        GoogleTokenResponse refreshed = restClient.post()
                .uri(GOOGLE_TOKEN_URL)
            .contentType(Objects.requireNonNull(MediaType.APPLICATION_FORM_URLENCODED))
            .accept(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                .body(form)
                .retrieve()
                .body(GoogleTokenResponse.class);

        if (refreshed == null || !StringUtils.hasText(refreshed.accessToken())) {
            return null;
        }

        user.setGoogleDriveAccessToken(refreshed.accessToken());
        int expiresIn = refreshed.expiresIn() == null ? 3600 : refreshed.expiresIn();
        user.setGoogleDriveAccessTokenExpiresAt(Instant.now().plusSeconds(Math.max(300, expiresIn - 60)));
        studentUserRepository.save(user);
        return refreshed.accessToken();
    }

    private String ensureClassroomRootFolder(StudentUser user, String accessToken) {
        if (StringUtils.hasText(user.getGoogleDriveRootFolderId())) {
            return user.getGoogleDriveRootFolderId();
        }

        GoogleDriveFileResponse rootFolder = createFolder(accessToken, classroomRootFolderName, List.of());
        user.setGoogleDriveRootFolderId(rootFolder.id());
        studentUserRepository.save(user);
        return rootFolder.id();
    }

    private GoogleDriveFileResponse createFolder(String accessToken, String name, List<String> parents) {
        GoogleDriveCreateRequest body = new GoogleDriveCreateRequest(
                name,
                "application/vnd.google-apps.folder",
                parents == null || parents.isEmpty() ? null : parents
        );

        String uri = GOOGLE_DRIVE_FILES_URL + "?supportsAllDrives=true&fields=id,name,webViewLink";
        GoogleDriveFileResponse response = restClient.post()
                .uri(uri)
                .header("Authorization", "Bearer " + accessToken)
            .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
            .accept(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                .body(body)
                .retrieve()
                .body(GoogleDriveFileResponse.class);

        return response == null ? new GoogleDriveFileResponse("", name, "") : response;
    }

    private String getFrontendCallbackUrl() {
        return StringUtils.hasText(googleFrontendCallbackUrl)
                ? googleFrontendCallbackUrl
                : "http://localhost:5173";
    }

    private String normalizeRoom(String roomId) {
        String normalizedRoom = roomId == null
                ? ""
                : roomId.replaceAll("[^a-zA-Z0-9_-]", "-").toLowerCase();
        return normalizedRoom.isBlank() ? "classroom-room" : normalizedRoom;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GoogleTokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("refresh_token") String refreshToken,
            @JsonProperty("expires_in") Integer expiresIn
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GoogleUserInfo(String email) {
    }

    private record GoogleDriveCreateRequest(
            String name,
            String mimeType,
            List<String> parents
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GoogleDriveFileResponse(
            String id,
            String name,
            String webViewLink
    ) {
    }
}