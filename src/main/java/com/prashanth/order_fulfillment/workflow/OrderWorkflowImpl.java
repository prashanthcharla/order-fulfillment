package com.prashanth.order_fulfillment.workflow;

import com.prashanth.order_fulfillment.activity.OrderActivity;
import io.temporal.activity.ActivityOptions;
import io.temporal.workflow.Workflow;

import java.time.Duration;

public class OrderWorkflowImpl implements OrderWorkflow {

    private final OrderActivity activity =
            Workflow.newActivityStub(
                    OrderActivity.class,
                    ActivityOptions.newBuilder()
                            .setStartToCloseTimeout(Duration.ofSeconds(10))
                            .build());

    @Override
    public void createOrder(String orderId) {
        deterministicStep(orderId);
        nonDeterministicStep(orderId);
        deterministicStep(orderId);
    }

    private void deterministicStep(String orderId) {
        System.out.println("Deterministic step executed for order id: " + orderId);
    }

    private void nonDeterministicStep(String orderId) {
        activity.createOrder(orderId);
        System.out.println("Non-Deterministic step executed for order id: " + orderId);
    }
}
