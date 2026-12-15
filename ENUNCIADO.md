


2. Contexto de negocio

Banco Andino de Fomento (entidad ficticia) está reemplazando el módulo que atiende las transferencias salientes hacia otras entidades. Las inician personas desde la app y la web, y también empresas recaudadoras, que además descargan cada día su extracto por API para conciliar sus recaudos. Las transferencias salen por la Red Interbancaria de Pagos Inmediatos (RIPI), un operador externo.

El área de Operaciones fija estas reglas: solo se debita una cuenta ACTIVA y contra su saldo disponible; cada transferencia saliente causa el GMF, que se registra como un movimiento propio; el libro de movimientos es inmutable, así que un rechazo o un error se corrige con movimientos de reverso, nunca editando ni borrando; y un cliente nunca puede ver debitada dos veces la misma transferencia ni recibir el reverso de una transferencia que la RIPI sí liquidó. Cada cuenta tiene un límite diario de 10.000.000 COP en transferencias salientes.

El 30 de octubre, día de pago de nómina, el servicio actual dejó sin respuesta la mayoría de las transferencias durante 34 minutos. Sus registros están en los datos.

## 3. Objetivo

Construir el nuevo servicio de transferencias salientes y extractos, correcto frente a las reglas de Operaciones, resiliente ante la RIPI, seguro con los datos financieros de los clientes, medido en su endpoint más exigido y documentado para que otra persona del equipo pueda extenderlo.

## 4. Datos iniciales y glosario

Estos son los únicos insumos de la prueba. No necesitas buscar información externa.

### 4.1 Datos de ejemplo

Cuentas (8 filas):

```csv  
numero,documento_titular,nombre_titular,tipo,estado,saldo_contable,valor_en_canje,valor_embargado,exenta_gmf,acumulado_exento_mes  
4510000117,CC 1020456789,Mariana Ospina Ruiz,AHORROS,ACTIVA,5250000.00,0.00,0.00,SI,1200000.00  
4510000224,CC 79855123,Andrés Felipe Cárdenas,AHORROS,ACTIVA,3100000.00,2500000.00,0.00,NO,0.00  
4510000331,CC 43512987,Luz Elena Zapata,CORRIENTE,ACTIVA,12800000.00,0.00,4000000.00,NO,0.00  
4510000448,CC 1037612450,Julián Restrepo Mejía,AHORROS,BLOQUEADA,900000.00,0.00,0.00,SI,0.00  
4510000555,CC 52123876,Paola Andrea Vélez,AHORROS,ACTIVA,25000000.00,0.00,0.00,SI,17600000.00  
4510000662,NIT 900456123-1,Recaudos Nacionales S.A.S.,RECAUDADORA,ACTIVA,1845000000.00,0.00,0.00,NO,0.00  
4510000779,NIT 901234567-8,Pagos Ágiles del Valle S.A.,RECAUDADORA,ACTIVA,932500000.00,15000000.00,0.00,NO,0.00  
4510000886,CC 1152698431,Camilo Ernesto Giraldo,AHORROS,INACTIVA,150000.00,0.00,0.00,NO,0.00  
```  

Transferencias (6 filas):

```csv  
id,cuenta_origen,entidad_destino,cuenta_destino,monto,gmf,estado,referencia_ripi,creada_en_utc  
TRF-20261117-000044,4510000331,1023,0012003344,3000000.00,12000.00,ACEPTADA,BAF26111700000044,2026-11-17T13:20:41Z  
TRF-20261118-000101,4510000117,1023,0098765432,350000.00,0.00,ACEPTADA,BAF26111800000101,2026-11-18T14:05:12Z  
TRF-20261118-000102,4510000224,1047,3300124578,500000.00,2000.00,RECHAZADA,BAF26111800000102,2026-11-18T15:40:03Z  
TRF-20261118-000103,4510000331,1023,0012003344,1200000.00,4800.00,ENVIADA,BAF26111800000103,2026-11-18T16:02:55Z  
TRF-20261119-000001,4510000662,1061,7788001122,6000000.00,24000.00,ACEPTADA,BAF26111900000001,2026-11-19T12:00:07Z  
TRF-20261119-000002,4510000779,1047,5500987612,2500000.00,10000.00,PENDIENTE,BAF26111900000002,2026-11-19T12:03:30Z  
```  

Movimientos (6 filas):

```csv  
id,cuenta,transferencia_id,tipo,valor,saldo_contable_resultante,fecha_hora_utc  
MOV-88120,4510000117,,CREDITO_CONSIGNACION,2000000.00,5600000.00,2026-11-18T13:01:09Z  
MOV-88131,4510000117,TRF-20261118-000101,DEBITO_TRANSFERENCIA,350000.00,5250000.00,2026-11-18T14:05:12Z  
MOV-88140,4510000224,TRF-20261118-000102,DEBITO_TRANSFERENCIA,500000.00,2600000.00,2026-11-18T15:40:03Z  
MOV-88141,4510000224,TRF-20261118-000102,DEBITO_GMF,2000.00,2598000.00,2026-11-18T15:40:03Z  
MOV-88152,4510000224,TRF-20261118-000102,CREDITO_REVERSO,500000.00,3098000.00,2026-11-18T15:40:09Z  
MOV-88153,4510000224,TRF-20261118-000102,CREDITO_REVERSO_GMF,2000.00,3100000.00,2026-11-18T15:40:09Z  
```



### 4.2 Contrato de API o sistema bajo prueba

Servicio que construyes (todas las rutas exigen `Authorization: Bearer <token>`; el token es un JWT HS256 emitido por los canales, con `sub` igual al documento del titular; el secreto de firma llega por variable de entorno y tú generas los tokens de prueba):

- `POST /transferencias`, con encabezado `Idempotency-Key` (UUID) y cuerpo `{"cuenta_origen":"4510000117","entidad_destino":"1023","cuenta_destino":"0098765432","monto":"350000.00"}`. Responde 201 con `{"id","estado","monto","gmf"}`, donde estado es PENDIENTE, ENVIADA, ACEPTADA o RECHAZADA; 422 con `{"codigo","mensaje"}` y códigos SALDO_INSUFICIENTE, CUENTA_NO_ACTIVA, LIMITE_DIARIO_EXCEDIDO o DATOS_INVALIDOS; 409 si la misma Idempotency-Key llega con otro cuerpo.
- `GET /transferencias/{id}`: 200 con la transferencia; 404 si no existe o no es del titular del token.
- `GET /cuentas/{numero}/movimientos?desde=AAAA-MM-DD&hasta=AAAA-MM-DD&limite=50&cursor=...`: 200 con `{"movimientos":[...],"siguiente":"<cursor o null>"}`, del más reciente al más antiguo; `limite` máximo 100.

RIPI, sistema externo (no hay ambiente real: simúlala y documenta cómo):

- `POST /ripi/v1/ordenes` con `{"referencia","cuenta_origen","documento_ordenante","entidad_destino","cuenta_destino","monto"}`. La referencia tiene máximo 20 caracteres y es única por entidad. Respuestas: 201 `{"estado":"ACEPTADA"}` (fondos liquidados en el destino); 422 `{"estado":"RECHAZADA","motivo":"CUENTA_DESTINO_INEXISTENTE|DESTINO_BLOQUEADO"}`; 409 si la referencia ya existe con otro contenido (con el mismo contenido devuelve el resultado original); 429 por encima de 50 solicitudes por segundo por entidad; 503 en mantenimiento, sin procesar la orden.
- `GET /ripi/v1/ordenes/{referencia}`: `{"estado":"ACEPTADA|RECHAZADA|EN_PROCESO|NO_EXISTE"}`.
- Tiempos medidos de respuesta: p50 350 ms, p95 1,8 s, p99 6 s; el 0,3 % tarda hasta 30 s. Una solicitud que el cliente corta por tiempo puede quedar procesada en la RIPI, que resuelve toda orden EN_PROCESO en un máximo de 60 s.

### 4.3 Glosario del dominio

- Saldo contable: suma de todos los movimientos de la cuenta.
- Valor en canje: depósitos en cheque aún no confirmados por el banco librado. Hacen parte del saldo contable, pero no se pueden debitar.
- Valor embargado: valor retenido por orden judicial. No se puede debitar.
- Saldo disponible: saldo contable menos valor en canje menos valor embargado.
- GMF (gravamen a los movimientos financieros): 4 por mil del valor de cada transferencia saliente, a cargo del titular, debitado en la misma operación que la transferencia.
- Cuenta exenta: cuenta de ahorros que el titular marcó como exenta de GMF. Sus transferencias no causan GMF mientras el acumulado del mes calendario no supere 350 UVT; sobre la porción que supere ese tope sí se causa.
- Acumulado exento del mes: valor de las transferencias del mes calendario en curso ya contado contra el tope de 350 UVT.
- UVT: unidad de valor tributario. Para 2026, 52.374 COP.
- Reverso: movimiento de crédito que anula el efecto de un débito y referencia la transferencia original.
- Referencia de la orden: identificador que el banco asigna a cada orden enviada a la RIPI.
- Cuenta recaudadora: cuenta de empresa que recibe pagos masivos de terceros.
- Día de negocio: día calendario en hora de Colombia (UTC-5).


## 5. Lo que debes resolver

### 5.1 Parte 1: Servicio y modelo de datos (30 min)

Construir desde cero el servicio con los 3 endpoints y las 3 entidades descritos, con sus reglas de negocio y pruebas unitarias.

Implementa los tres endpoints del contrato de 4.2 sobre las entidades Cuenta, Transferencia y Movimiento, y carga como datos semilla las filas de 4.1. En esta parte, POST /transferencias deja la transferencia registrada, debitada y en estado PENDIENTE; el envío a la RIPI es de la Parte 2. Las pruebas unitarias cubren las reglas de Operaciones con las cuentas de ejemplo.

Entregables de esta parte: código del servicio, pruebas unitarias, README.md.

