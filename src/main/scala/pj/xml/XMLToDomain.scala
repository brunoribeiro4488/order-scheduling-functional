package pj.xml

import pj.domain.*
import pj.domain.model.*
import pj.xml.XML

import scala.xml.{Elem, Node}


object XMLToDomain:

 
  def createPhysicalResources(xml: Elem): Result[List[PhysicalResources]] =
    val prs = xml \ "PhysicalResources" \ "Physical"
    val prdl = XML.traverse(prs, createPhysicalResource)
    prdl


  private def createPhysicalResource(node: Node): Result[PhysicalResources] =
    for
      idPR <- XML.fromAttribute(node,"id")
      tipo <- XML.fromAttribute(node, "type")
      pr <- PhysicalResources.from(idPR, tipo)
    yield pr


  def createHumanResources(xml: Elem): Result[List[HumanResources]] =
    val prs = xml \ "HumanResources" \ "Human"
    val prdl = XML.traverse(prs, createHumanResource)
    prdl


  private def createHumanResource(node: Node): Result[HumanResources] =
    val handles = node \ "Handles"
    val h = handles.map( h => h \@ "type")

    for
      idPR <- XML.fromAttribute(node, "id")
      tipo <- XML.fromAttribute(node, "name")
      pr <- HumanResources.from(idPR, tipo,h)
    yield pr


  def createTasks(xml: Elem,presourceList:List[PhysicalResources]): Result[List[Task]] =
    val ts = xml \ "Tasks" \ "Task"
    val tl = XML.traverse(ts, node => createTask(node, presourceList))
    tl


  private def createTask(node: Node,presourceList:List[PhysicalResources]): Result[Task] =
    val pr = node \ "PhysicalResource"
    val prl = pr.map(h => h \@ "type")

    for
      idPR <- XML.fromAttribute(node, "id")
      duration <- XML.fromAttribute(node, "time")
      _ <- prl.find(t => !presourceList.exists(_.tipo.to == t)).fold(Right(()))(missing => Left(DomainError.TaskUsesNonExistentPRT(missing)))
      pr <- Task.from(idPR, duration, prl.toList)
    yield pr

  def createProducts(xml: Elem,taskList:List[Task]): Result[List[Product]] =
    val ts = xml \ "Products" \ "Product"
    val tl = XML.traverse(ts, node => createProduct(node, taskList))
    tl


  private def createProduct(node: Node,taskList:List[Task]): Result[Product] =
    val p = node \ "Process"
    val pl = p.map(h => h \@ "tskref").toList

    for
      idPR <- XML.fromAttribute(node, "id")
      name <- XML.fromAttribute(node, "name")
      tasks <- resolveTaskRefs(pl, taskList)
      p <- Product.from(idPR, name, tasks)
    yield p

  // Resolves taskRefs to actual Task objects
  private def resolveTaskRefs(taskRefs: List[String], allTasks: List[Task]): Result[List[Task]] =
    val taskMap = allTasks.map(t => t.id.to -> t).toMap

    XML.traverse(taskRefs, ref =>
      taskMap.get(ref).fold(Left(DomainError.TaskDoesNotExist(ref)))(Right(_))
    )

  def createOrders(xml: Elem,pl:List[Product]): Result[List[Order]] =
    val ts = xml \ "Orders" \ "Order"
    val tl = XML.traverse(ts, node => createOrder(node, pl))
    tl


  private def createOrder(node: Node, products: List[Product]): Result[Order] =
    val processNodes = node \ "Process"

    for
      idPR <- XML.fromAttribute(node, "id")
      pRefStr <- XML.fromAttribute(node, "prdref")
      product <- products.find(_.idProduct.to == pRefStr).fold(Left(DomainError.ProductDoesNotExist(pRefStr)))(Right(_))
      quantity <- XML.fromAttribute(node, "quantity")
      order <- Order.from(idPR, product, quantity)
    yield order
