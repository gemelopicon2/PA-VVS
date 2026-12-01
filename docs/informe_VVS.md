# Informe de validación automatizada — PA-VVS

**Sistema bajo prueba (SUT):** backend de la aplicación de venta de entradas de cine (Spring Boot 3.3, Java 21, MySQL).
**Equipo:** Pablo Pérez, Iván Mallou, Marcos Pazos, Manuel Cordeiro.
**Alcance:** capa de modelo (servicios, entidades y DAOs) y capa REST (controladores) del módulo `backend`.

---

## 1. Resumen

| | |
|---|---|
| Casos de prueba automatizados | **114** (101 en la batería principal + 13 que revelan defectos) |
| Cobertura (JaCoCo, batería principal) | **79,5 %** instrucciones · **92,9 %** ramas · **77,8 %** líneas |
| Mutación (PiTest) | **76 %** mutantes muertos · test strength **85 %** |
| Defectos confirmados | 4 (issues #1/#7, #2, #12, #3) + avisos de calidad (#4, #5, #6) |
| Herramientas | JUnit 5, Mockito, MockMvc, jqwik, ArchUnit, JETM, Checkstyle, SpotBugs, JaCoCo, PiTest |

## 2. Organización y ejecución

Todas las pruebas están en `backend/src/test/java/es/udc/paproject/backend/test/`:

| Paquete | Contenido |
|---|---|
| `model/services` | Unidad con Mockito, integración de servicios con BD y propiedades jqwik |
| `model/entities` | Integración de los DAOs con BD |
| `model/common` | `Block` (unidad y propiedades) |
| `rest/controllers` | Integración de la capa REST con MockMvc |
| `architecture` | Reglas ArchUnit |
| `performance` | Rendimiento con JETM |

Las pruebas de integración se ejecutan contra la base de datos `paprojecttest` (perfil `test`, `application-test.yml`), nunca contra la de desarrollo.

Las pruebas que revelan un defecto del SUT están marcadas con `@Tag("defecto")` y la issue correspondiente. **No se ha modificado el código del SUT**: esas pruebas fallan a propósito y son la evidencia del defecto. Se excluyen de la batería principal para que JaCoCo y PiTest trabajen sobre una batería en verde.

```bash
cd backend
mvn clean test                                          # batería principal + informe JaCoCo (target/site/jacoco)
mvn test -Dgroups=defecto -DexcludedGroups=none         # sólo las pruebas que revelan defectos (fallan)
mvn test-compile org.pitest:pitest-maven:mutationCoverage   # PiTest (target/pit-reports)
mvn checkstyle:check                                    # Checkstyle (reglas de Google)
mvn compile spotbugs:check                              # SpotBugs
```

## 3. Pruebas de unidad

**Criterio:** al menos un escenario por cada función pública. Las dependencias (DAOs, `PasswordEncoder`, `PermissionChecker`) se sustituyen por *mocks* de Mockito, de modo que cada prueba ejercita una única unidad y no necesita base de datos (la batería de unidad se ejecuta en menos de un segundo).

| Unidad | Función pública | Escenarios (casos de prueba) |
|---|---|---|
| CatalogService | `findNowPlayingMovies` | `testFindNowPlayingMoviesSortedByTitleAndDate`, `…Today`, `…LastValidDay`, `…PastDate`, `…TooFarDate` |
| | `findMovie` | `testFindMovie`, `testFindNonExistentMovie` |
| | `findSession` | `testFindSession`, `testFindNonExistentSession`, `testFindStartedSession` |
| ShoppingService | `buyTickets` | `testBuyTickets`, `testBuyAllAvailableTickets`, `testBuyTooManyTickets`, `testBuyTicketsSoldOutSession`, `testBuyTicketsStartedSession`, `testBuyTicketsNonExistentUser`, `testBuyTicketsNonExistentSession` |
| | `getPurchaseHistory` | `testGetPurchaseHistory`, `testGetEmptyPurchaseHistory`, `testGetPurchaseHistoryNonExistentUser` |
| | `deliverTickets` | `testDeliverTickets`, `testDeliverTicketsNonExistentPurchase`, `testDeliverTicketsIncorrectCreditCard`, `testDeliverTicketsStartedSession`, `testDeliverTicketsAlreadyDelivered` |
| UserService | `signUp` | `testSignUp`, `testSignUpDuplicatedUserName` |
| | `login` | `testLogin`, `testLoginNonExistentUser`, `testLoginIncorrectPassword` |
| | `loginFromId` | `testLoginFromId`, `testLoginFromNonExistentId` |
| | `updateProfile` | `testUpdateProfile`, `testUpdateProfileNonExistentUser` |
| | `changePassword` | `testChangePassword`, `testChangePasswordIncorrectOldPassword`, `testChangePasswordNonExistentUser` |
| PermissionChecker | `checkUser` | `testCheckUser`, `testCheckNonExistentUser` |
| | `checkIsUserViewer` | `testCheckIsUserViewerWithViewerReturnsUser`, `…WithSellerThrowsPermissionException` *(defecto #2)* |
| | `checkIsUserSeller` | `testCheckIsUserSellerWithSellerReturnsUser`, `…WithViewerThrowsPermissionException` *(defecto #2)* |
| | `checkPurchaseOwnership` | `testCheckPurchaseOwnershipReturnsUser` *(defecto #2)* |
| Block | `equals`, `hashCode`, `getItems`, `getExistMoreItems` | `BlockTest` (4 casos) + `BlockPropertyTest` (8 propiedades) |

Resultado: CatalogService, ShoppingService y UserService alcanzan un **100 % de cobertura de líneas y ramas** y un **100 % de mutantes muertos** con sólo las pruebas de unidad.

### 3.1. Unidades con estado

Se identifican dos unidades cuyo comportamiento depende del historial de llamadas: **Purchase** (estado de entrega) y **Session** (entradas disponibles y paso del tiempo). Para ambas se ha formalizado el diagrama de estados (código PlantUML en `docs/diagramas/`) y se ha aplicado el criterio más exigente: **pasar al menos una vez por cada transición**.

#### Purchase

![Diagrama de estados de Purchase](diagramas/estados_purchase.png)

| Transición | Caso de prueba |
|---|---|
| T1 · `[*]` → NoEntregada (`buyTickets`) | `testBuyTickets` (unidad), `testBuyTicketsSavesPurchaseInDatabase` (integración) |
| T2 · NoEntregada → Entregada | `testDeliverTickets` (unidad), `testDeliverTicketsUpdatesDeliveryStatus` (integración) |
| T3 · NoEntregada, tarjeta incorrecta | `testDeliverTicketsIncorrectCreditCard` |
| T4 · NoEntregada, sesión empezada | `testDeliverTicketsStartedSession` |
| T5 · Entregada, segunda entrega | `testDeliverTicketsAlreadyDelivered` |

Cobertura de estados: 2/2. Cobertura de transiciones: 5/5.

#### Session

![Diagrama de estados de Session](diagramas/estados_session.png)

| Transición | Caso de prueba |
|---|---|
| S1 · ConEntradas, compra parcial | `testBuyTickets`, `testBuyTicketsDecrementsAvailableTickets` |
| S2 · ConEntradas → Agotada | `testBuyAllAvailableTickets` |
| S3 · ConEntradas, más entradas de las disponibles | `testBuyTooManyTickets` |
| S4 · Agotada, intento de compra | `testBuyTicketsSoldOutSession` |
| S5 · `findSession` sobre sesión no empezada | `testFindSession`, `testFindSessionReturnsCorrectSessionId` |
| S6 · paso del tiempo → Empezada | se simula creando la sesión con `date <= now` |
| S7 · Empezada, intento de compra | `testBuyTicketsStartedSession` |
| S8 · Empezada, `findSession` | `testFindStartedSession` |
| **D1** · ConEntradas, `n <= 0` (defecto) | `testBuyTicketsBoundaryZeroTicketsThrowsException`, `testBuyTicketsNegativeTicketsThrowsException`, `ShoppingServicePropertyTest` |
| **D2** · Agotada → ConEntradas con `n < 0` (defecto) | `testBuyNegativeTicketsSoldOutSessionThrowsException` |

Cobertura de estados: 3/3. Cobertura de transiciones: 10/10. Las transiciones D1 y D2 no deberían existir según la especificación; se dibujan en rojo porque es lo que hace realmente el SUT (defecto #1/#7). En concreto, D2 muestra que una compra con `n = -2` sobre una sesión agotada **la vuelve a poner a la venta con 2 entradas**.

## 4. Pruebas de integración

**Criterio:** partir de las pruebas de unidad y eliminar los *mocks* de forma progresiva.

1. **DAOs con BD** (`SessionDaoTest`, `PurchaseDaoTest`): consultas derivadas de Spring Data (`findByDateBetween`, `findByUserIdOrderByDateDesc`) con valores frontera de fecha (inicio exacto del rango, justo antes y justo después) y paginación.
2. **Servicio + DAO + BD** (`*ServiceIntegrationTest`): los mismos escenarios de las pruebas de unidad, sin mocks, con `@SpringBootTest` y `@Transactional` (cada prueba deshace sus cambios).
3. **Controlador + seguridad + servicio** (`*ControllerTest`, MockMvc): se integra la capa REST con Spring Security y el filtro JWT. Se mockea el servicio con `@MockBean` para aislar la capa web y comprobar:
   - el **código HTTP** y el **cuerpo JSON** de cada endpoint (`jsonPath`);
   - los **permisos por rol**: USER puede comprar y consultar su historial, SELLER puede entregar, un usuario no autenticado recibe 403, y un USER no puede entregar ni modificar el perfil de otro;
   - que el controlador **delega en el servicio** con los argumentos correctos (`verify`), y que **no lo invoca** cuando la petición se rechaza por permisos (`verifyNoInteractions`, `never()`).

## 5. Diseño de los datos de prueba

A partir de cada escenario se obtienen varios casos de prueba aplicando:

- **Particiones de equivalencia.** Por ejemplo, para `buyTickets(n)`: `n <= 0` (inválida), `0 < n < A`, `n = A`, `n > A`; sesión no empezada o empezada; usuario y sesión existentes o inexistentes.
- **Valores frontera.** `n = 0`, `-1`, `1`, `10`, `11` (máximo de 10 entradas según el DTO); `n = A` y `n = A + 1`; cartelera de hoy, del último día válido (hoy + 6) y del primer día inválido (hoy + 7 y ayer); sesión que empieza justo en el límite del rango de `findByDateBetween`.
- **Generación aleatoria con jqwik** (1000 casos por propiedad):
  - `ShoppingServicePropertyTest`: cualquier `n <= 0` o `n > 10` debe rechazarse. Encuentra el defecto #1/#7 en el primer intento.
  - `CatalogServicePropertyTest`: cualquier fecha pasada o a más de 6 días debe rechazarse con `InvalidDateException`.
  - `BlockPropertyTest`: el contrato `equals`/`hashCode` (reflexividad, simetría, transitividad, coherencia con `hashCode`, desigualdad con `null` y otras clases), generando también listas nulas y vacías.

## 6. Pruebas estructurales y no funcionales

### 6.1. ArchUnit

| Regla | Resultado |
|---|---|
| El modelo no depende del paquete REST | ✅ Se cumple |
| Los DAOs sólo se usan desde servicios o entidades | ✅ Se cumple |
| Toda clase que hereda de `Throwable` termina en `Exception` | ✅ Se cumple |
| Prohibida la inyección por campo (`@Autowired` en atributos) | ❌ **16 violaciones** (issue #12) |

### 6.2. JETM (rendimiento)

100 ejecuciones de cada operación en integración (servicio + BD de test). Tiempos en ms:

| Punto de medida | Media | Mín | Máx |
|---|---|---|---|
| `CatalogService:findMovie` | 0,319 | 0,116 | 12,795 |
| `UserService:login` | 67,824 | 64,820 | 111,181 |
| `ShoppingService:buyTickets` | 4,221 | 2,605 | 26,516 |

`login` es dos órdenes de magnitud más lento porque el *hashing* de la contraseña (BCrypt) es costoso por diseño. `buyTickets` incluye una escritura transaccional (inserción de la compra y actualización de la sesión). La distancia entre la media y el máximo se atribuye probablemente al calentamiento de la JVM (compilación JIT) y del *pool* de conexiones en las primeras ejecuciones.

### 6.3. Checkstyle y SpotBugs

El análisis detallado está en `Checkstyle_Report.pdf`. Resumen:

- **Checkstyle** (reglas de Google): 2304 avisos. El 85 % son de formato (sangría de 4 espacios y tabuladores frente a los 2 espacios de Google) y se consideran **falsos positivos** respecto a la convención del proyecto. Son relevantes los avisos de importaciones con comodín y desordenadas (issue #5) y los de sangría inconsistente (issue #6).
- **SpotBugs**: 31 avisos.
  - **Relevante:** `DM_DEFAULT_ENCODING` en `JwtGeneratorImpl` (issue #3). Si el servidor usa otra codificación, los tokens JWT dejan de validarse.
  - **Relevancia media:** `EI_EXPOSE_REP`/`EI_EXPOSE_REP2` en entidades, DTOs y `Block` (issue #4). En las entidades JPA es habitual y se acepta. En `Block` y en los DTOs se ha comprobado con `BlockSpotBugsTest` que la lista interna puede modificarse desde fuera.
  - **Baja:** serialización y `catch (Exception)` genérico en `JwtFilter`.

## 7. Defectos encontrados

| Issue | Defecto | Detectado con | Prueba que lo evidencia | Estado |
|---|---|---|---|---|
| #1, #7 | `buyTickets` acepta `n <= 0` y `n > 10`. Con `n` negativo las entradas disponibles **aumentan** | Unidad (valores frontera), jqwik, integración | `ShoppingServiceImplTest` (3), `ShoppingServicePropertyTest` (2), `ShoppingServiceIntegrationTest`, `testBuyNegativeTicketsSoldOutSessionThrowsException` | Confirmado |
| #2 | `checkIsUserViewer`, `checkIsUserSeller` y `checkPurchaseOwnership` devuelven siempre `null` y nunca lanzan `PermissionException` | Unidad | `PermissionCheckerTest` (5) | Confirmado |
| #12 | Inyección de dependencias por campo en 16 atributos | ArchUnit | `ArchitectureTest.noFieldInjectionAllowed` | Confirmado |
| #3 | `getBytes()` sin *charset* en `JwtGeneratorImpl` | SpotBugs | — (estático) | Confirmado |
| #4 | Exposición de representación interna | SpotBugs | `BlockSpotBugsTest` | Confirmado (prioridad media) |
| #5, #6 | Importaciones y sangría | Checkstyle | — (estático) | Calidad de código |
| #10 | El servicio no valida el formato de la tarjeta (sólo lo hace el DTO) | Particiones de equivalencia | — | Reportado sin prueba automática |
| #8 | Cartelera con fechas fuera de rango | jqwik | `CatalogServicePropertyTest` **pasa** | **No se reproduce**: el servicio sí valida el rango |
| #9 | Compra de más entradas de las disponibles | Unidad | `testBuyTooManyTickets` **pasa** | **No se reproduce**: el servicio sí lo comprueba |
| #11 | `equals`/`hashCode` de `Block` incoherentes con listas nulas o vacías | jqwik | `BlockPropertyTest` **pasa** (incluye listas nulas y vacías) | **No se reproduce** |

Las issues #8, #9 y #11 se abrieron con una primera versión de las pruebas. Al ejecutar las pruebas definitivas se comprobó que el SUT se comporta correctamente, así que se consideran **falsos positivos de las propias pruebas**.

**Observación adicional (sin automatizar):** `findNowPlayingMovies` con la fecha de hoy devuelve también las sesiones que ya han empezado, aunque luego no se pueden consultar ni comprar (`SessionAlreadyStartedException`). Además, la comprobación de "sesión empezada" no es coherente entre métodos: `findSession` usa `isBefore(now)` y `buyTickets` usa `!isAfter(now)`, así que en el instante exacto de inicio una sesión se puede consultar pero no comprar.

## 8. Calidad de las pruebas

### 8.1. Cobertura (JaCoCo)

JaCoCo instrumenta el *bytecode* e informa de varios contadores. **No da la cobertura de condiciones múltiples ni de caminos**:

- **Instrucciones** (*C0* a nivel de bytecode): porcentaje de instrucciones JVM ejecutadas. Es el contador más fino y no depende del formato del código.
- **Ramas** (*C1*, decisiones): porcentaje de saltos de `if`/`switch`/operador ternario/`&&`/`||` tomados en ambos sentidos.
- **Líneas**: una línea cuenta como cubierta si se ejecuta al menos una de sus instrucciones.
- **Métodos** y **complejidad ciclomática** (caminos linealmente independientes no cubiertos).

Resultado de la batería principal (`mvn clean test`):

| Paquete | Instrucciones | Ramas | Líneas | Métodos |
|---|---|---|---|---|
| `(raíz: Application)` | 85,3 % | — | 81,8 % | 80,0 % |
| `model.entities` | 78,3 % | — | 82,5 % | 75,0 % |
| `model.exceptions` | 95,2 % | — | 94,1 % | 94,4 % |
| `model.services` | 98,7 % | 100,0 % | 97,1 % | 90,3 % |
| `rest.common` | 54,8 % | 25,0 % | 44,7 % | 42,1 % |
| `rest.controllers` | 100,0 % | 100,0 % | 100,0 % | 100,0 % |
| `rest.dtos` | 77,9 % | 75,0 % | 76,9 % | 67,5 % |
| **Total** | **79,5 %** | **92,9 %** | **77,8 %** | **72,0 %** |

Las tres clases de servicio llegan al 100 % de instrucciones, ramas y líneas. Los paquetes con menos cobertura son de configuración e infraestructura de Spring (`rest.common`: filtro JWT, configuración de seguridad y `CommonControllerAdvice`; clase `Application`). Se han dejado fuera del alcance.

### 8.2. Mutación (PiTest)

PiTest 1.15.8 con los mutadores por defecto y la batería principal (sin las pruebas de defectos, porque PiTest necesita una batería en verde).

| Paquete | Primera ejecución | Tras reforzar las pruebas |
|---|---|---|
| `(raíz: Application)` | 0 % 0/6 | 0 % 0/6 |
| `model.entities` | 86 % 24/28 | 96 % 27/28 |
| `model.exceptions` | 100 % 6/6 | 100 % 6/6 |
| `model.services` | 81 % 52/64 | 94 % 60/64 |
| `rest.common` | 6 % 2/35 | 9 % 3/35 |
| `rest.controllers` | 18 % 3/17 | 100 % 17/17 |
| `rest.dtos` | 10 % 6/58 | 86 % 50/58 |
| **Total** | **43 % 93/214** | **76 % 163/214** |

**Análisis.** En la primera ejecución, los controladores tenían un **74 % de cobertura de líneas pero sólo mataban el 18 % de los mutantes**. Las pruebas MockMvc comprobaban únicamente el código HTTP, así que mutantes como "devolver `null`", "devolver una lista vacía" o "eliminar la llamada a `deliverTickets`" sobrevivían. Es un ejemplo claro de que **la cobertura sólo dice qué se ejecuta, no qué se comprueba**. A partir de los mutantes supervivientes se reforzaron las pruebas:

- aserciones sobre el cuerpo JSON (`jsonPath`) y `verify` de la llamada al servicio en las pruebas MockMvc, más escenarios para `changePassword`, `loginFromServiceToken`, login incorrecto, la cartelera con varias sesiones y el historial con compras;
- propiedades jqwik del contrato `equals`/`hashCode` de `Block`.

**Mutantes supervivientes:**
- `Block.hashCode`: los mutantes cambian el valor del hash (por ejemplo, `*` por `/`) pero **son equivalentes respecto al contrato**. Objetos iguales siguen teniendo el mismo hash, y el contrato no exige que objetos distintos tengan hashes distintos, así que ninguna prueba correcta puede matarlos.
- `rest.common` y `Application`: infraestructura de Spring, fuera del alcance (ver 8.1).

## 9. Clasificación de las herramientas

| Herramienta | Estática / dinámica | Caja blanca / negra | Aspecto | Uso en la práctica |
|---|---|---|---|---|
| JUnit 5 | Dinámica | Negra | Funcional | Base de todas las pruebas |
| **Mockito** *(extra)* | Dinámica | Blanca | Funcional | Aislar la unidad sustituyendo sus colaboradores por *mocks*. Es caja blanca porque exige conocer las dependencias internas y sus interacciones |
| **MockMvc** *(extra)* | Dinámica | Negra | Funcional | Probar la API REST (rutas, JSON, códigos HTTP y seguridad) sin desplegar el servidor |
| jqwik | Dinámica | Negra | Funcional (también admite no funcional) | Generación aleatoria de datos para propiedades |
| ArchUnit | Dinámica | Blanca | Estructural | Reglas de capas, nombres e inyección de dependencias |
| JETM | Dinámica | Blanca | No funcional (rendimiento) | Tiempos de respuesta de los servicios |
| Checkstyle | Estática | Blanca | No funcional (estilo, mantenibilidad) | Convenciones de código (reglas de Google) |
| SpotBugs | Estática | Blanca | Funcional | Patrones de error en el *bytecode* |
| JaCoCo | Dinámica | Blanca | Calidad de las pruebas (cobertura) | Instrucciones, ramas, líneas y métodos cubiertos |
| PiTest | Dinámica | Blanca | Calidad de las pruebas (mutación) | Capacidad de las pruebas para detectar cambios en el código |

Mockito y MockMvc se han comunicado en el foro de la asignatura como herramientas adicionales, con su enlace y su clasificación.

## 10. Conclusiones

- Se cumple el criterio de **al menos un escenario por función pública** en todos los servicios, y el de **todas las transiciones** en las dos unidades con estado.
- Las pruebas han encontrado **defectos reales** en el SUT. El más grave es que `buyTickets` permite aumentar el aforo con compras negativas, incluso volviendo a poner a la venta sesiones agotadas. El segundo es que el `PermissionChecker` no comprueba ningún permiso.
- El análisis de mutación ha sido decisivo para **evaluar y mejorar la calidad de las pruebas**: la mutación total pasó del 43 % al 76 % sin cambiar el SUT, sólo reforzando las aserciones.
- **Limitaciones:** la capa de infraestructura de seguridad (`rest.common`) no se ha probado de forma aislada, y el frontend queda fuera del alcance de esta práctica.
