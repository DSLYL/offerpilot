package com.offerpilot.statussignal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inbox-config")
public class InboxConfigController {

    private final InboxConfigService configService;

    public InboxConfigController(InboxConfigService configService) {
        this.configService = configService;
    }

    @GetMapping
    public Object get() {
        return configService.get(1L);
    }

    @PutMapping
    public Object save(@RequestBody InboxConfigService.SaveInboxConfigRequest request) {
        return configService.save(1L, request);
    }

    @PostMapping("/test")
    public Object test(@RequestBody InboxConfigService.TestInboxConfigRequest request) {
        return configService.test(1L, request);
    }
}
