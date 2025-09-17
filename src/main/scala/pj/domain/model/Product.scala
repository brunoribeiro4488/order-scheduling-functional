package pj.domain.model

import pj.domain.simpleTypes.SimpleTypes.{IdProduct, IdTask, ProductName, Result}
import pj.xml.XML

final case class Product(idProduct: IdProduct, name: ProductName, taskList: List[Task])

object Product:

  def from(idProduct: String, name: String, taskList: List[Task]): Result[Product]=
    for
      idProductf  <- IdProduct.from(idProduct)
      namef       <- ProductName.from(name)
    yield Product(idProductf, namef, taskList)