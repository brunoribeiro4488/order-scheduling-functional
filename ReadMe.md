# Scheduling of production orders


# Milestone 1 – MVP – Naive scheduling

## Overview

The project focuses on solving a complex factory scheduling problem by assigning tasks to physical and human resources efficiently, aiming to minimize total completion time. It's being developed in Scala using functional programming and processes input/output via XML files. The first development milestone (MS01) implements a simple sequential scheduling algorithm, assuming full resource availability and processing one task at a time.
## Domain Model


![DM](./Documentation/diagrams/DM.svg)

The domain model represents the core entities and their relationships in the production scheduling system.

Within this model, an Order represents a request to produce a quantity of a single Product, which is composed of a sequence of Tasks. Each Task has a duration and requires specific types of PhysicalResources, each of which must be operated by a compatible HumanResource.

PhysicalResources are machines identified by type, while HumanResources represent workers qualified to handle specific resource types. Tasks can only be scheduled when both physical and human resources are available.


## Algorithm description

The algorithm receives lists of domain entities from the input (`PhysicalResources`, `HumanResources`, `Task`, `Product`, and `Order`) and returns a `Result` containing either:

- A list of scheduled tasks (`TaskSchedule`), or
- A domain error (`DomainError`).

### 1. Domain Validation

After the XML file is parsed and converted into domain objects, the algorithm performs **referential integrity checks**:

* Verifies that all physical resources referenced in tasks exist
* Verifies that all tasks referenced in products exist
* Verifies that all products referenced in orders exist

If all validations pass, the algorithm proceeds to scheduling.

### 2. Scheduling Orders

The function `scheduleOrdersMS01` is called to begin the scheduling process. It uses a `foldLeft` to iterate through the list of `Order`, attempting to schedule each one by invoking `scheduleOneOrder`.

### 3. Scheduling a Single Order

The `scheduleOneOrder` function uses a `range (1 to quantity)` to schedule the necessary instances of the product's task sequence.

For each instance (i.e., unit of the product), it calls `scheduleTasksProduct`.

### 4. Scheduling Tasks of a Product

The `scheduleTasksProduct` function uses a `foldLeft` over the product’s list of task IDs. For each task, it calls `scheduleTask`.

### 5. Scheduling a Task

The `scheduleTask` function performs a `foldLeft` over the required physical resource types, trying to:

- Allocate available and compatible **physical** and **human** resources
- Ensure no duplicate usage within the same task instance

If successful, it returns a `TaskSchedule`. If not, it returns a relevant domain error, such as `DomainError.ResourceUnavailable`.

### 6. Final Output

The final result is a `Result[List[TaskSchedule]]`, containing:

- The full list of scheduled tasks, with start and end times, allocated resources, and order/product context
- Or a domain error describing what failed in the scheduling process

# Milestone 2 - Property-based Tests

## Overview

Milestone 2 is dedicated to enhancing the reliability of the production scheduling system through property-based testing using ScalaCheck. Core properties will be formally defined and rigorously tested to ensure the system performs consistently and correctly across a wide range of input scenarios, establishing a robust foundation for the optimization efforts planned in Milestone 3.

## Generators

| Simple Generator                | Description                                                                                                                                                                                                                                                                                  |
|:--------------------------------|:---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **genId...**                    | Generates unique identifiers for domain entities by combining fixed prefixes with random alphabetic suffixes and a counter.                                                                                                                                                                  |
| **genName/genProductName**      | Generates random names that comply with domain constraints.                                                                                                                                                                                                                                  |
| **genDuration/genQuantity**     | Produces positive values for task durations/product quantities.                                                                                                                                                                                                                              |
| **genResourceType**             | Creates a resource type identifier by combining a fixed prefix with a random alphabetic suffix and a counter.                                                                                                                                                                                |
| **genPhysical**                 | Constructs a PhysicalResources instance with a generated ID and a provided ResourceType.                                                                                                                                                                                                     |
| **genHuman**                    | This generator create a Human Resource by receiving a number using genIdHuman to generate it's unique ID, it also takes the ResourceTypeList that it can handle and also uses the genName that generates a random string for the name                                                        |
| **genTask**                     | The genTask generator creates a Task by receiving a number to generate a unique ID using genIdTask. It also takes a list of ResourceTypes and selects a number of them between 1 and the minimum generated. Additionally, it uses genDuration to generate a valid duration for the task      |
| **genProduct**                  | The genProduct creates a Product by receiving a number to generate a unique ID using genIdProduct. It also receives a list of tasks to choose from, selecting a number of tasks between 1 and the minimum generated. Additionally, it uses genProductName to generate a name for the product |
| **genOrder**                    | This generator creates an Order by receiving a number used to generate its unique ID through genIdOrder. It also takes a list of products and selects one using Gen.oneOf, and generates the order quantity using genQuantity                                                                |
| **genOrderParallelTask**        | Generates an order similarly to the previous one, but ensures that the quantity is at least 2.                                                                                                                                                                                               |
| **genQuantityParallelTask**     | Generates a Quantity greater than 2 and less than x.                                                                                                                                                                                                                                         |
| **genTaskSetResources**         | Generates a task with the list of resources passed as a parameter.                                                                                                                                                                                                                           |
| **genProductSetTasks**          | Generates a product with the list of tasks provided as a parameter.                                                                                                                                                                                                                          |



| Complex Generator                    | Description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
|:-------------------------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **genValidAgenda**                   | This generator is designed not only to produce a valid domain but also to ensure it is schedulable. It starts by generating a list of ResourceTypes, which are then used to build the rest of the domain. Tasks are created next, each selecting a subset of the resourcesTypes generated. For every generated ResourceType, both a HumanResource and a PhysicalResource are created, ensuring that any requirement from the tasks can be fulfilled. Products are then generated by selecting a subset of the previously created tasks, and finally, orders are created by choosing from the generated products.To ensure the uniqueness of IDs across the domain, a list of sequential numbers is created and each number is passed one by one to the generators, which use them to create unique identifiers for each entity |
| **genParallelTaskCase**              | This generator produces an input domain similar to the previous one, but in this case, we want to ensure that at least two tasks can be executed simultaneously. To achieve this, we duplicate the list of resources required to perform all tasks, effectively creating twice as many physical and human resources. Additionally, for each order, the minimum value of the quantity is set to 2 to ensure that there are tasks that can be executed in parallel.                                                                                                                                                                                                                                                                                                                                                              |
| **genConflictingResourceAssignment** | This generator sets up a scenario to trigger inefficient human resource allocation. It starts by creating two resource types and two tasks, the first task will only require the first resource type, and the second Task requires both. One human is generated with the ability to perform both tasks, while another can only perform the first one. The generator ensures the first Task is scheduled first, prompting the FIFO algorithm to assign the human who can do both tasks to it, which will leave no available human for the second task.                                                                                                                                                                                                                                                                          |


## Properties Tests


### The complete schedule must schedule all the tasks of all the products needed.


This property verifies that the scheduling algorithm for MS01 produces a complete schedule that includes all the tasks for every product in all the orders.

Given a valid agenda, the property runs the scheduling algorithm. It then checks that every expected task instance appears in the final schedule, through the following steps:

* For each order, it retrieves the associated product’s task list.

* For the ordered quantity of that product, it gets all required task instances from the input values.

* It ensures that every one of these expected tasks is present in the algorithm’s output schedule.

* If any expected task is missing from the schedule, the property fails.


### The same resource cannot be used at the same time by two tasks.

This property aims to ensure that no two physical or human resources are allocated to tasks that overlap in time.

To achieve this, generators were used to obtain a domain where scheduling is possible. Then, we created a map where the key corresponds to the human resource and the value to the list of tasks to which they are assigned. After that, for each human resource, we sorted the list of tasks by startTime and checked whether the startTime of each task is greater than the endTime of the previous one. This ensures that, for each resource, there are no overlapping tasks in time. The same logic applies to physical resources.

### For every task Scheduled, the start time < end time , and end time - start time == duration of the task

This property primarily aims to validate the temporal logic of task scheduling. Specifically, it ensures that a task's start time always occurs before its end time. Additionally, it checks whether the scheduled duration is correct by verifying that the difference between the start and end times matches the task’s expected duration

### In the milestone 1 algorithm, the final task end time must be equal to the sum of all tasks duration

This property aims to support the development of MS03. In MS01, tasks are executed sequentially, meaning it is never possible to perform more than one task at the same time. However, in MS03, the goal is to optimize the scheduling, making it possible to execute multiple tasks simultaneously, as long as the required resources are available.

To achieve this, a scalable domain was generated, where at least two tasks can be executed in parallel, using the complex generator genParallelTaskCase. With the algorithm from MS01, we calculate the sum of all task durations and verify if it is equal to the endTime of the last task performed. In contrast, in MS03, the sum of the durations must necessarily be less.
### In the milestone 1 algorithm, the physical resources won't be distributed accordingly

This property defines a scenario designed to expose a flaw in the MS01 Algorithm, which follows a First-In-First-Out (FIFO) strategy. It tests whether the algorithm can correctly allocate available human resources, or whether it will fail and return a "ResourceUnavailable" domain error.

The scenario involves two tasks: Task A and Task B. There are two humans:

* Human 1 is qualified to perform both Task A and Task B.

* Human 2 is qualified to perform only Task A.

Due to the FIFO nature of the algorithm, Human 1 is assigned to Task A first. This leaves no available human qualified for Task B, causing the algorithm to fail with a "ResourceUnavailable" error. If, instead, Task A were assigned to Human 2, both tasks could be successfully scheduled.

### The resources of the scheduled tasks must match those of the input tasks, and the allocated humans must be capable of operating resources of that type.

The purpose of this property is to verify whether the physical resources for the scheduled task match the physical resources in the input, and whether each allocated human resource is capable of operating the corresponding resource.

To achieve this, we generate a scalable domain and first compare whether the types of allocated resources match the required types specified in the input task. Then, we verify whether the humans allocated to each resource are capable of operating that resource.


# Milestone 3 – Production optimization

For Milestone 3, the main goal was to optimize the production schedule by allowing parallel execution of tasks, dynamic order sequencing, and better resource utilization. To address these challenges while keeping the system extensible and understandable, we based our algorithm on a graph-based model, which naturally aligns with the structure of task dependencies within each product.


As seen in the image below, each product consists of a linear sequence of tasks, where each task depends on the completion of the previous one. This structure forms a Directed Acyclic Graph (DAG) for each product unit, where nodes represent tasks and edges represent dependencies.

![Graph](./Documentation/diagrams/diagram.png)

We chose to model the scheduling logic around this implicit graph structure, identifying tasks with zero dependencies as "ready" and scheduling them first. Once a task is completed, its dependent task becomes eligible and is added to the scheduling queue. This topological scheduling approach was selected because:

* It maps closely to the domain problem.
* It supports incremental updates and parallel scheduling logic.
* It’s intuitive and easy to debug or extend.

## The algorithm logic

The scheduling process operates as a loop over a queue of ready-to-schedule tasks.

At each step:

* A task is dequeued and analyzed.

* We check whether there are sufficient physical and human resources to support it.

* If the task is schedulable, we allocate resources and insert it into the schedule at the earliest possible time that doesn’t conflict with already scheduled tasks.

* Once scheduled, its dependent task is unlocked and added to the queue.

* If the task cannot be scheduled immediately, it is re-queued for a future attempt, allowing other tasks to progress and potentially free up resources.

This approach naturally introduces parallelism as multiple tasks can be scheduled simultaneously if enough resources are available, and the queue dynamically adapts to the evolving state of the system.

By designing the algorithm around this flexible structure, we created a solid foundation that can be easily optimized without the need for major rewrites. For example, we integrated a simple but effective heuristic for human resource selection:

* When multiple human resources are eligible for a task, the algorithm chooses workers with fewer distinct specializations. This helps preserve highly versatile workers for more complex or constrained tasks, improving the overall flexibility in the long term.

## Visualizing the Resource Allocation

To validate the behavior of our scheduling algorithm and visually assess resource utilization,
we generated a Gantt-style timeline chart that maps the allocation of physical and human resources over time.
Each row in the chart represents a specific resource, either physical or human, while each colored bar corresponds to a task assigned to that resource.
The horizontal axis represents time, and the width of each bar reflects the task's duration. By assigning different colors
to human and physical resources, we can clearly distinguish their roles and confirm that task execution is properly synchronized across both resource types.

![Schedule_Representation](./Documentation/diagrams/image.png)

As shown in the diagram above, the algorithm successfully ensures that:

* No resource is double-booked at any time,

* Task dependencies are respected (tasks never start before their prerequisites complete)

* Parallel execution is achieved, optimizing the total production time.

This visual output not only demonstrates the correctness of the scheduler but also reinforces that our graph-based, dependency-aware approach results in efficient,
conflict-free resource usage.

## Future Improvements

While the current implementation meets the functional and performance goals of Milestone 3, there are several directions for future enhancements, such as:

* **Smarter queue ordering:** Ready tasks could be ordered by a combination of earliest start time, task duration, and resource intensity, enabling better packing and reducing idle resource time.

* **Resource Contention Awareness:** The algorithm checks if resources are free but does not measure how contested those resources are. Tasks requiring rare or heavily-used resource types could be prioritized to reduce future blockage.

These improvements would enhance the efficiency and effectiveness of the scheduler.