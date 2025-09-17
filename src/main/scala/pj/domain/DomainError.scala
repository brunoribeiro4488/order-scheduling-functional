package pj.domain

type Result[A] = Either[DomainError,A]

enum DomainError:
  case IOFileProblem(error: String)
  case XMLError(error: String)
  case ResourceTypeError(error: String)
  case InvalidPhysicalId(error: String)
  case InvalidHumanId(error: String)
  case InvalidName(error: String)
  case InvalidTaskId(error: String)
  case InvalidDuration(error: String)
  case InvalidProductId(error: String)
  case InvalidProductName(error: String)
  case InvalidOrderId(error: String)
  case InvalidQuantity(error: String)
  case ProductDoesNotExist(error: String)
  case TaskDoesNotExist(error: String)
  case ResourceUnavailable(task:String,resource: String)
  case TaskUsesNonExistentPRT(error: String)
  case ImpossibleSchedule