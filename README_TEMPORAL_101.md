## Notes from [Temporal 101](https://learn.temporal.io/courses/temporal_101/java/) Course

### Workflow
* Temporal applications are built using an abstraction called workflows.
* You'll develop these workflows by writing code in a general purpose programming language such as Java, Go, Typescript or Python.
* Workflow is a sequence of steps. With Temporal, those steps are defined by writing code, known as **Workflow Definition**. Running that code i.e., workflow definition, results in a **Workflow Execution**.
    * Eg of a workflow
        * Filing an expense report
        * Subscribing to an entertainment service
        * Booking a concert ticket
        * Ordering pizza
        * etc.
* Temporal workflows are resilient. They can run - and keep running - for years, even if underlying infrastructure fails - which means your workflow's progress is not lost when a server crashes, a worker stops, or a network temporarily fails.
---
### Temporal Architecture
![Architecture](/images/architecture.png)
* On one side, you have the server. The Temporal Server consists of a frontend service, plus several backend services that work together to manage the execution of your application code. All of those services are horizontally scalable and a production environment will typically run multiple instances of each, deployed across multiple machines, to increase performance and availability. On the other side, you have clients that communicate with the Temporal Server. You'll work with three types of clients in this course:
    * Temporal's command-line interface (CLI)
    * Temporal's web-based user interface (Web UI)
    * A Temporal Client embedded into the applications you run
* Note that the frontend service that is part of the Temporal Server acts as an API gateway. In other words, it is a frontend for clients, not end users (end users will interact with the CLI or Web UI).
* Like the CPU in a computer or the engine in a car, the Temporal Server is an essential part of the overall system, but requires additional components for operation. The complete system is known as the Temporal Cluster, which is a deployment of the Temporal Server software on some number of machines, plus the additional components used with it.
* The only required component is a database, such as Apache Cassandra, PostgreSQL, or MySQL. The Temporal Cluster tracks the current state of every execution of your Workflows. It also maintains a history of all Events that occur during their executions, which it uses to reconstruct the current state in case of failure. It persists this and other information, such as details related to durable timers and queues, to the database.
* Elasticsearch is an optional component. It's not necessary for basic operation, but adding it will give you advanced searching, sorting, and filtering capabilities for information about current and recent Workflow Executions. This is helpful when you run Workflows millions of times and need to locate a specific one; for example, based on when it started, how long it took to run, or its final status.
* Two other tools are often used with Temporal. Prometheus is used to collect metrics from Temporal, while Grafana is used to create dashboards based on those metrics. Together, these tools help operations teams monitor cluster and application health.
---
### Options for running Temporal Cluster
* There are several ways to run a Temporal Cluster, but they fall into two categories: host it yourself or let Temporal do it for you.

#### Self-Hosted
* One option for deploying a self-hosted Temporal Cluster is to use Docker Compose. It's extremely convenient for development clusters because it avoids the need to manually install and configure individual components. We did same in this practice project.
* Another option is the temporal command's built-in support for running a development server. This runs in a single process and doesn't have any external runtime dependencies, so it is less complex and less resource-intensive than using Docker Compose.

#### Temporal Cloud
* This approach uses Temporal Cloud, a fully-managed cloud service operated and staffed by Temporal. It's a simple, secure, scalable way to power your Temporal applications, providing 99.9% uptime and SOC2 compliance. It also comes with developer and production support from the experts at Temporal.
* Using Temporal Cloud frees your organization from the operational workload of running and supporting your own cluster, which involves not only the initial planning and deployment, but ongoing work to monitor, update, and scale it.
* Temporal Cloud uses consumption-based pricing, so you only pay for what you use, and you can see your current and past usage at any time right from the web interface.
---
### Integrating Temporal
* Temporal serves a diverse range of use cases; for example, ensuring that e-commerce orders and financial transactions execute reliably. The end users of these applications aren't developers and are probably unaware of Temporal, yet their actions trigger Workflow Executions and other interactions with the Temporal Cluster.
* This raises a question. How do you integrate the Temporal application within the overall application? For example, how could you initiate Workflow Execution in response to the user clicking a button in a Web or mobile app?
* Recommended way is the frontend should typically call your backend, and the backend starts the Temporal workflow. Because
    * Security: In case of Direct frontend → Temporal, users may inspect frontend code and network requests. Any credentials embedded in the app can be extracted.
    * Business logic: Users can modify frontend code or bypass frontend validation and send API requests directly. So, backend strictly enforces validations.
* Backend can provide APIs to check workflow status or cancel workflow.
---
### Temporal SDK
* You develop Temporal Workflows by writing code, using a standard programming language, similar to how you'd write any other type of application. This code will make calls to Temporal APIs, which in turn use a Temporal Client to communicate with the cluster. The library that provides support for this is called a Software Development Kit, or SDK.
* Temporal provide SDKs for several programming languages, including Go, TypeScript, PHP, and Python. SDKs for other languages are also planned for the future. To install
  ~~~
  <dependency>
            <groupId>io.temporal</groupId>
            <artifactId>temporal-sdk</artifactId>
            <version>1.19.1</version>
  </dependency>
  ~~~
---
### Temporal CLI
* Temporal provides a command-line interface (CLI), temporal, which allows you to interact with a cluster, start a development server, and more.
* Setup
    * You need to install in your machine
      ~~~
      brew install temporal
      ~~~
* Running the command **temporal** without any arguments will display information on basic usage.
---
### Creating a workflow
~~~java
@WorkflowInterface
public interface OrderWorkflow {

    @WorkflowMethod
    void processOrder(String orderId);
}
~~~
* Import the io.temporal.workflow.WorkflowInterface and io.temporal.workflow.WorkflowMethod annotation types provided by the SDK
* Annotate the interface with @WorkflowInterface
    * Annotate the method signature with @WorkflowMethod. This method represents the entry point of a Workflow Execution, not an individual step. Inside method implementation, you define the steps.
      ~~~java
      @Override
      public void processOrder(String orderId) {
        validateOrder(orderId);    // Step 1
        processPayment(orderId);   // Step 2
        shipOrder(orderId);        // Step 3
      }
      ~~~
---
### Executing a workflow
* Workers execute your Workflow code. The Worker itself is provided by the Temporal SDK, but your application will include code to configure and run it. When that code executes, the Worker establishes a persistent connection to the Temporal Cluster and begins polling a Task Queue on the Cluster, seeking work to perform.
* Since Workers execute your code, any Workflows you execute will make no progress unless one Worker is running.
* To initialize a worker, you need
    * A Temporal Client, which is used to communicate with the Temporal Cluster
    * The name of a Task Queue, which is maintained by the Temporal Server and polled by the Worker
    * The name of the Workflow Definition interface, used to register the Workflow implementation with the Worker
---
### Workflow Input Parameters & Return Values

- Workflow input parameters are defined in the method annotated with `@WorkflowMethod`.
- Parameters are passed when starting a workflow using `WorkflowClient.start()`.
- Temporal serializes input parameters using its configured Data Converter (JSON by default).
- Use DTOs/records to pass multiple related parameters.
- A workflow can return a value using its `@WorkflowMethod` return type.
- The client can retrieve the result using the workflow stub.

**Example:**

```java
@WorkflowInterface
public interface OrderWorkflow {

    @WorkflowMethod
    String processOrder(OrderRequest request);
}
```

**Starting the workflow:**

```java
WorkflowClient.start(
    workflow::processOrder,
    new OrderRequest("ORD-101", "CUST-101", 2500.0)
);
```

**Getting the return value:**

```java
String result = workflow.processOrder(request);
```

Note: Calling the workflow method directly is synchronous and waits for the result. `WorkflowClient.start()` starts it asynchronously.

---

### Initializing & Starting the Worker

A Worker executes workflow and activity tasks received from Temporal Server.

**Steps:**

1. Create a `WorkflowServiceStubs` connection to Temporal Server.
2. Create a `WorkflowClient`.
3. Create a `WorkerFactory`.
4. Create a Worker associated with a Task Queue.
5. Register Workflow and Activity implementations.
6. Start the WorkerFactory.

**Example:**

```java
WorkflowServiceStubs service =
    WorkflowServiceStubs.newInstance();

WorkflowClient client =
    WorkflowClient.newInstance(service);

WorkerFactory factory =
    WorkerFactory.newInstance(client);

Worker worker =
    factory.newWorker("ORDER_TASK_QUEUE");

worker.registerWorkflowImplementationTypes(
    OrderWorkflowImpl.class
);

worker.registerActivitiesImplementations(
    new OrderActivitiesImpl()
);

factory.start();
```

**Important points:**

- Workers poll Temporal Server for tasks.
- Task Queues connect workflow executions with workers.
- Workflow implementations and Activity implementations must be registered.
- Workers must be running to execute workflow and activity tasks.
- Multiple workers can poll the same Task Queue for scalability.

---

### Executing a Workflow

#### A. Using Temporal CLI

Temporal CLI can start and interact with workflows without writing client-side Java code.

**Start a workflow:**

```bash
temporal workflow start \
  --type OrderWorkflow \
  --task-queue ORDER_TASK_QUEUE \
  --workflow-id order-101 \
  --input '{"orderId":"ORD-101","customerId":"CUST-101","amount":2500}'
```

**Check workflow status:**

```bash
temporal workflow describe \
  --workflow-id order-101
```

**View workflow execution history:**

```bash
temporal workflow show \
  --workflow-id order-101
```

**Get workflow result:**

```bash
temporal workflow result \
  --workflow-id order-101
```

#### Using Java Application Code

**1. Create a Workflow Stub**

```java
OrderWorkflow workflow =
    client.newWorkflowStub(
        OrderWorkflow.class,
        WorkflowOptions.newBuilder()
            .setTaskQueue("ORDER_TASK_QUEUE")
            .setWorkflowId("order-101")
            .build()
    );
```

- `OrderWorkflow.class` identifies the workflow contract and workflow type.
- `setTaskQueue()` specifies where workflow tasks should be routed.
- `setWorkflowId()` assigns a unique ID to the workflow execution.

**2. Start the Workflow Asynchronously**

```java
WorkflowClient.start(
    workflow::processOrder,
    request
);
```

**3. Start the Workflow Synchronously and Get Result**

```java
String result = workflow.processOrder(request);
```

**Important points:**

- `WorkflowClient.start()` starts a workflow asynchronously and returns immediately.
- Calling the workflow method directly waits for its result.
- `WorkflowStub` can also be used for untyped/dynamic workflow execution.
- Workflow ID identifies a workflow execution; Workflow Type identifies the workflow definition.

---

### Viewing Workflow History from CLI

Workflow History is a record of all events that occurred during a Workflow Execution. It helps understand execution flow and debug failures.

#### Useful CLI Commands

**1. Describe a workflow**

    temporal workflow describe --workflow-id order-101

Displays workflow metadata:
- Workflow type
- Current status (Running, Completed, Failed)
- Start time and execution details
- Task queue

**2. View workflow history**

    temporal workflow show --workflow-id order-101

Displays events in execution order, such as:

    WorkflowExecutionStarted
    WorkflowTaskScheduled
    WorkflowTaskCompleted
    ActivityTaskScheduled (validateOrder)
    ActivityTaskStarted
    ActivityTaskCompleted
    ActivityTaskScheduled (reserveInventory)
    ActivityTaskCompleted
    WorkflowExecutionCompleted

**3. Get workflow result**

    temporal workflow result --workflow-id order-101

Returns the result of a completed workflow.

#### Why is it useful?

If an order is stuck at payment processing, history helps identify:
- Whether the payment Activity was scheduled.
- Whether a Worker picked it up.
- Whether it failed or is being retried.
- Whether the workflow progressed to the next step.

> Key takeaway: Workflow History acts as an audit log of a Workflow Execution. It is persisted by Temporal Server and remains available even after Workers restart.
---

#### Modifying the existing workflow (deterministic vs non-deterministic)
- Refer [doc](README_MODIFY_EXISTING_WORKFLOW.md)

---

#### Activities in Temporal
- Refer [doc](README_ACTIVITY_RELATED.md)