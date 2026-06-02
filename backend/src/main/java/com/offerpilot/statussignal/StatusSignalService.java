package com.offerpilot.statussignal;

import com.offerpilot.application.ApplicationService;
import com.offerpilot.application.ApplicationStatus;
import com.offerpilot.application.JobApplication;
import com.offerpilot.application.JobApplicationRepository;
import com.offerpilot.application.Priority;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class StatusSignalService {

    private static final List<String> FIRST_ROUNDS = List.of("初试", "一面", "第一轮");

    private static final int INTERVIEW_SILENCE_DAYS = 7;
    private static final int WRITTEN_TEST_SILENCE_DAYS = 5;
    private static final Map<String, String> CAREER_LINKS = Map.ofEntries(
            Map.entry("百度", "https://talent.baidu.com/jobs/campus"),
            Map.entry("美团", "https://zhaopin.meituan.com/web/campus"),
            Map.entry("腾讯", "https://join.qq.com"),
            Map.entry("阿里巴巴", "https://talent.alibaba.com/campus"),
            Map.entry("字节跳动", "https://jobs.bytedance.com/campus"),
            Map.entry("京东", "https://campus.jd.com"),
            Map.entry("拼多多", "https://careers.pinduoduo.com/campus"),
            Map.entry("网易", "https://campus.163.com"),
            Map.entry("华为", "https://career.huawei.com/reccampportal"),
            Map.entry("小米", "https://hr.xiaomi.com/campus"),
            Map.entry("快手", "https://campus.kuaishou.cn"),
            Map.entry("小红书", "https://job.xiaohongshu.com/campus"),
            Map.entry("滴滴", "https://campus.didiglobal.com"),
            Map.entry("大疆", "https://we.dji.com/zh-CN/campus")
    );
    private static final List<ApplicationStatus> WAITING_STATUSES = List.of(
            ApplicationStatus.WRITTEN_TEST,
            ApplicationStatus.FIRST_INTERVIEW,
            ApplicationStatus.SECOND_INTERVIEW,
            ApplicationStatus.HR_INTERVIEW
    );

    private final StatusSignalRepository signalRepository;
    private final JobApplicationRepository applicationRepository;
    private final ApplicationService applicationService;

    public StatusSignalService(
            StatusSignalRepository signalRepository,
            JobApplicationRepository applicationRepository,
            ApplicationService applicationService
    ) {
        this.signalRepository = signalRepository;
        this.applicationRepository = applicationRepository;
        this.applicationService = applicationService;
    }

    public List<StatusSignal> recent(Long userId) {
        return signalRepository.findTop12ByUserIdOrderByReceivedAtDesc(userId);
    }

    public List<StatusSignal> applicationSignals(Long applicationId) {
        return signalRepository.findByApplicationIdOrderByReceivedAtDesc(applicationId);
    }

    public SignalStats stats(Long userId) {
        List<StatusSignal> recentSignals = recent(userId);
        return new SignalStats(
                signalRepository.countByUserId(userId),
                signalRepository.countRoundOutcome(userId, FIRST_ROUNDS, SignalOutcome.PASSED),
                signalRepository.countRoundOutcome(userId, FIRST_ROUNDS, SignalOutcome.FAILED),
                signalRepository.countByUserIdAndOutcome(userId, SignalOutcome.OFFERED),
                signalRepository.countByUserIdAndOutcome(userId, SignalOutcome.FAILED),
                signalRepository.countByUserIdAndOutcome(userId, SignalOutcome.INVITED),
                signalRepository.countRoundOutcome(userId, List.of("笔试"), SignalOutcome.PASSED),
                signalRepository.countRoundOutcome(userId, List.of("笔试"), SignalOutcome.FAILED),
                recentSignals,
                staleApplications(1L)
        );
    }

    @Transactional
    public StatusSignal ingest(IngestSignalRequest request) {
        String subject = clean(request.subject());
        String content = clean(request.content());
        String sender = clean(request.sender());
        String contentHash = hash(subject, sender, content);

        if (signalRepository.existsByContentHash(contentHash)) {
            return signalRepository.findByContentHash(contentHash).orElseThrow();
        }

        String fullText = subject + "\n" + content;
        ParsedSignal parsed = parse(fullText);
        Optional<JobApplication> matched = matchApplication(request.applicationId(), fullText);
        ApplicationStatus suggestedStatus = suggestStatus(parsed, matched.map(JobApplication::getStatus).orElse(null));

        StatusSignal signal = new StatusSignal();
        signal.setUserId(1L);
        signal.setSourceType(request.sourceType() == null ? SignalSourceType.MANUAL : request.sourceType());
        signal.setSender(sender);
        signal.setSubject(subject);
        signal.setContent(content);
        signal.setContentHash(contentHash);
        signal.setDetectedRound(parsed.roundName());
        signal.setDetectedCompany(parsed.detectedCompany());
        signal.setOutcome(parsed.outcome());
        signal.setSuggestedStatus(suggestedStatus);
        signal.setReceivedAt(request.receivedAt() == null ? Instant.now() : request.receivedAt());
        signal.setProcessedAt(Instant.now());

        matched.ifPresent(application -> {
            signal.setApplicationId(application.getId());
            if (signal.getDetectedCompany() == null) {
                signal.setDetectedCompany(application.getCompany());
            }
        });
        signal.setConfidence(confidence(parsed, matched.isPresent(), suggestedStatus));

        if (matched.isPresent() && suggestedStatus != null && shouldApply(matched.get().getStatus(), suggestedStatus)) {
            JobApplication application = matched.get();
            applicationService.updateStatus(
                    application.getId(),
                    new ApplicationService.UpdateStatusRequest(
                            suggestedStatus,
                            "从" + label(signal.getSourceType()) + "识别：" + buildTimelineNote(signal)
                    )
            );
            signal.setAutoApplied(true);
        }

        if (matched.isEmpty() && shouldCreateApplication(signal)) {
            JobApplication application = createApplicationForSignal(signal);
            signal.setApplicationId(application.getId());
            signal.setAutoApplied(true);
            signal.setConfidence(Math.min(signal.getConfidence() + 15, 100));
        }

        return signalRepository.save(signal);
    }

    @Transactional
    public StatusSignal correct(Long signalId) {
        StatusSignal signal = signalRepository.findById(signalId)
                .orElseThrow(() -> new IllegalArgumentException("信号不存在"));
        signal.setCorrected(true);
        signal.setOutcome(SignalOutcome.UNKNOWN);
        signal.setSuggestedStatus(null);
        signal.setConfidence(0);
        return signalRepository.save(signal);
    }

    @Transactional
    public JobApplication createApplicationFromSignal(Long signalId) {
        StatusSignal signal = signalRepository.findById(signalId)
                .orElseThrow(() -> new IllegalArgumentException("信号不存在"));
        if (signal.getApplicationId() != null) {
            return applicationRepository.findById(signal.getApplicationId())
                    .orElseThrow(() -> new IllegalArgumentException("关联岗位不存在"));
        }

        JobApplication application = createApplicationForSignal(signal);

        signal.setApplicationId(application.getId());
        signal.setAutoApplied(true);
        signalRepository.save(signal);
        return application;
    }

    public List<StaleApplication> staleApplications(Long userId) {
        List<JobApplication> waiting = applicationRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .filter(app -> WAITING_STATUSES.contains(app.getStatus()))
                .toList();

        List<StatusSignal> allSignals = signalRepository.findTop12ByUserIdOrderByReceivedAtDesc(userId);
        Map<Long, Optional<StatusSignal>> latestSignalByApp = waiting.stream()
                .collect(Collectors.toMap(
                        app -> app.getId(),
                        app -> allSignals.stream()
                                .filter(s -> app.getId().equals(s.getApplicationId()))
                                .max(Comparator.comparing(StatusSignal::getReceivedAt))
                ));

        Instant now = Instant.now();
        return waiting.stream()
                .map(app -> {
                    Optional<StatusSignal> latestSignal = latestSignalByApp.get(app.getId());
                    Instant lastActivity = latestSignal
                            .map(StatusSignal::getReceivedAt)
                            .orElse(app.getUpdatedAt());
                    int thresholdDays = app.getStatus() == ApplicationStatus.WRITTEN_TEST
                            ? WRITTEN_TEST_SILENCE_DAYS
                            : INTERVIEW_SILENCE_DAYS;
                    long daysSinceLastActivity = ChronoUnit.DAYS.between(lastActivity, now);
                    if (daysSinceLastActivity >= thresholdDays) {
                        return new StaleApplication(
                                app.getId(), app.getCompany(), app.getTitle(),
                                app.getStatus().name(), (int) daysSinceLastActivity, thresholdDays,
                                lastActivity.toString()
                        );
                    }
                    return null;
                })
                .filter(s -> s != null)
                .sorted(Comparator.comparingInt(StaleApplication::daysSinceActivity).reversed())
                .toList();
    }

    private ParsedSignal parse(String rawText) {
        String text = rawText == null ? "" : rawText.toLowerCase(Locale.ROOT);
        SignalOutcome outcome = detectOutcome(text);
        String roundName = detectRound(text);
        String detectedCompany = detectCompany(rawText == null ? "" : rawText);
        return new ParsedSignal(roundName, outcome, detectedCompany);
    }

    private Optional<JobApplication> matchApplication(Long explicitApplicationId, String rawText) {
        if (explicitApplicationId != null) {
            return applicationRepository.findById(explicitApplicationId);
        }
        String text = rawText == null ? "" : rawText.toLowerCase(Locale.ROOT);
        return applicationRepository.findByUserIdOrderByUpdatedAtDesc(1L).stream()
                .filter(application -> text.contains(application.getCompany().toLowerCase(Locale.ROOT)))
                .max(Comparator.comparing(JobApplication::getUpdatedAt));
    }

    private SignalOutcome detectOutcome(String text) {
        if (containsAny(text, "未通过", "不通过", "未能通过", "很遗憾", "遗憾通知",
                "暂不匹配", "不合适", "未录用", "没有通过", "未能进入")) {
            return SignalOutcome.FAILED;
        }
        if (containsOfferKeyword(text) || containsAny(text, "录用", "拟录用", "录取", "意向书", "录用函")) {
            return SignalOutcome.OFFERED;
        }
        if (containsAny(text, "邀请", "安排", "参加", "点击确认是否参加")
                && containsAny(text, "笔试", "测评", "在线测试", "线上笔试", "机试")) {
            return SignalOutcome.INVITED;
        }
        if (containsAny(text, "笔试通过", "测评通过", "在线测试通过", "机试通过",
                "笔试成绩合格", "进入面试", "进入下一轮", "晋级")) {
            return SignalOutcome.PASSED;
        }
        if (containsAny(text, "恭喜", "通过", "进入后续")) {
            return SignalOutcome.PASSED;
        }
        if (containsAny(text, "邀请", "安排", "参加", "面试通知", "笔试通知", "测评通知",
                "在线测试", "线上笔试", "机试通知")) {
            return SignalOutcome.INVITED;
        }
        return SignalOutcome.UNKNOWN;
    }

    private String detectRound(String text) {
        if (containsAny(text, "投递成功", "投递完成", "申请成功", "申请已提交", "网申成功",
                "简历已投递", "简历已提交", "简历已接收", "已收到你的简历", "已收到您的简历",
                "感谢你的投递", "感谢您的投递")) {
            return "投递";
        }
        if (containsAny(text, "hr面", "hr 面", "hr访谈", "hr 访谈", "终面", "hr面试")) {
            return "HR 面";
        }
        if (containsAny(text, "三面", "第三轮", "交叉面", "加面")) {
            return "三面";
        }
        if (containsAny(text, "一面", "初试", "第一轮", "技术初面")) {
            return text.contains("初试") ? "初试" : "一面";
        }
        if (containsAny(text, "二面", "第二轮", "复试")) {
            return "二面";
        }
        if (containsAny(text, "笔试", "测评", "在线测试", "机试", "线上笔试")) {
            return "笔试";
        }
        if (containsAny(text, "offer", "录用", "拟录用", "意向书")) {
            return "Offer";
        }
        if (containsAny(text, "群面", "无领导", "小组讨论")) {
            return "群面";
        }
        return "未知";
    }

    private String detectCompany(String rawText) {
        String text = rawText == null ? "" : rawText;
        String lowerText = text.toLowerCase(Locale.ROOT);
        String[] companies = {"腾讯", "阿里巴巴", "字节跳动", "美团", "百度", "京东", "拼多多",
                "网易", "华为", "小米", "快手", "小红书", "滴滴", "蚂蚁", "蔚来", "理想",
                "小鹏", "商汤", "旷视", "科大讯飞", "海康威视", "大疆", "哔哩哔哩", "携程",
                "去哪儿", "贝壳", "zoom", "shopee", "虾皮"};
        for (String company : companies) {
            if (lowerText.contains(company.toLowerCase(Locale.ROOT))) {
                return company;
            }
        }

        String extracted = extractCompanyByPattern(text);
        if (extracted != null) {
            return extracted;
        }

        return null;
    }

    private String extractCompanyByPattern(String text) {
        String[] patterns = {
                "(?:公司名称|招聘单位|应聘公司|投递公司|所属公司)\\s*[:：]\\s*([\\p{IsHan}A-Za-z0-9（）()·&.+\\-]{2,30})",
                "【([\\p{IsHan}A-Za-z0-9（）()·&.+\\-]{2,30})】\\s*(?:招聘|校招|实习|笔试|面试|录用|通知|投递|申请)",
                "([\\p{IsHan}A-Za-z0-9（）()·&.+\\-]{2,30})\\s*(?:招聘|校招|校园招聘|实习招聘|笔试通知|面试通知|录用通知|结果通知|投递成功|申请成功|简历已接收)"
        };

        for (String pattern : patterns) {
            Matcher matcher = Pattern.compile(pattern).matcher(text);
            if (matcher.find()) {
                String candidate = cleanCompanyName(matcher.group(1));
                if (isLikelyCompanyName(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private String cleanCompanyName(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replaceAll("^(来自|关于|恭喜|您好|你好)", "")
                .replaceAll("(股份)?有限公司$", "")
                .trim();
    }

    private boolean isLikelyCompanyName(String value) {
        if (!StringUtils.hasText(value) || value.length() < 2 || value.length() > 30) {
            return false;
        }
        return !containsAny(value.toLowerCase(Locale.ROOT),
                "同学", "您好", "你好", "感谢", "笔试", "面试", "通知", "结果", "进入", "通过",
                "招聘", "校招", "实习", "岗位", "简历");
    }

    private ApplicationStatus suggestStatus(ParsedSignal parsed, ApplicationStatus currentStatus) {
        if (parsed.outcome() == SignalOutcome.FAILED) {
            return ApplicationStatus.REJECTED;
        }
        if (parsed.outcome() == SignalOutcome.OFFERED) {
            return ApplicationStatus.OFFER;
        }
        return switch (parsed.roundName()) {
            case "投递" -> ApplicationStatus.APPLIED;
            case "笔试" -> parsed.outcome() == SignalOutcome.PASSED
                    ? ApplicationStatus.FIRST_INTERVIEW
                    : parsed.outcome() == SignalOutcome.INVITED
                            ? ApplicationStatus.WRITTEN_TEST
                            : null;
            case "初试", "一面" -> parsed.outcome() == SignalOutcome.PASSED
                    ? ApplicationStatus.SECOND_INTERVIEW
                    : parsed.outcome() == SignalOutcome.INVITED
                            ? ApplicationStatus.FIRST_INTERVIEW
                            : null;
            case "二面" -> parsed.outcome() == SignalOutcome.PASSED
                    ? ApplicationStatus.HR_INTERVIEW
                    : parsed.outcome() == SignalOutcome.INVITED
                            ? ApplicationStatus.SECOND_INTERVIEW
                            : null;
            case "三面" -> parsed.outcome() == SignalOutcome.PASSED
                    ? ApplicationStatus.HR_INTERVIEW
                    : parsed.outcome() == SignalOutcome.INVITED
                            ? ApplicationStatus.SECOND_INTERVIEW
                            : null;
            case "群面" -> parsed.outcome() == SignalOutcome.PASSED
                    ? ApplicationStatus.FIRST_INTERVIEW
                    : null;
            case "HR 面" -> parsed.outcome() == SignalOutcome.PASSED
                    ? ApplicationStatus.OFFER
                    : null;
            default -> null;
        };
    }

    private boolean shouldCreateApplication(StatusSignal signal) {
        return StringUtils.hasText(signal.getDetectedCompany())
                && signal.getSuggestedStatus() != null
                && !signal.isCorrected();
    }

    private JobApplication createApplicationForSignal(StatusSignal signal) {
        String company = StringUtils.hasText(signal.getDetectedCompany()) ? signal.getDetectedCompany() : "未知公司";
        ApplicationStatus status = signal.getSuggestedStatus() == null
                ? ApplicationStatus.APPLIED
                : signal.getSuggestedStatus();
        return applicationService.create(new ApplicationService.CreateApplicationRequest(
                company,
                titleFromSignal(signal, company),
                null,
                "邮箱导入",
                careerUrl(company).orElse(null),
                signal.getContent(),
                status,
                Priority.MEDIUM,
                null
        ));
    }

    private boolean shouldApply(ApplicationStatus current, ApplicationStatus suggested) {
        if (current == ApplicationStatus.OFFER || current == ApplicationStatus.REJECTED
                || current == ApplicationStatus.WITHDRAWN) {
            return false;
        }
        if (suggested == ApplicationStatus.OFFER || suggested == ApplicationStatus.REJECTED) {
            return true;
        }
        return rank(suggested) >= rank(current);
    }

    private int rank(ApplicationStatus status) {
        return switch (status) {
            case SAVED -> 0;
            case PREPARING -> 1;
            case APPLIED -> 2;
            case WRITTEN_TEST -> 3;
            case FIRST_INTERVIEW -> 4;
            case SECOND_INTERVIEW -> 5;
            case HR_INTERVIEW -> 6;
            case OFFER -> 7;
            case REJECTED, WITHDRAWN -> 8;
        };
    }

    private int confidence(ParsedSignal parsed, boolean matchedApplication, ApplicationStatus suggestedStatus) {
        int score = 20;
        if (matchedApplication) {
            score += 35;
        }
        if (parsed.outcome() != SignalOutcome.UNKNOWN) {
            score += 25;
        }
        if (!"未知".equals(parsed.roundName())) {
            score += 10;
        }
        if (suggestedStatus != null) {
            score += 10;
        }
        return Math.min(score, 100);
    }

    private String buildTimelineNote(StatusSignal signal) {
        String round = "未知".equals(signal.getDetectedRound()) ? "投递状态" : signal.getDetectedRound();
        return round + " " + switch (signal.getOutcome()) {
            case INVITED -> "收到通知";
            case PASSED -> "结果通过";
            case FAILED -> "结果未通过";
            case OFFERED -> "收到 Offer";
            case UNKNOWN -> "有新消息";
        };
    }

    private Optional<String> careerUrl(String company) {
        if (!StringUtils.hasText(company)) {
            return Optional.empty();
        }
        return CAREER_LINKS.entrySet().stream()
                .filter(entry -> company.contains(entry.getKey()) || entry.getKey().contains(company))
                .map(Map.Entry::getValue)
                .findFirst();
    }

    private String titleFromSignal(StatusSignal signal, String company) {
        String subject = clean(signal.getSubject());
        if (StringUtils.hasText(subject)) {
            String title = subject
                    .replace(company, "")
                    .replaceAll("【|】", "")
                    .replaceAll("(?i)offerpilot", "")
                    .replaceAll("[-_—|｜]+", " ")
                    .replaceAll("\\s{2,}", " ")
                    .trim();
            if (StringUtils.hasText(title)) {
                return truncate(title, 80);
            }
        }

        String round = "未知".equals(signal.getDetectedRound()) ? "投递通知" : signal.getDetectedRound();
        return company + " " + round;
    }

    private String label(SignalSourceType sourceType) {
        return switch (sourceType) {
            case EMAIL -> "邮件";
            case SMS -> "短信";
            case WEBHOOK -> "Webhook";
            case MANUAL -> "手动导入";
        };
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private boolean containsOfferKeyword(String text) {
        return text.matches("(?s).*(^|[^a-z0-9])offer([^a-z0-9]|$).*");
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String hash(String subject, String sender, String content) {
        String normalized = (subject + "|" + sender + "|" + truncate(content, 500))
                .toLowerCase(Locale.ROOT).trim();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalized.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(normalized.hashCode());
        }
    }

    private String truncate(String value, int maxLen) {
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }

    private record ParsedSignal(String roundName, SignalOutcome outcome, String detectedCompany) {
    }

    public record IngestSignalRequest(
            SignalSourceType sourceType,
            Long applicationId,
            String sender,
            String subject,
            String content,
            Instant receivedAt
    ) {
    }

    public record SignalStats(
            long totalSignals,
            long firstRoundPassed,
            long firstRoundFailed,
            long offersDetected,
            long rejectionsDetected,
            long invitationsDetected,
            long writtenTestPassed,
            long writtenTestFailed,
            List<StatusSignal> recentSignals,
            List<StaleApplication> staleApplications
    ) {
    }

    public record StaleApplication(
            long applicationId,
            String company,
            String title,
            String status,
            int daysSinceActivity,
            int thresholdDays,
            String lastActivityAt
    ) {
    }
}
