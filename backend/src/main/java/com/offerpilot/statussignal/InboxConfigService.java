package com.offerpilot.statussignal;

import jakarta.mail.Folder;
import jakarta.mail.Session;
import jakarta.mail.Store;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import org.eclipse.angus.mail.imap.IMAPStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.offerpilot.common.ApiException;

@Service
public class InboxConfigService {

    private static final Logger log = LoggerFactory.getLogger(InboxConfigService.class);

    static final String DEFAULT_IMAP_HOST = "imap.163.com";
    static final int DEFAULT_IMAP_PORT = 993;

    private final InboxConfigRepository configRepository;
    private final InboxProperties inboxProperties;

    public InboxConfigService(InboxConfigRepository configRepository, InboxProperties inboxProperties) {
        this.configRepository = configRepository;
        this.inboxProperties = inboxProperties;
    }

    public InboxConfigResponse get(Long userId) {
        try {
            Optional<InboxConfig> saved = configRepository.findByUserId(userId);
            if (saved.isPresent()) {
                InboxConfig config = saved.get();
                return new InboxConfigResponse(
                        config.isEnabled(),
                        config.getUsername(),
                        config.getHost(),
                        config.getPort(),
                        StringUtils.hasText(config.getAppPassword()),
                        true
                );
            }

            Optional<ResolvedInboxConfig> envConfig = envConfig();
            return envConfig
                    .map(config -> new InboxConfigResponse(
                            config.enabled(),
                            config.username(),
                            config.host(),
                            config.port(),
                            StringUtils.hasText(config.appPassword()),
                            false
                    ))
                    .orElseGet(() -> new InboxConfigResponse(
                            false,
                            "",
                            DEFAULT_IMAP_HOST,
                            DEFAULT_IMAP_PORT,
                            false,
                            false
                    ));
        } catch (Exception e) {
            log.warn("Failed to load inbox config for user {}: {}", userId, e.getMessage());
            return new InboxConfigResponse(
                    false, "", DEFAULT_IMAP_HOST, DEFAULT_IMAP_PORT, false, false
            );
        }
    }

    @Transactional
    public InboxConfigResponse save(Long userId, SaveInboxConfigRequest request) {
        String username = clean(request.username());
        String appPassword = clean(request.appPassword());
        if (!StringUtils.hasText(username)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "请填写网易邮箱账号");
        }

        InboxConfig config = configRepository.findByUserId(userId).orElseGet(InboxConfig::new);
        if (config.getId() == null || StringUtils.hasText(appPassword)) {
            if (!StringUtils.hasText(appPassword)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "请填写客户端授权码");
            }
            config.setAppPassword(appPassword);
        }
        config.setUserId(userId);
        config.setEnabled(request.enabled() == null || request.enabled());
        config.setHost(DEFAULT_IMAP_HOST);
        config.setPort(DEFAULT_IMAP_PORT);
        config.setUsername(username);

        InboxConfig saved = configRepository.save(config);
        return new InboxConfigResponse(
                saved.isEnabled(),
                saved.getUsername(),
                saved.getHost(),
                saved.getPort(),
                StringUtils.hasText(saved.getAppPassword()),
                true
        );
    }

    public TestInboxConfigResponse test(Long userId, TestInboxConfigRequest request) {
        ResolvedInboxConfig config = resolveForTest(userId, request);
        try {
            testConnection(config);
            return new TestInboxConfigResponse(true, "网易邮箱连接成功");
        } catch (Exception e) {
            return new TestInboxConfigResponse(false, "连接失败：" + safeMessage(e));
        }
    }

    public Optional<ResolvedInboxConfig> activeConfig(Long userId) {
        Optional<ResolvedInboxConfig> saved = configRepository.findByUserId(userId)
                .filter(InboxConfig::isEnabled)
                .filter(config -> StringUtils.hasText(config.getUsername()))
                .filter(config -> StringUtils.hasText(config.getAppPassword()))
                .map(config -> new ResolvedInboxConfig(
                        config.getHost(),
                        config.getPort(),
                        config.getUsername(),
                        config.getAppPassword(),
                        true
                ));
        return saved.isPresent() ? saved : envConfig().filter(ResolvedInboxConfig::enabled);
    }

    void testConnection(ResolvedInboxConfig config) throws Exception {
        Properties props = mailProperties(config);
        Session session = Session.getInstance(props);
        try (Store store = session.getStore("imap")) {
            store.connect(config.host(), config.username(), config.appPassword());
            identifyClient(store);
            Folder inbox = store.getFolder("INBOX");
            try {
                inbox.open(Folder.READ_ONLY);
            } finally {
                if (inbox.isOpen()) {
                    inbox.close(false);
                }
            }
        }
    }

    Properties mailProperties(ResolvedInboxConfig config) {
        Properties props = new Properties();
        props.put("mail.imap.host", config.host());
        props.put("mail.imap.port", String.valueOf(config.port()));
        props.put("mail.imap.ssl.enable", "true");
        return props;
    }

    void identifyClient(Store store) throws Exception {
        if (store instanceof IMAPStore imapStore) {
            imapStore.id(Map.of(
                    IMAPStore.ID_NAME, "OfferPilot",
                    IMAPStore.ID_VERSION, "1.0",
                    IMAPStore.ID_VENDOR, "OfferPilot"
            ));
        }
    }

    private ResolvedInboxConfig resolveForTest(Long userId, TestInboxConfigRequest request) {
        String username = clean(request.username());
        String appPassword = clean(request.appPassword());
        if (StringUtils.hasText(username) && StringUtils.hasText(appPassword)) {
            return new ResolvedInboxConfig(DEFAULT_IMAP_HOST, DEFAULT_IMAP_PORT, username, appPassword, true);
        }

        return activeConfig(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "请先填写邮箱账号和客户端授权码"));
    }

    private Optional<ResolvedInboxConfig> envConfig() {
        InboxProperties.Imap imap = inboxProperties.imap();
        if (imap == null || !StringUtils.hasText(imap.username()) || !StringUtils.hasText(imap.password())) {
            return Optional.empty();
        }
        return Optional.of(new ResolvedInboxConfig(
                StringUtils.hasText(imap.host()) ? imap.host() : DEFAULT_IMAP_HOST,
                imap.port() <= 0 ? DEFAULT_IMAP_PORT : imap.port(),
                imap.username(),
                imap.password(),
                imap.enabled()
        ));
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String safeMessage(Exception e) {
        String message = e.getMessage();
        if (!StringUtils.hasText(message) && e.getCause() != null) {
            message = e.getCause().getMessage();
        }
        return StringUtils.hasText(message) ? message : e.getClass().getSimpleName();
    }

    public record SaveInboxConfigRequest(String username, String appPassword, Boolean enabled) {
    }

    public record TestInboxConfigRequest(String username, String appPassword) {
    }

    public record InboxConfigResponse(
            boolean enabled,
            String username,
            String host,
            int port,
            boolean passwordConfigured,
            boolean savedInApp
    ) {
    }

    public record TestInboxConfigResponse(boolean success, String message) {
    }

    public record ResolvedInboxConfig(
            String host,
            int port,
            String username,
            String appPassword,
            boolean enabled
    ) {
    }
}
