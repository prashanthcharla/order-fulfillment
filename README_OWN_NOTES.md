### Durable vs Non-Durable
* Example Workflow: **Expense report**
    * multiple systems involved
    * uses a lot of message queues for communication
    * takes a lot of time for expenses to get approved & reimburse.. during this time things in the system might break... we needed a system which is reliable
* Let's take one sub workflow from expense report flow
    * Reimbursement -> withdraw from company bank and deposit to employee bank. Simple code that pulls company & employee bank accounts, withdraw from company and deposit to employee, end the code
    * Issues that arise in production with this code:
        1. One of the bank is down temporarily - you will implement retry
        2. One of the bank is down due to a bug - you will implement rollback using SAGA pattern (used to compensate or rollback in distributed systems)
        3. One of the bank is giving response very slowly - you will implement timeout
    * Now the code became very large when compared with first version. Even after doing all of this, there is no guarantee that it will work fine or cover all scenarios. One such scenario is durable execution.
    * Let's say there is a bug in our code (common in large code). It started running but stopped abruptly due to bug. Rollback didn't happen. After fixing the bug, if you start again, it won't resume at where it stopped before. It will start from beginning. Its non-durable.

* Durable execution is something which starts the things from where it left before. It achieves it using an abstraction around the code.
* Non-durable: 1 program 1 process
* Durable: 1 program, multiple processes, storage to store event history during execution and one of the events are the results of external interactions
    * when something breaks in between the program, when you run next time, durable execution will start program from start in a new process, replays the events, replaces event output from event history stored previously and stopes the replay at the point where it failed before and then starts executing from there.
* Durable execution is revolutionary.
    * resumes the program from point where it stopped
    * recovers application from crashes as it they never happened
    * similar to how OS abstracts how & in which order packets arrived via network, Durable execution abstracts the crashes in applications.

### Temporal:
* Temporal is a platform that guarantees durable execution of your application code. Temporal handles your application failures, (eg: network outages, external API failure, erc.), allowing you to focus on the business logic, instead of writing code to detect & recover from failures.
* It supports multiple languages like java, ruby etc
* It has built in support for retries and timeout along with durable execution. Developers can just focus on happy path & can avoid worrying about potential problems in production like one service is temporarily down (retry) & one service is slow (timeout). Look at expense report example above to see how Temporal handles failures. Besides retries & timeout, it also handles multiple other failures - which we will see in upcoming sections.
* Workflows:
    * Temporal applications are built using an abstraction called workflows.
    * You'll develop these workflows by writing code in a general purpose programming language such as Java, Go, Typescript or Python.
    * Workflow is a sequence of steps. With Temporal, those steps are defined by writing code, known as **Workflow Definition**. Running that code i.e., workflow definition, results in a **Workflow Execution**.
        * Eg of a workflow
            * Filing an expense report
            * Subscribing to an entertainment service
            * Booking a concert ticket
            * Ordering pizza
            * etc.
    * Temporal workflows should be deterministic.
    * Temporal workflows are resilient. They can run - and keep running - for years, even if underlying infrastructure fails - which means your workflow's progress is not lost when a server crashes, a worker stops, or a network temporarily fails.

* here abstraction around code is called workflow. Let's see what all involved in this abstraction.
    * workflow (analogy: manager in company)
        * contains logic that is enough to acts as on orchestrator - decides what to do next, when to wait, what to do based on results
        * code should be deterministic. Its a rule of temporal.
    * activities (analogy: employees doing real work)
        * perform real actions
            * external calls like calling db, APIs, publishing kafka messages
            * long-running functions
        * activities should be eligible to rerun from beginning if needed.
    * workflow state (analogy: manager notes)
        * variables inside workflow
        * this state (values) is durable because Temporal can reconstruct it through replay
    * signals
        * it allows outside systems to talk to a running workflow.
    * commands (analogy: instructions given by manager)
        * When workflow runs, workflow tells Temporal to run an activity, wait for signal etc. These are called commands.
    * events (analogy: security camera recording & storing everything)
        * Temporal records what happened during entire workflow execution like workflow started, activity completed, signal received etc. These are called events.
    * timers
        * If we use Thread.sleep(time), during sleep, if program crashes, sleep is lost & it starts from beginning when we restart the program. Its non-durable.
        * Temporal version of sleep (or wait): Workflow.sleep(Duration.ofDays(1))
        * Temporal stores events related to timer, which make the wait durable. During wait, if program crashes & restarts, wait will resume from where it stopped.
    * queries
        * Queries to read workflow state
    * workers
        * Workers are two types: one type execute workflow code, other type execute activity code.
        * Each worker is a process. These workers might be distributed across multiple machines.
        * We may have many workflow & activity workers. If one crashes, another worker picks up workflow or activity, replay history & continue execution.
    * task queue
        * queue for commands from workflow
        * workers will pick the commands from queue & executes them.
        * you can have single task queue for both workflow & activities or separate task queues
* It offers a web Ul that shows every execution of workflow that takes place. You can see the ones running right now, ran already.
    * You can see what happened during each run.
        * shows event history in timeline view
        * gives a tabular view of events. If you click on an event, it show how much time it took to run, in which machine etc.. that all required to debug
* Child workflow:
    * In temporal, one workflow can create & start multiple child workflows.
    * Each child workflow will have its own lifecycle
        * Workflow ID
        * event history
        * workflow state
        * retries & timers
        * signals & queries
    * All child workflows can run parallely.
    * A parent workflow can
        * wait for all child workflows to wait
        * wait for some of them
        * Not wait at all (fire & forget pattern)
    * What happens to parent workflow when one child workflow execution fails?
        * nothing. Child workflow failure is just a result that parent can handle. Parent can also fail or catch & continue the execution.
* Rollbacks or Compensation:
    * Temporal doesn't handle rollbacks, It expects us to define it. Rollback is are just another actions like normal actions for Temporal.
    * Temporal doesn't handle because rollback are purely business decisions.
    * During rollback, we can query the workflow state & based on that, we can implement rollback steps.
* Integration of spring boot app with Temporal
    * add temporal sok dependency in spring boot app
    * Configure below details in spring boot app\
        * Temporal server url
        * namespace
        * task queue names
        * worker settings
    * Then you can define workflows, activities, timers etc in spring boot app using temporal dk
    * You can add trigger for workflow based on REST API call for example. Using temporal client from solk, you can write code to start a workflow.
    * When you start spring boot app after doing above steps,
        * spring boot app starts -> connects to temporal server -> starts workers -> registers workflow & activity implementations in Temporal server -> REST API receives request -> Temporal client sends a request to Temporal server to start  workflow -> Temporal server creates a workflow task and places it in appropriate task queue -> Worker picks up & execute workflow -> workflow schedules activities, timer, signals -> Temporal persists event  history -> workflow  eventually completes
