SELECT * FROM tm.aggregate('[{"$project":{"_id":1,"description":1,"stepResults":1,"commitOrder":1,"policyRef":1,"gateResult":1}},{"$sort":{"_id":1}}]','{}')
