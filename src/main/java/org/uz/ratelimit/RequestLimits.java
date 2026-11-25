package org.uz.ratelimit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.uz.enums.RuleCategory;
import org.uz.enums.Status;
import org.uz.model.Rule;
import org.uz.repository.ClientRepository;
import org.uz.repository.ClientRuleRepository;
import org.uz.repository.RuleRepository;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
class RequestLimits {
    record Limit(int id, int requests, int seconds) {
        Limit {
            if (requests <= 0 || seconds <= 0) {
                throw new IllegalArgumentException("Rate limit requests and window seconds must be positive");
            }
        }

        long durationNanos() {
            return TimeUnit.SECONDS.toNanos(seconds);
        }
    }

    private final ClientRepository clients;
    private final ClientRuleRepository assignments;
    private final RuleRepository rules;
    private final Limit fallback;

    RequestLimits(ClientRepository clients, ClientRuleRepository assignments, RuleRepository rules,
                  @Value("${limiter.default.max-requests:100}") int requests,
                  @Value("${limiter.default.window-seconds:5}") int seconds) {
        this.clients = clients;
        this.assignments = assignments;
        this.rules = rules;
        fallback = new Limit(0, requests, seconds);
    }

    List<Limit> forAddress(String address) {
        List<Integer> clientIds = clients.findByIpAddress(address).stream()
                .filter(client -> client.getStatus() == Status.ACTIVE)
                .map(client -> client.getId())
                .toList();

        if (!clientIds.isEmpty()) {
            List<Integer> ruleIds = assignments.findByClientIdInAndStatus(clientIds, Status.ACTIVE).stream()
                    .map(assignment -> assignment.getRuleId())
                    .distinct()
                    .toList();
            if (!ruleIds.isEmpty()) {
                List<Limit> assigned = toLimits(rules.findByIdInAndStatus(ruleIds, Status.ACTIVE));
                if (!assigned.isEmpty()) {
                    return assigned;
                }
            }
        }

        List<Limit> defaults = toLimits(rules.findByCategoryAndStatus(RuleCategory.DEFAULT, Status.ACTIVE));
        return defaults.isEmpty() ? List.of(fallback) : defaults;
    }

    private List<Limit> toLimits(List<Rule> candidates) {
        return candidates.stream()
                .filter(rule -> rule.getMaxRequest() > 0 && rule.getMaxSecondsPerRequest() > 0)
                .map(rule -> new Limit(rule.getId(), rule.getMaxRequest(), rule.getMaxSecondsPerRequest()))
                .toList();
    }
}
