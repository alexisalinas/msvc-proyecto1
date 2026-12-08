# Cómo leer las condicionales de TIBCO BW (XPath) y pasarlas a Java

Para quién: quien migra un proceso de BW al micro `chnn-cop-o-update-offer` y necesita entender qué dice una condición antes de escribir el `if` en Java.
Todos los ejemplos son condiciones reales de `OpUpdateOffer`. La marca **[C]** quiere decir que el texto exacto salió de un archivo o captura tuya; **[R]** que lo reconstruí de lo que me contaste; **[?]** que no lo he visto (el significado de las marcas está en `comparativa-tibco-metodos-y-xpath.md`, sección 0).

---

## 1. Dónde aparece una condicional en BW

| Lugar en el Designer | Cómo se ve | Qué decide | En Java suele ser |
|---|---|---|---|
| **Transición** (flecha entre dos actividades) | Pestaña *General* de la flecha: tipo y *Condition* | Si el proceso sigue por esa flecha | un `if` / `return` en `ejecutar` |
| **Campo de un Mapper o de una pestaña *Input*** | Fórmula del campo (`if … then … else …`) | El valor que se manda | una expresión al armar el DTO |
| **Bloque `xsl:choose` / `xsl:if` dentro de un Mapper** | *When 1*, *When 2*, *Otherwise* | Qué rama de la salida se arma | `if / else if / else` |
| **`xsl:for-each`** | Recorre una lista | Cuántas veces se repite un bloque | `for` o `stream().map(…)` |
| **Variable global** | `$_globalVariables/…/CheckForSuppression` | Un valor de configuración. En este micro solo se trasladan las que **cambian**; las que son constantes en BW (`CheckForSuppression = N`, `CustomerPadding = false`, `isKafkaOn_1 = true`) dejan la rama que no se recorre | una propiedad del yml con `@Value`, o nada si el valor es fijo |

### Tipos de transición

| Tipo | Cuándo se sigue | En Java |
|---|---|---|
| *Success* (sin condición) | Siempre que la actividad termine bien | la línea siguiente |
| *Success with condition* | Si el XPath da verdadero | `if (condición)` |
| *Success with no matching condition* | Si **ninguna** otra flecha de esa actividad se cumplió (el "else") | el `else` o el código que sigue al `if` |
| *Error* | Si la actividad lanza una excepción | `catch` / el paso `paso(...)` que marca la falla |

BW sigue **todas** las flechas cuyas condiciones den verdadero (pueden correr en paralelo). Por eso en un diseño sano las condiciones son excluyentes. Si dudas de dos flechas, evalúalas con el mismo dato: si las dos dan verdadero, hay un hueco en el diseño.

---

## 2. Anatomía de una expresión

Ejemplo **[C]** (campo del `Start`):

```
$Start/pfx:UpdateOfferRq/UpdateOfferRq/pfx4:UpdateOfferRq/ns4:OfferStatus
```

| Pieza | Significa | En Java |
|---|---|---|
| `$Start` | La salida de la actividad `Start` (lo que llegó). Otras variables: `$GetContext`, `$JMS-Queue-Requestor`, `$Map-Data`, `$_globalVariables` | el objeto que ya tienes (`request`, `headers`, la respuesta del EMS, una propiedad) |
| `/` | Baja un nivel en el XML | `.` (un getter) |
| `pfx4:`, `ns4:`, `ns5:` | Prefijo de namespace: solo identifica el esquema | **se ignora**; se llega por el nombre del campo |
| `OfferStatus` | El campo | `request.getOfferStatus()` |
| `[ … ]` | Predicado: filtra los nodos que cumplen | `.stream().filter(…)` |
| `.` | El nodo actual | el elemento del `for` |
| `current()` | El elemento que recorre el `for-each` en curso | la variable del `for` |

Nombres del esquema ≠ nombres del DTO. Ejemplo: `ns4:CustomerNo` del BW es `customerId` en el JSON del micro. La tabla de equivalencias está en `flujo-completo-update-offer.md` (sección 6.2).

---

## 3. Lo que más confunde: cómo se evalúa verdadero / falso

BW usa XPath 1.0 en las condiciones. Cinco reglas explican casi todos los casos raros.

| # | Regla | Ejemplo | Consecuencia |
|---|---|---|---|
| 1 | Una ruta devuelve un **conjunto de nodos**; un conjunto vacío es falso | `exists($X/ResponseCode)` | verdadero con **cualquier** código, incluso con el de éxito |
| 2 | `a = b` entre conjuntos: verdadero si **algún** nodo cumple | `$X/Indicator = "true"` | basta un `Indicator` verdadero |
| 3 | `a != b` entre conjuntos: verdadero si **algún** nodo es distinto | `$X/Indicator != "true"` | con dos filas (`true`, `false`) también da verdadero |
| 4 | Si el nodo **no existe**, `=` y `!=` dan falso los dos | `$G/updateoffer != 'Y'` con `updateoffer` ausente | falso: la rama no se toma y cae en *Otherwise* |
| 5 | Las posiciones empiezan en **1**, no en 0 | `substring(x, 4, 1)` | es el 4.º carácter; en Java `charAt(3)` |

Otras trampas:

| Trampa | Detalle |
|---|---|
| `[position()!=0]` | Siempre verdadero (la primera posición es 1): equivale a "toma el primero" |
| `substring(current-date(), 0, 11)` | Con inicio 0 y largo 11 devuelve **10** caracteres (`yyyy-MM-dd`), porque cuenta desde la posición 0 y la posición 0 no existe |
| Mayúsculas | `'Y' = 'y'` es falso; todo `=` entre textos distingue mayúsculas |
| Texto contra número | `'05' = 5` es verdadero (se convierte a número); `'05' = '5'` es falso (son textos) |
| `contains(a, b)` | El orden importa: "¿`a` contiene a `b`?" |
| Espacios | Un texto con solo espacios **no** está vacío: `string-length(' ') = 1`. Si BW usa `string-length(trim(x)) > 0` y Java `!x.isEmpty()`, difieren |

---

## 4. Funciones que aparecen en `OpUpdateOffer` y su equivalente

| Función de BW | Qué hace | Java |
|---|---|---|
| `string-length(x)` | Largo | `x.length()` |
| `string-length(x) > 0` | "No está vacío" | `x != null && !x.isEmpty()` |
| `substring(x, a, n)` | Desde la posición `a` (base 1), `n` caracteres | `x.substring(a - 1, a - 1 + n)` |
| `substring(c, string-length(c), 1)` | Último carácter | `c.charAt(c.length() - 1)` o `c.endsWith("0")` |
| `substring-before(x, s)` / `substring-after(x, s)` | Lo anterior / lo posterior a la primera `s` | `x.substring(0, x.indexOf(s))` / `x.substring(x.indexOf(s) + s.length())` |
| `concat(a, b, …)` | Une textos | `a + b` |
| `contains(a, b)` | `a` contiene a `b` | `a.contains(b)` |
| `count(x)` | Cuántos nodos | `lista.size()` |
| `exists(x)` | Existe el nodo | `x != null` |
| `not(c)` | Negación | `!c` |
| `tib:tokenize(x, ':')` | Parte `x` por el delimitador; devuelve los pedazos como nodos | `x.split(":")` |
| `tib:pad-front(x, '9', '0')` | Rellena a la izquierda hasta 9 caracteres con `'0'` (el `CustomerNo` del evento) | `TextUtils.padLeft(x, 9, '0')` |
| `current-dateTime()` / `current-date()` | Fecha-hora / fecha de ahora | `OffsetDateTime.now(...)` / `LocalDate.now()` |
| `format-date(f, v)` / `format-time(f, v)` / `format-dateTime(f, v)` | Da formato a la fecha / hora / fecha-hora | `DateTimeFormatter.ofPattern(f)` |

---

## 5. Las estructuras de un Mapper

```
xsl:if (cond)                      →  if (cond) { poner el campo }          (sin else: el campo no se crea)
xsl:choose                         →  if (…) {…} else if (…) {…} else {…}
   xsl:when  test="c1"                    ← When 1
   xsl:when  test="c2"                    ← When 2
   xsl:otherwise                          ← Otherwise (else)
xsl:for-each select="lista"        →  for (var e : lista) {…}  o  lista.stream().map(…)
if (c) then A else B               →  c ? A : B
```

El `xsl:if` alrededor de un elemento es la forma de BW de decir **"campo opcional: solo si trae valor"**. En el micro eso es `opt(map, clave, valor)`; el campo obligatorio, que siempre sale (vacío si no hay dato), es `req(...)`. Los dos están en `OfferEventMapper`.

El `xsl:choose` se evalúa de arriba abajo y **se queda con el primer `When` verdadero**. El orden importa: si cambias el orden en Java, cambias el resultado.

---

## 6. Método de lectura en 5 pasos

1. **Identifica el tipo:** ¿transición, campo de un Mapper o `Choose`? Eso dice dónde va el `if` en Java.
2. **Resuelve cada `$variable`:** ¿de qué actividad sale y qué campo es? Búscalo en el panel *Data Source* de la pestaña *Input* (ahí aparecen `$Start`, `$GetContext`, las salidas de cada actividad y `$_globalVariables`).
3. **Parte la condición** por `and` / `or` y numera cada trozo.
4. **Pruébala con datos reales:** arma una tabla con 3 o 4 casos (uno que cumpla, uno que no, uno vacío, uno ausente) y anota el resultado. Aplica las reglas de la sección 3.
5. **Escribe el `if` y la prueba:** cada fila de la tabla se vuelve un test Given/When/Then.

---

## 7. Ejemplos resueltos con condiciones reales

Solo las condiciones del camino que recorre BW con sus globales fijas.

### 7.1 `Choose` del `Map-Data` (la respuesta de la oferta) **[C]**

```
When 1:  exists($RequestTimeZoneValidation/root/ResponseCode)
When 2:  $Start/…/ns4:OfferStatus = "U"
Otherwise
```

| Caso | Resultado |
|---|---|
| La zona horaria no corrió (`TranslateTimeZone = false`) | El nodo `ResponseCode` no existe: *When 1* es falso |
| `OfferStatus = "U"` | *When 2*: la llave de la oferta (`COP_UPDOF_0`) o `COP_UPDOF_432` si no hay campaña. **No se migró:** el micro responde lo del JMS también con `U` |
| Cualquier otro estado (no se cumple ninguna condición) | *Otherwise*: solo lo que devolvió el JMS (`for-each $JMS-Queue-Requestor/…/UpdateOfferRes`: `ResponseCode`, `ResponseText` y `ControlField`) |

Java: `UpdateOfferService.ejecutar` devuelve `emsResponse`, la respuesta del EMS sin cambios (no hay `if` por `OfferStatus`); si el reply viene vacío o ilegible, la oferta responde `ERROR`.

### 7.2 Hora sin segundos (campo `ApptStartTime` de la pestaña *Input* del JMS) **[C]**

```
if (count(tib:tokenize($Start/…/ns4:AppointmentStartTime, ':')) = 3)
then substring-before-last($Start/…/ns4:AppointmentStartTime, ':')
else $Start/…/ns4:AppointmentStartTime
```

| Entrada | `tokenize` da | `count` | Resultado |
|---|---|---|---|
| `10:30:15` | `10`, `30`, `15` | 3 | `10:30` |
| `10:30` | `10`, `30` | 2 | `10:30` (igual) |
| `1030` | `1030` | 1 | `1030` (igual) |

En Java: `withoutSeconds(t)` en `OfferEventMapper`. La condición es la misma para `AppointmentEndTime`.

### 7.3 `Choose` del `End` **[C]**

```
When 1:  $PerformSuppressionCheck/…/Indicator != "true"  and  $_globalVariables/…/updateoffer != 'Y'
When 2:  $PerformSuppressionCheck/…/Indicator != "true"  and  $_globalVariables/…/updateoffer  = 'Y'
Otherwise (supresión)
```

Con `updateoffer = Y` (el valor real) el *When 1* es falso y el *When 2* apunta a la REST (`$RsUpdateOffer`), que no se migró. El micro no migra ni la REST ni el caso `U`: responde lo que devolvió el JMS (ver 7.1).

**Sin verificar en el Designer (V4):** las dos primeras ramas exigen que exista un `Indicator`; con la supresión apagada no sé qué devuelve `PerformSuppressionCheck`. Si el `!=` sobre un nodo ausente da falso (regla 4), BW caería en *Otherwise* con código y texto vacíos. Cambia lo que respondería BW, no lo del micro.

### 7.4 `Choose` del `Render JSON` del evento **[C]**

```
if (string-length(CustomerNo) < 9) then tib:pad-front(CustomerNo, '9', '0') else CustomerNo
```

| Entrada | Resultado |
|---|---|
| `12345678` | `012345678` |
| `123456789` | `123456789` (igual) |

En Java: `TextUtils.padLeft(customerNo, 9, '0')` en `OfferFulfillmentEmsSender`. Un texto que ya llega al largo no se toca.

---

## 8. Cómo verificar una condición en el Designer

1. Abre la actividad o la flecha y copia el XPath **completo** (en la flecha, pestaña *General*; en un campo, el *XPath Formula Builder*). Las capturas truncadas son la causa de casi todas las marcas **[R]** y **[?]**.
2. En el panel *Data Source* revisa qué trae cada variable: así compruebas si un campo viene vacío o no existe (reglas 1 y 4).
3. Corre el proceso en el *Tester* con un caso de cada fila de tu tabla y mira la pestaña *Process Data* de cada actividad.
4. Anota el resultado y compáralo con el del micro. Si no coincide, es una diferencia nueva: numérala en la comparativa.
