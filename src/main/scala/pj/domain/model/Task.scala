package pj.domain.model

import pj.domain.*
import pj.domain.DomainError.*
import pj.domain.simpleTypes.SimpleTypes.*
import pj.xml.XML

final case class Task(id: IdTask,duration: Duration, resourceList: List[ResourceType])
object Task:
  def from(id: String,duration: String, resourceList: List[String]): Result[Task] =
    for
      idt               <- IdTask.from(id)
      durationt         <- Duration.from(duration)
      resourceTypeList  <- XML.traverse(resourceList,ResourceType.from)
    yield Task(idt,durationt,resourceTypeList)
