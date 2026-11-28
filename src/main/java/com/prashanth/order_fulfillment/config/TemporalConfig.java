package com.prashanth.order_fulfillment.config;

import com.prashanth.order_fulfillment.activity.OrderActivityImpl;
import com.prashanth.order_fulfillment.workflow.OrderWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

@Configuration
@RequiredArgsConstructor
public class TemporalConfig {

    public static final String TASK_QUEUE = "ORDER_QUEUE";

    @Bean
    WorkflowServiceStubs workflowServiceStubs() {
        return WorkflowServiceStubs.newLocalServiceStubs();
    }

    @Bean
    WorkflowClient workflowClient(WorkflowServiceStubs service) {
        return WorkflowClient.newInstance(service);
    }

    @Bean
    WorkerFactory workerFactory(WorkflowClient client) {
        return WorkerFactory.newInstance(client);
    }

    @Bean
    Worker worker(WorkerFactory workerFactory) {
        /*
         * this worker polls its own task queue i.e., TASK_QUEUE
         *
         * One Worker can execute many workflows and activities concurrently. The Temporal SDK internally manages thread pools and concurrency.
         */
        Worker worker = workerFactory.newWorker(TASK_QUEUE);

        worker.registerWorkflowImplementationTypes(OrderWorkflowImpl.class);
        worker.registerActivitiesImplementations(new OrderActivityImpl());

        return worker;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startWorkers(ApplicationReadyEvent event) {
        WorkerFactory workerFactory = event.getApplicationContext().getBean(WorkerFactory.class);
        workerFactory.start();
    }
}
