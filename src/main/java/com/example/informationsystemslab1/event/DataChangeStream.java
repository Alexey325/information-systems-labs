package com.example.informationsystemslab1.event;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;

@Component
public class DataChangeStream {
    private record Subscription(HttpSession session, SseEmitter emitter) {}

    private final Set<Subscription> subscriptions = ConcurrentHashMap.newKeySet();
    private final TaskExecutor taskExecutor;
    private volatile boolean closing;

    public DataChangeStream(@Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor) {
        this.taskExecutor = taskExecutor;
    }

    public SseEmitter subscribe(HttpSession session) {
        SseEmitter emitter = new SseEmitter(0L);
        Subscription subscription = new Subscription(session, emitter);
        emitter.onCompletion(() -> subscriptions.remove(subscription));
        emitter.onTimeout(() -> subscriptions.remove(subscription));
        emitter.onError(error -> subscriptions.remove(subscription));
        subscriptions.add(subscription);
        if (closing) {
            complete(subscription);
        } else {
            send(subscription, SseEmitter.event().comment("connected"));
        }
        return emitter;
    }

    @TransactionalEventListener
    public void broadcast(DataChanged change) {
        taskExecutor.execute(() -> subscriptions.forEach(subscription ->
                send(subscription, SseEmitter.event().name("data-changed").data(change))));
    }

    @Scheduled(fixedDelay = 15_000)
    public void heartbeat() {
        subscriptions.forEach(subscription -> send(subscription, SseEmitter.event().comment("keepalive")));
    }

    @EventListener(ContextClosedEvent.class)
    public void close() {
        closing = true;
        subscriptions.forEach(this::complete);
    }

    private void send(Subscription subscription, SseEmitter.SseEventBuilder event) {
        if (!hasSecurityContext(subscription.session())) {
            complete(subscription);
            return;
        }

        try {
            subscription.emitter().send(event);
        } catch (IOException | IllegalStateException ex) {
            subscriptions.remove(subscription);
        }
    }

    private void complete(Subscription subscription) {
        if (subscriptions.remove(subscription)) {
            subscription.emitter().complete();
        }
    }

    private boolean hasSecurityContext(HttpSession session) {
        try {
            return session != null && session.getAttribute(SPRING_SECURITY_CONTEXT_KEY) != null;
        } catch (IllegalStateException ex) {
            return false;
        }
    }
}
