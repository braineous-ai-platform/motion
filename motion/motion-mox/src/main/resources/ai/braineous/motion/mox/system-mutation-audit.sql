{% set definition_values = filter_values('definition', remove_filter=True) %}
{% set definition = definition_values|first if definition_values else '' %}
{% set tf = get_time_filter(strftime="%Y-%m-%dT%H:%M:%S.%fZ", remove_filter=True) %}
{% if definition and tf.from_expr and tf.to_expr %}
SELECT * FROM mutation_observability.aggregate('[{"$addFields":{"createdAtInstant":{"$dateFromString":{"dateString":"$createdAt","onError":null,"onNull":null}}}},{"$match":{"$expr":{"$and":[{"$gte":["$createdAtInstant",{"$dateFromString":{"dateString":"{{ tf.from_expr }}","onError":null,"onNull":null}}]},{"$lte":["$createdAtInstant",{"$dateFromString":{"dateString":"{{ tf.to_expr }}","onError":null,"onNull":null}}]},{"$gte":[{"$indexOfCP":[{"$toLower":{"$ifNull":["$cognitiveQuery",""]}},{{ definition|lower|tojson }}]},0]}]}}},{"$sort":{"createdAtInstant":-1}},{"$project":{"_id":1,"perception":1,"mutationId":1,"createdAt":1,"createdAtInstant":1,"cognitiveQuery":1,"cognitiveResultJson":1}}]','{}')
{% else %}
SELECT * FROM mutation_observability.aggregate('[{"$match":{"_id":{"$exists":false}}},{"$project":{"_id":1,"perception":1,"mutationId":1,"createdAt":1,"createdAtInstant":{"$literal":null},"cognitiveQuery":1,"cognitiveResultJson":1}}]','{}')
{% endif %}
