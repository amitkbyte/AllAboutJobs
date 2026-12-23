package com.amitkbyte.job_application_tracker.discovery.service;

import com.amitkbyte.job_application_tracker.auth.entity.AppUser;
import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;
import com.amitkbyte.job_application_tracker.discovery.dto.OpportunityResponse;
import com.amitkbyte.job_application_tracker.discovery.entity.DiscoveredJob;
import com.amitkbyte.job_application_tracker.discovery.repository.DiscoveredJobRepository;
import com.amitkbyte.job_application_tracker.resume.entity.ResumeVersion;
import com.amitkbyte.job_application_tracker.resume.repository.ResumeVersionRepository;
import com.amitkbyte.job_application_tracker.resume.service.ResumeTextExtractor;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class OpportunityDiscoveryService {
    private static final Logger log = LoggerFactory.getLogger(OpportunityDiscoveryService.class);
    private static final Pattern WORD = Pattern.compile("[a-zA-Z][a-zA-Z0-9+#.]{1,}");
    private static final Set<String> STOP = Set.of("with", "and", "the", "for", "you", "our", "are", "will", "from", "that", "this", "your", "have", "has", "not", "all", "who", "can", "their", "team", "job", "role", "work", "about", "into", "using", "what", "when", "where", "which", "while", "they", "them", "than", "then", "also", "more", "some", "such", "across", "within", "years", "year", "experience", "company", "ability", "strong", "looking", "join", "including", "responsibilities", "requirements", "skills", "preferred", "knowledge");
    private final AppUserRepository users;
    private final ResumeVersionRepository resumes;
    private final ResumeTextExtractor extractor;
    private final DiscoveredJobRepository jobs;
    private final ObjectMapper mapper;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();

    public OpportunityDiscoveryService(AppUserRepository users, ResumeVersionRepository resumes, ResumeTextExtractor extractor, DiscoveredJobRepository jobs, ObjectMapper mapper) {
        this.users = users; this.resumes = resumes; this.extractor = extractor; this.jobs = jobs; this.mapper = mapper;
    }

    @Transactional
    public List<OpportunityResponse> discover(Long userId, boolean refresh, String search, String location, String source,
                                               Integer minMatch, Instant from, Instant to, String sort) {
        AppUser user = users.findById(userId).orElseThrow();
        if (refresh && user.getPreferredCompanies() != null && !user.getPreferredCompanies().isBlank()) {
            Set<String> candidateTerms = candidateTerms(userId, user);
            for (String board : user.getPreferredCompanies().split("[,\\n;]+")) {
                try { refreshBoard(userId, board.trim(), candidateTerms); }
                catch (Exception e) { log.warn("Could not refresh career board for userId={}, board={}, reason={}", userId, safeBoard(board), e.getMessage()); }
            }
        }
        String needle = normalize(search);
        String place = normalize(location);
        String sourceFilter = normalize(source);
        return jobs.findTop500ByUserIdOrderByPostedAtDesc(userId).stream()
            .filter(job -> needle.isBlank() || containsAllWords(normalize(job.getCompany() + " " + job.getRole() + " " + job.getLocation() + " " + job.getSummary()), needle))
            .filter(job -> place.isBlank() || normalize(job.getLocation()).contains(place))
            .filter(job -> sourceFilter.isBlank() || sourceFilter.equals("all") || normalize(job.getSource()).equals(sourceFilter))
            .filter(job -> minMatch == null || job.getMatchScore() >= minMatch)
            .filter(job -> from == null || (job.getPostedAt() != null && !job.getPostedAt().isBefore(from)))
            .filter(job -> to == null || (job.getPostedAt() != null && !job.getPostedAt().isAfter(to)))
            .sorted("match".equalsIgnoreCase(sort)
                ? Comparator.comparingInt(DiscoveredJob::getMatchScore).reversed().thenComparing(DiscoveredJob::getPostedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                : Comparator.comparing(DiscoveredJob::getPostedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(OpportunityResponse::from).toList();
    }

    private void refreshBoard(Long userId, String input, Set<String> candidateTerms) throws Exception {
        Board board = parseBoard(input);
        Set<String> seenIds = new HashSet<>(jobs.findExternalIdsByUserIdAndBoardKey(userId, board.key()));
        boolean firstScan = seenIds.isEmpty();
        if (board.provider().equals("greenhouse")) {
            JsonNode root = getJson("https://boards-api.greenhouse.io/v1/boards/" + board.slug() + "/jobs");
            JsonNode postings = root.path("jobs");
            List<JsonNode> newPosts = new ArrayList<>();
            if (postings.isArray()) for (JsonNode posting : postings) {
                String externalId = board.key() + ":" + text(posting, "id");
                if (!seenIds.contains(externalId)) newPosts.add(posting);
            }
            newPosts.sort(Comparator.comparing((JsonNode item) -> parseDate(text(item, "updated_at")), Comparator.nullsLast(Comparator.reverseOrder())));
            int richDescriptionLimit = firstScan ? 25 : Integer.MAX_VALUE;
            int richDescriptions = 0;
            for (JsonNode posting : newPosts) {
                String externalId = board.key() + ":" + text(posting, "id");
                if (externalId.endsWith(":")) continue;
                String title = text(posting, "title");
                String link = text(posting, "absolute_url");
                if (title.isBlank() || link.isBlank()) continue;
                String description = "";
                if (richDescriptions < richDescriptionLimit) {
                    try { description = text(getJson("https://boards-api.greenhouse.io/v1/boards/" + board.slug() + "/jobs/" + text(posting, "id")), "content"); }
                    catch (Exception e) { log.debug("Could not read details for a new Greenhouse posting, board={}", board.key()); }
                    richDescriptions++;
                }
                Instant date = parseDate(text(posting, "updated_at"));
                String location = text(posting.path("location"), "name");
                jobs.save(new DiscoveredJob(userId, externalId, board.key(), "Greenhouse", board.company(), title,
                    emptyFallback(location, "Location not listed"), link, date, score(title, description, candidateTerms), summary(description)));
            }
            return;
        }

        if (board.provider().equals("smartrecruiters")) {
            JsonNode root = getJson("https://api.smartrecruiters.com/v1/companies/" + board.slug() + "/postings?limit=100");
            JsonNode postings = root.path("content");
            if (postings.isArray()) for (JsonNode posting : postings) {
                String externalId = board.key() + ":" + text(posting, "id");
                if (seenIds.contains(externalId)) continue;
                String title = text(posting, "name");
                String link = text(posting, "ref");
                if (title.isBlank() || link.isBlank()) continue;
                JsonNode locationNode = posting.path("location");
                String location = text(locationNode, "city");
                if (!text(locationNode, "region").isBlank()) location += (location.isBlank() ? "" : ", ") + text(locationNode, "region");
                if (!text(locationNode, "country").isBlank()) location += (location.isBlank() ? "" : ", ") + text(locationNode, "country");
                String description = text(posting.path("jobAd"), "sections");
                Instant date = parseDate(text(posting, "releasedDate"));
                jobs.save(new DiscoveredJob(userId, externalId, board.key(), "SmartRecruiters", board.company(), title,
                    emptyFallback(location, "Location not listed"), link, date, score(title, description, candidateTerms), summary(description)));
                seenIds.add(externalId);
            }
            return;
        }

        if (board.provider().equals("ashby")) {
            JsonNode root = getJson("https://api.ashbyhq.com/posting-api/job-board/" + board.slug());
            JsonNode postings = root.path("jobs");
            if (postings.isArray()) for (JsonNode posting : postings) {
                String externalId = board.key() + ":" + text(posting, "id");
                if (seenIds.contains(externalId)) continue;
                String title = text(posting, "title");
                String link = text(posting, "jobUrl");
                if (title.isBlank() || link.isBlank()) continue;
                String location = text(posting, "location");
                String description = text(posting, "descriptionPlain");
                if (description.isBlank()) description = text(posting, "descriptionHtml");
                jobs.save(new DiscoveredJob(userId, externalId, board.key(), "Ashby", board.company(), title,
                    emptyFallback(location, "Location not listed"), link, parseDate(text(posting, "publishedAt")),
                    score(title, description, candidateTerms), summary(description)));
                seenIds.add(externalId);
            }
            return;
        }

        int skip = 0;
        boolean continuePaging = true;
        while (continuePaging && skip < 5000) {
            JsonNode postings = getJson("https://api.lever.co/v0/postings/" + board.slug() + "?mode=json&skip=" + skip + "&limit=100");
            if (!postings.isArray() || postings.isEmpty()) break;
            for (JsonNode posting : postings) {
                String externalId = board.key() + ":" + text(posting, "id");
                if (seenIds.contains(externalId)) {
                    if (!firstScan) { continuePaging = false; break; }
                    continue;
                }
                String title = text(posting, "text");
                String link = text(posting, "hostedUrl");
                if (title.isBlank() || link.isBlank()) continue;
                String description = text(posting, "descriptionPlain");
                String location = text(posting.path("categories"), "location");
                jobs.save(new DiscoveredJob(userId, externalId, board.key(), "Lever", board.company(), title,
                    emptyFallback(location, "Location not listed"), link, parseMillis(posting.path("createdAt").asLong(0)),
                    score(title, description, candidateTerms), summary(description)));
                seenIds.add(externalId);
            }
            if (firstScan && continuePaging && postings.size() == 100) skip += 100;
            else break;
        }
    }

    private JsonNode getJson(String endpoint) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofSeconds(10)).header("Accept", "application/json").GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200 || response.body().length() > 5_000_000) throw new IllegalStateException("Career board returned an unavailable or oversized response");
        return mapper.readTree(response.body());
    }

    private Set<String> candidateTerms(Long userId, AppUser user) {
        String resumeText = "";
        ResumeVersion resume = resumes.findTopByUserIdOrderByUploadedAtDesc(userId).orElse(null);
        if (resume != null) try { resumeText = extractor.extract(resume); }
        catch (Exception e) { log.warn("Unable to extract resume for opportunity matching, userId={}", userId, e); }
        return keywords(resumeText + " " + nullToEmpty(user.getPreferredRoles()));
    }

    private static Board parseBoard(String input) {
        if (input.isBlank()) throw new IllegalArgumentException("Empty board URL");
        URI uri = URI.create(input.startsWith("http") ? input : "https://" + input);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        String path = uri.getPath() == null ? "" : uri.getPath();
        if (path.startsWith("/")) path = path.substring(1);
        String slug = path.split("/")[0];
        if (!slug.matches("[A-Za-z0-9_-]{1,100}")) throw new IllegalArgumentException("Career board URL needs a board name");
        String provider;
        if (host.equals("boards.greenhouse.io") || host.equals("job-boards.greenhouse.io")) provider = "greenhouse";
        else if (host.equals("jobs.lever.co")) provider = "lever";
        else if (host.equals("careers.smartrecruiters.com") || host.equals("jobs.smartrecruiters.com")) provider = "smartrecruiters";
        else if (host.equals("jobs.ashbyhq.com")) provider = "ashby";
        else throw new IllegalArgumentException("Unsupported public career board provider: " + host);
        return new Board(provider + ":" + slug, slug, slug.replace('-', ' '), provider);
    }

    private static int score(String title, String description, Set<String> candidateTerms) {
        if (candidateTerms.isEmpty()) return 0;
        Set<String> titleTerms = keywords(title);
        Set<String> descriptionTerms = keywords(description);
        double titleFit = ratio(titleTerms, candidateTerms);
        double descriptionFit = ratio(descriptionTerms, candidateTerms);
        double score = titleTerms.isEmpty() ? descriptionFit * 100 : (titleFit * 65 + descriptionFit * 35) * 100;
        return Math.max(0, Math.min(99, (int) Math.round(score)));
    }
    private static double ratio(Set<String> terms, Set<String> candidateTerms) {
        if (terms.isEmpty()) return 0;
        return (double) terms.stream().filter(candidateTerms::contains).count() / terms.size();
    }
    private static Set<String> keywords(String value) {
        Set<String> result = new HashSet<>(); var matcher = WORD.matcher(value.toLowerCase(Locale.ROOT));
        while (matcher.find()) { String word = matcher.group(); if (!STOP.contains(word) && word.length() > 2) result.add(word); }
        return result;
    }
    private static boolean containsAllWords(String haystack, String query) {
        for (String term : query.split("\\s+")) if (!haystack.contains(term)) return false;
        return true;
    }
    private static String summary(String value) {
        String clean = value == null ? "" : value.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
        return clean.length() > 4000 ? clean.substring(0, 4000) : clean;
    }
    private static String normalize(String value) { return value == null ? "" : value.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " "); }
    private static String text(JsonNode node, String key) { return node.path(key).asString(""); }
    private static Instant parseDate(String value) { try { return Instant.parse(value); } catch (Exception e) { return null; } }
    private static Instant parseMillis(long value) { return value > 0 ? Instant.ofEpochMilli(value) : null; }
    private static String nullToEmpty(String value) { return value == null ? "" : value; }
    private static String emptyFallback(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
    private static String safeBoard(String value) { return value == null ? "" : value.replaceAll("[?#].*", "").trim(); }
    private record Board(String key, String slug, String company, String provider) {}
}
