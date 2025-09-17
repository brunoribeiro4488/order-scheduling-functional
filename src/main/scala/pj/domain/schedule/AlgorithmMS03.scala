package pj.domain.schedule

import pj.domain.DomainError
import pj.domain.model.{HumanResources, Order, PhysicalResources, Product, Task, TaskSchedule}
import pj.domain.simpleTypes.SimpleTypes.Result

import scala.annotation.tailrec
import scala.collection.immutable.Queue

object AlgorithmMS03:

  // Represents a specific instance of a task to be scheduled.
  // Each production unit in an order will result in multiple TaskInstances (one per task in the product).
  case class TaskInstance(
                           orderId: String,
                           unitNumber: Int,
                           task: Task,
                           indexInProduct: Int,
                           dependencies: Int,
                           product: Product
                         )

  // Captures the evolving state of the production schedule during the scheduling process.
  case class ScheduleState(
                            scheduled: List[TaskSchedule],
                            resourceTimeline: List[(Int, TaskSchedule)],
                            humanLoad: Map[String, Int],
                            completed: Set[(String, Int, String)]
                          )

  // Main entry point of the MS03 scheduling algorithm.
  // Transforms the domain model inputs (orders, products, tasks, resources) into a scheduled task list.
  def scheduleMS03(
                    prl: List[PhysicalResources],
                    hrl: List[HumanResources],
                    tl: List[Task],
                    pl: List[Product],
                    ol: List[Order]
                  ): Result[List[TaskSchedule]] =

    //Maps with ids for all products and tasks
    val productMap = pl.map(p => p.idProduct.to -> p).toMap
    val taskMap = tl.map(t => t.id.to -> t).toMap


    //For each order gets the corresponding product and
    //for each product unit Create a list of TaskInstances representing that unit’s task sequence.
    val allTasks: List[TaskInstance] = ol.flatMap { order =>
      val product = productMap(order.product.idProduct.to)
      (1 to order.quantity.to).toList.flatMap { unit =>
        product.taskList.zipWithIndex.map { case (taskRef, idx) =>
          // First task gets dependencies = 0(ready immediately); others get 1(wait for their predecessor).
          TaskInstance(order.idOrder.to, unit, taskMap(taskRef.id.to), idx, if idx == 0 then 0 else 1, product)
        }
      }
    }

    //Divide tasks into:
    //Ready queue: tasks that can start immediately (no dependencies).
    //Waiting list: tasks that depend on another task being completed.
    val (initialReady, waiting) = allTasks.partition(_.dependencies == 0)
    val initialState = ScheduleState(Nil, Nil, Map.empty, Set.empty)

    scheduleReadyQueue(Queue.from(initialReady), waiting, initialState, prl, hrl)
      .map(_.scheduled.sortBy(ts => (ts.end, ts.start)).reverse)

  // Recursive scheduler that processes ready-to-run tasks and updates state
  @tailrec
  def scheduleReadyQueue(
                          ready: Queue[TaskInstance],
                          waiting: List[TaskInstance],
                          state: ScheduleState,
                          prl: List[PhysicalResources],
                          hrl: List[HumanResources]
                        ): Result[ScheduleState] =

    if ready.isEmpty then
      // No more tasks ready to schedule, return final state
      Right(state)
    else
        // Take the next task from the queue to attempt scheduling
      val (ti, tail) = ready.dequeue

      val resourceTypes: List[String] = ti.task.resourceList.map(_.to)

      // Check if the task is logically schedulable (i.e. enough matching resources exist)
      val enoughHumans = hrl.lengthCompare(resourceTypes.size) >= 0
      val compatiblePerType = resourceTypes.distinct.forall { resType =>
        val availablePR = prl.count(_.tipo.to == resType)
        val availableHR = hrl.count(_.tipo.exists(_.to == resType))
        availablePR >= resourceTypes.count(_ == resType) && availableHR >= resourceTypes.count(_ == resType)
      }

      val canEverBeScheduled = compatiblePerType && enoughHumans

      if !canEverBeScheduled then
        // If the task is fundamentally unschedulable, abort with error
        Left(DomainError.ImpossibleSchedule)
      else
        // Determine the earliest time this task can start, based on previous tasks in the product
        val earliestStart = getEarliestStart(ti, state)

        // Try to schedule the task at the earliest possible time
        // This LazyList tries time = earliestStart, earliestStart + 1, ... until one works
        val scheduledResult = LazyList.from(earliestStart).map { t =>
          // Try to allocate resources and build a TaskSchedule for this start time
          scheduleTaskAtTime(ti.task, ti.orderId, ti.unitNumber, t, state, prl, hrl).map:
            case (ts, updatedLoad) =>
              // Task scheduled successfully: mark it as completed
              val newCompleted = state.completed + ((ti.orderId, ti.unitNumber, ti.task.id.to))
              // Unlock next task in the product if this one is its dependency
              val newlyReady = waiting.filter(w =>
                w.orderId == ti.orderId &&
                  w.unitNumber == ti.unitNumber &&
                  ti.product.taskList.drop(ti.indexInProduct + 1).headOption.exists(_.id == w.task.id) &&
                  newCompleted.contains((w.orderId, w.unitNumber, ti.task.id.to))
              )

              val remainingWaiting = waiting.filterNot(newlyReady.contains)

              // Update the schedule state with the new task
              val newState = ScheduleState(ts :: state.scheduled, // Add the task to scheduled list
                (t, ts) :: state.resourceTimeline, // Track resource usage at this time
                updatedLoad, // Update human workload
                newCompleted // Mark task as completed
              )

              // Return updated state + unlocked tasks
              (newState, newlyReady, remainingWaiting)
          // Take the first time t for which scheduling succeeded
        }.collectFirst { case Right(r) => r }

        scheduledResult match
          case Some((newState, unlocked, newWaiting)) =>
            // Task successfully scheduled, so we continue with remaining + newly ready tasks
            scheduleReadyQueue(tail.enqueueAll(unlocked), newWaiting, newState, prl, hrl)
          case None =>
            // Could not schedule task at any tried time because all resources were busy
            // Instead of failing, we re-enqueue the task to retry later
            // This enables parallelism: another task might free up the needed resources
            scheduleReadyQueue(tail.enqueue(ti), waiting, state, prl, hrl)

  // Determines the earliest start time for a task instance, based on its dependency (previous task in the product's sequence)
  def getEarliestStart(ti: TaskInstance, state: ScheduleState): Int =
    if ti.indexInProduct == 0 then 0
    else
      ti.product.taskList.lift(ti.indexInProduct - 1) match
        case Some(prevTask) =>
          // Find the end time of the previous task in the product's sequence for the same unit
          state.scheduled.find(ts =>
            ts.orderID.to == ti.orderId &&
              ts.productNumber == ti.unitNumber &&
              ts.task.to == prevTask.id.to
          ).map(_.end).getOrElse(0)
        case None => 0

  // Attempts to schedule a task at a given start time.
  // Returns the resulting TaskSchedule and updated human load if successful.
  def scheduleTaskAtTime(
                          task: Task,
                          orderId: String,
                          unitNumber: Int,
                          start: Int,
                          state: ScheduleState,
                          prl: List[PhysicalResources],
                          hrl: List[HumanResources]
                        ): Result[(TaskSchedule, Map[String, Int])] =

    val resourceTypes: List[String] = task.resourceList.map(_.to)

    // Tries to allocate the required physical and human resources for a task at a specific time.
    // Returns the allocated resource pairs if successful, or None if allocation fails.
    def allocateResourcesForTask(
                                  resources: List[String],
                                  prl: List[PhysicalResources],
                                  hrl: List[HumanResources],
                                  start: Int,
                                  duration: Int,
                                  state: ScheduleState
                                ): Option[(List[PhysicalResources], List[HumanResources])] =

      @tailrec
      def assign(
                  remaining: List[String],
                  usedPRs: List[PhysicalResources],
                  usedHRs: List[HumanResources],
                  usedHumanIds: Set[String]
                ): Option[(List[PhysicalResources], List[HumanResources])] = remaining match

        // All resources successfully allocated
        case Nil => Some((usedPRs, usedHRs))

        case resType :: tail =>
          // Try to find an available physical resource of the correct type
          val availablePR = prl
            .filterNot(pr => usedPRs.exists(_.id == pr.id)) //Hasnt been used
            .filter(_.tipo.to == resType) //Matches the required type
            .filter(pr => isResourceFree(pr.id.to, start, duration, state))

          availablePR.headOption match
            case None => None // Cannot find suitable physical resource
            case Some(pr) =>
              // Try to find a compatible human resource for that physical resource
              val availableHR = hrl
                .filter(hr => hr.tipo.exists(_.to == resType)) // Can operate this type
                .filterNot(hr => usedHumanIds.contains(hr.id.to)) // Is not used
                .filter(hr => isResourceFree(hr.id.to, start, duration, state)) // is available at that time
                .sortBy(hr => hr.tipo.map(_.to).distinct.size)

              availableHR.headOption match
                case Some(hr) =>
                  // Assign PR and HR, and continue with remaining resources
                  assign(tail, pr :: usedPRs, hr :: usedHRs, usedHumanIds + hr.id.to)
                case None => None

      assign(resources, Nil, Nil, Set.empty)

    // Once allocated, create the TaskSchedule and update human load
    for {
      (allocatedPRs, allocatedHRs) <-
        allocateResourcesForTask(resourceTypes, prl, hrl, start, task.duration.to, state)
          .fold(Left(DomainError.ImpossibleSchedule))(Right(_))

      ts <- TaskSchedule.from(orderId, unitNumber, task.id.to, start, start + task.duration.to, allocatedPRs, allocatedHRs)
        .left.map(_ => DomainError.ImpossibleSchedule)

    } yield
      // Update human workload counter for tracking balancing or stats
      val updatedLoad = allocatedHRs.foldLeft(state.humanLoad) { (load, hr) =>
        load.updatedWith(hr.id.to)(_.map(_ + 1).orElse(Some(1)))
      }
      (ts, updatedLoad)

  // Checks whether a given resource (by ID) is free during the time interval [start, start + duration)
  def isResourceFree(
                      resourceId: String,
                      start: Int,
                      duration: Int,
                      state: ScheduleState
                    ): Boolean =
    val end = start + duration
    !state.resourceTimeline.exists { case (_, ts) =>
      val overlap = ts.start < end && start < ts.end
      val involved = ts.hrl.exists(_.id.to == resourceId) || ts.prl.exists(_.id.to == resourceId)
      overlap && involved
    }
