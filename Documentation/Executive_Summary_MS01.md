# Milestone 1 - Scheduling of production orders

## Overview

The project focuses on solving a complex factory scheduling problem by assigning tasks to physical and human resources efficiently, aiming to minimize total completion time. It's being developed in Scala using functional programming and processes input/output via XML files. The first development milestone (MS01) implements a simple sequential scheduling algorithm, assuming full resource availability and processing one task at a time.
## Domain Model


![DM](./diagrams/DM.svg)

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


