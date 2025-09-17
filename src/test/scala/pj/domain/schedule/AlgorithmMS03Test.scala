package pj.domain.schedule

import scala.language.adhocExtensions
import org.scalatest.funsuite.AnyFunSuite
import pj.domain.model.*
import pj.domain.simpleTypes.SimpleTypes.*
import pj.domain.DomainError
import pj.domain.schedule.AlgorithmMS03.*
import pj.xml.XML

class AlgorithmMS03Test extends AnyFunSuite:

  test("getEarliestStart returns 0 for first task in product"):
    val task = Task.from("TSK_1", "5", List("PRST 1"))
    val product = task.flatMap(t => Product.from("PRD_1", "P1", List(t)))
    val result = for {
      t <- task
      p <- product
    } yield
      val ti = TaskInstance("ORD_1", 1, t, 0, 0, p)
      val start = getEarliestStart(ti, ScheduleState(Nil, Nil, Map(), Set()))
      assert(start == 0)

    assert(result.isRight)

  test("getEarliestStart returns previous task's end time"):
    val t1 = Task.from("TSK_1", "5", List("PRST 1"))
    val t2 = Task.from("TSK_2", "3", List("PRST 1"))
    val product = for {
      task1 <- t1
      task2 <- t2
      prod <- Product.from("PRD_1", "P1", List(task1, task2))
    } yield (task1, task2, prod)

    val result = for {
      (task1, task2, product) <- product
      ts <- TaskSchedule.from("ORD_1", 1, "TSK_1", 0, 5, Nil, Nil)
    } yield
      val state = ScheduleState(List(ts), Nil, Map(), Set())
      val ti = TaskInstance("ORD_1", 1, task2, 1, 1, product)
      assert(getEarliestStart(ti, state) == 5)

    assert(result.isRight)

  test("isResourceFree returns true if not scheduled"):
    val result = isResourceFree("PRS_1", 0, 5, ScheduleState(Nil, Nil, Map(), Set()))
    assert(result)

  test("isResourceFree returns false if overlapping task scheduled"):
    val result = for {
      p <- PhysicalResources.from("PRS_1", "PRST 1")
      ts <- TaskSchedule.from("ORD_1", 1, "TSK_1", 2, 6, List(p), Nil)
    } yield
      val state = ScheduleState(Nil, List((2, ts)), Map(), Set())
      val free = isResourceFree("PRS_1", 3, 2, state)
      assert(!free)

    assert(result.isRight)

  test("scheduleTaskAtTime succeeds when resources available"):
    val pr = PhysicalResources.from("PRS_1", "PRST 1")
    val hr = HumanResources.from("HRS_1", "Maria", List("PRST 1"))
    val task = Task.from("TSK_1", "2", List("PRST 1"))

    val result = for {
      p <- pr
      h <- hr
      t <- task
      r <- scheduleTaskAtTime(t, "ORD_1", 1, 0, ScheduleState(Nil, Nil, Map(), Set()), List(p), List(h))
    } yield
      val (ts, _) = r
      assert(ts.task.to == "TSK_1")
      assert(ts.start == 0)
      assert(ts.end == 2)

    assert(result.isRight)

  test("scheduleTaskAtTime fails when resources unavailable"):
    val pr = PhysicalResources.from("PRS_1", "PRST 2")
    val hr = HumanResources.from("HRS_1", "Maria", List("PRST 2"))
    val task = Task.from("TSK_1", "2", List("PRST 1")) // Needs PRST 1, not PRST 2

    val result = for {
      p <- pr
      h <- hr
      t <- task
      r <- scheduleTaskAtTime(t, "ORD_1", 1, 0, ScheduleState(Nil, Nil, Map(), Set()), List(p), List(h))
    } yield r

    assert(result == Left(DomainError.ImpossibleSchedule))




