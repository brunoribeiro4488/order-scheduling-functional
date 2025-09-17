package pj.domain.model

import pj.domain.simpleTypes.SimpleTypes.{IdOrder, IdTask, Result}

final case class TaskSchedule(orderID: IdOrder, productNumber: Int, task: IdTask, start: Int, end: Int, prl: List[PhysicalResources], hrl: List[HumanResources])

object TaskSchedule:
  def from(orderID: String, productNumber: Int, task: String, start: Int, end: Int, prl: List[PhysicalResources], hrl: List[HumanResources]): Result[TaskSchedule] =
    for
      orderIDf <- IdOrder.from(orderID)
      taskID   <- IdTask.from(task)
    yield TaskSchedule(orderIDf,productNumber,taskID,start,end,prl, hrl)


