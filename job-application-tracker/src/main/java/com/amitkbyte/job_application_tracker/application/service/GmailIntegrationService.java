package com.amitkbyte.job_application_tracker.application.service;

import com.amitkbyte.job_application_tracker.application.entity.ApplicationActivity;
import com.amitkbyte.job_application_tracker.application.entity.GmailConnection;
import com.amitkbyte.job_application_tracker.application.entity.GmailJobLead;
import com.amitkbyte.job_application_tracker.application.entity.JobApplication;
import com.amitkbyte.job_application_tracker.application.dto.GmailDtos.JobLeadResponse;
import com.amitkbyte.job_application_tracker.application.dto.GmailDtos.SyncResponse;
import com.amitkbyte.job_application_tracker.application.repository.ApplicationActivityRepository;
import com.amitkbyte.job_application_tracker.application.repository.GmailConnectionRepository;
import com.amitkbyte.job_application_tracker.application.repository.GmailJobLeadRepository;
import com.amitkbyte.job_application_tracker.application.repository.JobApplicationRepository;
import com.amitkbyte.job_application_tracker.auth.entity.AppUser;
import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;
import tools.jackson.databind.JsonNode;
import jakarta.annotation.PostConstruct;
import java.net.URI;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class GmailIntegrationService {
    private static final Logger log = LoggerFactory.getLogger(GmailIntegrationService.class);
    private final GmailConnectionRepository connections;
    private final GmailJobLeadRepository leads;
    private final JobApplicationRepository applications;
    private final ApplicationActivityRepository activity;
    private final AppUserRepository users;
    private final RestClient rest = RestClient.create();
    private final Map<String, PendingState> pendingStates = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    @Value("${app.gmail.client-id:}") private String clientId;
    @Value("${app.gmail.client-secret:}") private String clientSecret;
    @Value("${app.gmail.redirect-uri:http://localhost:8080/api/gmail/callback}") private String redirectUri;
    @Value("${app.gmail.frontend-url:http://localhost:5173}") private String frontendUrl;
    @Value("${app.gmail.encryption-key:}") private String encryptionKey;
    private SecretKeySpec key;

    public GmailIntegrationService(GmailConnectionRepository connections, JobApplicationRepository applications,
            GmailJobLeadRepository leads, ApplicationActivityRepository activity, AppUserRepository users) {
        this.connections = connections;
        this.leads = leads;
        this.applications = applications;
        this.activity = activity;
        this.users = users;
    }

    @PostConstruct
    void init() {
        if (encryptionKey != null && !encryptionKey.isBlank()) {
            byte[] bytes = Base64.getDecoder().decode(encryptionKey);
            if (bytes.length != 32) throw new IllegalArgumentException("GMAIL_TOKEN_ENCRYPTION_KEY must be Base64 for 32 bytes.");
            key = new SecretKeySpec(bytes, "AES");
        }
    }

    public String authorizationUrl(Long userId) {
        requireConfigured();
        pendingStates.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(Instant.now()));
        String state = UUID.randomUUID().toString();
        pendingStates.put(state, new PendingState(userId, Instant.now().plusSeconds(600)));
        log.info("gmail.authorization.started userId={} stateExpiresInSeconds=600", userId);
        return UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
            .queryParam("client_id", clientId).queryParam("redirect_uri", redirectUri)
            .queryParam("response_type", "code").queryParam("scope", "openid email https://www.googleapis.com/auth/gmail.readonly")
            .queryParam("access_type", "offline").queryParam("prompt", "consent")
            .queryParam("include_granted_scopes", "true").queryParam("state", state).build().encode().toUriString();
    }

    public void completeAuthorization(String code, String state) {
        PendingState pending = pendingStates.remove(state);
        if (pending == null || pending.expiresAt().isBefore(Instant.now())) throw new IllegalArgumentException("Gmail authorization expired. Please connect again.");
        Long userId = pending.userId();
        JsonNode tokens = rest.post().uri("https://oauth2.googleapis.com/token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form(Map.of(
                "code", code, "client_id", clientId, "client_secret", clientSecret,
                "redirect_uri", redirectUri, "grant_type", "authorization_code")))
            .retrieve().body(JsonNode.class);
        String refreshToken = tokens == null || tokens.path("refresh_token").isMissingNode() ? null : tokens.path("refresh_token").asText();
        if (refreshToken == null || refreshToken.isBlank()) {
            GmailConnection existing = connections.findById(userId).orElse(null);
            if (existing == null) throw new IllegalStateException("Google did not return a refresh token. Revoke this app in Google Account permissions and connect again.");
            return;
        }
        connections.save(new GmailConnection(userId, encrypt(refreshToken)));
        log.info("gmail.authorization.completed userId={} refreshTokenStored=true", userId);
    }

    public boolean isConnected(Long userId) { return connections.existsById(userId); }
    public void disconnect(Long userId) {
        connections.findById(userId).ifPresent(connection -> {
            try {
                rest.post().uri("https://oauth2.googleapis.com/revoke")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form(Map.of("token", decrypt(connection.getEncryptedRefreshToken()))))
                    .retrieve().toBodilessEntity();
            } catch (RuntimeException ignored) { }
            connections.delete(connection);
        });
    }

    public SyncResponse sync(Long userId) {
        log.info("gmail.sync.started userId={}", userId);
        GmailConnection connection = connections.findById(userId)
            .orElseThrow(() -> new IllegalStateException("Connect Gmail before syncing."));
        String accessToken = refreshAccessToken(decrypt(connection.getEncryptedRefreshToken()));
        JsonNode listing = rest.get().uri(UriComponentsBuilder.fromUriString("https://gmail.googleapis.com/gmail/v1/users/me/messages")
            .queryParam("q", "newer_than:90d {application applied interview offer rejection recruiter recruiting hiring \"job opportunity\" \"new role\" \"position available\"}")
                .queryParam("maxResults", 100).build().encode().toUri())
            .headers(headers -> headers.setBearerAuth(accessToken)).retrieve().body(JsonNode.class);
        if (listing == null || !listing.has("messages")) {
            log.info("gmail.sync.completed userId={} applicationUpdates=0 discoveredLeads=0", userId);
            return new SyncResponse(0, 0);
        }
        log.info("gmail.sync.messages_listed userId={} messageCount={}", userId, listing.path("messages").size());
        var tracked = applications.findAllByUserIdOrderByCreatedAtDesc(userId);
        Map<Long, String> newestStatus = new java.util.HashMap<>();
        int discovered = 0;
        for (JsonNode reference : listing.path("messages")) {
            JsonNode message = rest.get().uri("https://gmail.googleapis.com/gmail/v1/users/me/messages/{id}?format=full", reference.path("id").asText())
                .headers(headers -> headers.setBearerAuth(accessToken)).retrieve().body(JsonNode.class);
            if (message == null) continue;
            String subject = header(message, "Subject");
            String from = header(message, "From");
            String snippet = message.path("snippet").asText();
            String text = (subject + " " + from + " " + snippet).toLowerCase(java.util.Locale.ROOT);
            String detected = detectStatus(text);
            if (detected == null && isOpportunity(text) && storeLead(userId, message, subject, from)) discovered++;
            if (detected == null) continue;
            var companyMatches = tracked.stream().filter(job -> containsCompany(text, job.getCompany())).toList();
            if (companyMatches.size() == 1) newestStatus.putIfAbsent(companyMatches.get(0).getId(), detected);
            else companyMatches.stream().filter(job -> text.contains(job.getRole().toLowerCase(java.util.Locale.ROOT)))
                .forEach(job -> newestStatus.putIfAbsent(job.getId(), detected));
        }
        log.info("gmail.sync.messages_processed userId={} trackedApplications={} matchedApplications={}", userId, tracked.size(), newestStatus.size());
        int updated = 0;
        for (JobApplication job : tracked) {
            String status = newestStatus.get(job.getId());
            if (status == null || status.equalsIgnoreCase(job.getStatus()) || statusRank(status) < statusRank(job.getStatus())) continue;
            job.updateStatus(status);
            applications.save(job);
            activity.save(new ApplicationActivity(userId, job.getId(), "UPDATED", job.getCompany(), job.getRole(),
                "Gmail detected status: " + status));
            updated++;
        }
        log.info("gmail.sync.completed userId={} applicationUpdates={} discoveredLeads={}", userId, updated, discovered);
        return new SyncResponse(updated, discovered);
    }

    public List<JobLeadResponse> discovered(Long userId) {
        var tracked = applications.findAllByUserIdOrderByCreatedAtDesc(userId);
        List<JobLeadResponse> result = leads.findTop100ByUserIdOrderByReceivedAtDesc(userId).stream()
            .filter(lead -> tracked.stream().noneMatch(job -> job.getCompany().equalsIgnoreCase(lead.getCompany())
                && job.getRole().equalsIgnoreCase(lead.getRole())))
            .map(JobLeadResponse::from).toList();
        log.info("gmail.leads.listed userId={} resultCount={}", userId, result.size());
        return result;
    }

    private boolean storeLead(Long userId, JsonNode message, String subject, String from) {
        String messageId = message.path("id").asText();
        if (messageId.isBlank() || leads.existsByUserIdAndGmailMessageId(userId, messageId)) return false;
        String role = cleanRole(subject);
        String sender = senderName(from);
        String company = companyFromSubject(subject);
        if (company == null) company = "Email opportunity";
        if (company.length() > 160) company = company.substring(0, 160);
        if (role.isBlank()) role = "Recruiter opportunity";
        if (role.length() > 180) role = role.substring(0, 180);
        if (sender.length() > 180) sender = sender.substring(0, 180);
        String safeSubject = subject == null || subject.isBlank() ? "Job opportunity" : subject.trim();
        if (safeSubject.length() > 500) safeSubject = safeSubject.substring(0, 500);
        long receivedMillis = message.path("internalDate").asLong(System.currentTimeMillis());
        leads.save(new GmailJobLead(userId, messageId, company, role, sender, safeSubject, Instant.ofEpochMilli(receivedMillis)));
        log.info("gmail.lead.discovered userId={} leadIdGenerated=true messageDate={}", userId, Instant.ofEpochMilli(receivedMillis));
        return true;
    }

    private static boolean isOpportunity(String text) {
        return text.contains("job opportunity") || text.contains("career opportunity") || text.contains("recruiter")
            || text.contains("recruiting") || text.contains("new role") || text.contains("job opening")
            || text.contains("position available") || text.contains("we are hiring") || text.contains("we're hiring")
            || text.contains("interested in your profile") || text.contains("opportunity to join")
            || text.contains("open position");
    }

    private static String cleanRole(String subject) {
        if (subject == null) return "";
        String role = subject.trim().replaceFirst("(?i)^(?:re:|fw:|fwd:|\\[external\\])\\s*", "")
            .replaceFirst("(?i)^(?:job opportunity|career opportunity|new opportunity|job alert|hiring)(?:\\s+at\\s+[^:—-]+)?\\s*[:—-]\\s*", "")
            .trim();
        return role.replaceFirst("(?i)\\s+(?:at|with)\\s+[A-Z][A-Za-z0-9&.' -]{1,60}$", "").trim();
    }

    private static String senderName(String from) {
        if (from == null || from.isBlank()) return "";
        int angle = from.indexOf('<');
        String name = angle >= 0 ? from.substring(0, angle) : from;
        name = name.replaceAll("[\\\"]", "").trim();
        return name.contains("@") ? "" : name;
    }

    private static String companyFromSubject(String subject) {
        if (subject == null) return null;
        var matcher = java.util.regex.Pattern.compile("(?i)\\b(?:at|with)\\s+([A-Z][A-Za-z0-9&.' -]{1,60}?)(?:\\s*(?::|—|-)\\s*.*|\\s+(?:is|are|for|about|as)\\b|[.!?]|$)")
            .matcher(subject);
        if (!matcher.find()) return null;
        String company = matcher.group(1).trim();
        return company.isBlank() ? null : company;
    }

    private String refreshAccessToken(String refreshToken) {
        JsonNode tokens = rest.post().uri("https://oauth2.googleapis.com/token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form(Map.of(
                "client_id", clientId, "client_secret", clientSecret, "refresh_token", refreshToken,
                "grant_type", "refresh_token")))
            .retrieve().body(JsonNode.class);
        if (tokens == null || !tokens.hasNonNull("access_token")) throw new IllegalStateException("Google access token refresh failed. Reconnect Gmail.");
        return tokens.path("access_token").asText();
    }

    private static LinkedMultiValueMap<String, String> form(Map<String, String> values) {
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        values.forEach(form::add);
        return form;
    }

    private static String header(JsonNode message, String name) {
        for (JsonNode header : message.path("payload").path("headers"))
            if (name.equalsIgnoreCase(header.path("name").asText())) return header.path("value").asText();
        return "";
    }

    private static boolean containsCompany(String text, String company) {
        String normalized = company.toLowerCase(java.util.Locale.ROOT).trim();
        return normalized.length() > 2 && text.contains(normalized);
    }

    private static String detectStatus(String text) {
        if (text.contains("interview") || text.contains("schedule a call") || text.contains("phone screen")) return "Interview";
        if (text.contains("offer") || text.contains("pleased to offer")) return "Offer";
        if (text.contains("unfortunately") || text.contains("not moving forward") || text.contains("rejection")) return "Rejected";
        if (text.contains("application received") || text.contains("thank you for applying") || text.contains("application submitted")) return "Applied";
        return null;
    }

    private static int statusRank(String status) {
        return switch (status.toLowerCase(java.util.Locale.ROOT)) {
            case "saved" -> 0;
            case "applied" -> 1;
            case "interview" -> 2;
            case "offer" -> 3;
            case "rejected" -> 4;
            default -> -1;
        };
    }

    private record PendingState(Long userId, Instant expiresAt) {}

    private String encrypt(String value) {
        if (key == null) throw new IllegalStateException("Set GMAIL_TOKEN_ENCRYPTION_KEY before connecting Gmail.");
        try {
            byte[] nonce = new byte[12]; random.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
            byte[] encrypted = cipher.doFinal(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(nonce.length + encrypted.length).put(nonce).put(encrypted).array());
        } catch (Exception exception) { throw new IllegalStateException("Could not secure Gmail token", exception); }
    }

    private String decrypt(String value) {
        if (key == null) throw new IllegalStateException("Set GMAIL_TOKEN_ENCRYPTION_KEY to access the saved Gmail connection.");
        try {
            byte[] bytes = Base64.getDecoder().decode(value);
            byte[] nonce = java.util.Arrays.copyOfRange(bytes, 0, 12);
            byte[] encrypted = java.util.Arrays.copyOfRange(bytes, 12, bytes.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, nonce));
            return new String(cipher.doFinal(encrypted), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception exception) { throw new IllegalStateException("Could not read saved Gmail connection", exception); }
    }

    private void requireConfigured() {
        if (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank() || key == null)
            throw new IllegalStateException("Configure GMAIL_CLIENT_ID, GMAIL_CLIENT_SECRET, and GMAIL_TOKEN_ENCRYPTION_KEY first.");
    }
}
