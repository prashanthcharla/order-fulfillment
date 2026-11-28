# Temporal Java: Deterministic Workflows and Activities

## 1. Why Must Workflow Code Be Deterministic?

A Temporal Workflow can run for a long time. If a Worker crashes or
restarts, Temporal can replay the Workflow code using its persisted
execution history to rebuild the Workflow's state.

During replay, the Workflow must generate the same sequence of Temporal
commands as it did originally. This is called **determinism**.

For example, an order workflow might execute:

``` java
public void processOrder(String orderId) {
    validateOrder(orderId);
    reserveInventory(orderId);
    processPayment(orderId);
    shipOrder(orderId);
}
```

During replay, Temporal expects the same command sequence: validate,
reserve inventory, process payment, and ship.

If the modified code generates a different sequence of commands, replay
can fail with a non-determinism error.

## 2. What Are Non-Deterministic Operations?

These are operations whose results may change between executions, even
when the Workflow receives the same input.

Examples:

  -----------------------------------------------------------------------
  Operation                           Why it can be non-deterministic
  ----------------------------------- -----------------------------------
  Reading current system time         Time changes

  Generating a random number or UUID  A new value may be generated

  Calling an external REST API        The response or external state may
                                      change

  Querying a database                 Database records may change

  Reading or writing files            File contents or availability may
                                      change
  -----------------------------------------------------------------------

Avoid performing external I/O and side effects directly inside Workflow
code.

For example, do not call a payment API directly from a Workflow:

``` java
public void processOrder(String orderId) {
    // Avoid direct external API calls in Workflow code
    paymentClient.processPayment(orderId);
}
```

During replay, the external system might return a different response or
the operation might be performed again.

## 3. Use Activities for Non-Deterministic Operations

**Activities are Temporal's mechanism for performing external operations
and side effects.**

Put operations such as REST API calls, database access, payment
processing, sending notifications, and file operations inside
Activities. The Workflow coordinates when those Activities should run
and how to respond to their results.

### Step 1: Define an Activity interface

``` java
@ActivityInterface
public interface PaymentActivities {
    PaymentResponse processPayment(String orderId);
}
```

### Step 2: Implement the Activity

``` java
public class PaymentActivitiesImpl
        implements PaymentActivities {

    @Override
    public PaymentResponse processPayment(String orderId) {
        // Call the external payment API here
        return paymentClient.processPayment(orderId);
    }
}
```

### Step 3: Invoke the Activity from the Workflow

``` java
public class OrderWorkflowImpl implements OrderWorkflow {

    private final PaymentActivities activities =
        Workflow.newActivityStub(
            PaymentActivities.class,
            ActivityOptions.newBuilder()
                .setStartToCloseTimeout(Duration.ofMinutes(2))
                .build()
        );

    @Override
    public void processOrder(String orderId) {
        PaymentResponse response =
            activities.processPayment(orderId);

        // Continue based on the Activity result
    }
}
```

The Workflow invokes the Activity through its Temporal stub. The
Activity implementation runs on a Worker.

## 4. What Happens During Workflow Replay?

Suppose the payment Activity completes successfully and returns
`SUCCESS`.

1.  The Workflow schedules the payment Activity.
2.  A Worker executes it and calls the external payment API.
3.  The Activity returns `SUCCESS`.
4.  Temporal records the Activity completion and result in Workflow
    history.

If the Workflow is replayed later:

-   Temporal replays the Workflow code.
-   It finds the recorded Activity result in history.
-   The Workflow receives the previously recorded `SUCCESS` result.
-   The completed Activity is **not executed again just because of
    replay**.

This allows the Workflow to make the same decisions during replay
without repeating the external API call.

## 5. Important: Activities Are Not Exactly-Once

Activities can be executed more than once because of retries or
failures.

For example:

1.  An Activity calls the payment API.
2.  The payment succeeds.
3.  The Worker crashes before Temporal records the Activity completion.
4.  Temporal retries the Activity.
5.  The payment API may be called again.

Therefore:

-   Make side-effecting Activities idempotent wherever possible.
-   Use idempotency keys for operations such as payments.
-   Configure suitable Activity timeouts and retry policies.
-   Do not assume that Temporal guarantees exactly-once execution of
    external side effects.

## 6. What Belongs in a Workflow vs an Activity?

  Workflow -- Orchestration    Activity -- Actual work
  ---------------------------- --------------------------------
  Decide what happens next     Call REST APIs
  Coordinate Activities        Query or update databases
  Conditional branching        Process payments
  Manage Workflow state        Reserve inventory
  Wait using Workflow timers   Send emails or notifications
  Handle Signals and Queries   Interact with external systems

Not every business rule needs to be an Activity. Deterministic
calculations and in-memory decisions can remain in Workflow code.

## 7. Deterministic Alternatives Provided by Temporal

For certain operations, use Temporal's Workflow APIs instead of ordinary
Java APIs:

  Avoid inside Workflow code     Use instead
  ------------------------------ --------------------------------
  `System.currentTimeMillis()`   `Workflow.currentTimeMillis()`
  `Thread.sleep()`               `Workflow.sleep()`
  `UUID.randomUUID()`            `Workflow.randomUUID()`
  `new Random()`                 `Workflow.newRandom()`

These Temporal APIs are designed to behave consistently during Workflow
replay.

## 8. Key Takeaways

-   Workflow code must be deterministic so Temporal can safely replay it
    from persisted history.
-   Avoid direct external API calls, database access, and side effects
    inside Workflow implementations.
-   Use Activities for non-deterministic operations and interactions
    with external systems.
-   Temporal records Activity scheduling and completion results in
    Workflow history. Completed Activities are not re-executed merely
    because the Workflow is replayed.
-   Activities can still be retried, so make side-effecting operations
    idempotent.
-   Keep orchestration in Workflows and actual external work in
    Activities.

**Design principle: Workflows decide WHAT should happen and WHEN.
Activities perform HOW the actual work gets done.**

## 9. Activity Timeouts

Activity timeouts control how long Temporal waits for an Activity. Choose
values based on the expected duration of the operation and the business
requirements.

| Timeout | What it controls | Typical use |
|---|---|---|
| **Start-to-Close** | Maximum duration of one Activity attempt after a Worker starts it | Limit how long a single attempt can run |
| **Schedule-to-Close** | Total time from scheduling the Activity until it completes, including queue wait, attempts, and retry delays | Enforce an overall deadline |
| **Schedule-to-Start** | Maximum time an Activity task can wait in the task queue before a Worker starts it | Detect queue delays or unavailable/under-capacity Workers |
| **Heartbeat** | Maximum time between heartbeats from a running Activity | Detect stalled or failed Workers during long-running work |

### Example: Configure Activity Timeouts

```java
ActivityOptions options = ActivityOptions.newBuilder()
    .setStartToCloseTimeout(Duration.ofMinutes(2))
    .setScheduleToCloseTimeout(Duration.ofMinutes(10))
    .setHeartbeatTimeout(Duration.ofSeconds(30))
    .build();

PaymentActivities activities = Workflow.newActivityStub(
    PaymentActivities.class,
    options
);
```

`Start-to-Close` limits each attempt to two minutes. `Schedule-to-Close`
limits the overall Activity execution, including retries, to ten minutes.
The heartbeat timeout is useful for long-running Activities that report
progress. `Schedule-to-Start` is not automatically retried when it times
out, so it is often useful for diagnosing task-queue or Worker-capacity
problems.

### Example: Heartbeat from a Long-Running Activity

```java
public void processLargeFile() {
    for (int i = 0; i < 100; i++) {
        processChunk(i);
        Activity.heartbeat(i);
    }
}
```

The Activity periodically reports progress. If heartbeats stop for longer
than the configured heartbeat timeout, Temporal can detect that the
Activity may have stalled or its Worker may have failed. Heartbeat details
can also be retrieved when the Activity is retried, allowing it to resume
from a previous checkpoint when the implementation supports that.

## 10. Activity Retry Policies

A retry policy tells Temporal what to do when an Activity attempt fails
with a retryable error. A common strategy is **exponential backoff**: wait
longer between successive attempts, up to a configured maximum interval.

```java
RetryOptions retryOptions = RetryOptions.newBuilder()
    .setInitialInterval(Duration.ofSeconds(2))
    .setBackoffCoefficient(2.0)
    .setMaximumInterval(Duration.ofSeconds(30))
    .setMaximumAttempts(5)
    .build();
```

With these settings, retry delays grow approximately as 2, 4, 8, 16
seconds, capped at 30 seconds. `MaximumAttempts` counts the initial
attempt as well as retries, so `5` means at most five attempts. A value
of `0` means unlimited attempts, subject to the applicable timeouts.

You can also configure exception types that should not be retried using
`setDoNotRetry(...)` when appropriate. For example, invalid payment
 details or other permanent business errors generally should not be
retried automatically, while a temporary network failure may be retryable.

### Combine Timeouts and Retry Policy

```java
ActivityOptions options = ActivityOptions.newBuilder()
    .setStartToCloseTimeout(Duration.ofMinutes(2))
    .setScheduleToCloseTimeout(Duration.ofMinutes(10))
    .setRetryOptions(retryOptions)
    .build();

PaymentActivities activities = Workflow.newActivityStub(
    PaymentActivities.class,
    options
);
```

The Activity can be retried after retryable failures, but the
`Schedule-to-Close` timeout places an overall limit on how long it can
remain incomplete. Temporal applies a default retry policy when one is
not explicitly configured; define your own when the business operation
needs specific retry behavior.

### Practical Guidelines

- Use **Start-to-Close** to limit the duration of one attempt.
- Use **Schedule-to-Close** when the operation needs an overall deadline,
  including retries and time spent waiting in the queue.
- Use **Schedule-to-Start** when queue wait time or Worker availability
  matters; it is not automatically retried on timeout.
- Use **Heartbeat** for long-running Activities that can report progress.
- Retry transient failures, but avoid retrying permanent business errors.
- Make side-effecting Activities idempotent. A timeout or lost completion
  acknowledgement can mean the external operation succeeded even though
  Temporal has not recorded the Activity as completed.
