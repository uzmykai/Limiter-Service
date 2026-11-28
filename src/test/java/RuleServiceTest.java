import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.uz.model.Rule;
import org.uz.model.request.RuleRequest;
import org.uz.repository.RuleRepository;
import org.uz.service.impl.RuleServiceImpl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RuleServiceTest {
    @InjectMocks
    RuleServiceImpl ruleService;

    @Mock
    RuleRepository repository;

    @Test
    void createsRuleWithPositiveLimits() {
        when(repository.save(any(Rule.class))).thenAnswer(invocation -> invocation.getArgument(0));
        RuleRequest request = new RuleRequest();
        request.setName("Example");
        request.setDescription("Example limit");
        request.setStatus("active");
        request.setMax_request(2);
        request.setMax_seconds_per_request(60);

        var response = ruleService.createRule(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, ((Rule) response.getBody().getData()).getMaxRequest());
    }

    @Test
    void rejectsNonPositiveLimits() {
        RuleRequest request = new RuleRequest();
        request.setMax_request(-1);

        assertEquals(HttpStatus.BAD_REQUEST, ruleService.createRule(request).getStatusCode());
        verifyNoInteractions(repository);
    }
}
