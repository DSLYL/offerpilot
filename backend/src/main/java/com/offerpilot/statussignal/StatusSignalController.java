package com.offerpilot.statussignal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/status-signals")
public class StatusSignalController {

    private final StatusSignalService signalService;

    public StatusSignalController(StatusSignalService signalService) {
        this.signalService = signalService;
    }

    @GetMapping
    public Object recent() {
        return signalService.recent(1L);
    }

    @GetMapping("/stats")
    public Object stats() {
        return signalService.stats(1L);
    }

    @GetMapping("/stale")
    public Object stale() {
        return signalService.staleApplications(1L);
    }

    @PostMapping("/ingest")
    public Object ingest(@RequestBody StatusSignalService.IngestSignalRequest request) {
        return signalService.ingest(request);
    }

    @PostMapping("/{id}/correct")
    public Object correct(@PathVariable Long id) {
        return signalService.correct(id);
    }

    @PostMapping("/{id}/create-application")
    public Object createApplication(@PathVariable Long id) {
        return signalService.createApplicationFromSignal(id);
    }
}
