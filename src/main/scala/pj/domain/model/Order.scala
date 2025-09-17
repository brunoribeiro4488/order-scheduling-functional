package pj.domain.model

import pj.domain.simpleTypes.SimpleTypes.{IdOrder, IdProduct, Quantity, Result}
import pj.domain.model.Product
final case class Order(idOrder: IdOrder, product: Product, quantity: Quantity)

object Order:
  
  def from(idOrder: String, produto: Product, quantity: String): Result[Order]=
    for
      idRorderf  <- IdOrder.from(idOrder)
      quantityf  <- Quantity.from(quantity)
    yield Order(idRorderf, produto, quantityf) 

