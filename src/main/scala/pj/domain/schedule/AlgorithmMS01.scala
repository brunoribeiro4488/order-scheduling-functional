package pj.domain.schedule

import pj.domain.DomainError
import pj.domain.simpleTypes.SimpleTypes.{IdOrder, Result}
import pj.domain.model.{HumanResources, Order, PhysicalResources, Product, Task, TaskSchedule}
import pj.xml.XML

object AlgorithmMS01:

  // Starts a loop to schedule all orders, while accumulating the taskschedules created for each order, and the duration
  def scheduleMS01(prl: List[PhysicalResources], hrl: List[HumanResources], tl: List[Task], pl: List[Product], ol: List[Order]): Result[List[TaskSchedule]] =
    // Uses foldLeft on the list of orders, which starts with an empty list of taskschedules and duration of 0
    ol.foldLeft(Right((List.empty[TaskSchedule], 0)): Result[(List[TaskSchedule], Int)]) {
      case (acc, order) =>
        for {
          (tstotal, accDuration) <- acc
          // Calls the method to schedule one order, which returns and error or the tasks scheduled and the duration taken for that given order
          (newSchedules, newDuration) <- scheduleOneOrder(prl, hrl, tl, pl, order, accDuration)
        } yield (newSchedules ::: tstotal, newDuration)
    }.map((list, _) => list)

  //Starts scheduling the product in one order, first verifies if that product exists, if yes created a loop
  // for the quantity of that product needed, while accumulating the duration and tasks scheduled
  def scheduleOneOrder(prl: List[PhysicalResources], hrl: List[HumanResources], tl: List[Task], pl: List[Product], order: Order, accumulatedDuration: Int): Result[(List[TaskSchedule], Int)] =
    //Uses a fold x times(depending on the quantity of the product in the order), to start scheduling the tasks of the given product
    (1 to order.quantity.to).toList.foldLeft(Right((List.empty[TaskSchedule], accumulatedDuration)): Result[(List[TaskSchedule], Int)]) {
      case (acc, iter) =>
        for {
          (accumulatedSchedules, accumulatedDuration) <- acc
          (taskSchedules, newAccumulatedDuration) <- scheduleTasksProduct(prl, hrl, tl, order.product, order.idOrder.to, accumulatedDuration, iter)
          //Each iteration of the fold accumulates the tasks schedules generated and the duration to execute the given tasks
        } yield (accumulatedSchedules ++ taskSchedules, newAccumulatedDuration)
      //Returns a tuple with the given list of task schedules and the duration for to execute them
      //Because foldLeft builds the taskSchedule List of each order in the reverse order, we use a .reverse to restore the correct order
    }.map { case (taskSchedules, finalDuration) =>
      (taskSchedules.reverse, finalDuration)
    }


      //Loops the tasks list inside a given product, where verifies if the tasks exists, if yes, calls
  //the next method to creat a task scheduled, while accumulating the resulting task schedule and the duration of the task
  def scheduleTasksProduct(prl: List[PhysicalResources], hrl: List[HumanResources], tl: List[Task], p: Product, orderID: String, accumulatedDuration: Int, prodNumber: Int): Result[(List[TaskSchedule], Int)] =
    //Uses a foldLeft to start scheduling the tasks of the given product unit
    p.taskList.foldLeft(Right((List.empty[TaskSchedule], accumulatedDuration)): Result[(List[TaskSchedule], Int)]) {
      case (acc, t) =>
        for {
          (tsl, time) <- acc
          //Calls the method scheduleTask to create a taskschedule for that given task, and
          //accumulates on a list, as well as the duration for that given task
          ts <- scheduleTask(prl, hrl, tl, t, orderID, prodNumber, time)
        } yield (ts :: tsl, time + t.duration.to)
      //Returns a tuple with the given list of task schedules for a unit of a certain product and the duration for to execute them
      //Because foldLeft builds the taskSchedule List of product unit in the reverse order, we use a .reverse to restore the correct order
    }.map { case (tsl, finalDuration) =>
      (tsl.reverse, finalDuration)
    }


  // This method loops the resourceList in a task, verifies if the given physical and human resources exist,
  // and tries to find a suitable one to use, the loop ends when an error is found or all physical resources inside a task were attributed
  // to a human resource
  def scheduleTask(prl: List[PhysicalResources], hrl: List[HumanResources],tl: List[Task], task: Task, orderID: String, productNumber: Int, start: Int): Result[TaskSchedule] =
    // Uses a foldleft that starts with an empty list of resources and human resources
    task.resourceList.foldLeft[Result[(List[PhysicalResources], List[HumanResources])]](Right((List.empty, List.empty))) {
      case (acc, pr) =>
        for {
          (prlf, hrlf) <- acc
          //First its created a list with the physical resources that havent been used
          // then a find is used to look for one resource that can be used for the given task
          newPhysicalResources = prl.filterNot(pr1 => prlf.exists(_.id == pr1.id))
          pr1 <- newPhysicalResources.find(_.tipo.compare(pr.to)).toRight(DomainError.ResourceUnavailable(task.id.to, pr.to))
          //The same logic is applied for human resources
          newHumanResources = hrl.filterNot(hr => hrlf.exists(_.id == hr.id))
          hr <- newHumanResources.find(_.tipo.exists(_.compare(pr.to))).toRight(DomainError.ResourceUnavailable(task.id.to, pr.to))
        } yield (pr1 :: prlf, hr :: hrlf)
      // In the end a flatMap is used to return either an error, or a TaskSchedule for the given task
      //Because foldLeft builds the human and physical resource List in the reverse order, we use a .reverse to restore the correct order
    }.flatMap { case (prList, hrList) =>
      TaskSchedule.from(orderID, productNumber, task.id.to, start, start + task.duration.to, prList.reverse, hrList.reverse)
    }
