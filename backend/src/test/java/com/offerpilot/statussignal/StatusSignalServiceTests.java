package com.offerpilot.statussignal;

import static org.assertj.core.api.Assertions.assertThat;

import com.offerpilot.application.ApplicationStatus;
import com.offerpilot.application.JobApplication;
import com.offerpilot.application.JobApplicationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class StatusSignalServiceTests {

    @Autowired
    private StatusSignalService signalService;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Test
    void ingestFirstRoundPassUpdatesApplicationAndStats() {
        StatusSignal signal = signalService.ingest(new StatusSignalService.IngestSignalRequest(
                SignalSourceType.EMAIL,
                null,
                "campus@example.com",
                "腾讯初试结果通知",
                "恭喜你通过腾讯 Java 后端开发实习生初试，请准备进入下一轮二面。",
                null
        ));

        JobApplication application = applicationRepository.findById(signal.getApplicationId()).orElseThrow();

        assertThat(signal.getOutcome()).isEqualTo(SignalOutcome.PASSED);
        assertThat(signal.getDetectedRound()).isEqualTo("初试");
        assertThat(signal.isAutoApplied()).isTrue();
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SECOND_INTERVIEW);
        assertThat(signalService.stats(1L).firstRoundPassed()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void ingestUnmatchedEmailCreatesApplicationCard() {
        StatusSignal signal = signalService.ingest(new StatusSignalService.IngestSignalRequest(
                SignalSourceType.EMAIL,
                null,
                "campus@example.com",
                "【星海未来】面试通知",
                "公司名称：星海未来\n同学你好，请参加 Java 后端实习生一面。",
                null
        ));

        JobApplication application = applicationRepository.findById(signal.getApplicationId()).orElseThrow();

        assertThat(application.getCompany()).isEqualTo("星海未来");
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.FIRST_INTERVIEW);
        assertThat(signal.getDetectedCompany()).isEqualTo("星海未来");
        assertThat(signal.getDetectedRound()).isEqualTo("一面");
        assertThat(signal.getOutcome()).isEqualTo(SignalOutcome.INVITED);
        assertThat(signal.isAutoApplied()).isTrue();
    }

    @Test
    void ingestApplicationConfirmationCreatesAppliedCardWithOfficialLink() {
        StatusSignal signal = signalService.ingest(new StatusSignalService.IngestSignalRequest(
                SignalSourceType.EMAIL,
                null,
                "hr@xiaomi.com",
                "小米校园招聘投递成功",
                "感谢你的投递，小米已收到你的简历，请等待后续通知。",
                null
        ));

        JobApplication application = applicationRepository.findById(signal.getApplicationId()).orElseThrow();

        assertThat(application.getCompany()).isEqualTo("小米");
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(application.getSourceUrl()).isEqualTo("https://hr.xiaomi.com/campus");
        assertThat(signal.getDetectedRound()).isEqualTo("投递");
        assertThat(signal.isAutoApplied()).isTrue();
    }

    @Test
    void ingestWrittenTestInvitationDoesNotTreatScreeningTextAsPassed() {
        StatusSignal signal = signalService.ingest(new StatusSignalService.IngestSignalRequest(
                SignalSourceType.EMAIL,
                null,
                "exam@nowcoder.com",
                "美团2026年春招第一场笔试【技术方向】通知",
                "感谢投递美团，现邀请您参加在线笔试，没有笔试成绩，无法开启面试筛选流程，"
                        + "笔试结果将作为进入面试的重要筛选条件。点击确认是否参加考试。",
                null
        ));

        assertThat(signal.getDetectedCompany()).isEqualTo("美团");
        assertThat(signal.getDetectedRound()).isEqualTo("笔试");
        assertThat(signal.getOutcome()).isEqualTo(SignalOutcome.INVITED);
        assertThat(signal.getSuggestedStatus()).isEqualTo(ApplicationStatus.WRITTEN_TEST);
    }

    @Test
    void createApplicationFromUnmatchedSignalLinksSignalToNewApplication() {
        StatusSignal signal = signalService.ingest(new StatusSignalService.IngestSignalRequest(
                SignalSourceType.EMAIL,
                null,
                "campus@example.com",
                "【星河智能】面试通知",
                "公司名称：星河智能\n同学你好，请参加 Java 后端实习生一面。",
                null
        ));

        JobApplication application = signalService.createApplicationFromSignal(signal.getId());
        StatusSignal updated = signalService.applicationSignals(application.getId()).getFirst();

        assertThat(application.getCompany()).isEqualTo("星河智能");
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.FIRST_INTERVIEW);
        assertThat(updated.getApplicationId()).isEqualTo(application.getId());
        assertThat(updated.isAutoApplied()).isTrue();
    }
}
