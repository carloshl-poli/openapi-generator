"""Gera entrega2/ludwig/planilha-oraculos-matriz-OpenAPINormalizer.xlsx (rodar da raiz do repositório).

Uso: python3 entrega2/ludwig/gerar-planilha.py
Lê a matriz da Entrega 1 (entrega1/ludwig/planilha-oraculos-matriz-OpenAPINormalizer.xlsx) e o relatório do PIT
(entrega2/ludwig/relatorios/pit/mutations.xml), se existir.
"""
import os
import xml.etree.ElementTree as ET
from collections import Counter

import openpyxl
from openpyxl.styles import Alignment, Font, PatternFill

DATA = "07/12/2026"
E1 = "entrega1/ludwig/planilha-oraculos-matriz-OpenAPINormalizer.xlsx"
PIT = "entrega2/ludwig/relatorios/pit/mutations.xml"
SAIDA = "entrega2/ludwig/planilha-oraculos-matriz-OpenAPINormalizer.xlsx"

wb = openpyxl.Workbook()
bold = Font(bold=True)
hdr = PatternFill("solid", fgColor="D9E1F2")
fail = PatternFill("solid", fgColor="F8CBAD")
wrap = Alignment(wrap_text=True, vertical="top")


def sheet(name, headers, rows, widths):
    ws = wb.create_sheet(name)
    ws.append(headers)
    for c in ws[1]:
        c.font, c.fill = bold, hdr
    for r in rows:
        ws.append(r)
    for i, w in enumerate(widths, 1):
        ws.column_dimensions[openpyxl.utils.get_column_letter(i)].width = w
    for row in ws.iter_rows():
        for c in row:
            c.alignment = wrap
    ws.freeze_panes = "A2"
    return ws


# ------------------------------------------------------------------ PIT
pit = None
if os.path.exists(PIT):
    muts = ET.parse(PIT).getroot().findall("mutation")
    status = Counter(m.get("status") for m in muts)
    total = len(muts)
    detected = sum(1 for m in muts if m.get("detected") == "true")
    pit = {"muts": muts, "status": status, "total": total, "detected": detected}

# --------------------------------------------------------------- Resumo
wb.active.title = "Resumo"
ws = wb.active
ws.append(["Item", "Valor"])
for c in ws[1]:
    c.font, c.fill = bold, hdr
resumo = [
    ["Classe sob teste", "org.openapitools.codegen.OpenAPINormalizer (e as classes internas BaseFilter, Filter e SecuritySchemesFilter)"],
    ["Base", "fork carloshl-poli/openapi-generator, main 2bff8c16bca + correções SonarQube da Entrega 2"],
    ["Ambiente", "JDK 17 (OpenJDK), Maven wrapper do projeto, JUnit 5.10.2, Mockito 4.10, JaCoCo 0.8.12, PIT 1.15.8"],
    ["Suítes", "OpenAPINormalizerJUnitTest (CT-NO-01 a CT-NO-161, 246 invocações), OpenAPINormalizerMockitoTest (CT-NM-01 a CT-NM-22), "
               "OpenAPINormalizerIntegrationTest (I01 a I07)"],
    ["Técnicas", "Funcional (classes de equivalência e valores-limite, abas CE e VL), estrutural (desvios do JaCoCo, "
                 "rodada 3) e baseada em defeitos (PIT, aba Mutantes)"],
    ["Resultado", "Todos os casos passam, exceto CT-NO-52 e CT-NO-93 (@Tag(\"bug-conhecido\"), aba Defeitos)"],
    ["Execução final", "275 invocações (246 JUnit, 22 Mockito, 7 integração): 273 PASS e 2 FAIL (bugs conhecidos)"],
    ["JaCoCo (três suítes)", "classe OpenAPINormalizer: desvios 780/817 (95,5%), instruções 4392/4432 (99,1%), linhas 1084/1095 (99,0%); "
                             "Filter, BaseFilter e SecuritySchemesFilter: 100% dos desvios. Suíte da Entrega 1: desvios 283/817 (34,6%)"],
    ["PIT: linha de base (suíte da E1)", "756 mutantes: 193 mortos, 122 sobreviventes, 441 sem cobertura; escore 25,5%"],
    ["PIT: rodada 1", "756 mutantes: 657 mortos, 92 sobreviventes, 7 sem cobertura; escore 86,9%"],
    ["SonarQube", "122 issues antes (16 alta, 40 média, 65 baixa, 1 info); 119 corrigidas e 3 justificadas (S1172); detalhe em sonarqube.md"],
]
if pit:
    s = pit["status"]
    resumo.append(["PIT: final", f"{pit['total']} mutantes: {s.get('KILLED', 0)} mortos, {s.get('TIMED_OUT', 0)} timeout, "
                          f"{s.get('SURVIVED', 0)} sobreviventes, {s.get('NO_COVERAGE', 0)} sem cobertura; "
                          f"escore {100 * pit['detected'] / pit['total']:.1f}% (detalhe em mutantes.md)".replace(".", ",", 1)])
for row in resumo:
    ws.append(row)
ws.column_dimensions["A"].width = 38
ws.column_dimensions["B"].width = 120
for row in ws.iter_rows():
    for c in row:
        c.alignment = wrap

# ------------------------------------------------ Classes de equivalência
CE = [
    ["CE-01", "Valor de regra booleana", "'true' / 'false' explícitos", "Válida", "CT-NO-02"],
    ["CE-02", "Nome de regra", "nome inexistente (só WARN)", "Inválida", "CT-NO-03, CT-NO-33"],
    ["CE-03", "DISABLE_ALL", "true: normalize() não toca na spec", "Válida", "CT-NO-04, CT-NO-57, CT-NM-01, I02"],
    ["CE-04", "ENABLE_ALL", "true: deveria ligar todas as regras", "Válida", "CT-NO-51, CT-NO-52 (bug)"],
    ["CE-05", "Regras com valor", "SET_BEARER_AUTH_FOR_NAME, FILTER, SECURITY_SCHEMES_FILTER, SET_TAGS_TO_VENDOR_EXTENSION", "Válida", "CT-NO-49"],
    ["CE-06", "SET_CONTAINER_TO_NULLABLE", "array | set | map | combinação", "Válida", "CT-NO-47, CT-NO-65, CT-NM-16, CT-NM-17"],
    ["CE-07", "SET_CONTAINER_TO_NULLABLE", "valor desconhecido ('foo')", "Inválida", "CT-NO-47, CT-NO-133"],
    ["CE-08", "SET_PRIMITIVE_TYPES_TO_NULLABLE", "string | integer | number | boolean | combinação", "Válida", "CT-NO-48, CT-NO-62, CT-NM-19"],
    ["CE-09", "SET_PRIMITIVE_TYPES_TO_NULLABLE", "valor desconhecido ('foo') / tipo object", "Inválida", "CT-NO-48, CT-NO-62, CT-NO-134"],
    ["CE-10", "NORMALIZER_CLASS", "ausente / subclasse válida / sem context classloader", "Válida", "CT-NO-05, CT-NO-53, CT-NO-56, CT-NO-141"],
    ["CE-11", "NORMALIZER_CLASS", "classe inexistente / classe sem construtor (OpenAPI, Map)", "Inválida", "CT-NO-54, CT-NO-55"],
    ["CE-12", "LOOSE_NULL_DEFINITIONS", "true", "Válida", "CT-NO-50"],
    ["CE-13", "$ref", "puro / com 1 dos 22 atributos irmãos / com type ou types / com coleções vazias", "Válida", "CT-NO-39, CT-NO-43, CT-NO-59, CT-NO-60, CT-NO-61"],
    ["CE-14", "Boolean com enum", "com enum / sem enum / enum vazio / schema não boolean", "Válida", "CT-NO-06 a CT-NO-10, CT-NO-36, CT-NO-102"],
    ["CE-15", "oneOf/anyOf", "1 item / com null / 6 tipos / 6 com um sem tipo / consts 3.1 e 3.0", "Válida", "CT-NO-11, CT-NO-12, CT-NO-41, CT-NO-99, CT-NO-100, CT-NO-150, CT-NO-154"],
    ["CE-16", "oneOf/anyOf de enums", "todos enum / misto / com not / com outra composição / lista vazia", "Válida", "CT-NO-15 a CT-NO-18, CT-NO-98, CT-NO-140, CT-NO-151 a CT-NO-153"],
    ["CE-17", "anyOf string + enum string", "enum na 1ª ou 2ª posição / sem enum / não-string / tamanho ≠ 2 / sem anyOf / regra desligada", "Válida", "CT-NO-82 a CT-NO-84"],
    ["CE-18", "allOf", "com properties / só metadados / sub-schemas sem suporte (if/then) / item que não é Schema", "Válida e inválida", "CT-NO-89 a CT-NO-93, CT-NO-146, CT-NO-156"],
    ["CE-19", "REF_AS_PARENT_IN_ALLOF", "$ref existente / x-parent já definido / $ref inexistente / item não Schema", "Válida e inválida", "CT-NO-95 a CT-NO-97, CT-NO-149"],
    ["CE-20", "NORMALIZE_31SPEC", "types com null / const / vários tipos / tipo sem suporte / array / sem tipo / $schema / schema 3.0 / nulo", "Válida", "CT-NO-67 a CT-NO-75, CT-NO-80, CT-NO-81, CT-NO-157"],
    ["CE-21", "Binário 3.1", "contentMediaType octet-stream (maiúsculas, parâmetros, com null) / outro media type / format / contentEncoding / integer / $ref", "Válida", "CT-NO-78, CT-NO-79, CT-NO-145, CT-NO-158"],
    ["CE-22", "x-internal", "true (Boolean) / 'true' (String) / false / 'false' / Integer", "Válida", "CT-NO-26 a CT-NO-30, CT-NO-42, CT-NO-128, CT-NO-129, CT-NM-15"],
    ["CE-23", "Tags da operação", "SET_TAGS_FOR_ALL_OPERATIONS / SET_TAGS_TO_OPERATIONID (com e sem id) / SET_TAGS_TO_VENDOR_EXTENSION (lista, valor, ausente, sem extensões)", "Válida", "CT-NO-23, CT-NO-24, CT-NO-103, CT-NM-10 a CT-NM-12, I05"],
    ["CE-24", "operationId", "único / repetido / ausente", "Válida", "CT-NO-104, CT-NO-105, CT-NM-13, CT-NM-14"],
    ["CE-25", "FILTER", "operationId / method / tag / path / dois filtros", "Válida", "CT-NO-106, CT-NO-137"],
    ["CE-26", "FILTER", "sem ':' / chave desconhecida / três partes", "Inválida", "CT-NO-107, I06"],
    ["CE-27", "FILTER", "vazio (só espaços)", "Válida (regra inativa)", "CT-NO-108, CT-NO-135"],
    ["CE-28", "SECURITY_SCHEMES_FILTER", "type / key / com SET_BEARER_AUTH_FOR_NAME", "Válida", "CT-NO-112 a CT-NO-114, CT-NO-138, CT-NO-143, CT-NM-21"],
    ["CE-29", "SECURITY_SCHEMES_FILTER", "chave inválida / vazio / sem esquemas / sem paths", "Inválida e limites", "CT-NO-115, CT-NO-135, CT-NO-139, CT-NM-22"],
    ["CE-30", "Discriminador", "oneOf de $refs (enum, x-discriminator-value, allOf) / sem propriedade no pai / oneOf inline / sem propertyName / mapping existente", "Válida", "CT-NO-116 a CT-NO-122"],
    ["CE-31", "Autorreferência", "items / oneOf com repetidas / anyOf / additionalProperties schema, boolean e outro $ref", "Válida", "CT-NO-123 a CT-NO-126"],
    ["CE-32", "Estruturas da operação", "requestBody $ref existente e inexistente / content nulo, vazio, sem schema / headers / respostas $ref / callbacks", "Válida", "CT-NO-109 a CT-NO-111, CT-NO-142, CT-NO-144, CT-NM-06"],
]
sheet("CE", ["ID", "Condição de entrada", "Classe", "Tipo", "Casos"], CE, [8, 30, 80, 18, 50])

# ------------------------------------------------------- Valores-limite
VL = [
    ["VL-01", "Quantidade de tags (KEEP_ONLY_FIRST_TAG_IN_OPERATION)", "1", "0, 1, 2, 3", "CT-NO-21, CT-NO-20, CT-NM-09, CT-NO-19, CT-NM-07, CT-NO-31"],
    ["VL-02", "Tamanho de oneOf/anyOf", "1 (simplifica) e 6 (any type)", "1, 2, 3, 5, 6", "CT-NO-11, CT-NO-84, CT-NO-99, CT-NO-100, CT-NO-41"],
    ["VL-03", "Tamanho do anyOf em SIMPLIFY_ANYOF_STRING_AND_ENUM_STRING", "2", "1, 2, 3", "CT-NO-84, CT-NO-82"],
    ["VL-04", "maximum de integer int32 (x-unsigned)", "2^32−1 = 4294967295", "4294967294, 4294967295; minimum 0 e 1", "CT-NO-130"],
    ["VL-05", "maximum de integer int64 (x-unsigned)", "2^64−1 = 18446744073709551615", "…614, …615; minimum 0 e 1", "CT-NO-130"],
    ["VL-06", "exclusiveMinimum (3.1) frente a minimum", "exclusiveMinimum = minimum", "minimum ausente, menor, igual (inclusive 5.0 × 5), maior", "CT-NO-76, CT-NO-159"],
    ["VL-07", "exclusiveMaximum (3.1) frente a maximum", "exclusiveMaximum = maximum", "maximum ausente, maior, igual (inclusive 10.0 × 10), menor", "CT-NO-77, CT-NO-159"],
    ["VL-08", "Tamanho do allOf em REF_AS_PARENT_IN_ALLOF", "2", "0, 1, 2, 3", "CT-NO-96, CT-NO-95"],
    ["VL-09", "Tamanho do mapping frente ao oneOf", "mapping = oneOf", "menor, igual", "CT-NO-118, CT-NO-119"],
    ["VL-10", "Ocorrência do operationId", "2ª ocorrência", "1ª, 2ª", "CT-NO-104, CT-NM-13"],
    ["VL-11", "Valores do enum boolean", "1", "0, 1, 2", "CT-NO-102, CT-NO-36, CT-NO-06"],
    ["VL-12", "Autorreferências consecutivas no oneOf", "2 seguidas", "1, 2 seguidas", "CT-NO-125, CT-NO-124"],
]
sheet("VL", ["ID", "Variável", "Limite", "Valores testados", "Casos"], VL, [8, 50, 32, 40, 50])

# --------------------------------------------------------------- Matriz
matriz = []
if os.path.exists(E1):
    e1 = openpyxl.load_workbook(E1)["Matriz"]
    for r in e1.iter_rows(min_row=2, values_only=True):
        if r[0]:
            matriz.append([r[0], r[1], r[2], r[3], "conforme esperado", "PASS", DATA, "JUnit (E1)"])

J, M, I = "JUnit", "Mockito", "Integração"
novos = [
    ["CT-NO-47", "R00", "SET_CONTAINER_TO_NULLABLE = array, set, map, combinação, foo", "flags de container conforme o valor", J],
    ["CT-NO-48", "R00", "SET_PRIMITIVE_TYPES_TO_NULLABLE = cada tipo, combinação, foo", "flags de tipo conforme o valor", J],
    ["CT-NO-49", "R00", "regras com valor (4 regras)", "getRule = true", J],
    ["CT-NO-50", "R00", "LOOSE_NULL_DEFINITIONS=true", "ModelUtils.looseNullDefinitions = true", J],
    ["CT-NO-51", "R00", "campo enableAll ligado + regra 'false'", "regra ligada", J],
    ["CT-NO-52", "R00", "ENABLE_ALL=true", "todas as regras ligadas", J],
    ["CT-NO-53", "R00", "NORMALIZER_CLASS = subclasse", "instância da subclasse", J],
    ["CT-NO-54", "R00", "NORMALIZER_CLASS inexistente", "exceção 'Failed to load custom NORMALIZER_CLASS'", J],
    ["CT-NO-55", "R00", "NORMALIZER_CLASS = java.lang.String", "exceção 'Failed to instantiate custom NORMALIZER_CLASS'", J],
    ["CT-NO-56", "R00", "NORMALIZER_CLASS sem context classloader", "instância da subclasse", J],
    ["CT-NO-57", "R00", "campo disableAll ligado após construção", "info e components continuam null", J],
    ["CT-NO-58", "R00", "info existente + schema nulo em components", "info mantida, sem exceção", J],
    ["CT-NO-59", "$ref", "$ref + cada um dos 22 atributos irmãos", "vira allOf [$ref]", J],
    ["CT-NO-60", "$ref", "$ref + type / types", "tipo apagado, $ref puro", J],
    ["CT-NO-61", "$ref", "$ref + types, examples e extensions vazios", "$ref puro, sem allOf", J],
    ["CT-NO-62", "R07", "regra de primitivos × tipo do schema", "nullable só no tipo configurado", J],
    ["CT-NO-63", "R07", "regra de primitivos desligada", "nullable null", J],
    ["CT-NO-64", "R07", "setNullable com nullable=false / x-nullable", "nada sobrescrito", J],
    ["CT-NO-65", "R07", "SET_CONTAINER_TO_NULLABLE × array, set, map", "nullable só no container configurado", J],
    ["CT-NO-66", "R07", "regra de container desligada", "nullable null", J],
    ["CT-NO-67", "R08", "types [string, null]", "type string, nullable true", J],
    ["CT-NO-68", "R08", "const", "enum de 1 valor, const null", J],
    ["CT-NO-69", "R08", "types com 4 primitivos", "anyOf com 4 sub-schemas tipados", J],
    ["CT-NO-70", "R08", "types [string, object]", "anyOf só com string", J],
    ["CT-NO-71", "R08", "types [array, null] + items $ref + metadados", "ArraySchema com metadados copiados", J],
    ["CT-NO-72", "R08", "array com items inline 3.1", "items normalizados", J],
    ["CT-NO-73", "R08", "array sem items", "items any type", J],
    ["CT-NO-74", "R08", "JsonSchema sem tipo (com e sem additionalProperties)", "schema any type 3.0", J],
    ["CT-NO-75", "R08", "$schema / schema 3.0 / nulo / regra desligada", "schema intacto", J],
    ["CT-NO-76", "R08", "exclusiveMinimum × minimum (4 valores)", "minimum e flag conforme limite", J],
    ["CT-NO-77", "R08", "exclusiveMaximum × maximum (4 valores)", "maximum e flag conforme limite", J],
    ["CT-NO-78", "R08", "contentMediaType × types × format × encoding (8 combinações)", "format binary só nos casos válidos", J],
    ["CT-NO-79", "R08", "binário em type string, integer, $ref, nulo, regra desligada", "binary só em string", J],
    ["CT-NO-80", "R08", "properties + types [object, null] / [object, string, null]", "nullable; type object só no 1º", J],
    ["CT-NO-81", "R08", "map com valor type null / array", "valor nullable", J],
    ["CT-NO-82", "R09", "anyOf [enum, string] com nullable e default", "vira o enum com nullable e default", J],
    ["CT-NO-83", "R09", "anyOf [string, enum]", "vira o enum", J],
    ["CT-NO-84", "R09", "6 variações fora da regra", "schema intacto", J],
    ["CT-NO-85", "R10", "REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY (5 casos)", "oneOf/anyOf removido só com properties e sem allOf", J],
    ["CT-NO-86", "R10", "regra desligada", "oneOf mantido", J],
    ["CT-NO-87", "R10", "oneOf + properties via normalizeSchema", "oneOf removido, propriedades normalizadas", J],
    ["CT-NO-88", "R11", "anyOf + properties sem a regra", "anyOf mantido, propriedades normalizadas", J],
    ["CT-NO-89", "R11", "allOf + properties (padrão)", "properties movidas para o allOf", J],
    ["CT-NO-90", "R11", "REFACTOR_ALLOF_WITH_PROPERTIES_ONLY=false", "properties no topo", J],
    ["CT-NO-91", "R11", "allOf com item só de metadados", "allOf [$ref], descrição copiada", J],
    ["CT-NO-92", "R11", "allOf com if/then e validação sem tipo", "allOf null", J],
    ["CT-NO-93", "R11", "item de allOf que não é Schema", "IllegalArgumentException com mensagem", J],
    ["CT-NO-94", "R02", "item nulo em oneOf/anyOf", "sem exceção", J],
    ["CT-NO-95", "R12", "REF_AS_PARENT_IN_ALLOF com 3 itens", "x-parent=true; x-parent=false mantido", J],
    ["CT-NO-96", "R12", "allOf de 1 item, sem allOf, regra desligada", "sem x-parent", J],
    ["CT-NO-97", "R12", "$ref inexistente / item não Schema", "IllegalArgumentException", J],
    ["CT-NO-98", "R03", "enum com outra composição, not ou lista vazia", "schema intacto", J],
    ["CT-NO-99", "R02", "anyOf 6 tipos / 6 com um sem tipo", "any type / 5 itens", J],
    ["CT-NO-100", "R02", "oneOf 6 com um sem tipo / consts 3.1 / consts 3.0", "5 itens / oneOf mantido / oneOf removido", J],
    ["CT-NO-101", "R13", "REMOVE_PROPERTIES_FROM_TYPE_OTHER_THAN_OBJECT", "properties removidas só de não-object tipado", J],
    ["CT-NO-102", "R01/R04", "enum boolean vazio, tags vazias", "nada alterado", J],
    ["CT-NO-103", "R05", "SET_TAGS_TO_VENDOR_EXTENSION lista, valor, ausente, sem extensões", "tags conforme a extensão", J],
    ["CT-NO-104", "R14", "FIX_DUPLICATED_OPERATIONID", "getPet_0 na 2ª ocorrência", J],
    ["CT-NO-105", "R14", "regra desligada", "operationId intacto", J],
    ["CT-NO-106", "R15", "FILTER válido (6 combinações)", "x-internal nas operações fora do filtro", J],
    ["CT-NO-107", "R15", "FILTER inválido (3 formas)", "IllegalArgumentException", J],
    ["CT-NO-108", "R15", "FILTER vazio", "nada marcado", J],
    ["CT-NO-109", "R06", "callbacks e parâmetros do path e por $ref", "normalizados", J],
    ["CT-NO-110", "R00", "requestBody $ref, respostas, headers, components", "normalizados, sem exceção", J],
    ["CT-NO-111", "R00", "content, headers e respostas vazios ou nulos", "sem exceção", J],
    ["CT-NO-112", "R16", "SECURITY_SCHEMES_FILTER=type:oauth2", "só oauth; referências limpas em 7 lugares", J],
    ["CT-NO-113", "R16", "SECURITY_SCHEMES_FILTER=key:api_key|basic", "dois esquemas mantidos", J],
    ["CT-NO-114", "R16", "SET_BEARER_AUTH_FOR_NAME + filtro type:http", "esquema virou HTTP bearer e foi mantido", J],
    ["CT-NO-115", "R16", "filtro inválido, vazio, sem esquemas, sem paths", "exceção só no inválido", J],
    ["CT-NO-116", "R17", "Pet/Dog/Cat/Lizard com oneOf", "mapping criado, oneOf removido, herança", J],
    ["CT-NO-117", "R17", "pai sem a propriedade", "valor do mapping = nome do schema", J],
    ["CT-NO-118", "R17", "inline, item inline, sem propertyName, mapping diferente, sem discriminador", "oneOf mantido", J],
    ["CT-NO-119", "R17", "mapping existente do tamanho do oneOf", "oneOf removido", J],
    ["CT-NO-120", "R17", "filho já herda direto ou indireto", "herança não duplicada", J],
    ["CT-NO-121", "R17", "filho sem allOf e sem propriedades", "allOf só com o $ref do pai", J],
    ["CT-NO-122", "R17", "valor do discriminador de schema inexistente", "nome do schema", J],
    ["CT-NO-123", "R18", "items autorreferente", "items any type", J],
    ["CT-NO-124", "R18", "oneOf [self, self, Leaf]", "oneOf [Leaf] (correção S5413)", J],
    ["CT-NO-125", "R18", "anyOf e additionalProperties autorreferentes", "corrigidos; outros intactos", J],
    ["CT-NO-126", "R18", "normalize() com schema autorreferente", "sem estouro de pilha", J],
    ["CT-NO-127", "R19", "SORT_MODEL_PROPERTIES", "propriedades em ordem alfabética", J],
    ["CT-NO-128", "R06", "x-internal em propriedade (5 valores)", "removido só para true/'true'", J],
    ["CT-NO-129", "R06", "REMOVE_X_INTERNAL desligada", "x-internal mantido", J],
    ["CT-NO-130", "R20", "int32/int64 × maximum × minimum (6 casos)", "x-unsigned só no limite com minimum 0", J],
    ["CT-NO-131", "R20", "regra desligada / schema não IntegerSchema", "sem x-unsigned", J],
    ["CT-NO-132", "R00", "markSchemaAsVisited(null)", "conjunto vazio", J],
    ["CT-NO-133", "R07", "SET_CONTAINER_TO_NULLABLE = array, set, map, foo", "ERROR no log só para foo", J],
    ["CT-NO-134", "R07", "SET_PRIMITIVE_TYPES_TO_NULLABLE = string, integer, number, boolean, foo", "ERROR no log só para foo", J],
    ["CT-NO-135", "R15/R16", "FILTER ';' ou em branco; SECURITY_SCHEMES_FILTER ';'", "parse() e hasFilter() falsos", J],
    ["CT-NO-136", "R15", "Filter.logIfMatch(nome, Operation, false/true)", "devolve o valor; registra só quando true", J],
    ["CT-NO-137", "R15", "FILTER operationId:getA", "log 'matches' só para getA e 'does not match' só para postA", J],
    ["CT-NO-138", "R16", "SECURITY_SCHEMES_FILTER type:oauth2", "log de remoção só para os esquemas que não casam", J],
    ["CT-NO-139", "R16", "SECURITY_SCHEMES_FILTER scope:read", "IllegalArgumentException com a sintaxe esperada", J],
    ["CT-NO-140", "R03", "oneOf/anyOf de enums e mistos", "DEBUG de simplificação só quando funde", J],
    ["CT-NO-141", "R00", "NORMALIZER_CLASS visível só no context classloader", "subclasse carregada e usada", J],
    ["CT-NO-142", "R00", "content, parâmetro e header com oneOf de 1 item", "schema simplificado gravado no objeto", J],
    ["CT-NO-143", "R16", "SET_BEARER_AUTH_FOR_NAME com bearerFormat, openIdConnectUrl, extensões e $ref", "todos apagados", J],
    ["CT-NO-144", "R01", "resposta em components não usada por operação", "enum boolean simplificado", J],
    ["CT-NO-145", "R08/R13", "binário 3.1 e string com properties via normalizeSchema", "format binary; properties removidas", J],
    ["CT-NO-146", "R11", "composto allOf + oneOf", "mesmo schema; itens do allOf normalizados", J],
    ["CT-NO-147", "R00", "composto anyOf + properties; ComposedSchema só com properties", "itens e propriedades normalizados", J],
    ["CT-NO-148", "R00", "$ref em normalizeSchema", "não entra nos visitados", J],
    ["CT-NO-149", "R12", "allOf com $ref via normalizeSchema", "x-parent no pai", J],
    ["CT-NO-150", "R02", "oneOf com $ref repetido; oneOf misto", "deduplicado; itens normalizados", J],
    ["CT-NO-151", "R03", "anyOf de enums; anyOf misto", "enum fundido [A, B]; itens normalizados", J],
    ["CT-NO-152", "R03", "regra desligada / sem anyOf / anyOf vazio", "schema intacto", J],
    ["CT-NO-153", "R03", "anyOf de enums com oneOf, allOf ou not (3 casos)", "não funde", J],
    ["CT-NO-154", "R02", "oneOf e anyOf de 6 tipos com metadados", "any type com todos os metadados", J],
    ["CT-NO-155", "R07", "setNullable com nullable já definido", "mesmo schema", J],
    ["CT-NO-156", "R11", "REFACTOR_ALLOF_WITH_PROPERTIES_ONLY com todos os campos", "campos movidos para o novo item", J],
    ["CT-NO-157", "R08", "array 3.1 com default, title, extensões, xml, deprecated, readOnly, writeOnly", "metadados mantidos", J],
    ["CT-NO-158", "R08", "binário 3.1 com e sem types", "type string / types {string}", J],
    ["CT-NO-159", "R08", "exclusiveMinimum 5.0 com minimum 5; exclusiveMaximum 10.0 com maximum 10", "limite mantido, exclusive true", J],
    ["CT-NO-160", "R17", "sub-schema repetido no allOf do filho", "não conta como referência ao pai", J],
    ["CT-NO-161", "R00", "skipNormalization(null) / normalizeSchema(null)", "true / null; visitados vazio", J],
    ["CT-NM-01", "R00", "DISABLE_ALL, OpenAPI mock", "nenhuma interação com o mock", M],
    ["CT-NM-02", "R00", "sem components.schemas e sem info", "setSchemas e setInfo(OpenAPI/0.0.1)", M],
    ["CT-NM-03", "R00", "components, schemas e info presentes", "nenhum setter chamado", M],
    ["CT-NM-04", "R00", "normalize() com spy", "etapas na ordem", M],
    ["CT-NM-05", "R00", "normalizeOperation() com spy", "6 regras na ordem", M],
    ["CT-NM-06", "R00", "PathItem mock com 2 operações", "cada operação normalizada", M],
    ["CT-NM-07", "R04", "tags [a, b]", "setTags(null) + addTagsItem(a)", M],
    ["CT-NM-08", "R04", "regra desligada", "nenhuma interação", M],
    ["CT-NM-09", "R04", "uma tag", "nenhuma alteração", M],
    ["CT-NM-10", "R05", "SET_TAGS_FOR_ALL_OPERATIONS", "tag gravada sem ler getTags", M],
    ["CT-NM-11", "R05", "SET_TAGS_TO_OPERATIONID com e sem id", "getPet / default", M],
    ["CT-NM-12", "R05", "SET_TAGS_TO_VENDOR_EXTENSION lista", "tags da lista, em ordem", M],
    ["CT-NM-13", "R14", "dois operationIds iguais", "só a 2ª renomeada", M],
    ["CT-NM-14", "R14", "operationId null", "setOperationId nunca chamado", M],
    ["CT-NM-15", "R06", "x-internal true e false", "só true removido", M],
    ["CT-NM-16", "R07", "set + regra set", "setNullable(true)", M],
    ["CT-NM-17", "R07", "set + regra array", "setNullable nunca chamado", M],
    ["CT-NM-18", "R07", "nullable=false / x-nullable", "setNullable nunca chamado", M],
    ["CT-NM-19", "R07", "string e integer + regra string", "só string marcado", M],
    ["CT-NM-20", "R00", "components com schema e entrada nula", "1 normalização, valor substituído", M],
    ["CT-NM-21", "R16", "SET_BEARER_AUTH_FOR_NAME=token", "só o esquema token alterado", M],
    ["CT-NM-22", "R16", "sem securitySchemes", "paths e segurança global não lidos", M],
    ["I01", "R00/R01", "spec-normalizer.yaml, regras padrão, gerador java", "Pet.active Boolean; PetApi e BasicApi", I],
    ["I02", "R00", "DISABLE_ALL", "ActiveEnum gerado", I],
    ["I03", "R04", "KEEP_ONLY_FIRST_TAG_IN_OPERATION", "só PetApi com getPet", I],
    ["I04", "R06", "REMOVE_X_INTERNAL", "AdminApi com adminStatus", I],
    ["I05", "R05", "SET_TAGS_FOR_ALL_OPERATIONS=loja", "só LojaApi com as 2 operações", I],
    ["I06", "R15", "FILTER inválido", "erro registrado e código gerado mesmo assim", I],
    ["I07", "R02/R01", "parser + normalizador sem gerador", "Status sem oneOf; active sem enum; info mantida", I],
]
FALHAS = {"CT-NO-52": "regras continuam desligadas", "CT-NO-93": "ClassCastException sem a mensagem prevista"}
for c, r, e, x, suite in novos:
    obt = FALHAS.get(c, "conforme esperado")
    matriz.append([c, r, e, x, obt, "FAIL (bug-conhecido)" if c in FALHAS else "PASS", DATA, suite])
ws = sheet("Matriz", ["Caso", "Regra", "Entrada", "Esperado (oráculo prévio)", "Obtido", "Resultado", "Data", "Suíte"],
           matriz, [11, 9, 50, 46, 30, 18, 12, 12])
for row in ws.iter_rows(min_row=2):
    if str(row[5].value).startswith("FAIL"):
        for c in row:
            c.fill = fail

# ------------------------------------------------------------- Regras
regras = [
    ["R00", "Processamento de regras, fábrica e orquestração de normalize()"], ["R01", "SIMPLIFY_BOOLEAN_ENUM"],
    ["R02", "SIMPLIFY_ONEOF_ANYOF"], ["R03", "SIMPLIFY_ONEOF_ANYOF_ENUM"], ["R04", "KEEP_ONLY_FIRST_TAG_IN_OPERATION"],
    ["R05", "SET_TAGS_FOR_ALL_OPERATIONS / SET_TAGS_TO_OPERATIONID / SET_TAGS_TO_VENDOR_EXTENSION"], ["R06", "REMOVE_X_INTERNAL"],
    ["R07", "SET_CONTAINER_TO_NULLABLE / SET_PRIMITIVE_TYPES_TO_NULLABLE"], ["R08", "NORMALIZE_31SPEC"],
    ["R09", "SIMPLIFY_ANYOF_STRING_AND_ENUM_STRING"], ["R10", "REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY"],
    ["R11", "REFACTOR_ALLOF_WITH_PROPERTIES_ONLY e normalização de allOf"], ["R12", "REF_AS_PARENT_IN_ALLOF"],
    ["R13", "REMOVE_PROPERTIES_FROM_TYPE_OTHER_THAN_OBJECT"], ["R14", "FIX_DUPLICATED_OPERATIONID"], ["R15", "FILTER"],
    ["R16", "SECURITY_SCHEMES_FILTER / SET_BEARER_AUTH_FOR_NAME"], ["R17", "REPLACE_ONE_OF_BY_DISCRIMINATOR_MAPPING"],
    ["R18", "Correção de autorreferência (fixSelfReferenceSchema)"], ["R19", "SORT_MODEL_PROPERTIES"],
    ["R20", "ADD_UNSIGNED_TO_INTEGER_WITH_INVALID_MAX_VALUE"], ["$ref", "Normalização de $ref com atributos irmãos"],
]
sheet("Regras", ["ID", "Regra (oráculo: docs/customization.md, seção OpenAPI Normalizer, e Javadoc da classe)"], regras, [8, 100])

# ------------------------------------------------------------ Defeitos
sheet("Defeitos", ["ID", "Casos", "Descrição", "Situação"], [
    ["DEF-01", "CT-NO-52", "ENABLE_ALL não tem efeito: o comentário do campo diz que liga todas as regras, mas o nome não está "
                           "em ruleNames e processRules procura a chave 'enableAll'. Existe no código original.", "Aberto (@Tag bug-conhecido)"],
    ["DEF-02", "CT-NO-93", "Item de allOf que não é Schema: removeUnsupportedSchemasFromAllOf faz cast no Iterator antes da "
                           "checagem de normalizeAllOf, então sai ClassCastException sem a mensagem prevista. Existe no código original.",
     "Aberto (@Tag bug-conhecido)"],
    ["DEF-03", "CT-NO-124", "fixSelfReferenceSchema removia itens com remove(i) dentro do for por índice e pulava a autorreferência "
                            "seguinte quando havia duas seguidas (achado do SonarQube, regra S5413).", "Corrigido na Entrega 2"],
], [9, 12, 90, 26])

# ------------------------------------------------------------- Mutantes
# Os 99 mutantes vivos da rodada 1 e o resultado final vêm da tabela do mutantes.md.
MUTANTES_MD = "entrega2/ludwig/mutantes.md"
if os.path.exists(MUTANTES_MD):
    rows = []
    for line in open(MUTANTES_MD, encoding="utf-8"):
        cols = [c.strip().strip("`") for c in line.strip().strip("|").split("|")]
        if len(cols) == 8 and cols[0].isdigit():
            rows.append([int(cols[0]), cols[1], int(cols[2]), cols[3], cols[4].replace("\\", ""), cols[5], cols[6],
                         cols[7].replace("`", "").replace("equivalente (ver abaixo)", "equivalente: código inalcançável (ver mutantes.md)")])
    sheet("Mutantes", ["#", "Método", "Linha", "Mutador", "Mudança", "Rodada 1", "Final", "Morto por / justificativa"],
          rows, [5, 40, 8, 24, 60, 14, 14, 50])

wb.save(SAIDA)
print("OK -", SAIDA, "-", len(matriz), "linhas na matriz")
