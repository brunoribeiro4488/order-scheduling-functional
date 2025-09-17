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