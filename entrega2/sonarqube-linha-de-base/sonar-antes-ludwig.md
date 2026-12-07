# SonarQube: estado inicial de `OpenAPINormalizer.java` (Carlos Bruno)

- Servidor: SonarQube Community Build 26.12 (local, Docker)
- Perfil de regras: Sonar way comprehensive
- Projeto: `cos482-grupo-linha-de-base` (análise das 5 classes do grupo, 06/12/2026)
- Arquivo: `modules/openapi-generator/src/main/java/org/openapitools/codegen/OpenAPINormalizer.java`
- Total de issues: **122**

| # | Linha | Regra | Descrição da regra | Severidade (impacto) | Mensagem |
|---|---|---|---|---|---|
| 1 | 53 | `java:S9438` |  | Reliability: Low, Maintainability: Medium | Make this private field "final", it is never reassigned. |
| 2 | 55 | `java:S9438` |  | Reliability: Low, Maintainability: Medium | Make this private field "final", it is never reassigned. |
| 3 | 65 | `java:S116` |  | Maintainability: Low | Rename this field "ENABLE_ALL" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 4 | 65 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 5 | 69 | `java:S116` |  | Maintainability: Low | Rename this field "DISABLE_ALL" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 6 | 69 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 7 | 77 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 8 | 77 | `java:S116` |  | Maintainability: Low | Rename this field "REF_AS_PARENT_IN_ALLOF" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 9 | 80 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 10 | 80 | `java:S116` |  | Maintainability: Low | Rename this field "KEEP_ONLY_FIRST_TAG_IN_OPERATION" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 11 | 85 | `java:S116` |  | Maintainability: Low | Rename this field "REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 12 | 85 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 13 | 88 | `java:S116` |  | Maintainability: Low | Rename this field "REPLACE_ONE_OF_BY_DISCRIMINATOR_MAPPING" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 14 | 88 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 15 | 93 | `java:S116` |  | Maintainability: Low | Rename this field "SIMPLIFY_ANYOF_STRING_AND_ENUM_STRING" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 16 | 93 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 17 | 98 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 18 | 98 | `java:S116` |  | Maintainability: Low | Rename this field "SIMPLIFY_ONEOF_ANYOF" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 19 | 101 | `java:S116` |  | Maintainability: Low | Rename this field "SIMPLIFY_BOOLEAN_ENUM" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 20 | 101 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 21 | 104 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 22 | 104 | `java:S116` |  | Maintainability: Low | Rename this field "SIMPLIFY_ONEOF_ANYOF_ENUM" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 23 | 107 | `java:S116` |  | Maintainability: Low | Rename this field "SET_TAGS_FOR_ALL_OPERATIONS" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 24 | 107 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 25 | 112 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 26 | 112 | `java:S116` |  | Maintainability: Low | Rename this field "SET_TAGS_TO_OPERATIONID" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 27 | 116 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 28 | 116 | `java:S116` |  | Maintainability: Low | Rename this field "SET_TAGS_TO_VENDOR_EXTENSION" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 29 | 121 | `java:S116` |  | Maintainability: Low | Rename this field "FIX_DUPLICATED_OPERATIONID" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 30 | 121 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 31 | 126 | `java:S116` |  | Maintainability: Low | Rename this field "SET_BEARER_AUTH_FOR_NAME" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 32 | 126 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 33 | 131 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 34 | 131 | `java:S116` |  | Maintainability: Low | Rename this field "ADD_UNSIGNED_TO_INTEGER_WITH_INVALID_MAX_VALUE" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 35 | 135 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 36 | 135 | `java:S116` |  | Maintainability: Low | Rename this field "REFACTOR_ALLOF_WITH_PROPERTIES_ONLY" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 37 | 138 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 38 | 138 | `java:S116` |  | Maintainability: Low | Rename this field "REMOVE_PROPERTIES_FROM_TYPE_OTHER_THAN_OBJECT" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 39 | 141 | `java:S116` |  | Maintainability: Low | Rename this field "NORMALIZE_31SPEC" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 40 | 141 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 41 | 144 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 42 | 144 | `java:S116` |  | Maintainability: Low | Rename this field "REMOVE_X_INTERNAL" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 43 | 148 | `java:S116` |  | Maintainability: Low | Rename this field "FILTER" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 44 | 148 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 45 | 151 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 46 | 151 | `java:S116` |  | Maintainability: Low | Rename this field "SECURITY_SCHEMES_FILTER" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 47 | 154 | `java:S116` |  | Maintainability: Low | Rename this field "SET_CONTAINER_TO_NULLABLE" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 48 | 154 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 49 | 161 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 50 | 161 | `java:S116` |  | Maintainability: Low | Rename this field "SET_PRIMITIVE_TYPES_TO_NULLABLE" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 51 | 169 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 52 | 169 | `java:S116` |  | Maintainability: Low | Rename this field "SORT_MODEL_PROPERTIES" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 53 | 172 | `java:S116` |  | Maintainability: Low | Rename this field "LOOSE_NULL_DEFINITIONS" to match the regular expression '^[a-z][a-zA-Z0-9]*$'. |
| 54 | 172 | `java:S1170` |  | Maintainability: Low | Make this final field static too. |
| 55 | 285 | `java:S1192` |  | Maintainability: High | Define a constant instead of duplicating this literal "string" 8 times. |
| 56 | 286 | `java:S1192` |  | Maintainability: High | Define a constant instead of duplicating this literal "number" 4 times. |
| 57 | 287 | `java:S1192` |  | Maintainability: High | Define a constant instead of duplicating this literal "integer" 4 times. |
| 58 | 288 | `java:S1192` |  | Maintainability: High | Define a constant instead of duplicating this literal "boolean" 4 times. |
| 59 | 311 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 34 to the 15 allowed. |
| 60 | 362 | `java:S2629` |  | Maintainability: Medium | Invoke method(s) only conditionally. |
| 61 | 382 | `java:S2629` |  | Maintainability: Medium | Invoke method(s) only conditionally. |
| 62 | 393 | `java:S2696` |  | Maintainability: High | Make the enclosing method "static" or remove this set. |
| 63 | 552 | `java:S2864` |  | Maintainability: Medium | Iterate over the "entrySet" instead of the "keySet". |
| 64 | 552 | `java:S135` |  | Maintainability: Low | Reduce the total number of break and continue statements in this loop to use at most one. |
| 65 | 555 | `java:S3626` |  | Maintainability: Low | Remove this redundant continue. |
| 66 | 557 | `java:S3626` |  | Maintainability: Low | Remove this redundant continue. |
| 67 | 651 | `java:S2864` |  | Maintainability: Medium | Iterate over the "entrySet" instead of the "keySet". |
| 68 | 729 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 24 to the 15 allowed. |
| 69 | 786 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 16 to the 15 allowed. |
| 70 | 850 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 16 to the 15 allowed. |
| 71 | 864 | `java:S1066` |  | Maintainability: Medium | Merge this if statement with the enclosing one. |
| 72 | 914 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 19 to the 15 allowed. |
| 73 | 916 | `java:S1066` |  | Maintainability: Medium | Merge this if statement with the enclosing one. |
| 74 | 926 | `java:S5413` |  | Maintainability: Medium | Verify that "remove()" is used correctly. |
| 75 | 935 | `java:S5413` |  | Maintainability: Medium | Verify that "remove()" is used correctly. |
| 76 | 940 | `java:S4201` |  | Maintainability: Low | Remove this unnecessary null check; "instanceof" returns false for nulls. |
| 77 | 941 | `java:S1066` |  | Maintainability: Medium | Merge this if statement with the enclosing one. |
| 78 | 950 | `java:S1126` |  | Maintainability: Low | Replace this if-then-else statement by a single return statement. |
| 79 | 964 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 41 to the 15 allowed. |
| 80 | 1020 | `java:S125` |  | Maintainability: Medium | This block of commented-out lines of code should be removed. |
| 81 | 1067 | `java:S112` |  | Maintainability: Medium | Replace generic exceptions with specific library exceptions or a custom exception. |
| 82 | 1123 | `java:S1126` |  | Maintainability: Low | Replace this if-then-else statement by a single return statement. |
| 83 | 1157 | `java:S1172` |  | Maintainability: Medium | Remove this unused method parameter "visitedSchemas". |
| 84 | 1162 | `java:S1172` |  | Maintainability: Medium | Remove this unused method parameter "visitedSchemas". |
| 85 | 1167 | `java:S1172` |  | Maintainability: Medium | Remove this unused method parameter "visitedSchemas". |
| 86 | 1236 | `java:S1155` |  | Maintainability: Low | Use isEmpty() to check whether the collection is empty or not. |
| 87 | 1247 | `java:S9355` |  | Maintainability: Medium | This comment contains Javadoc or HTML tags, but isn't started with a double asterisk (/**); is it meant to be Javadoc? |
| 88 | 1268 | `java:S1155` |  | Maintainability: Low | Use isEmpty() to check whether the collection is empty or not. |
| 89 | 1286 | `java:S112` |  | Maintainability: Medium | Replace generic exceptions with specific library exceptions or a custom exception. |
| 90 | 1310 | `java:S112` |  | Maintainability: Medium | Replace generic exceptions with specific library exceptions or a custom exception. |
| 91 | 1338 | `java:S112` |  | Maintainability: Medium | Replace generic exceptions with specific library exceptions or a custom exception. |
| 92 | 1369 | `java:S112` |  | Maintainability: Medium | Replace generic exceptions with specific library exceptions or a custom exception. |
| 93 | 1402 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 18 to the 15 allowed. |
| 94 | 1417 | `java:S112` |  | Maintainability: Medium | Replace generic exceptions with specific library exceptions or a custom exception. |
| 95 | 1423 | `java:S1135` |  | Maintainability: Info | Complete the task associated to this TODO comment. |
| 96 | 1426 | `java:S112` |  | Maintainability: Medium | Replace generic exceptions with specific library exceptions or a custom exception. |
| 97 | 1596 | `java:S1659` |  | Maintainability: Low | Declare "s0" and all following declarations on a separate line. |
| 98 | 1610 | `java:S1905` |  | Maintainability: Low | Remove this unnecessary cast to "StringSchema". |
| 99 | 1612 | `java:S1905` |  | Maintainability: Low | Remove this unnecessary cast to "StringSchema". |
| 100 | 1759 | `java:S1066` |  | Maintainability: Medium | Merge this if statement with the enclosing one. |
| 101 | 1774 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 18 to the 15 allowed. |
| 102 | 1808 | `java:S3457` |  | Maintainability: Medium | Format specifiers should be used instead of string concatenation. |
| 103 | 1808 | `java:S2629` |  | Maintainability: Medium | Invoke method(s) only conditionally. Use the built-in formatting to construct this argument. |
| 104 | 1878 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 23 to the 15 allowed. |
| 105 | 1889 | `java:S1066` |  | Maintainability: Medium | Merge this if statement with the enclosing one. |
| 106 | 1890 | `java:S3457` |  | Maintainability: Medium | Format specifiers should be used instead of string concatenation. |
| 107 | 1890 | `java:S2629` |  | Maintainability: Medium | Use the built-in formatting to construct this argument. |
| 108 | 1928 | `java:S1066` |  | Maintainability: Medium | Merge this if statement with the enclosing one. |
| 109 | 2040 | `java:S1871` |  | Maintainability: Medium | This branch's code block is the same as the block for the branch on line 2038. |
| 110 | 2042 | `java:S1871` |  | Maintainability: Medium | This branch's code block is the same as the block for the branch on line 2038. |
| 111 | 2044 | `java:S1871` |  | Maintainability: Medium | This branch's code block is the same as the block for the branch on line 2038. |
| 112 | 2217 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 34 to the 15 allowed. |
| 113 | 2233 | `java:S125` |  | Maintainability: Medium | This block of commented-out lines of code should be removed. |
| 114 | 2325 | `java:S2629` |  | Maintainability: Medium | Invoke method(s) only conditionally. |
| 115 | 2396 | `java:S3776` |  | Maintainability: High | Refactor this method to reduce its Cognitive Complexity from 18 to the 15 allowed. |
| 116 | 2446 | `java:S1124` |  | Maintainability: Low | Reorder the modifiers to comply with the Java Language Specification. |
| 117 | 2652 | `java:S1117` |  | Maintainability: Medium | Rename "pathStartingWithFilters" which hides the field declared at line 2571. |
| 118 | 2653 | `java:S1612` |  | Maintainability: Low | Replace this lambda with method reference 'path::startsWith'. |
| 119 | 2657 | `java:S1117` |  | Maintainability: Medium | Rename "tagFilters" which hides the field declared at line 2570. |
| 120 | 2662 | `java:S1117` |  | Maintainability: Medium | Rename "operationIdFilters" which hides the field declared at line 2568. |
| 121 | 2667 | `java:S1117` |  | Maintainability: Medium | Rename "methodFilters" which hides the field declared at line 2569. |
| 122 | 2746 | `java:S1066` |  | Maintainability: Medium | Merge this if statement with the enclosing one. |
