package pj.domain.schedule

import scala.language.adhocExtensions
import org.scalatest.funsuite.AnyFunSuite
import pj.domain.model.{HumanResources, Order, PhysicalResources, Product, Task}
import pj.domain.simpleTypes.SimpleTypes.*
import pj.domain.DomainError
import pj.xml.XML

import scala.xml.Node

// TODO: Create the code to test a functional domain model for schedule creation.
//       create files in the files/test/ms01 folder
class ScheduleMS01Test extends AnyFunSuite:

  //Physical Resources Tests

  test("Create Physical Resources"):
    val id = "PRS_1"
    val tipo = "PRST 1"
    val result = PhysicalResources.from(id, tipo)

    val expected = for {
      idp   <- IdPhysical.from(id)
      tipop <- ResourceType.from(tipo)
    } yield PhysicalResources(idp, tipop)

    assert(result == expected)


  test("Create Physical Resources invalid id"):
    val id = "PRST 1"
    val tipo = "PRST 1"
    val result = PhysicalResources.from(id, tipo)

    assert(result.fold(de => de == DomainError.InvalidPhysicalId(id), _ => false))

  test("Create Physical Resources invalid Type"):
    val id = "PRS_1"
    val tipo = "PRS 1"
    val result = PhysicalResources.from(id, tipo)

    assert(result.fold(de => de == DomainError.ResourceTypeError(tipo), _ => false))

  //Simple Type IdPhysical Test

  test("Create IdPhysical successfully"):
    val id = "PRS_1"
    val result = IdPhysical.from(id)

    assert(result.fold(de => false, m => m.to == id))

  test("IdPhysical should start with PRS_"):
    val id = "PRST_1"
    val result = IdPhysical.from(id)

    assert(result.fold(de => de == DomainError.InvalidPhysicalId(id), _ => false))

  //Simple Type ResourceType Test

  test("Create ResourceType successfully"):
    val tipo = "PRST 1"
    val result = ResourceType.from(tipo)

    assert(result.fold(de => false, m => m.to == tipo))

  test("ResourceType should start with PRST"):
    val tipo = "PRS 1"
    val result = ResourceType.from(tipo)

    assert(result.fold(de => de == DomainError.ResourceTypeError(tipo), _ => false))


  //Human Resources Tests

  test("Create Human Resources"):
    val id = "HRS_1"
    val tipo1 = "PRST 1"
    val tipo2 = "PRST 2"
    val name = "Maria"
    val result = HumanResources.from(id,name,List(tipo1,tipo2))

    val expected = for {
      idh    <- IdHuman.from(id)
      nameh  <- Name.from(name)
      tipo1H <- ResourceType.from(tipo1)
      tipo2H <- ResourceType.from(tipo2)
    } yield HumanResources(idh,nameh,List(tipo1H,tipo2H))

    assert(result == expected)



  test("Create Human Resources invalid id"):
    val id = "HRP_1"
    val tipo1 = "PRST 1"
    val tipo2 = "PRST 2"
    val name = "Maria"
    val result = HumanResources.from(id, name, List(tipo1, tipo2))

    assert(result.fold(de => de == DomainError.InvalidHumanId(id), _ => false))

  test("Create Human Resources invalid name"):
    val id = "HRS_1"
    val tipo1 = "PRST 1"
    val tipo2 = "PRST 2"
    val name = "Maria."
    val result = HumanResources.from(id, name, List(tipo1, tipo2))

    assert(result.fold(de => de == DomainError.InvalidName(name), _ => false))


  test("Create Human Resources invalid Type"):
    val id = "HRS_1"
    val tipo1 = "PRST 1"
    val tipo2 = "PRS 2"
    val name = "Maria"
    val result = HumanResources.from(id, name, List(tipo1, tipo2))

    assert(result.fold(de => de == DomainError.ResourceTypeError(tipo2), _ => false))

  //Simple Type IdHuman Test

  test("Create IdHuman successfully"):
    val id = "HRS_1"
    val result = IdHuman.from(id)

    assert(result.fold(de => false, m => m.to == id))

  test("IdHuman should start with HRS_"):
    val id = "HRT_1"
    val result = IdHuman.from(id)

    assert(result.fold(de => de == DomainError.InvalidHumanId(id), _ => false))

  //Simple Type Name Test

  test("Create Name successfully"):
    val name = "Antonio"
    val result = Name.from(name)

    assert(result.fold(de => false, m => m.to == name))

  test("Name can't have special characters"):
    val name = "Antonio."
    val result = Name.from(name)

    assert(result.fold(de => de == DomainError.InvalidName(name), _ => false))

  //Task Test

  test("Create Task"):
    val id = "TSK_1"
    val duration = "70"
    val resourceList = List("PRST 1","PRST 2","PRST 3")

    val result = Task.from(id,duration,resourceList)

    val expected =
      for
        idf               <- IdTask.from(id)
        durationf         <- Duration.from(duration)
        resourceTypeList  <- XML.traverse(resourceList,ResourceType.from)
      yield Task(idf,durationf,resourceTypeList)

    assert(result == expected)

  test("Create Task with invalid id"):
    val id = "TS_1"
    val duration = "70"
    val resourceList = List("PRST 1", "PRST 2", "PRST 3")

    val result = Task.from(id, duration, resourceList)

    assert(result.fold(de => de == DomainError.InvalidTaskId(id), _ => false))


  test("Create Task with invalid duration - negative"):
    val id = "TSK_1"
    val duration = "-70"
    val resourceList = List("PRST 1", "PRST 2", "PRST 3")

    val result = Task.from(id, duration, resourceList)

    assert(result.fold(de => de == DomainError.InvalidDuration(duration), _ => false))

  test("Create Task with invalid duration - not numerical"):
    val id = "TSK_1"
    val duration = "fifty"
    val resourceList = List("PRST 1", "PRST 2", "PRST 3")

    val result = Task.from(id, duration, resourceList)

    assert(result.fold(de => de == DomainError.InvalidDuration(duration), _ => false))


  // Simple type IdTask

  test("Create IdTask successfully"):
    val id = "TSK_1"
    val result = IdTask.from(id)

    assert(result.fold(de => false, m => m.to == id))

  test("Create invalid IdTask"):
    val id = "TST_1"
    val result = IdTask.from(id)

    assert(result.fold(de => de == DomainError.InvalidTaskId(id), m => false))

  // Simple type Duration

  test("Create Duration successfully"):
    val duration = "50"
    val numericalDuration = 50
    val result = Duration.from(duration)

    assert(result.fold(de => false, m => m.to == numericalDuration))

  test("Create invalid Duration - negative"):
    val duration = "-50"
    val result = Duration.from(duration)

    assert(result.fold(de => de == DomainError.InvalidDuration(duration), m => false))

  test("Create invalid Duration - not numerical"):
    val duration = "fifty"
    val result = Duration.from(duration)

    assert(result.fold(de => de == DomainError.InvalidDuration(duration), m => false))


  //Test Product


  test("Create Product"):
    val id = "PRD_1"
    val name = "Product 1"
    val taskResult = Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))

    val result =
      for
        task <- taskResult
        product <- Product.from(id,name,List(task))
      yield product

    val expected =
      for
        idf         <- IdProduct.from(id)
        namef       <- ProductName.from(name)
        taskExpected  <- Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))
      yield Product(idf,namef,List(taskExpected))

    assert(result == expected)

  test("Create Product with invalid id"):
    val id = "PR_1"
    val name = "Product 1"
    val taskResult = Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))

    val result =
      for
        task <- taskResult
        product <- Product.from(id, name, List(task))
      yield product

    assert(result.fold(de => de == DomainError.InvalidProductId(id), _ => false))


  test("Create Product with invalid Name"):
    val id = "PRD_1"
    val name = ""
    val taskResult = Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))

    val result =
      for
        task <- taskResult
        product <- Product.from(id, name, List(task))
      yield product

    assert(result.fold(de => de == DomainError.InvalidProductName(name), _ => false))


  //Order Test

  test("Create Order"):
    val id = "ORD_1"
    val quantity="1"


    val result =
      for
        taskref <- Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))
        prdref <- Product.from("PRD_1", "Product 1", List(taskref))
        order <- Order.from(id, prdref, quantity)
      yield order

    val expected =
      for
        idRorderf  <- IdOrder.from(id)
        taskResult <- Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))
        idProductf <- Product.from("PRD_1", "Product 1", List(taskResult))
        quantityf  <- Quantity.from(quantity)
      yield Order(idRorderf, idProductf, quantityf)

    assert(result == expected)

  test("Create Order with invalid id"):
    val id = "OR_1"
    val quantity="1"

    val result =
      for
        taskref <- Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))
        prdref <- Product.from("PRD_1", "Product 1", List(taskref))
        order <- Order.from(id, prdref, quantity)
      yield order

    assert(result.fold(de => de == DomainError.InvalidOrderId(id), _ => false))


  test("Create Order with invalid Product Id"):
    val id = "ORD_1"
    val wrongId = "PR_1"
    val quantity="1"

    val result =
      for
        taskref <- Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))
        prdref <- Product.from(wrongId, "Product 1", List(taskref))
        order <- Order.from(id, prdref, quantity)
      yield order


    assert(result.fold(de => de == DomainError.InvalidProductId(wrongId), _ => false))


  test("Create Order with invalid Quantity - negative"):
    val id = "ORD_1"
    val quantity = "-1"

    val result =
      for
        taskref <- Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))
        prdref <- Product.from("PRD_1", "Product 1", List(taskref))
        order <- Order.from(id, prdref, quantity)
      yield order

    assert(result.fold(de => de == DomainError.InvalidQuantity(quantity), _ => false))


  test("Create Order with invalid Quantity - not numerical"):
    val id = "ORD_1"
    val quantity = "gergerger"

    val result =
      for
        taskref <- Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))
        prdref <- Product.from("PRD_1", "Product 1", List(taskref))
        order <- Order.from(id, prdref, quantity)
      yield order

    assert(result.fold(de => de == DomainError.InvalidQuantity(quantity), _ => false))


  test("Create Order with invalid Quantity - zero"):
    val id = "ORD_1"
    val quantity = "0"

    val result =
      for
        taskref <- Task.from("TSK_1", "70", List("PRST 1", "PRST 2", "PRST 3"))
        prdref <- Product.from("PRD_1", "Product 1", List(taskref))
        order <- Order.from(id, prdref, quantity)
      yield order

    assert(result.fold(de => de == DomainError.InvalidQuantity(quantity), _ => false))


  //Simple type Quantity

  test("Create Quantity successfully"):
    val quantity = "50"
    val numericalquantity = 50
    val result = Quantity.from(quantity)

    assert(result.fold(de => false, m => m.to == numericalquantity))

  test("Create invalid Quantity - negative"):
    val quantity = "-50"
    val result = Quantity.from(quantity)

    assert(result.fold(de => de == DomainError.InvalidQuantity(quantity), m => false))

  test("Create invalid Quantity - not numerical"):
    val quantity = "egergre"
    val result = Quantity.from(quantity)

    assert(result.fold(de => de == DomainError.InvalidQuantity(quantity), m => false))

  test("Create invalid Quantity - zero"):
    val quantity = "0"
    val result = Quantity.from(quantity)

    assert(result.fold(de => de == DomainError.InvalidQuantity(quantity), m => false))


  //Simple type IdProduct

  test("Create IdProduct successfully"):
    val id = "PRD_1"
    val result = IdProduct.from(id)

    assert(result.fold(de => false, m => m.to == id))

  test("Create invalid IdProduct"):
    val id = "PRF_1"
    val result = IdProduct.from(id)

    assert(result.fold(de => de == DomainError.InvalidProductId(id), m => false))


  //Simple type IdProduct

  test("Create Product Name successfully"):
    val name = "ola"
    val result = ProductName.from(name)

    assert(result.fold(de => false, m => m.to == name))

  test("Create invalid Product Name"):
    val name = ""
    val result = ProductName.from(name)

    assert(result.fold(de => de == DomainError.InvalidProductName(name), m => false))