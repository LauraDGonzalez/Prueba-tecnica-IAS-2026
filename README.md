# Servicio de transferencias bancarias

Implementación de la Parte 1 del enunciado con Java 21, Spring Boot WebFlux y la estructura Clean Architecture del scaffold Bancolombia 5.5.1. Las rutas usan handlers funcionales.

## Alcance y limitaciones

- Implementa creación de transferencias pendientes, consulta de transferencias y extracto paginado de movimientos.
- Carga las ocho cuentas, seis transferencias y seis movimientos del enunciado.
- La persistencia es en memoria: el estado y las nuevas operaciones se reinician al reiniciar el proceso. No es una solución durable ni apta para producción.
- No se envían órdenes a RIPI en esta parte.
- Los importes de transferencia deben ser pesos enteros; se acepta la representación JSON decimal únicamente con `.00`. El GMF se redondea al peso más cercano.
- El JWT exige firma HS256 válida, `sub` y `exp`. No se validan `iss` ni `aud` porque el enunciado no define sus valores.

## Requisitos y ejecución

Se requiere JDK 21. El proyecto incluye Gradle Wrapper.

En PowerShell, define una clave sintética para desarrollo y ejecuta el servicio:

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($bytes)
.\gradlew.bat :app-service:bootRun
```

La variable `JWT_SECRET_BASE64` debe contener al menos 32 bytes codificados en Base64. No uses esta clave de desarrollo en ambientes compartidos ni incluyas secretos reales en el repositorio. Todas las rutas requieren `Authorization: Bearer <JWT>`.

## API

### Crear transferencia

`POST /transferencias`

Requiere `Idempotency-Key` con un UUID y un JWT cuyo `sub` coincida con el documento titular de la cuenta de origen.

```json
{
  "cuenta_origen": "4510000117",
  "entidad_destino": "1023",
  "cuenta_destino": "0098765432",
  "monto": "350000.00"
}
```

Responde `201` con `id`, `estado`, `monto` y `gmf`. En esta parte el estado inicial es `PENDIENTE` y no se llama a RIPI. Repetir la misma clave y el mismo cuerpo devuelve la transferencia original; reutilizar la clave con otro cuerpo responde `409`.

Los errores de negocio responden `422` con `codigo` y `mensaje`: `SALDO_INSUFICIENTE`, `CUENTA_NO_ACTIVA`, `LIMITE_DIARIO_EXCEDIDO` o `DATOS_INVALIDOS`.

### Consultar transferencia

`GET /transferencias/{id}`

Devuelve `200` solamente si la transferencia pertenece al titular autenticado. Si no existe o pertenece a otro titular responde `404`.

### Consultar movimientos

`GET /cuentas/{numero}/movimientos?desde=AAAA-MM-DD&hasta=AAAA-MM-DD&limite=50&cursor=...`

Las fechas son inclusivas e interpretadas en hora Colombia. Los movimientos se ordenan por fecha descendente y, en caso de empate, por ID descendente. El tamaño predeterminado es 50 y el máximo 100. `siguiente` es `null` cuando no hay otra página; de lo contrario contiene un cursor opaco de keyset.

La respuesta contiene `movimientos` con `id`, `cuenta`, `transferencia_id`, `tipo`, `valor`, `saldo_contable_resultante` y `fecha_hora_utc`.

## Reglas aplicadas

- Solo se debitan cuentas `ACTIVA` y el saldo disponible descuenta valores en canje y embargados.
- El GMF es 4‰; las cuentas de ahorros marcadas como exentas usan el acumulado mensual y el umbral de 350 UVT de 2026. Se grava solo el excedente y se redondea con `HALF_UP` al peso.
- El límite diario de 10.000.000 COP se calcula sobre el principal por día calendario en hora Colombia. Transferencias pendientes, enviadas y aceptadas reservan límite; las rechazadas no cuentan.
- La creación registra movimientos de débito separados para la transferencia y el GMF cuando este es mayor que cero. Los movimientos existentes no se editan ni eliminan.
- El commit en memoria verifica versión de cuenta e idempotencia antes de actualizar la cuenta, la transferencia y sus movimientos.

## Pruebas y arquitectura

```powershell
.\gradlew.bat :transfer-store:test
.\gradlew.bat :app-service:test
.\gradlew.bat validateStructure
```

Las pruebas generan JWT HS256 sintéticos con Nimbus y una clave de prueba; no requieren tokens reales. La integración con RIPI, una base de datos durable, migraciones y pruebas de rendimiento quedan fuera de esta entrega.



