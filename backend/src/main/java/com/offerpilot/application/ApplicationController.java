package com.offerpilot.application;

import com.offerpilot.statussignal.StatusSignalService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final StatusSignalService signalService;

    public ApplicationController(
            ApplicationService applicationService,
            StatusSignalService signalService
    ) {
        this.applicationService = applicationService;
        this.signalService = signalService;
    }

    @GetMapping
    public Object list() {
        return applicationService.list(1L);
    }

    @PostMapping
    public Object create(@Valid @RequestBody ApplicationService.CreateApplicationRequest request) {
        return applicationService.create(request);
    }

    @GetMapping("/{id}")
    public Object detail(@PathVariable Long id) {
        return Map.of(
                "application", applicationService.get(id),
                "timeline", applicationService.timeline(id),
                "signals", signalService.applicationSignals(id)
        );
    }

    @PatchMapping("/{id}/status")
    public Object updateStatus(
            @PathVariable Long id,
            @RequestBody ApplicationService.UpdateStatusRequest request
    ) {
        return applicationService.updateStatus(id, request);
    }

    @PatchMapping("/{id}")
    public Object edit(
            @PathVariable Long id,
            @RequestBody EditApplicationRequest request
    ) {
        return applicationService.edit(id, request);
    }

    @PostMapping("/{id}/delete")
    public Object delete(@PathVariable Long id) {
        applicationService.delete(id);
        return Map.of("deleted", true);
    }

    public record EditApplicationRequest(
            String company,
            String title,
            String city,
            String jobType,
            String sourceUrl,
            String jdText,
            ApplicationStatus status,
            Priority priority,
            String deadline
    ) {
    }
}
