package pj.properties

import org.scalacheck.*
import org.scalacheck.Prop.forAll
import pj.domain.model.*
import pj.domain.simpleTypes.SimpleTypes.*
import pj.properties.SimpleGenerators.*
import pj.properties.ComplexGenerators.*
import pj.domain.*
import pj.domain.schedule.AlgorithmMS01

import scala.jdk.CollectionConverters.*
import java.util.ArrayList

object PropertiesTests extends Properties("Schedule"):

  property("The complete schedule must schedule all the tasks of all the products needed.") =
    forAll(genValidAgenda):
      case (orders, products, humans, physicals, tasks) =>
        val schedule = AlgorithmMS01.scheduleMS01(physicals,humans,tasks,products,orders)
        schedule.fold(
          _ => false,
          scheduleResult => {
            val scheduled: Set[(IdOrder, Int, IdTask)] =
              scheduleResult.map(st => (st.orderID, st.productNumber, st.task)).toSet

            val expected: Set[(IdOrder, Int, IdTask)] = orders.flatMap { order =>
              val productTasks = products
                .find(_.idProduct == order.product.idProduct)
                .map(_.taskList)
                .getOrElse(Nil)

              val quantity = order.quantity.to

              (1 to quantity).flatMap { productNumber =>
                productTasks.map(task => (order.idOrder, productNumber, task.id))
              }
            }.toSet

            expected.subsetOf(scheduled)
          }
        )

  property("The same resource cannot be used at the same time by two tasks.") =
    forAll(genValidAgenda):
      case (orders, products, humans, physicals, tasks) =>
        val schedule = AlgorithmMS01.scheduleMS01(physicals, humans, tasks, products, orders)

        schedule.fold(
          _ => false,
          scheduleResult => {

            val tasksPerHuman: Map[HumanResources, Seq[TaskSchedule]] =
              scheduleResult
                .flatMap(ts => ts.hrl.map(hr => (hr, ts)))
                .groupBy(_._1)
                .map { case (hr, pairs) => (hr, pairs.map(_._2)) }

            tasksPerHuman.forall { case (_, rawList) =>
              val taskList: List[TaskSchedule] = rawList.toList
              val sorted = taskList.sortBy(_.start)
              sorted.sliding(2).forall {
                case List(prev, next) => prev.end <= next.start
                case _ =>
                  val tasksPerPhysical: Map[PhysicalResources, Seq[TaskSchedule]] =
                    scheduleResult
                      .flatMap(ts => ts.prl.map(pr => (pr, ts)))
                      .groupBy(_._1)
                      .map { case (pr, pairs) => (pr, pairs.map(_._2)) }

                  tasksPerPhysical.forall { case (_, rawList) =>
                    val taskList: List[TaskSchedule] = rawList.toList
                    val sorted = taskList.sortBy(_.start)
                    sorted.sliding(2).forall {
                      case List(prev, next) => prev.end <= next.start
                      case _ => true
                    }
                  }
              }
            }
          }
        )

  property("The resources of the scheduled tasks must match those of the input tasks, and the allocated humans must be capable of operating resources of that type.") =
    forAll(genValidAgenda):
      case (orders, products, humans, physicals, tasks) =>
        val schedule = AlgorithmMS01.scheduleMS01(physicals, humans, tasks, products, orders)

        schedule.fold(
          _ => false,
          scheduleResult => {
            scheduleResult.forall(taskScheduled =>
              val checkPhysicals = tasks.find(_.id.to == taskScheduled.task.to).fold(
                false
              )(
                t =>
                  val inputResourceTypes = t.resourceList.sortBy(_.to)
                  val outputResourceTypes = taskScheduled.prl.map(_.tipo).sortBy(_.to)
                  inputResourceTypes == outputResourceTypes
              )
              val checkHumans = taskScheduled.prl.zip(taskScheduled.hrl).forall{
                case (physical, human) =>
                  humans.find(_.name.to == human.name.to).fold(
                    false
                  )(
                    h=>
                      h.tipo.contains(physical.tipo)
                  )
              }
              checkPhysicals && checkHumans
            )
          }
        )



  property("For every task Scheduled, the start time < end time , and end time - start time == duration of the task") =
    forAll(genValidAgenda):
      case (orders, products, humans, physicals, tasks) =>
        val schedule = AlgorithmMS01.scheduleMS01(physicals, humans, tasks, products, orders)
        schedule.fold(
          _ => false,
          scheduleResult => {
            scheduleResult.forall(task =>
              val id = tasks.find(task1 => task1.id == task.task )
              id match
                case Some(value) =>
                  (task.start < task.end && (task.end - task.start) == value.duration.to) && task.start >= 0
                case None =>
                  false
            )
          }
        )

  property("In the milestone 1 algorithm, the final task end time must be equal to the sum of all tasks duration") =
    forAll(genParallelTaskCase):
      case (orders, products, humans, physicals, tasks) =>
        val schedule = AlgorithmMS01.scheduleMS01(physicals, humans, tasks, products, orders)

        schedule.fold(
          _ => false,
          scheduleResult => {
            val soma = orders.foldLeft(0) { (total, order) =>
              products.find(_.idProduct == order.product.idProduct).fold(total) { product =>
                val sumDurations = product.taskList.map(_.duration.to).sum
                total + (sumDurations * order.quantity.to)
              }
            }
            scheduleResult.headOption match
              case Some(value) =>
                value.end == soma
              case None =>
                false
          }
        )

  property("In the milestone 1 algorithm, the physical resources won't be distributed accordingly") =
    forAll(genConflictingResourceAssignment) {
      case (orders, products, humans, physicals, tasks) =>
        val schedule = AlgorithmMS01.scheduleMS01(physicals, humans, tasks, products, orders)
        schedule match
          case Left(DomainError.ResourceUnavailable(_, _)) =>
            true
          case _ =>
            false

    }