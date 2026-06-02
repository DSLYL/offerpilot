package com.offerpilot.statussignal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "offerpilot.inbox")
public record InboxProperties(Imap imap) {

    public record Imap(
            boolean enabled,
            String host,
            int port,
            String username,
            String password,
            long fixedDelayMs
    ) {
    }
}
