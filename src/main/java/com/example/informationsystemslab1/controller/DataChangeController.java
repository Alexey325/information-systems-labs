package com.example.informationsystemslab1.controller;

import com.example.informationsystemslab1.event.DataChangeStream;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public class DataChangeController {
    private final DataChangeStream stream;

    public DataChangeController(DataChangeStream stream) {
        this.stream = stream;
    }

    @GetMapping(path = "/api/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(HttpServletRequest request) {
        return stream.subscribe(request.getSession(false));
    }
}
