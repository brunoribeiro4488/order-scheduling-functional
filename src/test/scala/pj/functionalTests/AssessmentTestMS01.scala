package pj.functionalTests

import pj.assessment.{AssessmentBehaviours, AssessmentMS01}

class AssessmentTestMS01 extends AssessmentBehaviours:
  performAllTests(AssessmentMS01.create, "FunctionalTestFiles/ms01/files", "Milestone 1")
