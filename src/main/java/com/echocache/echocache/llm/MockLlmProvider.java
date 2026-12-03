package com.echocache.echocache.llm;



import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnExpression("'${echocache.llm.api-key:}'.isEmpty()")
public class MockLlmProvider implements LlmProvider {
    @Override public String name() { return "mock"; }

    @Override
    public String complete(String prompt) throws Exception {
        Thread.sleep(2000);
        return "Mock answer for: " + prompt;
    }
}