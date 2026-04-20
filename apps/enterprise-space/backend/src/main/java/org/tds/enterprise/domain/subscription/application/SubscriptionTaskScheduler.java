package org.tds.enterprise.domain.subscription.application;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.entity.SubscriptionTaskEntity;
import org.tds.enterprise.domain.subscription.infrastructure.persistence.repository.SubscriptionRepository;

/**
 * 订阅任务定时调度器。
 */
@Component
public class SubscriptionTaskScheduler {
    private static final Logger log = LoggerFactory.getLogger(SubscriptionTaskScheduler.class);

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionCallbackDispatcher subscriptionCallbackDispatcher;

    public SubscriptionTaskScheduler(
            SubscriptionRepository subscriptionRepository,
            SubscriptionCallbackDispatcher subscriptionCallbackDispatcher) {
        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionCallbackDispatcher = subscriptionCallbackDispatcher;
    }

    /**
     * 扫描运行中的订阅任务，按表达式判断是否到期。
     * 当前支持常见五段 Cron、ISO-8601 Duration、30m/6h/1d 等轻量表达式。
     */
    @Scheduled(fixedDelayString = "${enterprise.subscription.scheduler-delay-seconds:60}000", initialDelay = 75000)
    public void executeDueSubscriptions() {
        var tasks = subscriptionRepository.listRunnableTasks(50);
        for (var task : tasks) {
            if (!isDue(task, LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES))) {
                continue;
            }
            try {
                subscriptionCallbackDispatcher.executeNow(task.getSubscriptionTaskId());
            } catch (RuntimeException exception) {
                log.warn("subscription scheduled execution failed subscriptionTaskId={} error={}",
                        task.getSubscriptionTaskId(),
                        exception.getMessage());
            }
        }
    }

    private boolean isDue(SubscriptionTaskEntity task, LocalDateTime now) {
        if (task == null || !"RUNNING".equalsIgnoreCase(task.getStatus())) {
            return false;
        }
        if (task.getLastExecutionAt() == null) {
            return true;
        }
        var nextExecutionAt = nextExecutionAfter(task.getScheduleExpression(), task.getLastExecutionAt(), now);
        return nextExecutionAt != null && !nextExecutionAt.isAfter(now);
    }

    private LocalDateTime nextExecutionAfter(String expression, LocalDateTime lastExecutionAt, LocalDateTime now) {
        var normalized = normalize(expression);
        var interval = parseInterval(normalized);
        if (interval != null) {
            return lastExecutionAt.plus(interval);
        }
        if ("hourly".equals(normalized)) {
            return lastExecutionAt.plusHours(1);
        }
        if ("daily".equals(normalized)) {
            return lastExecutionAt.plusDays(1);
        }
        var cronParts = normalized.split("\\s+");
        if (cronParts.length == 5) {
            return nextCronMinuteAfter(cronParts, lastExecutionAt, now);
        }
        return lastExecutionAt.plusHours(1);
    }

    private LocalDateTime nextCronMinuteAfter(String[] cronParts, LocalDateTime lastExecutionAt, LocalDateTime now) {
        var cursor = lastExecutionAt.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1);
        var deadline = now.plusMinutes(1);
        var guard = 0;
        while (!cursor.isAfter(deadline) && guard < 525600) {
            if (matches(cronParts[0], cursor.getMinute())
                    && matches(cronParts[1], cursor.getHour())
                    && matches(cronParts[2], cursor.getDayOfMonth())
                    && matches(cronParts[3], cursor.getMonthValue())
                    && matchesDayOfWeek(cronParts[4], cursor)) {
                return cursor;
            }
            cursor = cursor.plusMinutes(1);
            guard++;
        }
        return null;
    }

    private boolean matches(String token, int value) {
        if ("*".equals(token)) {
            return true;
        }
        if (token.startsWith("*/")) {
            var step = parsePositiveInt(token.substring(2));
            return step > 0 && value % step == 0;
        }
        for (var item : token.split(",")) {
            if (String.valueOf(value).equals(item.trim())) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesDayOfWeek(String token, LocalDateTime value) {
        if ("*".equals(token)) {
            return true;
        }
        var dayOfWeek = value.getDayOfWeek().getValue();
        var cronDayOfWeek = dayOfWeek == 7 ? 0 : dayOfWeek;
        return matches(token, cronDayOfWeek) || matches(token, dayOfWeek);
    }

    private Duration parseInterval(String expression) {
        if (!StringUtils.hasText(expression)) {
            return null;
        }
        try {
            if (expression.startsWith("pt")) {
                return Duration.parse(expression.toUpperCase(Locale.ROOT));
            }
        } catch (RuntimeException ignored) {
            return null;
        }
        var unit = expression.substring(expression.length() - 1);
        var number = parsePositiveInt(expression.substring(0, expression.length() - 1));
        if (number <= 0) {
            return null;
        }
        return switch (unit) {
            case "m" -> Duration.ofMinutes(number);
            case "h" -> Duration.ofHours(number);
            case "d" -> Duration.ofDays(number);
            default -> null;
        };
    }

    private int parsePositiveInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (RuntimeException exception) {
            return -1;
        }
    }

    private String normalize(String expression) {
        return StringUtils.hasText(expression)
                ? expression.trim().toLowerCase(Locale.ROOT)
                : "hourly";
    }
}
