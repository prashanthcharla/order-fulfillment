### Flow
~~~
Controller
    │
Workflow Client
    │
Workflow Stub
    │
Temporal Server
    │
Workflow Worker
    │
Workflow
    │
Activity Stub
    │
Temporal Server
    │
Activity Worker
    │
Activity
~~~

* Workflow
  * Its responsible for Business orchestration logic
* Workflow Stub
  * It is a proxy used to start or communicate with a workflow
  * Used by your controller/service to start a workflow.
* Activity Stub
  * It is a proxy that tells Temporal: "Please execute this activity."
  * Used by the workflow to invoke an activity.

Both Workflow & Activity stubs are proxies. Neither executes code directly.

### TemporalConfig.java

1. WorkflowServiceStubs
   * Connection to Temporal Server.
   * Equivalent to localhost:7233
2. WorkflowClient
   * Starts workflows. 
   * Think: Temporal API
3. WorkerFactory
   * Creates workers.
   * One application can have many workers.
4. Worker worker = workerFactory.newWorker(TASK_QUEUE);
   * This worker says: I am listening to  ORDER_QUEUE
5. worker.registerWorkflowImplementationTypes(...)
   * Registers workflow classes.
   * When a workflow task arrives, Temporal now knows: Run OrderWorkflowImpl
6. worker.registerActivitiesImplementations(...)
   * Registers activities. 
   * Now the worker knows how to execute OrderActivityImpl
7. workerFactory.start();
   * Starts polling. 
   * Without this... nothing happens.

### Final architecture
~~~
          WorkerFactory.start()

                    │

          Worker listens on

             ORDER_QUEUE

                    │

     ┌──────────────┴──────────────┐

Workflow Tasks             Activity Tasks

     │                             │

OrderWorkflowImpl         OrderActivityImpl
~~~