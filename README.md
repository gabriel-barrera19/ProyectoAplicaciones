# Gestión móvil de oportunidades y activaciones corporativas

## 1. Nombre del proyecto

**Gestión móvil de oportunidades y activaciones corporativas**\
Nombre del proyecto Android: `ProyectoAplicaciones`

Aplicación móvil desarrollada para registrar y administrar oportunidades
comerciales, organizaciones, contactos, eventos y actividades de
activación corporativa.

## 2. Integrantes

-   **Claudio Alvarez**
-   **Gabriel Barrera**

## 3. Descripción y funcionalidades

La aplicación está desarrollada para Android utilizando Kotlin, Jetpack
Compose y arquitectura MVVM.

### Funcionalidades principales

-   **Inicio de sesión:** acceso mediante usuarios locales y perfiles de
    trabajo:
    -   Ejecutivo Comercial.
    -   Supervisor Comercial.
    -   Gestión de Activaciones.
-   **Gestión de eventos:** registrar, consultar y administrar eventos y
    sus antecedentes.
-   **Gestión de organizaciones:** registrar y mantener información de
    empresas e instituciones.
-   **Gestión de contactos:** registrar contactos asociados a
    organizaciones.
-   **Gestión de oportunidades:** registrar y consultar oportunidades
    comerciales relacionadas con eventos.
-   **Seguimiento:** mantener información de seguimiento de las
    oportunidades.
-   **Confirmación de asistencia:** permitir que el perfil de Gestión de
    Activaciones confirme asistencia a eventos y consulte los eventos
    confirmados.
-   **Formulario de activación:** completar información de gestión
    asociada a un evento después de confirmar la asistencia.
-   **Lectura de códigos QR:** funcionalidad de lectura mediante la
    cámara del dispositivo y ML Kit.
-   **Consulta de eventos desde el backend:** obtener y mostrar eventos
    almacenados en MongoDB mediante el servicio REST propio.

### Persistencia y arquitectura

-   **Room / SQLite:** almacenamiento local de eventos, oportunidades,
    organizaciones, contactos, seguimientos y asistencias.
-   **MongoDB:** almacenamiento de los eventos consultados a través del
    backend.
-   **MVVM:** separación entre interfaz, estado, lógica de presentación
    y acceso a datos.
-   **Jetpack Compose:** construcción de las pantallas de la aplicación.
-   **Retrofit y Gson:** consumo del servicio REST y conversión de
    respuestas JSON.

> La autenticación mostrada en esta versión utiliza credenciales locales
> definidas en la aplicación; no corresponde a un servicio externo de
> autenticación.

## 4. Endpoints utilizados

### 4.1 API externa

En la versión del código documentada no se identifica consumo de
endpoints REST de una API externa de terceros.

La lectura de códigos QR utiliza la biblioteca **Google ML Kit Barcode
Scanning**. Esta biblioteca se integra en la aplicación y no corresponde
a un endpoint HTTP.

### 4.2 Backend / microservicio propio

La aplicación consume un servicio REST desarrollado con **Spring Boot**,
conectado a **MongoDB**.

  -----------------------------------------------------------------------
  Método                  Endpoint                Descripción
  ----------------------- ----------------------- -----------------------
  GET                     `/api/eventos`          Obtiene la lista de
                                                  eventos almacenados en
                                                  MongoDB.

  -----------------------------------------------------------------------

**URL base configurada para el emulador Android:**

``` text
http://10.0.2.2:8088/
```

**URL completa utilizada por Retrofit:**

``` text
GET http://10.0.2.2:8088/api/eventos
```

El endpoint está declarado en `EventosApiService.kt` y la URL base en
`RetrofitCliente.kt`.

**Importante:** `10.0.2.2` permite que el emulador Android acceda al
servidor que se ejecuta en el computador anfitrión. En un dispositivo
físico debe reemplazarse por la dirección IPv4 local del computador,
manteniendo ambos dispositivos conectados a la misma red.

### 4.3 Operaciones locales

Las operaciones de creación, consulta, edición y eliminación de los
módulos que utilizan Room se realizan contra la base de datos local del
dispositivo. No son endpoints HTTP.

## 5. Configuración y ejecución

### 5.1 Requisitos

-   Android Studio compatible con el proyecto.
-   JDK 21 para ejecutar el backend Spring Boot.
-   SDK de Android instalado desde Android Studio.
-   Maven (o el Maven Wrapper incluido en el backend).
-   Acceso a una instancia de MongoDB.
-   Emulador Android o dispositivo físico para probar la aplicación.

### 5.2 Configurar y ejecutar el backend

1.  Abrir el proyecto backend `Backend_Aplicaciones_mobiles` en IntelliJ
    IDEA u otro IDE compatible con Maven.
2.  Configurar la variable de entorno `MONGODB_URI` con la cadena de
    conexión de MongoDB. No subir credenciales ni contraseñas al
    repositorio.

Ejemplos de configuración:

**Windows PowerShell (sesión actual):**

``` powershell
$env:MONGODB_URI="mongodb+srv://<usuario>:<password>@<cluster>/<baseDeDatos>"
```

**Linux / macOS:**

``` bash
export MONGODB_URI="mongodb+srv://<usuario>:<password>@<cluster>/<baseDeDatos>"
```

3.  Verificar que `src/main/resources/application.yaml` tenga
    configurado el puerto `8088` y la propiedad
    `spring.data.mongodb.uri: ${MONGODB_URI}`.
4.  Ejecutar el backend desde la carpeta que contiene `pom.xml`:

``` bash
./mvnw spring-boot:run
```

En Windows:

``` powershell
.\mvnw.cmd spring-boot:run
```

También se puede ejecutar la clase principal
`GestionOportunidadesApplication` desde el IDE.

5.  Comprobar que el backend esté iniciado y probar el endpoint:

``` text
http://localhost:8088/api/eventos
```

El endpoint debe responder con una lista JSON de eventos (puede ser una
lista vacía si todavía no existen registros).

### 5.3 Configurar y ejecutar la aplicación Android

1.  Abrir Android Studio.
2.  Seleccionar **Open** y elegir la carpeta raíz del proyecto Android
    `ProyectoAplicaciones`.
3.  Esperar la sincronización de Gradle y resolver cualquier solicitud
    de instalación de SDK.
4.  Confirmar que el backend esté ejecutándose en el puerto `8088` antes
    de probar la consulta de eventos desde MongoDB.
5.  Revisar `RetrofitCliente.kt`:

``` kotlin
private const val BASE_URL = "http://10.0.2.2:8088/"
```

-   Para emulador Android, mantener `10.0.2.2` si el backend corre en el
    mismo computador.
-   Para teléfono físico, reemplazar `10.0.2.2` por la IPv4 local del
    computador, por ejemplo `http://192.168.1.XX:8088/`. El valor debe
    ser la IP real de la red donde están conectados ambos dispositivos.

6.  Seleccionar un emulador o conectar un dispositivo Android con
    depuración USB habilitada.
7.  Ejecutar la configuración **app** mediante el botón **Run** de
    Android Studio.

### 5.4 Permisos Android

El `AndroidManifest.xml` declara los siguientes permisos:

-   `INTERNET`: conexión con el backend.
-   `CAMERA`: lectura de códigos QR.

La aplicación también tiene habilitado el tráfico HTTP sin cifrar para
la conexión de desarrollo configurada. Para un despliegue productivo se
recomienda utilizar HTTPS y revisar la configuración de seguridad de
red.

## 6. Estructura general del proyecto Android

El código fuente se organiza principalmente en los siguientes paquetes:

  Paquete         Responsabilidad
  --------------- ----------------------------------------------
  `data/local`    Entidades, DAO y configuración de Room.
  `data/remote`   Cliente Retrofit, servicios HTTP y DTO.
  `model`         Modelos de estado y modelos de datos.
  `repository`    Acceso a datos locales y remotos.
  `viewmodel`     Estado de pantalla y lógica de presentación.
  `ui/screens`    Pantallas construidas con Jetpack Compose.
  `navigation`    Navegación entre pantallas.

## 7. Consideraciones

-   El endpoint remoto documentado en el código es `GET /api/eventos`.
-   Los datos locales de Room se almacenan en el dispositivo y son
    independientes de los documentos de eventos almacenados en MongoDB.
-   Para que la consulta remota funcione, MongoDB debe estar disponible,
    la variable `MONGODB_URI` debe estar configurada y el backend debe
    estar ejecutándose.
-   No incluir archivos con credenciales, contraseñas ni cadenas
    privadas de conexión en Git.
