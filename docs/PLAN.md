# Asistente de Lógica UOC: plan de implementación con Claude Code

Dec 10, 2026 · @Jorge

## Cómo usar este documento

Es la especificación con la que Claude Code implementará el proyecto, fase a fase. El reparto es claro: **Jorge decide, especifica y revisa; Claude implementa, testea y se autorrevisa**. Ese reparto es justo lo que el proyecto quiere demostrar.

1. Crea una carpeta vacía con este documento exportado a Markdown como `docs/PLAN.md` y los apuntes como `materials/PID_00265957.pdf`.
2. Abre Claude Code en esa carpeta y pega el prompt de la última sección. Claude crea el proyecto entero (Fase 0): estructura, `CLAUDE.md`, configuración y banco de ejercicios extraído de los apuntes con sus soluciones.
3. Todo se hace directamente en `main`, sin ramas ni PR. Cada fase empieza en modo plan y se cierra con un commit `docs:` que la anota en `docs/ai-workflow.md`. No se empieza una fase sin haber cerrado la anterior.
4. La especificación del dominio de este documento y el solucionario de los apuntes son la fuente de verdad. Si algo no está especificado, el agente pregunta; no inventa reglas.

| Responsabilidad | Quién |
| --- | --- |
| Arquitectura, ADR y alcance de cada fase | Jorge |
| Aprobar el plan de cada fase antes de implementar | Jorge |
| Extraer de los apuntes el banco de ejercicios con sus soluciones | Claude Code |
| Revisar una muestra del banco contra el PDF y decidir en las discrepancias | Jorge |
| Implementación, tests y documentación técnica | Claude Code |
| Primera revisión de cada fase contra la especificación | Subagente revisor |
| Revisión final de los commits de cada fase y push | Jorge |

**Alcance actual:** solo el módulo *Lógica de enunciados* (PID\_00265957). La lógica de predicados se especificará cuando se incorpore su módulo.

## Visión, alcance y objetivo de portfolio

El producto es una web para practicar la Lógica de enunciados de la UOC. Un **motor algorítmico** resuelve o verifica cada ejercicio y enseña cada paso con la regla aplicada. No hay IA en ejecución: los resultados son exactos y reproducibles.

**Regla de diseño:** cada algoritmo devuelve su traza (resultado + pasos), no solo el resultado. Con ella se construyen explicaciones, pistas y mensajes de error.

**Incluido en el MVP:**

- Validación de enunciados: si están bien formados, qué paréntesis sobran y cómo se leen según las prioridades
- Tablas de verdad; clasificación en tautología, antinomia o contingente
- Validez de razonamientos con contraejemplos y detección de premisas inconsistentes
- Equivalencia de enunciados
- FNC y FND paso a paso
- Resolución: método general, resolución lineal con replanteamiento de la última decisión, conjunto de apoyo, literal puro y subsunción
- Verificador de deducción natural: 9 reglas básicas, reglas derivadas, ED y TE, con un modo "solo reglas básicas"
- Pistas algorítmicas

**Fuera del MVP:** formalización desde lenguaje natural (necesitaría IA), lógica de predicados, cuentas de usuario y tutor con IA.

**Objetivo de portfolio.** No se trata de enseñar "lo ha hecho una IA", sino un proceso de ingeniería con IA que cualquiera puede auditar en el repo: especificación → plan → tests → implementación → revisión. Las evidencias son el `CLAUDE.md`, la carpeta `.claude/` (subagentes, comandos, hooks), el historial de commits de `main` fase a fase y `docs/ai-workflow.md` con lo que se delegó, lo que se decidió y los errores de la IA que se detectaron.

**Criterios de éxito:**

- El motor resuelve bien todos los ejercicios del banco de referencia.
- Los tests de propiedades pasan con miles de enunciados aleatorios.
- Cada fase tiene en `docs/ai-workflow.md` el plan aprobado, la revisión del subagente y la revisión humana, y sus commits en `main`.
- Hay demo pública, README en inglés con una sección sobre el flujo con Claude Code, y un vídeo corto.

## Arquitectura

&#91;embedded content: arquitectura · frontend, API y los cinco bloques del motor\]

El frontend solo habla con la API, y la API solo traduce HTTP a llamadas al motor. Los cinco bloques del motor comparten el mismo tipo de traza, que es lo que alimenta las explicaciones y las pistas. Un futuro tutor con IA se conectaría al motor exactamente igual que la API.

## Stack y convenciones de código

Java 21 y Spring en el backend, Angular en el frontend. El motor es Java puro para que se pueda testear y reutilizar sin framework.

| Decisión | Elección | Motivo |
| --- | --- | --- |
| Lenguaje | Java 21 | AST con `sealed interface` + `record` y `switch` con patrones |
| Build | Maven multimódulo con Maven Wrapper | Estándar en el ecosistema Spring |
| Motor | Módulo `logic-core` sin dependencias de Spring | Testeable aislado y reutilizable |
| Parser | Descenso recursivo escrito a mano | Control total de la precedencia de la UOC y de los mensajes de error |
| Tests | JUnit 5, AssertJ, jqwik (property-based), PIT (mutation) | Propiedades lógicas comprobadas con miles de casos |
| API | Spring Boot, última versión estable, springdoc-openapi | Stack profesional de Jorge |
| Frontend | Angular, última versión estable, standalone + signals | Stack profesional de Jorge |
| Persistencia | Ninguna en el MVP | No hay cuentas de usuario |
| Despliegue | Docker para el backend; Cloudflare Pages para el frontend | Pages ya se usa en el portfolio |
| CI | GitHub Actions | Tests y cobertura en cada push a `main` |

**Convenciones que el agente debe seguir:**

- Paquete base `dev.jorgeolea.logic`. Código, identificadores y commits en inglés; textos de la interfaz y explicaciones en español.
- Dominio inmutable: `record` y `sealed interface`; nada de `null` en la API pública del motor (usa `Optional` o tipos resultado).
- Los errores de usuario (sintaxis, demostración inválida) son valores de resultado, no excepciones. Las excepciones quedan para fallos de programación.
- Toda operación del motor devuelve un resultado con su traza de pasos.
- Formato automático con Spotless (google-java-format) y Prettier en el frontend.
- Conventional Commits sin trailer de coautoría ni menciones a Claude; todo directamente en `main`, sin ramas ni PR.
- Ningún algoritmo se da por terminado sin sus tests de ejemplo, de propiedades y de aceptación.

## Especificación del dominio: sintaxis, precedencia y razonamientos

Esta parte y las cuatro siguientes resumen el módulo PID\_00265957 (UOC, 2.ª edición, 2019). Mandan sobre cualquier convención "habitual" de lógica que el agente conozca. **La precedencia de la UOC no es la estándar**, y es el error más probable.

**Alfabeto:**

- Átomos: una letra mayúscula (`P`, `Q`, `R`, …; cualquier letra de la A a la Z).
- Cuatro conectivas: `¬` negación, `∧` conjunción, `∨` disyunción (no exclusiva) y `→` implicación.
- El módulo **no** usa `↔` ni la disyunción exclusiva. A ↔ B se escribe (A → B) ∧ (B → A), y la exclusiva, (A ∨ B) ∧ ¬(A ∧ B). El parser las rechaza en el modo por defecto.
- Constantes internas: ■ (teorema, "supremo") y □ (contradicción, "ínfimo", también la cláusula vacía). Aparecen en las leyes de Boole y en la resolución.
- Entrada ASCII equivalente: `~` o `!` para ¬, `&` para ∧, `|` para ∨, `->` para →. No uses `v` para ∨, porque `V` es un átomo válido.

**Prioridades y asociatividad:**

| Prioridad | Conectivas | Asociatividad |
| --- | --- | --- |
| 1 (máxima) | ¬ | Prefija |
| 2 | ∧ y ∨, **con la misma prioridad** | Izquierda a derecha |
| 3 (mínima) | → | **Izquierda a derecha** |

**Casos de aceptación del parser** (entrada → lectura con todos los paréntesis):

| Entrada | Lectura correcta |
| --- | --- |
| P ∧ Q ∨ R | (P ∧ Q) ∨ R |
| P ∨ Q ∧ R | (P ∨ Q) ∧ R |
| P → Q → R | (P → Q) → R |
| ¬P ∧ Q | (¬P) ∧ Q |
| P ∧ Q → R ∨ S | (P ∧ Q) → (R ∨ S) |
| ¬(P → Q) ∨ R | (¬(P → Q)) ∨ R |

**Impresión:** dos modos. El canónico quita los paréntesis exteriores y todos los que las prioridades hacen innecesarios. El parentizado muestra el orden de lectura completo (como piden los ejercicios 2 y 3 del módulo).

**Razonamientos:** premisas separadas por comas y la conclusión tras `∴` (ASCII `:.`), por ejemplo `P → Q, ¬Q ∴ ¬P`. Puede haber cero premisas: entonces la conclusión es un candidato a teorema (⊢ C).

**Errores de sintaxis:** posición (columna), token encontrado y qué se esperaba. Ejemplo: "columna 7: se esperaba un átomo o '(' y se encontró '∧'".

## Especificación del dominio: tablas de verdad, validez y equivalencia

Una **interpretación** asigna V o F a cada átomo; un enunciado con n átomos tiene 2ⁿ interpretaciones, una por fila.

| Conectiva | Valor |
| --- | --- |
| A ∧ B | V solo si A y B son V |
| A ∨ B | V si al menos uno es V |
| A → B | F solo si A es V y B es F |
| ¬A | V si A es F, y al revés |

**Formato de la tabla (como en el módulo):**

- Valores `V` y `F`, nunca 1/0 ni true/false en la interfaz.
- Átomos en columnas por **orden de primera aparición** (premisas y después conclusión). El módulo usa B, S, D para "B → S, S → D ∴ B → D", no orden alfabético.
- Filas empezando por todo V y contando en binario con V antes que F: el primer átomo cambia más despacio.
- Columnas intermedias opcionales: primero las negaciones de átomos y después los subenunciados de menor a mayor complejidad, sin repetir. El último es el enunciado completo.

**Clasificación de un enunciado:**

- **Tautología:** V en todas las interpretaciones. Equivale a ser teorema.
- **Antinomia** (o insatisfactible): F en todas. Equivale a ser contradicción.
- **Contingente:** V en unas y F en otras.

**Validez de un razonamiento A1, …, An ∴ B:**

- Es correcto si toda interpretación que hace V todas las premisas hace V la conclusión.
- Un **contraejemplo** es una interpretación con todas las premisas V y la conclusión F. Hay que devolverlos todos, resaltados en la tabla.
- Si ninguna interpretación hace V todas las premisas, estas son **inconsistentes** y el razonamiento es válido sea cual sea la conclusión. El resultado debe señalarlo explícitamente.

**Equivalencia:** A y B son equivalentes deductivos (A ⊣⊢ B) si y solo si tienen la misma tabla de verdad. Si no lo son, devolver una interpretación que los distinga.

**Límite:** un máximo de átomos configurable (por defecto 10, es decir, 1024 filas) para no bloquear el servidor.

## Especificación del dominio: álgebra de Boole y formas normales

Las transformaciones se justifican con estas leyes, cuyo nombre y letra deben aparecer en la traza ("Distributividad 5b"). ■ es el teorema (supremo) y □ la contradicción (ínfimo).

| Ley | a | b |
| --- | --- | --- |
| 1. Idempotencia | A ∧ A = A | A ∨ A = A |
| 2. Conmutatividad | A ∧ B = B ∧ A | A ∨ B = B ∨ A |
| 3. Asociatividad | A ∧ (B ∧ C) = (A ∧ B) ∧ C | A ∨ (B ∨ C) = (A ∨ B) ∨ C |
| 4. Absorción | A ∧ (B ∨ A) = A | A ∨ (B ∧ A) = A |
| 5. Distributividad | A ∧ (B ∨ C) = (A ∧ B) ∨ (A ∧ C) | A ∨ (B ∧ C) = (A ∨ B) ∧ (A ∨ C) |
| 6. Ínfimo | A ∧ □ = □ | A ∨ □ = A |
| 7. Supremo | A ∧ ■ = A | A ∨ ■ = ■ |
| 8. Complementariedad | A ∧ ¬A = □ | A ∨ ¬A = ■ |
| De Morgan | ¬(A ∧ B) = ¬A ∨ ¬B | ¬(A ∨ B) = ¬A ∧ ¬B |
| Involución | ¬¬A = A |  |
| Implicación | A → B = ¬A ∨ B |  |

**FNC** (conjunción de disyunciones de literales). Pasos en este orden, cada uno registrado en la traza:

1. Eliminar todas las → sustituyendo A → B por ¬A ∨ B.
2. Interiorizar las negaciones con De Morgan hasta que solo afecten a átomos.
3. Simplificar dobles negaciones (¬¬A por A).
4. Aplicar la distributividad 5b para dejar las conjunciones fuera y las disyunciones dentro.
5. Simplificar, si procede, con idempotencia, complementariedad y supremo (una cláusula con A y ¬A vale ■ y desaparece de la conjunción).

**FND** (disyunción de conjunciones de literales): los mismos pasos, pero con la distributividad 5a en el paso 4, y en el paso 5 ínfimo en lugar de supremo.

Algunos enunciados (A ∧ B, A ∨ B, ¬A) están en las dos formas a la vez.

**Forma clausular:** la FNC sin las conjunciones, como conjunto de cláusulas. Es la entrada de la resolución.

**Propiedades obligatorias:** el resultado es equivalente al original (se comprueba con tablas) y cumple la forma pedida. La igualdad de formas normales sirve para explicar la equivalencia, pero quien la decide es la tabla de verdad.

## Especificación del dominio: resolución

Una **cláusula** es una disyunción de **literales** (átomos o átomos negados). El orden de los literales importa en la resolución lineal, así que se representa como lista ordenada sin repetidos.

**Regla de resolución:** de A ∨ B y ¬A ∨ C se obtiene la resolvente B ∨ C.

- Cada aplicación elimina **un solo** par complementario. Si quedan más pares, la resolvente contiene A ∨ ¬A, es un teorema (■) y se descarta. Eliminar dos pares a la vez es un error que el verificador debe detectar.
- A y ¬A dan la **cláusula vacía** □ (contradicción).

**Método general** para A1, …, An ∴ B (estrategia única: reducción al absurdo):

1. Tomar las premisas y la negación de la conclusión: A1, …, An, ¬B.
2. Calcular la FNC de cada uno y quitar las conjunciones: se obtiene el conjunto de cláusulas S.
3. Resolver hasta obtener □ o hasta que no salgan cláusulas nuevas, ignorando repetidas y teoremas.
4. Con □ el razonamiento es correcto. Sin □, no lo es.

La derivación se presenta como un árbol binario invertido, con la raíz (□) abajo.

**Resolución lineal:** se empieza por una cláusula C0 de S. Cada cláusula **troncal** Ci se resuelve contra una **lateral** Bi para dar Ci+1. Bi tiene que estar en S o ser una troncal anterior Cj (j < i), y se elige para eliminar **el literal más a la derecha** de Ci.

- Las elecciones se hacen de izquierda a derecha en S, y las cláusulas no se reordenan nunca.
- Orden de la resolvente: los literales restantes de la troncal (en su orden) seguidos de los de la lateral, sin repetidos. Es una convención deducida de los ejemplos del módulo: el banco de ejercicios debe confirmarla.
- **Replanteamiento de la última decisión** (backtracking): se anotan las decisiones que tenían alternativas. Cuando no se puede seguir, se revoca la última que aún tiene alguna. Obligan a retroceder: que ninguna cláusula elimine el literal de la derecha, que la troncal sea un teorema o que repita una cláusula ya aparecida en esa rama.
- Si se agotan todas las alternativas sin llegar a □, el razonamiento no es correcto.

**Estrategia del conjunto de apoyo:** el conjunto de apoyo son las cláusulas de ¬B, y la resolución empieza por ellas, en orden. Si ninguna lleva a □, o el razonamiento no es válido o las premisas son inconsistentes. Para distinguirlo se resuelve solo con las cláusulas de las premisas: si se llega a □, son inconsistentes (y el razonamiento es válido).

**Simplificación previa**, registrada en la traza:

- **Literal puro:** se descarta toda cláusula con un literal cuyo complementario no aparece en ninguna otra. Se repite hasta que no cambie nada.
- **Subsunción:** si los literales de C1 están todos en C2, se descarta C2.

**Verificador:** dada una resolución escrita por el alumno, comprobar cada resolvente, de dónde sale cada cláusula y que termine en □. En modo lineal, comprobar además la regla del literal de la derecha.

## Especificación del dominio: deducción natural

Una demostración es una lista numerada de líneas: número, enunciado y comentario. El comentario es `P` (premisa), `H` (hipótesis) o la regla aplicada con las líneas a las que se aplica. Una hipótesis abre una **subdeducción** (un nivel más de sangría). Abrirla siempre está permitido; cerrarla solo con I→, I¬ o E∨.

**Formato de entrada en texto** (`|` por cada nivel de subdeducción):

```
1  P → Q      P
2  ¬Q         P
3  | P        H
4  | Q        E→ 3, 1
5  | ¬Q       it 2
6  ¬P         I¬ 3, 4, 5
```

**Las 9 reglas básicas:**

| Regla | Abrev. | Requiere | Produce | Referencias |
| --- | --- | --- | --- | --- |
| Introducción de la conjunción | I∧ | A y B | A ∧ B o B ∧ A | 2 líneas |
| Eliminación de la conjunción | E∧ | A ∧ B | A o B | 1 línea |
| Introducción de la disyunción | I∨ | A | A ∨ B o B ∨ A, con B cualquiera | 1 línea |
| Eliminación de la implicación (modus ponens) | E→ | A → B y A | B | 2 líneas, en cualquier orden |
| Introducción de la implicación | I→ | Subdeducción con hipótesis A que llega a B | A → B fuera de la subdeducción | Hipótesis y línea de B |
| Introducción de la negación (reducción al absurdo) | I¬ | Subdeducción con hipótesis A que contiene B y ¬B | ¬A fuera | Hipótesis, B y ¬B |
| Eliminación de la negación | E¬ | ¬¬A | A | 1 línea |
| Eliminación de la disyunción (prueba por casos) | E∨ | A ∨ B; subdeducción con hipótesis A que acaba en C; otra con hipótesis B que acaba en C | C fuera de ambas | Disyunción, final de cada subdeducción |
| Iteración | it | A en el mismo ámbito o en uno exterior | A | 1 línea |

**Condiciones comunes que el verificador debe comprobar:**

- Los enunciados referenciados aparecen **libres**: la línea entera, nunca una parte. De R ∨ Q no se puede sacar Q para I∧.
- Se respeta la precedencia de la UOC: R ∧ T → P es una implicación, no una conjunción, así que E∧ no se le aplica.
- Las líneas referenciadas son accesibles: del mismo ámbito o de uno que lo contiene, nunca de una subdeducción ya cerrada. La iteración no puede sacar enunciados a un ámbito más externo.
- En E∨ las dos subdeducciones son independientes: lo obtenido en una no vale en la otra.
- El error típico de E→ (obtener el antecedente a partir del consecuente) se detecta con un mensaje específico.
- La demostración es válida si la conclusión aparece en el ámbito principal y todas las líneas son correctas.

**Reglas derivadas** (no se permiten en el modo "solo básicas"):

| Regla | Abrev. | Esquema |
| --- | --- | --- |
| Silogismo hipotético | SH | A → B, B → C ⊢ A → C |
| Quodlibet sequitur | QS | A, ¬A ⊢ B |
| Silogismo disyuntivo | SD | A ∨ B, ¬A ⊢ B |
| Modus tollens | MT | A → B, ¬B ⊢ ¬A |
| Resolución | Res | A ∨ B, ¬A ∨ C ⊢ B ∨ C |

**Equivalencias deductivas** (comentario `ED`). Se pueden aplicar a cualquier subenunciado (principio de sustitución):

1. ¬¬A ⊣⊢ A
2. A → B ⊣⊢ ¬B → ¬A (contrarrecíproco)
3. A → B ⊣⊢ ¬A ∨ B
4. ¬(A → B) ⊣⊢ A ∧ ¬B
5. ¬(A ∨ B) ⊣⊢ ¬A ∧ ¬B (De Morgan)
6. ¬(A ∧ B) ⊣⊢ ¬A ∨ ¬B (De Morgan)
7. A ∧ B → C ⊣⊢ A → (B → C)

**Teoremas** (comentario `TE`): un teorema se puede introducir en cualquier línea sin referencias. El verificador lo acepta si el enunciado es una tautología (tautología ⇔ teorema). Los habituales son A → A, ¬(A ∧ ¬A) y A ∨ ¬A. Una demostración sin premisas prueba que la conclusión es un teorema.

**Modos del verificador:** "solo las 9 reglas básicas" (lo que piden los ejercicios 9 a 11 del módulo) y "completo" (básicas + derivadas + ED + TE).

**Salida:** veredicto por línea (correcta o error con código y motivo legible) y veredicto global. Códigos mínimos: regla no aplicable, enunciado no libre, referencia inaccesible, referencias que faltan o sobran, subdeducción mal cerrada, regla no permitida en este modo y conclusión no alcanzada.

## Cómo se trabaja con Claude Code

Esta sección es la que demuestra el dominio de la IA. El flujo queda configurado en el propio repo y cualquiera que lo abra puede comprobarlo.

**Ciclo de cada fase o subfase:**

1. Claude lee la sección de la fase en `docs/PLAN.md` y propone un plan en modo plan.
2. Jorge revisa y aprueba (o corrige) el plan.
3. Claude escribe primero los tests a partir de la especificación del dominio y después la implementación.
4. Los hooks formatean el código en cada edición; `./mvnw verify` tiene que pasar en local.
5. El subagente `domain-reviewer` revisa los cambios de la fase contra la especificación y Claude corrige lo que encuentre.
6. Claude cierra la fase en `main` con un commit `docs:` que la anota en `docs/ai-workflow.md`; no crea ramas ni PR.
7. Jorge revisa los commits de la fase, completa su entrada del registro y decide cuándo hacer push.

**Lo que hay que crear en el repo (Fase 0):**

| Pieza | Ubicación | Contenido |
| --- | --- | --- |
| Memoria del proyecto | `CLAUDE.md` | Stack, comandos de build y test, convenciones, enlace a `docs/PLAN.md` como fuente de verdad, las reglas del ciclo y la prohibición de subir material de la UOC |
| Skill `/implement-phase` | `.claude/skills/implement-phase/SKILL.md` | El ciclo de arriba, pasos 1 a 6, para la fase que se le indique |
| Skill `/verify-domain` | `.claude/skills/verify-domain/SKILL.md` | Ejecutar `bank/public/` y `bank/uoc/` y resumir los fallos por tipo y por ejercicio de origen |
| Subagente `domain-reviewer` | `.claude/agents/domain-reviewer.md` | Solo lectura. Compara el código con la especificación (precedencia, reglas, ámbitos, convenciones de tablas) e informa de discrepancias |
| Subagente `test-auditor` | `.claude/agents/test-auditor.md` | Solo lectura. Busca propiedades sin test y casos límite sin cubrir |
| Hooks | `.claude/settings.json` | Tras editar: Spotless/Prettier. Antes de ejecutar comandos: bloquear cualquier `git add` o commit que incluya `materials/`, `bank/uoc/` o un PDF |
| Revisión en PR | `.github/workflows/claude-review.yml` | `anthropics/claude-code-action@v1` revisando cada PR contra `CLAUDE.md` y respondiendo a menciones `@claude`. Como se trabaja en `main` sin PR, la revisión automática queda inactiva |
| Registro | `docs/ai-workflow.md` | Por fase: plan aprobado, qué hizo Claude, qué corrigió Jorge, errores de la IA detectados por tests o revisión, coste aproximado y lecciones |

**Autoría:** los commits y los PR van solo a nombre de Jorge, sin trailer `Co-Authored-By` ni menciones a Claude. La atribución automática se desactiva en `.claude/settings.json` y el `CLAUDE.md` lo prohíbe explícitamente. El uso de Claude se explica en el README ("How this was built") y en `docs/ai-workflow.md`, no en la autoría del código.

**Lo que Jorge no delega:** las decisiones de arquitectura (ADR), la revisión del banco extraído y las decisiones cuando motor y solucionario discrepan, la aprobación de cada plan y la revisión final de cada fase. Son la prueba de que la IA trabaja bajo control.

Referencias: [funciones de Claude Code](https://code.claude.com/docs/en/features-overview) (skills, subagentes, hooks) y [Claude Code GitHub Actions](https://code.claude.com/docs/en/github-actions).

## Fase 0: repo, configuración de Claude y banco de ejercicios

**Objetivo:** antes de escribir lógica, dejar montados un repo que compila, el flujo de Claude Code y los ejercicios contra los que se medirá todo.

**Punto de partida:** una carpeta con solo `docs/PLAN.md` (este documento) y `materials/PID_00265957.pdf` (los apuntes). Claude crea todo lo demás a partir del prompt de la última sección.

**Tareas de Claude:**

- [ ] Repo con licencia MIT, `.gitignore` (Java, Node, `materials/`, `bank/uoc/`, `*.pdf`) y README inicial en inglés
- [ ] POM padre con los módulos `logic-core` y `logic-api`, Maven Wrapper y Spotless; carpeta `frontend/` vacía
- [ ] GitHub Action de CI que ejecute `./mvnw verify` en cada push y PR
- [ ] Todas las piezas de la sección anterior: `CLAUDE.md`, skills, subagentes, hooks, workflow de revisión y `docs/ai-workflow.md`
- [ ] `docs/adr/` con los tres primeros ADR: motor sin Spring, traza obligatoria y notación/precedencia de la UOC
- [ ] **Banco de ejercicios extraído de los apuntes** en `bank/uoc/` (ver abajo), con un lector y su test en `logic-core`
- [ ] Banco público en `bank/public/`: unos 30 ejercicios originales, de los mismos tipos pero con átomos y estructuras propios, para el CI y la demo

**Cómo extraer el banco de los apuntes:**

- Leer el PDF **como imágenes de página**: la extracción de texto pierde los símbolos ∧ ∨ ¬ → de la fuente del módulo.
- Para cada ejercicio, tomar el enunciado de "Ejercicios de autoevaluación" (p. 83) y su solución del "Solucionario" (p. 89). Añadir también los ejemplos resueltos del texto: tablas, FNC y FND, resolución lineal con vuelta atrás y los ejemplos de uso incorrecto de cada regla.
- Transcribir las fórmulas con la notación del parser y anotar en cada entrada su origen (ejercicio, apartado y página).
- Una vez exista el parser (1.1), todas las entradas deben parsearse. Si una no parsea, es un error de transcripción que hay que revisar contra el PDF.
- Si el motor y el solucionario no coinciden, **no se toca el banco para que pase**: se abre un issue para que Jorge decida si es un error de transcripción, del motor o una errata del solucionario.
- Generar `bank/uoc/INDEX.md` con el recuento por tipo y una muestra aleatoria del 10 % para que Jorge la compare con el PDF.

| Ejercicios del módulo | Tipo en el banco | Qué se comprueba |
| --- | --- | --- |
| 1 | `parse` | Si el enunciado está bien formado |
| 2 y 3 | `parse` | Impresión canónica (sin paréntesis sobrantes) y parentizada |
| 4 a 8 | `parse` | Solo que la formalización del solucionario se lee bien; formalizar queda fuera del MVP |
| 9 a 11 | `natural-deduction`, modo `basic` | El verificador acepta la demostración del solucionario |
| 12 | `natural-deduction` con errores | El verificador rechaza las líneas que el solucionario marca, por el mismo motivo |
| 13, 14 y 20 | `natural-deduction`, modo `full` | A partir de la formalización del solucionario, se acepta su demostración |
| 15 y 16 | `equivalence` y `truth-table` | Equivalencia, o falta de ella, y tablas idénticas al solucionario |
| 17 a 19 | `validity` | Validez, contraejemplos e inconsistencia de premisas |
| 21 y 22 | `resolution` | Validez por resolución; árbol del solucionario aceptado por el verificador |
| 23 | `resolution` sobre cláusulas | Validez, conjunto de apoyo y consistencia de premisas |

**Formato de una entrada** (un fichero YAML por ejercicio):

```yaml
id: uoc-09a
source: "PID_00265957, ejercicio 9a, p. 85; solución p. 9x"
type: natural-deduction
mode: basic
input: "..."            # razonamiento transcrito
expected:
  valid: true
solution: |            # demostración del solucionario, en el formato de la especificación
  1  ...  P
```

**El CI** solo ejecuta `bank/public/`, porque `bank/uoc/` no está en el repo. En local, `/verify-domain` ejecuta los dos.

**Tareas de Jorge:** poner el PDF en `materials/`, aprobar el plan breve que presenta Claude, revisar el `CLAUDE.md` y los ADR, y comparar con el PDF la muestra del 10 % de `INDEX.md`.

**Criterios de aceptación:** CI en verde; `/implement-phase` y `/verify-domain` funcionan; `bank/uoc/` cubre los 23 ejercicios (en los de formalización, solo la parte lógica); la muestra revisada por Jorge no tiene errores; ni el PDF ni `bank/uoc/` aparecen en el historial de Git.

**Tareas de Claude:**

## Fase 1: motor `logic-core`

**Objetivo:** implementar en Java puro toda la especificación del dominio, con trazas. Es el 70 % del proyecto. Cada subfase se cierra con su commit de registro en `main` y se hacen en este orden, porque cada una se apoya en la anterior.

| Subfase | Entregable | Criterios de aceptación |
| --- | --- | --- |
| 1.0 Traza | Tipos comunes `Step` y `Result<T>` (resultado + pasos + errores) y códigos de error | Todos los módulos posteriores los usan; ADR que explica el diseño |
| 1.1 Sintaxis | Lexer con posiciones, AST (`sealed interface Formula` + records), parser de enunciados y razonamientos, impresor canónico y parentizado | Pasan los casos de aceptación de precedencia; *round-trip* parsear(imprimir(f)) = f con jqwik; 10 entradas erróneas dan mensajes con columna |
| 1.2 Semántica | Evaluación, tabla de verdad con el formato de la UOC, clasificación, validez con contraejemplos e inconsistencia, equivalencia | Coincide con el banco; orden de átomos y filas como en el módulo; límite de átomos configurable |
| 1.3 Formas normales | FNC y FND con los 5 pasos y la ley aplicada en cada paso; forma clausular | Propiedades: equivalente al original y en la forma pedida; traza con nombre y letra de cada ley |
| 1.4 Resolución | Literal puro, subsunción, método general, resolución lineal con backtracking y conjunto de apoyo, verificador de árboles | Propiedad cruzada: hay □ si y solo si la tabla dice que es válido; detecta inconsistencia de premisas; rechaza eliminar dos pares a la vez |
| 1.5a Deducción natural básica | Parser del formato de demostraciones, modelo de ámbitos y validador de las 9 reglas | Acepta las demostraciones correctas del banco; rechaza con el código correcto versiones con errores introducidos a propósito (los ejemplos de uso incorrecto del módulo como guía) |
| 1.5b Deducción natural completa | Reglas derivadas, ED con sustitución en subenunciados, TE comprobado por tautología, modos `basic` y `full` | En modo `basic` las derivadas dan "regla no permitida"; en `full` se aceptan |

**Indicaciones para Claude:**

- Un validador por regla, cada uno en su clase y con sus tests. Nada de un `switch` gigante.
- Tests de aceptación parametrizados que lean `bank/public/` y, si existe, `bank/uoc/`. Cada fallo indica el ejercicio de origen.
- Si la especificación no cubre un caso (por ejemplo, el orden de literales en una resolvente), mirar primero cómo lo resuelve el solucionario; si sigue sin estar claro, dejar una pregunta abierta en `docs/ai-workflow.md` y preguntar a Jorge.

**Hecho cuando:** las siete subfases están cerradas en `main`, `/verify-domain` pasa el banco completo y el `domain-reviewer` no informa de discrepancias.

## Fase 2: API REST `logic-api`

**Objetivo:** exponer el motor por HTTP con controladores finos, DTO propios y errores estándar.

| Endpoint | Entrada | Salida |
| --- | --- | --- |
| `POST /api/formulas/parse` | Texto | Forma canónica, forma parentizada o error con columna |
| `POST /api/truth-table` | Enunciado o razonamiento | Columnas, filas, clasificación, contraejemplos, inconsistencia |
| `POST /api/equivalence` | Dos enunciados | Veredicto + interpretación que los distingue |
| `POST /api/normal-form` | Enunciado y tipo (`CNF`/`DNF`) | Resultado + pasos con ley aplicada |
| `POST /api/resolution` | Razonamiento, estrategia (`general`/`linear`), simplificar sí/no | Árbol, pasos, decisiones revocadas, veredicto, inconsistencia |
| `POST /api/resolution/check` | Resolución escrita por el alumno | Veredicto por paso |
| `POST /api/natural-deduction/check` | Razonamiento, demostración en texto y modo | Veredicto por línea y global |
| `POST /api/hints` | Tipo de ejercicio, estado actual y nivel de pista | Pista (Fase 3) |

**Tareas de Claude:**

- [ ] DTO de entrada y de salida por operación, con mapper hacia el motor (el modelo interno no se expone)
- [ ] `@RestControllerAdvice` que traduzca los errores a `ProblemDetail` (RFC 9457)
- [ ] Límites configurables de tamaño de entrada, número de átomos y tiempo de cálculo
- [ ] OpenAPI con springdoc y Swagger UI
- [ ] CORS configurable por entorno
- [ ] Test de integración con MockMvc por endpoint

**Criterios de aceptación:** cada endpoint tiene test y aparece en Swagger; un error de sintaxis devuelve 400 con la columna; superar un límite devuelve 422 con un mensaje claro; sin lógica de dominio en los controladores (lo comprueba el `domain-reviewer`).

## Fase 3: explicaciones y pistas algorítmicas

**Objetivo:** que la herramienta enseñe. Las trazas de la Fase 1 se convierten en explicaciones en español y en pistas graduadas, todo con reglas deterministas.

**Pistas en tres niveles:** 1) qué enfoque seguir, 2) qué regla o ley aplicar, 3) sobre qué líneas o subenunciados.

**Heurísticas de deducción natural** (apartado 2.3 del módulo, "planteamiento estratégico"):

| Conectiva principal del objetivo | Estrategia sugerida |
| --- | --- |
| Implicación A → B | Abrir hipótesis A, llegar a B y cerrar con I→ |
| Negación ¬C | Abrir hipótesis C, buscar una contradicción y cerrar con I¬ |
| Conjunción A ∧ B | Obtener cada conjuntando por separado y unirlos con I∧ |
| Cualquier otra, o bloqueo | Reducción al absurdo: hipótesis ¬A, contradicción, I¬ y después E¬ |

Hacia delante, a partir de las premisas: E∧ sobre conjunciones, E→ cuando el antecedente está disponible, E∨ (prueba por casos) sobre disyunciones y, en modo `full`, MT o SD cuando encajan.

**Tareas de Claude:**

- [ ] Plantillas de explicación en español para cada ley, regla y código de error (`MessageSource`; claves preparadas para añadir otros idiomas)
- [ ] Pistas de formas normales: siguiente paso y ley aplicable
- [ ] Pistas de resolución: siguiente par resoluble (en lineal, la lateral que elimina el literal de la derecha)
- [ ] Pistas de deducción natural con las heurísticas de arriba

**Criterios de aceptación:** ninguna pista sugiere un paso inválido, lo que se comprueba automáticamente pasando cada pista por el verificador. En al menos el 80 % de las demostraciones del banco, siguiendo solo pistas de nivel 3 se llega a la conclusión (objetivo orientativo).

## Fase 4: calidad y tests

**Objetivo:** cerrar la calidad del backend con métricas visibles en el CI. Los tests se escriben desde la Fase 1; esta fase añade lo que falte y lo hace medible.

**Propiedades que deben cumplirse siempre (jqwik):**

- Parsear lo impreso devuelve el mismo enunciado.
- FNC(f) y FND(f) son equivalentes a f y tienen la forma pedida.
- La resolución llega a □ si y solo si la tabla de verdad dice que el razonamiento es válido.
- Toda demostración válida sigue siendo válida si se añaden líneas de iteración correctas.
- Toda pista de la Fase 3 pasa el verificador.

**Tareas de Claude:**

- [ ] Cobertura con JaCoCo y *mutation testing* con PIT sobre `logic-core`, con informe en el CI
- [ ] Benchmark JMH de tablas de verdad y FNC según el número de átomos, para fijar los límites con datos
- [ ] Ejecutar el subagente `test-auditor` sobre todo `logic-core` y cerrar sus hallazgos
- [ ] Spring Boot Actuator con health check

**Criterios de aceptación:** todas las propiedades en verde; puntuación de mutación de `logic-core` de al menos el 80 % (objetivo orientativo); límites documentados con el resultado del benchmark.

## Fase 5: frontend Angular

**Objetivo:** una interfaz clara en español, accesible y usable en el móvil, que muestre las trazas paso a paso.

| Pantalla | Requisitos |
| --- | --- |
| Editor de enunciados | Botonera ¬ ∧ ∨ → ∴; entrada ASCII; validación en vivo con el error señalado en su columna; botón "ver parentizado" |
| Tablas de verdad | Formato de la UOC (V/F, columnas intermedias desplegables), contraejemplos resaltados y aviso de premisas inconsistentes |
| Formas normales | Pasos desplegables con la ley aplicada y la parte transformada resaltada |
| Resolución | Árbol invertido con □ abajo; en lineal, troncales y laterales diferenciadas y decisiones revocadas visibles |
| Deducción natural | Editor por líneas con sangría de subdeducciones, selector de modo `basic`/`full`, veredicto y botón de pista por línea |
| Ejemplos | Ejercicios del banco público para probar sin teclear |

**Tareas de Claude:**

- [ ] Componentes standalone con signals; un servicio por área de la API
- [ ] Interceptor de errores común y estados de carga y vacío
- [ ] Accesibilidad: navegación por teclado, ARIA en la botonera y en el árbol, contraste suficiente
- [ ] Tests de componentes y un test E2E con Playwright del flujo de deducción natural

**Tarea de Jorge:** tres pruebas de usabilidad con compañeros (aprovechando lo visto en IPO), con los hallazgos documentados en `docs/usability.md` y convertidos en issues que Claude resuelve.

**Criterios de aceptación:** el E2E pasa en el CI; Lighthouse da 90 o más en accesibilidad (orientativo); un compañero termina un ejercicio de deducción natural sin ayuda.

## Fase 6: despliegue y presentación en el portfolio

**Objetivo:** una demo pública y un repo que, en dos minutos, muestre qué hace la herramienta y cómo se construyó con Claude.

**Tareas de Claude:**

- [ ] Dockerfile multi-stage del backend y `docker compose` para levantarlo todo en local
- [ ] Despliegue del backend en un host de contenedores (propone opciones con coste; decide Jorge), con health check y CORS limitado al dominio del front
- [ ] Frontend en Cloudflare Pages, en un subdominio del portfolio si es posible
- [ ] Despliegue automático al publicar una *release* (tag)
- [ ] README en inglés: qué es, GIF de la demo, diagrama de arquitectura, decisiones (enlazando los ADR), estrategia de tests y sección **"How this was built with Claude Code"**

**Contenido de "How this was built with Claude Code"** (redacta Claude, revisa y firma Jorge):

- El reparto de responsabilidades y el ciclo por fase
- Qué hay en `CLAUDE.md` y `.claude/`, y por qué
- Tres o cuatro casos reales sacados de `docs/ai-workflow.md`: errores de la IA detectados por tests o por el revisor y cómo se corrigieron
- Cifras: commits por fase, tests, puntuación de mutación y coste aproximado

**Tareas de Jorge:**

- [ ] Vídeo de 60–90 segundos: un ejercicio resuelto en la web y un vistazo al ciclo con Claude Code
- [ ] Ficha del proyecto en jorgeolea.pages.dev
- [ ] Post en LinkedIn y en X centrado en el flujo con Claude (por ejemplo, cómo los tests pillaron a la IA con la precedencia de la UOC)
- [ ] Compartirlo con compañeros de la asignatura

**Criterios de aceptación:** alguien ajeno abre el enlace del README y en menos de un minuto está resolviendo un ejercicio; la sección sobre Claude Code enlaza evidencias reales del repo.

## Calendario orientativo

&#91;embedded content: calendario · fases de diciembre de 2026 a junio de 2027\]

La Fase 1 se parte en dos para que la pausa de exámenes caiga entre subfases y no a mitad de una. Con Claude implementando, el cuello de botella es tu revisión, no la escritura de código: si vas más rápido, adelanta fases.

## Riesgos y cómo evitarlos

El riesgo principal de delegar en una IA es que los tests que ella misma escribe confirmen sus propios errores. Por eso los tests de referencia salen del solucionario oficial, que no depende de la IA, y varios algoritmos independientes se vigilan entre sí.

| Riesgo | Señal | Mitigación |
| --- | --- | --- |
| Claude aplica la precedencia estándar y no la de la UOC | P ∧ Q ∨ R o P → Q → R se leen mal | Casos de aceptación de la 1.1 escritos antes del parser; ejercicios 1 a 3 del módulo; revisión del `domain-reviewer` |
| Errores al transcribir los ejercicios del PDF | Entradas que no parsean o que contradicen al solucionario | Lectura del PDF como imagen; parseo obligatorio de todo el banco; muestra del 10 % revisada por Jorge |
| Claude "arregla" el banco para que pasen los tests | Cambios en el banco mezclados en un commit de implementación | Regla en `CLAUDE.md`: el banco no se toca sin issue aprobado por Jorge; el `domain-reviewer` lo vigila |
| Claude inventa variantes de reglas (referencias de I¬, ámbitos de it) | Acepta demostraciones que el módulo marca como erróneas | Especificación explícita; ejercicio 12 y ejemplos de uso incorrecto como tests negativos |
| Tests que confirman los errores de la implementación | Todo verde pero resultados distintos al solucionario | Banco extraído del solucionario; propiedades cruzadas (resolución frente a tablas); *mutation testing* |
| Material de la UOC con derechos reservados en un repo público | PDF o ejercicios copiados en el historial | `materials/` y `bank/uoc/` ignorados por Git; hook que bloquea su commit; banco público con ejercicios originales |
| La deducción natural se alarga | La 1.5 ocupa más de dos semanas | Dividida en 1.5a y 1.5b; se publica la 1.5a antes de seguir |
| Coste de uso de Claude | Sesiones largas sin avance | Una subfase por sesión; `/clear` entre subfases; coste por fase anotado en `docs/ai-workflow.md` |
| Que el portfolio parezca "lo hizo la IA" sin control | README sin evidencias del proceso | Planes aprobados, revisiones por fase y registro de errores de la IA corregidos |
| Choque con los exámenes de enero | Semanas sin commits | Pausa planificada en el calendario |

## Prompt inicial para Claude Code

Pégalo en Claude Code abierto en la carpeta que solo contiene `docs/PLAN.md` y `materials/PID_00265957.pdf`. Claude creará el proyecto entero; la única parada es la aprobación del plan inicial. Para las fases siguientes basta con `/implement-phase` y el número de fase.

```text
Vas a crear desde cero el proyecto descrito en docs/PLAN.md. Léelo entero antes de hacer nada.
En materials/PID_00265957.pdf están los apuntes de la UOC con los ejercicios y su solucionario.

Reglas de trabajo:
- La "Especificación del dominio" de docs/PLAN.md y el solucionario de los apuntes son la fuente
  de verdad sobre la lógica. Ojo: la precedencia de la UOC no es la estándar (∧ y ∨ tienen la
  misma prioridad, y → asocia por la izquierda).
- Si algo no está especificado, no lo supongas: pregunta.
- Primero los tests, a partir de la especificación y del banco; después la implementación.
- Conventional Commits en inglés; todo directamente en main, sin ramas ni PR.
- Los commits y PR van solo a mi nombre: nunca añadas Co-Authored-By ni menciones a Claude.
  Desactiva la atribución en .claude/settings.json y deja esta regla en CLAUDE.md.
- Nunca hagas commit de materials/, bank/uoc/ ni de ningún PDF.

Tarea ahora: la Fase 0 completa.
1. Muéstrame un plan breve de la Fase 0 y espera mi aprobación.
2. Cuando lo apruebe, créalo todo sin más paradas: git init, estructura Maven, CI, CLAUDE.md,
   skills /implement-phase y /verify-domain, subagentes domain-reviewer y test-auditor, hooks,
   workflow de revisión, ADR y docs/ai-workflow.md.
3. Extrae el banco de bank/uoc/ siguiendo la sección "Fase 0" del plan: lee el PDF como
   imágenes de página (el texto pierde los símbolos lógicos), un YAML por ejercicio con su
   solución del solucionario y su origen, e INDEX.md con la muestra del 10 % para revisar.
4. Crea bank/public/ con unos 30 ejercicios originales de los mismos tipos.
5. Termina con un resumen de lo creado y de lo que tengo que revisar.
```
