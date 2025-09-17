package pj.xml

import pj.domain.model.TaskSchedule
import scala.xml.{Elem, Node}

object DomainToXML:

  def createXMLElem(scheduledTasks: List[TaskSchedule]): Elem =
    val taskScheduleElems = scheduledTasks.map { taskSchedule =>
      <TaskSchedule
      order={taskSchedule.orderID.toString}
      productNumber={taskSchedule.productNumber.toString}
      task={taskSchedule.task.toString}
      start={taskSchedule.start.toString}
      end={taskSchedule.end.toString}>

        <PhysicalResources>
          {taskSchedule.prl.map(pr => <Physical id={pr.id.toString}/>)}
        </PhysicalResources>

        <HumanResources>
          {taskSchedule.hrl.map(hr => <Human name={hr.name.toString}/>)}
        </HumanResources>
      </TaskSchedule>
    }

    <Schedule xmlns="http://www.dei.isep.ipp.pt/tap-2025"
              xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
              xsi:schemaLocation="http://www.dei.isep.ipp.pt/tap-2025 ../../schedule.xsd ">
      {taskScheduleElems}
    </Schedule>

