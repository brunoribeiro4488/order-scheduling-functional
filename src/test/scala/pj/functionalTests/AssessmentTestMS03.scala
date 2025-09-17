package pj.functionalTests

import pj.assessment.{AssessmentBehaviours, AssessmentMS03}

class AssessmentTestMS03 extends AssessmentBehaviours:
  performAllTests(AssessmentMS03.create, "FunctionalTestFiles/ms03/files", "Milestone 3")
