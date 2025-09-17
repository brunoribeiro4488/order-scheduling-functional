package pj.domain.model

import pj.domain.*
import pj.domain.DomainError.*
import pj.domain.simpleTypes.SimpleTypes.*
import pj.xml.XML

final case class HumanResources(id: IdHuman,name: Name, tipo: List[ResourceType])
object HumanResources:
  def from(id: String,name: String, tipo: Seq[String]): Result[HumanResources] =
    for
      idh      <- IdHuman.from(id)
      nameh    <- Name.from(name)
      tipoL    <-  XML.traverse(tipo,ResourceType.from)      
    yield HumanResources(idh,nameh,tipoL)
