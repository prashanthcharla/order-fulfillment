package com.prashanth.order_fulfillment.controller;

import com.prashanth.order_fulfillment.config.TemporalConfig;
import com.prashanth.order_fulfillment.workflow.OrderWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {
    private final WorkflowClient workflowClient;

    @PostMapping("/{orderId}")
    public String createOrder(@PathVariable String orderId) {

        // tells Temporal how to start the workflow
        WorkflowOptions options =
                WorkflowOptions.newBuilder()
                        .setTaskQueue(TemporalConfig.TASK_QUEUE)
                        .build();

        OrderWorkflow workflow =
                workflowClient.newWorkflowStub(OrderWorkflow.class, options);

        // To start the workflow synchronously
        // workflow.createOrder(orderId);

        // To start the workflow asynchronously
        WorkflowClient.start(workflow::createOrder, orderId);

        return "Workflow Started";
    }
}
