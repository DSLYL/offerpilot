package com.offerpilot.application;

import com.offerpilot.common.ApiException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {

    private final JobApplicationRepository applicationRepository;
    private final ApplicationTimelineRepository timelineRepository;

    public ApplicationService(
            JobApplicationRepository applicationRepository,
            ApplicationTimelineRepository timelineRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.timelineRepository = timelineRepository;
    }

    public List<JobApplication> list(Long userId) {
        return applicationRepository.findByUserIdOrderByUpdatedAtDesc(userId);
    }

    public JobApplication get(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "岗位不存在"));
    }

    @Transactional
    public JobApplication create(CreateApplicationRequest request) {
        JobApplication application = new JobApplication();
        application.setUserId(1L);
        application.setCompany(request.company());
        application.setTitle(request.title());
        application.setCity(request.city());
        application.setJobType(request.jobType());
        application.setSourceUrl(request.sourceUrl());
        application.setJdText(request.jdText());
        application.setStatus(request.status() == null ? ApplicationStatus.SAVED : request.status());
        application.setPriority(request.priority() == null ? Priority.MEDIUM : request.priority());
        application.setDeadline(request.deadline());
        JobApplication saved = applicationRepository.save(application);
        appendTimeline(saved.getId(), "CREATED", null, saved.getStatus(), "创建岗位卡片");
        return saved;
    }

    @Transactional
    public JobApplication edit(Long id, ApplicationController.EditApplicationRequest request) {
        JobApplication application = get(id);
        ApplicationStatus oldStatus = application.getStatus();
        if (request.company() != null) application.setCompany(request.company());
        if (request.title() != null) application.setTitle(request.title());
        if (request.city() != null) application.setCity(request.city());
        if (request.jobType() != null) application.setJobType(request.jobType());
        if (request.sourceUrl() != null) application.setSourceUrl(request.sourceUrl());
        if (request.jdText() != null) application.setJdText(request.jdText());
        if (request.status() != null) application.setStatus(request.status());
        if (request.priority() != null) application.setPriority(request.priority());
        if (request.deadline() != null) {
            application.setDeadline(request.deadline().isEmpty() ? null : LocalDate.parse(request.deadline()));
        }
        JobApplication saved = applicationRepository.save(application);
        if (request.status() != null && oldStatus != application.getStatus()) {
            appendTimeline(id, "STATUS_CHANGED", oldStatus, application.getStatus(), "手动更新状态");
        } else {
            appendTimeline(id, "EDITED", application.getStatus(), application.getStatus(), "编辑岗位信息");
        }
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        get(id);
        timelineRepository.deleteByApplicationId(id);
        applicationRepository.deleteById(id);
    }

    @Transactional
    public JobApplication updateStatus(Long id, UpdateStatusRequest request) {
        JobApplication application = get(id);
        ApplicationStatus oldStatus = application.getStatus();
        application.setStatus(request.status());
        JobApplication saved = applicationRepository.save(application);
        appendTimeline(id, "STATUS_CHANGED", oldStatus, request.status(), request.note());
        return saved;
    }

    public List<ApplicationTimeline> timeline(Long applicationId) {
        return timelineRepository.findByApplicationIdOrderByCreatedAtDesc(applicationId);
    }

    public DashboardStats stats(Long userId) {
        List<JobApplication> applications = list(userId);
        long total = applications.size();
        long interviews = applications.stream()
                .filter(item -> List.of(ApplicationStatus.FIRST_INTERVIEW, ApplicationStatus.SECOND_INTERVIEW,
                        ApplicationStatus.HR_INTERVIEW, ApplicationStatus.OFFER).contains(item.getStatus()))
                .count();
        long offers = applicationRepository.countByUserIdAndStatus(userId, ApplicationStatus.OFFER);

        List<StatusCount> statusCounts = Arrays.stream(ApplicationStatus.values())
                .map(status -> new StatusCount(status, applicationRepository.countByUserIdAndStatus(userId, status)))
                .toList();

        List<JobApplication> upcoming = applicationRepository
                .findTop8ByUserIdAndDeadlineGreaterThanEqualOrderByDeadlineAsc(userId, LocalDate.now());

        long writtenTestCount = countPastStatus(applications, ApplicationStatus.WRITTEN_TEST);
        long firstInterviewCount = countPastStatus(applications, ApplicationStatus.FIRST_INTERVIEW);
        long secondInterviewCount = countPastStatus(applications, ApplicationStatus.SECOND_INTERVIEW);
        long hrInterviewCount = countPastStatus(applications, ApplicationStatus.HR_INTERVIEW);
        long appliedCount = countPastStatus(applications, ApplicationStatus.APPLIED);

        FunnelStats funnel = new FunnelStats(
                Math.max(total, 1),
                appliedCount,
                writtenTestCount,
                firstInterviewCount,
                secondInterviewCount,
                hrInterviewCount,
                offers
        );

        List<DailyTask> todayTasks = buildTodayTasks(applications);

        return new DashboardStats(total, interviews, offers, statusCounts, upcoming, funnel, todayTasks);
    }

    private long countPastStatus(List<JobApplication> applications, ApplicationStatus threshold) {
        int thresholdOrdinal = threshold.ordinal();
        return applications.stream()
                .filter(app -> app.getStatus().ordinal() >= thresholdOrdinal
                        && app.getStatus() != ApplicationStatus.REJECTED
                        && app.getStatus() != ApplicationStatus.WITHDRAWN)
                .count();
    }

    private List<DailyTask> buildTodayTasks(List<JobApplication> applications) {
        LocalDate today = LocalDate.now();
        List<DailyTask> tasks = new java.util.ArrayList<>();

        for (JobApplication app : applications) {
            if (app.getDeadline() != null) {
                long daysUntil = ChronoUnit.DAYS.between(today, app.getDeadline());
                if (daysUntil <= 3 && daysUntil >= 0
                        && app.getStatus() != ApplicationStatus.OFFER
                        && app.getStatus() != ApplicationStatus.REJECTED
                        && app.getStatus() != ApplicationStatus.WITHDRAWN) {
                    tasks.add(new DailyTask(app.getId(), app.getCompany(), app.getTitle(),
                            "deadline", "DDL " + (daysUntil == 0 ? "今天" : daysUntil + "天后"),
                            app.getStatus().name(), app.getDeadline().toString()));
                }
            }
        }
        return tasks;
    }

    private void appendTimeline(
            Long applicationId,
            String eventType,
            ApplicationStatus fromStatus,
            ApplicationStatus toStatus,
            String note
    ) {
        ApplicationTimeline timeline = new ApplicationTimeline();
        timeline.setApplicationId(applicationId);
        timeline.setEventType(eventType);
        timeline.setFromStatus(fromStatus);
        timeline.setToStatus(toStatus);
        timeline.setNote(note);
        timelineRepository.save(timeline);
    }

    public record CreateApplicationRequest(
            String company,
            String title,
            String city,
            String jobType,
            String sourceUrl,
            String jdText,
            ApplicationStatus status,
            Priority priority,
            LocalDate deadline
    ) {
    }

    public record UpdateStatusRequest(ApplicationStatus status, String note) {
    }

    public record DashboardStats(
            long totalApplications,
            long interviewCount,
            long offerCount,
            List<StatusCount> statusCounts,
            List<JobApplication> upcomingDeadlines,
            FunnelStats funnel,
            List<DailyTask> todayTasks
    ) {
    }

    public record StatusCount(ApplicationStatus status, long count) {
    }

    public record FunnelStats(
            long total,
            long applied,
            long writtenTest,
            long firstInterview,
            long secondInterview,
            long hrInterview,
            long offer
    ) {
    }

    public record DailyTask(
            long applicationId,
            String company,
            String title,
            String taskType,
            String label,
            String status,
            String detail
    ) {
    }
}
