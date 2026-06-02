package com.offerpilot.statussignal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class InboxConfigServiceTests {

    @Autowired
    private InboxConfigService configService;

    @Autowired
    private InboxConfigRepository configRepository;

    @Test
    void saveStoresMinimalNeteaseConfigWithoutReturningPassword() {
        InboxConfigService.InboxConfigResponse response = configService.save(
                1L,
                new InboxConfigService.SaveInboxConfigRequest("student@163.com", "client-auth-code", true)
        );

        InboxConfig saved = configRepository.findByUserId(1L).orElseThrow();

        assertThat(response.enabled()).isTrue();
        assertThat(response.username()).isEqualTo("student@163.com");
        assertThat(response.host()).isEqualTo("imap.163.com");
        assertThat(response.port()).isEqualTo(993);
        assertThat(response.passwordConfigured()).isTrue();
        assertThat(saved.getAppPassword()).isEqualTo("client-auth-code");
    }
}
