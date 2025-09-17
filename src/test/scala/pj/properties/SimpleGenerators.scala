package pj.properties

import org.scalacheck.Gen
import pj.domain.model.*
import pj.domain.simpleTypes.SimpleTypes.*
import pj.xml.XML
import pj.properties.GlobalVariables.*

import scala.annotation.tailrec


object SimpleGenerators:

  def genIdTask(count: String): Gen[IdTask] = for {
    suffix <- Gen.alphaChar
    fullId = s"TSK_$suffix$count"
    idTask <- IdTask.from(fullId).fold(_=>Gen.fail,Gen.const)
  } yield idTask

  def genIdHuman(count: String): Gen[IdHuman] = for {
    suffix <- Gen.alphaChar
    fullId = s"HRS_$suffix$count"
    idHuman <- IdHuman.from(fullId).fold(_ => Gen.fail, Gen.const)
  } yield idHuman

  def genIdProduct(count: String): Gen[IdProduct] = for {
    suffix <- Gen.alphaChar
    fullId = s"PRD_$suffix$count"
    idProduct <- IdProduct.from(fullId).fold(_ => Gen.fail, Gen.const)
  } yield idProduct

  def genIdOrder(count: String): Gen[IdOrder] = for {
    suffix <- Gen.alphaChar
    fullId = s"ORD_$suffix$count"
    idOrder <- IdOrder.from(fullId).fold(_ => Gen.fail, Gen.const)
  } yield idOrder

  def genProductName: Gen[ProductName] = for {
    first <- Gen.choose('A', 'Z')
    number <- Gen.choose(minProductName, maxProductName)
    aux <- Gen.listOfN(number, Gen.alphaChar).map(_.mkString)
    name <- ProductName.from((first +: aux).mkString).fold(_ => Gen.fail, Gen.const)
  } yield name

  def genDuration: Gen[Duration] = for {
    duration <- Gen.choose(minDuration,maxDuration)
    durationf <- Duration.from(duration.toString).fold(_=>Gen.fail,Gen.const)
  } yield durationf

  def genResourceType(count: String): Gen[ResourceType] = for {
    suffix <- Gen.alphaChar
    fullType = s"PRST $suffix$count"
    resourceType <- ResourceType.from(fullType).fold(_ => Gen.fail, Gen.const)
  } yield resourceType

  def genTask(count: Int, resourcesList: List[ResourceType]): Gen[Task] =
    for {
      id <- genIdTask(count.toString)
      duration <- genDuration
      num <- Gen.choose(1,resourcesList.size)
      resources <- Gen.listOfN(num, Gen.oneOf(resourcesList))
    } yield Task(id,duration,resources)

  def genIDPhysical(count: Int): Gen[IdPhysical] =
    for {
      suffix <- Gen.alphaChar
      fullId = s"PRS_$suffix$count"
      idResource <- IdPhysical.from(fullId).fold(_ => Gen.fail, Gen.const)
    } yield idResource

  def genQuantity: Gen[Quantity] =
    for {
      num <- Gen.choose(minQuantity, maxQuantity)
      quantity <- Quantity.from(num.toString).fold(_ => Gen.fail, Gen.const)
    } yield quantity

  def genPhysical(count: Int, resourceType: ResourceType): Gen[PhysicalResources] =
    for {
      physID <- genIDPhysical(count)
    } yield PhysicalResources(physID,resourceType)

  def genHuman(count: Int, resourceType: List[ResourceType]): Gen[HumanResources] =
    for {
      humanID <- genIdHuman(count.toString)
      baseName <- genName
      suffix = indexToSuffix(count)
      name <- Name.from((baseName + suffix)).fold(_ => Gen.fail, Gen.const)
    } yield HumanResources(humanID, name, resourceType)

  def genName: Gen[String] = for {
    first <- Gen.choose('A', 'Z')
    aux <- Gen.listOfN(humanNameSize, Gen.alphaChar).map(_.mkString)
  } yield (first +: aux).mkString

  def indexToSuffix(index: Int): String =
    @tailrec
    def loop(n: Int, acc: String): String =
      if (n < 0) acc
      else loop((n / 26) - 1, (('A' + (n % 26)).toChar + acc))

    loop(index, "")
  
  def genProduct(count: Int, taskList: List[Task]): Gen[Product] =
    for {
      productID <- genIdProduct(count.toString)
      name <- genProductName
      num <- Gen.choose(1,taskList.size)
      task <- Gen.pick(num, taskList)
    } yield Product(productID, name, task.toList)

  def genOrder(count: Int, productList: List[Product]): Gen[Order] =
    for {
      orderID <- genIdOrder(count.toString)
      quantity <- genQuantity
      product <- Gen.oneOf(productList)
    } yield Order(orderID, product,quantity)

  def genOrderParallelTask(count: Int, productList: List[Product]): Gen[Order] =
    for {
      orderID <- genIdOrder(count.toString)
      quantity <- genQuantityParallelTask
      product <- Gen.oneOf(productList)
    } yield Order(orderID, product, quantity)

  def genQuantityParallelTask: Gen[Quantity] =
    for {
      num <- Gen.choose(minQuantityParallel, maxQuantity)
      quantity <- Quantity.from(num.toString).fold(_ => Gen.fail, Gen.const)
    } yield quantity

  def genTaskSetResources(count: Int, resourcesList: List[ResourceType]): Gen[Task] = for {
    id <- genIdTask(count.toString)
    duration <- genDuration
  } yield Task(id, duration, resourcesList)

  def genProductSetTasks(count: Int, taskList: List[Task]): Gen[Product] =
    for {
      productID <- genIdProduct(count.toString)
      name <- genProductName
    } yield Product(productID, name, taskList)















