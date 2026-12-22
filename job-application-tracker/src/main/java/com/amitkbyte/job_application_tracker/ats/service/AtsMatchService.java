package com.amitkbyte.job_application_tracker.ats.service;

import com.amitkbyte.job_application_tracker.ats.dto.AtsDtos.MatchRequest;
import com.amitkbyte.job_application_tracker.ats.dto.AtsDtos.ReportResponse;
import com.amitkbyte.job_application_tracker.ats.entity.AtsReport;
import com.amitkbyte.job_application_tracker.ats.repository.AtsReportRepository;
import com.amitkbyte.job_application_tracker.auth.entity.AppUser;
import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;
import com.amitkbyte.job_application_tracker.auth.service.AuthService;
import com.amitkbyte.job_application_tracker.resume.entity.ResumeVersion;
import com.amitkbyte.job_application_tracker.resume.repository.ResumeVersionRepository;
import com.amitkbyte.job_application_tracker.resume.service.ResumeTextExtractor;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class AtsMatchService {
    private static final Logger log = LoggerFactory.getLogger(AtsMatchService.class);
    private static final int MAX_SOURCE_BYTES = 1_500_000;
    private static final int MAX_RESUME_CHARS = 150_000;
    private static final Set<String> STOP_WORDS = Set.copyOf(java.util.Arrays.asList(("about above across after all also an and any are as at be because been before being below between both but by can could did do does doing down during each either else enough especially etc even ever every few for from further get got had has have having he her here hers herself him himself his how however i if in into is it its itself just like may me might more most must my myself neither no nor not of off on once one only or other our ours ourselves out over own per same she should since so some such than that the their theirs them themselves then there these they this those through to too under until up use used using very was we were what when where whether which while who whom why will with would you your yours yourself yourselves ability able according across action actual added additional advanced affect analysis analyze apply approach area around based better build business capability career client coach code collaboration common communicate community company complex computer concept contribute core create created critical current customer data day decision deep degree deliver design development different diverse document effective effort enable end environment excellent experience expertise face field final first fix follow formal free full future goal grow guide hand hard help high however idea impact important improve include including individual industry innovate insight integration interview issue job knowledge lead learn level life long look manage management member mission model modern multiple need new next now number objective offer office operation opportunity organization partner passion performance person plan position practice present previous process project provide quality quickly quickly rather real reason recent record reduce related relevant requirement resume result role safe say scope search see service set show skill solution solve somebody state strategy strong structure success support system take task team technical technology thing time tool track training translate travel true turn understand use user value various want way work working world year").split(" ")));
    private final AppUserRepository users;
    private final ResumeVersionRepository resumes;
    private final AtsReportRepository reports;
    private final ResumeTextExtractor extractor;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();

    public AtsMatchService(AppUserRepository users, ResumeVersionRepository resumes, AtsReportRepository reports, ResumeTextExtractor extractor) {
        this.users = users; this.resumes = resumes; this.reports = reports; this.extractor = extractor;
    }

    public List<ReportResponse> history(Authentication authentication) {
        return reports.findAllByUserIdOrderByCreatedAtDesc(currentUser(authentication).getId()).stream().map(ReportResponse::from).toList();
    }
    public ReportResponse get(Long id, Authentication authentication) {
        return ReportResponse.from(reports.findByIdAndUserId(id, currentUser(authentication).getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ATS report not found")));
    }

    @Transactional
    public ReportResponse match(MatchRequest request, Authentication authentication) {
        AppUser user = currentUser(authentication);
        log.info("ats.match.started userId={} resumeVersionId={} descriptionCharacters={} jobUrlProvided={}",
            user.getId(), request.resumeVersionId(), request.jobDescription() == null ? 0 : request.jobDescription().length(),
            request.jobUrl() != null && !request.jobUrl().isBlank());
        ResumeVersion resume = resumes.findByIdAndUserId(request.resumeVersionId(), user.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume version not found"));
        String description = request.jobDescription() == null ? "" : request.jobDescription().trim();
        if (description.isBlank() && request.jobUrl() != null && !request.jobUrl().isBlank()) description = fetchDescription(request.jobUrl().trim());
        log.info("ats.match.input_ready userId={} resumeVersionId={} descriptionCharacters={}", user.getId(), resume.getId(), description.length());
        if (description.length() < 80) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a fuller job description or a URL with readable job details (at least 80 characters). You can paste the description when the page blocks automated access.");
        String resumeText;
        try { resumeText = extractor.extract(resume); }
        catch (IOException e) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Could not read this resume. Upload a text-based PDF or DOCX and try again.", e); }
        if (resumeText == null || resumeText.isBlank()) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "This resume has no extractable text. Scanned image-only PDFs are not supported yet.");
        if (resumeText.length() > MAX_RESUME_CHARS) resumeText = resumeText.substring(0, MAX_RESUME_CHARS);
        log.info("ats.match.resume_extracted userId={} resumeVersionId={} resumeCharacters={}", user.getId(), resume.getId(), resumeText.length());
        MatchResult result = calculate(resumeText, description);
        String title = request.jobTitle() == null || request.jobTitle().isBlank() ? inferTitle(description) : request.jobTitle().trim();
        AtsReport report = reports.save(new AtsReport(user.getId(), resume.getId(), resume.getOriginalName(), title,
            blankToNull(request.jobUrl()), result.score(), result.coverage(), lines(result.matched()), lines(result.missing()),
            lines(result.strengths()), lines(result.recommendations()), result.summary()));
        log.info("ats.match.completed userId={} reportId={} score={} keywordCoverage={}", user.getId(), report.getId(), result.score(), result.coverage());
        return ReportResponse.from(report);
    }

    private String fetchDescription(String rawUrl) {
        URI uri;
        try { uri = URI.create(rawUrl); } catch (IllegalArgumentException e) { throw badUrl(); }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        log.info("ats.job_page_fetch.started host={} scheme={}", uri.getHost(), scheme);
        int port = uri.getPort();
        if ((!scheme.equals("http") && !scheme.equals("https")) || uri.getHost() == null || uri.getUserInfo() != null ||
                (port != -1 && port != 80 && port != 443) || uri.getHost().equalsIgnoreCase("localhost") || uri.getHost().endsWith(".local") || uri.getHost().endsWith(".internal")) throw badUrl();
        try {
            for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress() || address.isSiteLocalAddress() || address.isMulticastAddress()) throw badUrl();
            }
            HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).header("User-Agent", "CleanFeed-ATS/1.0").header("Accept", "text/html,text/plain,application/xhtml+xml").GET().build();
            HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                response.body().close();
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not fetch the job page. Paste the job description instead.");
            }
            String type = response.headers().firstValue("Content-Type").orElse("text/html").toLowerCase(Locale.ROOT);
            if (!type.contains("text/html") && !type.contains("text/plain") && !type.contains("application/xhtml+xml")) {
                response.body().close();
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The URL did not return a readable web page. Paste the job description instead.");
            }
            try (InputStream body = response.body()) {
                byte[] bytes = body.readNBytes(MAX_SOURCE_BYTES + 1);
                if (bytes.length > MAX_SOURCE_BYTES) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The job page is too large to analyze. Paste the job description instead.");
                String html = new String(bytes, StandardCharsets.UTF_8);
                String extracted = type.contains("text/plain") ? html : cleanHtml(html);
                log.info("ats.job_page_fetch.completed host={} responseBytes={} extractedCharacters={}", uri.getHost(), bytes.length, extracted.length());
                return extracted;
            }
        } catch (ResponseStatusException e) { throw e; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fetching the job page was interrupted.", e); }
        catch (IOException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not fetch the job page. Paste the job description instead.", e); }
    }

    private static MatchResult calculate(String resume, String description) {
        Set<String> resumeWords = tokenize(resume);
        Map<String, Integer> frequency = new HashMap<>();
        for (String word : description.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+")) if (word.length() > 2 && !STOP_WORDS.contains(word)) frequency.merge(word, 1, Integer::sum);
        List<String> keywords = frequency.keySet().stream().sorted(Comparator.<String>comparingInt(frequency::get).reversed().thenComparing(Comparator.naturalOrder())).limit(30).toList();
        if (keywords.size() < 4) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The job description does not contain enough readable role requirements to compare.");
        List<String> matched = keywords.stream().filter(resumeWords::contains).toList();
        List<String> missing = keywords.stream().filter(word -> !resumeWords.contains(word)).toList();
        int coverage = (int) Math.round((matched.size() * 100.0) / keywords.size());
        String lowerResume = resume.toLowerCase(Locale.ROOT);
        List<String> sections = new ArrayList<>();
        for (String section : List.of("experience", "education", "skills", "projects", "summary")) if (lowerResume.contains(section)) sections.add(section);
        int score = Math.min(100, Math.max(0, (int) Math.round(coverage * .8 + Math.min(5, sections.size()) * 4.0)));
        List<String> strengths = new ArrayList<>();
        strengths.add("Matched " + matched.size() + " of " + keywords.size() + " prioritized job keywords.");
        if (!sections.isEmpty()) strengths.add("Resume includes recognizable " + String.join(", ", sections) + " sections.");
        List<String> recommendations = new ArrayList<>();
        if (!missing.isEmpty()) recommendations.add("Add evidence for these job terms where accurate: " + String.join(", ", missing.stream().limit(8).toList()) + ".");
        if (!lowerResume.contains("result") && !lowerResume.contains("increased") && !lowerResume.contains("reduced")) recommendations.add("Add measurable outcomes to experience bullets to make impact easier for ATS systems to identify.");
        if (recommendations.isEmpty()) recommendations.add("Tailor the summary and first experience bullets to the role's top requirements.");
        String summary = score >= 75 ? "Strong keyword alignment. Review the missing terms and make sure relevant experience is easy to find." : score >= 50 ? "Moderate alignment. Tailor the resume to the role and make related skills and results more explicit." : "Limited keyword alignment. Review the role requirements and add relevant evidence where it accurately reflects your experience.";
        return new MatchResult(score, coverage, matched, missing, strengths, recommendations, summary);
    }

    private static Set<String> tokenize(String text) {
        return Pattern.compile("[a-z][a-z0-9+#.]{2,}").matcher(text.toLowerCase(Locale.ROOT)).results().map(java.util.regex.MatchResult::group)
            .filter(word -> !STOP_WORDS.contains(word)).collect(Collectors.toCollection(HashSet::new));
    }
    private AppUser currentUser(Authentication authentication) {
        return users.findByEmail(AuthService.normalizeEmail(authentication.getName())).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User no longer exists"));
    }
    private static String cleanHtml(String html) {
        return html.replaceAll("(?is)<(script|style|noscript)[^>]*>.*?</\\1>", " ").replaceAll("(?s)<!--.*?-->", " ").replaceAll("(?s)<[^>]+>", " ")
            .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replaceAll("\\s+", " ").trim();
    }
    private static String inferTitle(String description) {
        String first = description.lines().map(String::trim).filter(line -> !line.isBlank()).findFirst().orElse("Job match");
        return first.length() > 200 ? first.substring(0, 200) : first;
    }
    private static String lines(List<String> values) { return String.join("\n", values); }
    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static ResponseStatusException badUrl() { return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a public HTTP or HTTPS job page URL without credentials or a custom port."); }
    private record MatchResult(int score, int coverage, List<String> matched, List<String> missing, List<String> strengths, List<String> recommendations, String summary) {}
}
