package com.offerpilot.common;

import com.offerpilot.application.ApplicationService;
import com.offerpilot.application.ApplicationStatus;
import com.offerpilot.application.JobApplication;
import com.offerpilot.application.JobApplicationRepository;
import com.offerpilot.application.Priority;
import com.offerpilot.statussignal.SignalOutcome;
import com.offerpilot.statussignal.SignalSourceType;
import com.offerpilot.statussignal.StatusSignal;
import com.offerpilot.statussignal.StatusSignalRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DemoDataInitializer implements CommandLineRunner {

    private final JobApplicationRepository applicationRepository;
    private final ApplicationService applicationService;
    private final StatusSignalRepository signalRepository;

    public DemoDataInitializer(
            JobApplicationRepository applicationRepository,
            ApplicationService applicationService,
            StatusSignalRepository signalRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.applicationService = applicationService;
        this.signalRepository = signalRepository;
    }

    @Override
    public void run(String... args) {
        if (applicationRepository.count() == 0) {
            create("腾讯", "Java 后端开发实习生", "深圳", "实习",
                    "负责业务后端开发，要求 Java/Spring Boot 基础，熟悉 MySQL、Redis，了解高并发系统设计和工程化落地。",
                    ApplicationStatus.APPLIED, Priority.HIGH, LocalDate.now().plusDays(10));

            JobApplication baidu = create("百度", "Java 后端研发工程师（校招）", "北京", "校招",
                    "参与后端系统研发，要求 Java 基础扎实，熟悉 JVM、并发、MySQL、Redis、微服务，有高可用系统实践优先。",
                    ApplicationStatus.WRITTEN_TEST, Priority.HIGH, LocalDate.now().plusDays(5));

            create("字节跳动", "后端开发实习生", "北京", "实习",
                    "抖音电商后端开发，要求熟悉 Java/Golang，MySQL/Redis 扎实，有分布式系统经验优先。",
                    ApplicationStatus.PREPARING, Priority.MEDIUM, LocalDate.now().plusDays(21));

            create("美团", "后端研发工程师", "上海", "校招",
                    "美团到店后端研发，要求 Java 基础好，熟悉 Spring、MySQL、Redis、MQ，有高并发经验优先。",
                    ApplicationStatus.FIRST_INTERVIEW, Priority.HIGH, LocalDate.now().plusDays(7));

            create("阿里巴巴", "Java 研发工程师", "杭州", "校招",
                    "淘宝/天猫后端，要求 Java 基础，熟悉分布式，了解微服务，有中间件经验优先。",
                    ApplicationStatus.SECOND_INTERVIEW, Priority.HIGH, LocalDate.now().plusDays(3));

            create("小红书", "后端开发实习生", "上海", "实习",
                    "社区后端开发，要求 Java/Go，熟悉 MySQL/Redis，有社交产品相关项目优先。",
                    ApplicationStatus.HR_INTERVIEW, Priority.MEDIUM, LocalDate.now().plusDays(14));

            create("华为", "软件开发工程师", "深圳", "校招",
                    "鸿蒙生态后端研发，要求 Java/C++ 基础扎实，熟悉数据结构与算法，有操作系统相关背景优先。",
                    ApplicationStatus.OFFER, Priority.HIGH, LocalDate.now().plusDays(30));

            JobApplication netease = create("网易", "Java 后端实习生", "广州", "实习",
                    "网易云音乐后端，要求 Java/Spring Boot，MySQL/Redis 熟练，有音视频处理经验优先。",
                    ApplicationStatus.REJECTED, Priority.LOW, LocalDate.now().plusDays(18));

            create("快手", "后端开发实习生", "北京", "实习",
                    "快手主站后端，要求 Java 基础好，MySQL/Redis/Kafka 熟悉，有实时计算经验优先。",
                    ApplicationStatus.SAVED, Priority.LOW, LocalDate.now().plusDays(35));

            create("拼多多", "Java 后端研发", "上海", "校招",
                    "电商后端研发，要求 Java/Spring Boot，MySQL 数据库优化，有高并发经验优先。",
                    ApplicationStatus.WITHDRAWN, Priority.LOW, LocalDate.now().plusDays(60));

            addSignal(baidu, SignalSourceType.EMAIL, "campus@baidu.com", "百度校招笔试通知",
                    "同学你好，你已进入百度校招在线笔试环节，请于 48 小时内完成。", "笔试", SignalOutcome.INVITED, 85);

            addSignal(baidu, SignalSourceType.EMAIL, "campus-noreply@baidu.com", "百度笔试结果通知",
                    "恭喜你通过百度校招在线笔试！我们将尽快安排面试。", "笔试", SignalOutcome.PASSED, 92);

            addSignal(netease, SignalSourceType.EMAIL, "hr-noreply@163.com", "网易面试结果通知",
                    "很遗憾，你未能通过此次面试。感谢你对网易的关注。", "一面", SignalOutcome.FAILED, 90);

        }
    }

    private JobApplication create(String company, String title, String city, String jobType,
                                   String jdText, ApplicationStatus status, Priority priority, LocalDate deadline) {
        return applicationService.create(new ApplicationService.CreateApplicationRequest(
                company, title, city, jobType,
                "https://campus." + companyToDomain(company) + "/jobs",
                jdText, status, priority, deadline
        ));
    }

    private String companyToDomain(String company) {
        return switch (company) {
            case "腾讯" -> "qq.com";
            case "百度" -> "baidu.com";
            case "字节跳动" -> "bytedance.com";
            case "美团" -> "meituan.com";
            case "阿里巴巴" -> "alibaba.com";
            case "小红书" -> "xiaohongshu.com";
            case "华为" -> "huawei.com";
            case "网易" -> "163.com";
            case "快手" -> "kuaishou.com";
            case "拼多多" -> "pinduoduo.com";
            default -> "example.com";
        };
    }

    private void addSignal(JobApplication app, SignalSourceType sourceType, String sender,
                            String subject, String content, String detectedRound,
                            SignalOutcome outcome, int confidence) {
        StatusSignal signal = new StatusSignal();
        signal.setUserId(1L);
        signal.setApplicationId(app.getId());
        signal.setSourceType(sourceType);
        signal.setSender(sender);
        signal.setSubject(subject);
        signal.setContent(content);
        signal.setDetectedCompany(app.getCompany());
        signal.setDetectedRound(detectedRound);
        signal.setOutcome(outcome);
        signal.setConfidence(confidence);
        signal.setReceivedAt(Instant.now().minus(1, ChronoUnit.DAYS));
        signal.setProcessedAt(Instant.now().minus(1, ChronoUnit.DAYS));
        signal.setContentHash(Integer.toHexString((subject + content).hashCode()));
        signalRepository.save(signal);
    }

}
