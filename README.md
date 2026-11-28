# Order Fulfillment

A Java Spring Boot application exploring **Temporal** for building reliable, fault-tolerant order fulfillment workflows.

The project demonstrates how Temporal can orchestrate long-running business processes, execute activities, handle failures, and maintain workflow state across application or infrastructure failures.

## Tech Stack

| Technology | Version / Purpose |
|---|---|
| Java | 25 |
| Spring Boot | 3.5.4 |
| Temporal Java SDK | 1.31.0 |
| Gradle | Build tool |
| Docker Compose | Local infrastructure |
| Temporal Server | Workflow orchestration |
| Temporal UI | Workflow monitoring |

## Architecture

The application uses Temporal to coordinate order fulfillment operations.

### How it works

1. A client sends an order request to the Spring Boot application.
2. The application starts an Order Workflow using the Temporal Client.
3. Temporal Server records the workflow execution and schedules workflow tasks.
4. A Temporal Worker polls the task queue and executes the registered Workflow and Activity implementations.
5. Activities perform actual business operations, such as inventory management and payment processing.
6. Temporal records execution events and Activity results in workflow history.
7. The workflow progresses until the order is completed or fails.

**Responsibilities:**

- **Spring Boot:** Exposes application APIs and interacts with Temporal.
- **Temporal Server:** Manages workflow executions, task queues, and execution history.
- **Temporal Worker:** Executes Workflow and Activity code.
- **Temporal UI:** Provides visibility into workflow executions and their history.

## Prerequisites

Install the following:

- Java 25
- Docker Desktop
- Docker Compose
- Git

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/prashanthcharla/order-fulfillment.git

cd order-fulfillment
```

### 2. Start Temporal infrastructure

Start the Docker containers:

```bash
docker compose up -d
```

Verify that the containers are running:

```bash
docker compose ps
```

The following services are started:

| Service | Purpose | Port |
|---|---|---|
| Temporal Server | Workflow execution | 7233 |
| Temporal Server | Development HTTP endpoint | 8233 |
| Temporal UI | Web interface | 8080 |
| Temporal CLI | Command-line access | Container |

### 3. Access Temporal UI

Open:

http://localhost:8080

Use the UI to inspect workflow executions, their status, and execution history.

### 4. Run the Spring Boot application

Make sure Java 25 is available:

```bash
java -version
```

Start the application using Gradle:

```bash
./gradlew bootRun
```

On Windows:

```bash
gradlew.bat bootRun
```

The application should be configured to connect to the local Temporal Server at:

```text
localhost:7233
```

### 5. Build and run tests

Build the application:

```bash
./gradlew clean build
```

Run tests:

```bash
./gradlew test
```

## Useful Temporal CLI Commands

The repository includes a Temporal CLI container.

Execute CLI commands inside it:

```bash
docker compose exec temporal-cli temporal
```

Start a workflow:

```bash
temporal workflow start \
  --type OrderWorkflow \
  --task-queue ORDER_TASK_QUEUE \
  --workflow-id order-101
```

Inspect workflow details:

```bash
temporal workflow describe --workflow-id order-101
```

View workflow history:

```bash
temporal workflow show --workflow-id order-101
```

Get workflow result:

```bash
temporal workflow result --workflow-id order-101
```

## Stopping the Application

Stop the Docker containers:

```bash
docker compose down
```

## Learning Objectives

This project is also a hands-on learning environment for Temporal concepts:

- Workflow and Activity fundamentals
- Workflow and Worker lifecycle
- Task Queues and Worker communication
- Synchronous and asynchronous Activity execution
- Activity timeouts and retry policies
- Workflow determinism and replay
- Workflow versioning and backward compatibility
- Workflow execution history
- Durable execution and failure recovery

## References

- [Notes](README_TEMPORAL_101.md) from [Temporal 101](https://learn.temporal.io/courses/temporal_101/java/) Course