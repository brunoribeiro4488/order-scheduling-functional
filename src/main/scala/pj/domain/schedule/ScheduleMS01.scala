package pj.domain.schedule

import scala.xml.Elem
import pj.domain.*
import pj.domain.model.{PhysicalResources, TaskSchedule}
import pj.xml.{XML, XMLToDomain, DomainToXML}

import scala.xml.Node


object ScheduleMS01 extends Schedule:

  // TODO: Create the code to implement a functional domain model for schedule creation
  //       Use the xml.XML code to handle the xml elements
  //       Refer to https://github.com/scala/scala-xml/wiki/XML-Processing for xml creation
  def create(xml: Elem): Result[Elem] =

    for
      prl <- XMLToDomain.createPhysicalResources(xml)
      hrl <- XMLToDomain.createHumanResources(xml)
      tl  <- XMLToDomain.createTasks(xml,prl)
      pl  <- XMLToDomain.createProducts(xml,tl)
      ol  <- XMLToDomain.createOrders(xml,pl)
      scheduled <- AlgorithmMS01.scheduleMS01(prl, hrl, tl, pl, ol)
    yield DomainToXML.createXMLElem(scheduled.reverse)
