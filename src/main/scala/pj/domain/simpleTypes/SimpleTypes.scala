package pj.domain.simpleTypes
import pj.domain.*
import pj.domain.DomainError.*

import scala.util.{Failure, Success, Try}
object SimpleTypes:

  type Result[A] = Either[DomainError,A]

  opaque type ResourceType = String

  object ResourceType:
    def from(rt: String): Result[ResourceType] =
      if (rt.startsWith("PRST")) Right(rt)
      else Left(ResourceTypeError(rt))

    extension (rt: ResourceType)
      def to: String = rt
      def compare(str: String): Boolean = str == rt

  opaque type IdPhysical = String
  object IdPhysical:
    def from(ip: String): Result[IdPhysical] =
      if (ip.startsWith("PRS_")) Right(ip)
      else Left(InvalidPhysicalId(ip))

    extension (ip: IdPhysical)
      def to: String = ip

  opaque type IdHuman = String
  object IdHuman:
    def from(ih: String): Result[IdHuman] =
      if (ih.startsWith("HRS_")) Right(ih)
      else Left(InvalidHumanId(ih))

    extension (ih: IdHuman)
      def to: String = ih

  opaque type Name = String

  object Name:

    private val namePattern = "^[A-Za-z0-9][a-zA-Z0-9\\s'-]{1,49}$".r

    def from(name: String): Result[Name] =
      name match
        case n if namePattern.matches(n) => Right(n)
        case _ => Left(InvalidName(name))

    extension (name: Name)
      def to: String = name


  opaque type IdTask = String

  object IdTask:
    def from(it: String): Result[IdTask] =
      if (it.startsWith("TSK_")) Right(it)
      else Left(InvalidTaskId(it))

    extension (it: IdTask)
      def to: String = it
      def compare(str: String): Boolean = str == it

  opaque type Duration = Int
  object Duration:
    def from(d: String): Result[Duration] =
      Try(d.toInt) match
        case Failure(_) => 
          Left(DomainError.InvalidDuration(d))
        case Success(value) => 
          if(value >0) Right(value)
          else Left(DomainError.InvalidDuration(d))
    
    extension (d: Duration)
      def to: Int = d

  opaque type IdProduct = String
  object IdProduct:
    def from(idp: String): Result[IdProduct] =
      if (idp.startsWith("PRD_")) Right(idp)
      else Left(InvalidProductId(idp))

    extension (idp: IdProduct)
      def to: String = idp
      def compare(str: String): Boolean =
        idp == str
        

  opaque type ProductName = String
  object ProductName:
    def from(pn: String): Result[ProductName] =
      val s = pn.trim()
      if(s.nonEmpty) Right(pn)
      else Left(InvalidProductName(pn))

    extension (pn: ProductName)
      def to: String = pn

  opaque type IdOrder = String
  object IdOrder:
    def from(ido: String): Result[IdOrder] =
      if (ido.startsWith("ORD_")) Right(ido)
      else Left(InvalidOrderId(ido))

    extension (ido: IdOrder)
      def to: String = ido

  opaque type Quantity = Int
  object Quantity:
    def from(q: String): Result[Quantity] =
      Try(q.toInt) match
        case Failure(_) =>
          Left(DomainError.InvalidQuantity(q))
        case Success(value) =>
          if(value >0) Right(value)
          else Left(DomainError.InvalidQuantity(q))

    extension (q: Quantity)
      def to: Int = q






