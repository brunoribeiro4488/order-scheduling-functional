package pj.properties

import org.scalacheck.Gen
import pj.domain.model.*
import pj.domain.simpleTypes.SimpleTypes.*
import pj.properties.SimpleGenerators.*
import org.scalacheck.*
import org.scalacheck.Prop.forAll
import scala.jdk.CollectionConverters.*
import java.util.ArrayList
import pj.properties.GlobalVariables.*
object ComplexGenerators:

  def genValidAgenda: Gen[(List[Order],List[Product],List[HumanResources],List[PhysicalResources],List[Task])] =

    for {
      numResources <- Gen.choose(minResources,maxResources)
      resources <- Gen.sequence((1 to numResources).toList.map(i => genResourceType(i.toString)))

      numTasks <- Gen.choose(minNumTasks,maxNumTasks)
      tasks <- Gen.sequence((1 to numTasks).toList.map(i => genTask(i, resources.asScala.toList)))
      resourcesTypeList = tasks.asScala.toList.flatMap(_.resourceList)

      physicals <- Gen.sequence(
        resourcesTypeList.zipWithIndex.map { case (resType, idx) =>
          genPhysical(idx + 1, resType)
        }
      )
      humans <- Gen.sequence(
        resourcesTypeList.zipWithIndex.map { case (resType, idx) =>
          genHuman(idx + 1, List(resType))
        }
      )

      numProducts <- Gen.choose(minProduct,maxProduct)
      products <- Gen.sequence((1 to numProducts).toList.map(i => genProduct(i, tasks.asScala.toList)))

      numOrders <- Gen.choose(minOrder,maxOrder)
      orders <- Gen.sequence((1 to numOrders).toList.map(i => genOrder(i, products.asScala.toList)))

    } yield (orders.asScala.toList,products.asScala.toList,humans.asScala.toList,physicals.asScala.toList,tasks.asScala.toList)


  def genParallelTaskCase: Gen[(List[Order],List[Product],List[HumanResources],List[PhysicalResources],List[Task])] =
    for {
      numResources <- Gen.choose(minResources, maxResources)
      resources <- Gen.sequence((1 to numResources).toList.map(i => genResourceType(i.toString)))


      numTasks <- Gen.choose(minNumTasks, maxNumTasks)
      tasks <- Gen.sequence((1 to numTasks).toList.map(i => genTask(i, resources.asScala.toList)))
      resourcesTypeList = tasks.asScala.toList.flatMap(_.resourceList)
      resourcesTypeListDuplicate = resourcesTypeList:::resourcesTypeList


      physicals <- Gen.sequence(
        resourcesTypeListDuplicate.zipWithIndex.map { case (resType, idx) =>
          genPhysical(idx + 1, resType)
        }
      )

      humans <- Gen.sequence(
        resourcesTypeListDuplicate.zipWithIndex.map { case (resType, idx) =>
          genHuman(idx + 1, List(resType))
        }
      )

      numProducts <- Gen.choose(minProduct, maxProduct)
      products <- Gen.sequence((1 to numProducts).toList.map(i => genProduct(i, tasks.asScala.toList)))

      numOrders <- Gen.choose(minOrder, maxOrder)
      orders <- Gen.sequence((1 to numOrders).toList.map(i => genOrder(i, products.asScala.toList)))

    } yield (orders.asScala.toList, products.asScala.toList, humans.asScala.toList, physicals.asScala.toList, tasks.asScala.toList)


  def genConflictingResourceAssignment: Gen[(List[Order], List[Product], List[HumanResources], List[PhysicalResources], List[Task])] =

    val t = for {
      numResources <- Gen.choose(minResources, maxResources)
      resources <- Gen.sequence((1 to numResources).toList.map(i => genResourceType(i.toString)))

      (firstHumans, remainingResources, firstTask, firstPhysical) <- resources.asScala.toList match
        case res1 :: res2 :: rest =>
          for {
            human1 <- genHuman(1, List(res1, res2))
            human2 <- genHuman(2, List(res1))
            task <- genTaskSetResources(1, List(res1, res2))
            physical1 <- genPhysical(1, res1)
            physical2 <- genPhysical(2, res2)
          } yield (List(human1, human2), rest, task, List(physical1, physical2))
        case _ => Gen.fail

      numTasks <- Gen.choose(minNumTasks, maxNumTasks)
      secondTasks <- Gen.sequence((1 until numTasks).toList.map(i => genTask(i + 1, remainingResources)))
      resourcesTypeList = secondTasks.asScala.toList.flatMap(_.resourceList)
      secondPhysicals <- Gen.sequence(
        resourcesTypeList.zipWithIndex.map { case (resType, idx) =>
          genPhysical(idx + 3, resType)
        }
      )

      secondHumans <- Gen.sequence(
        resourcesTypeList.zipWithIndex.map { case (resType, idx) =>
          genHuman(idx + 3, List(resType))
        }
      )

      humans = firstHumans ::: secondHumans.asScala.toList
      physicals = firstPhysical ::: secondPhysicals.asScala.toList
      tasks = firstTask :: secondTasks.asScala.toList

      /*
      numProducts <- Gen.choose(minProduct, maxProduct)
      firstProduct <- genProductSetTasks(1, List(firstTask))
      secondProducts <- Gen.sequence((1 until numProducts).toList.map(i => genProduct(i + 1, tasks)))
       */

      numProducts <- Gen.choose(minProduct, maxProduct)
      firstProduct <- genProductSetTasks(1, List(firstTask))
      secondProducts <- Gen.sequence((1 to numProducts).toList.map(i => genProduct(i + 1, tasks)))

      numOrders <- Gen.choose(minOrder, maxOrder)
      firstOrder <- genOrder(1, List(firstProduct))
      secondOrders <- Gen.sequence((1 to numOrders).toList.map(i => genOrder(i + 1, secondProducts.asScala.toList)))

      products = firstProduct :: secondProducts.asScala.toList
      orders = firstOrder :: secondOrders.asScala.toList

    } yield (orders, products, humans, physicals, tasks)

    t

