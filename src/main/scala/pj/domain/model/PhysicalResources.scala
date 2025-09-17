package pj.domain.model

import pj.domain.*
import pj.domain.DomainError.*
import pj.domain.simpleTypes.SimpleTypes.*

final case class PhysicalResources(id: IdPhysical, tipo: ResourceType)
object PhysicalResources:
  def from(id: String, tipo: String): Result[PhysicalResources] =
    for
      idp    <- IdPhysical.from(id)
      tipop  <- ResourceType.from(tipo)
    yield PhysicalResources(idp,tipop)