# AI Chatbot Platform

Chat de atención en Java 21 y Spring Boot con perfiles de negocio y modelos de Google Gemini. Incluye una inmobiliaria y una cafetería ficticias para probar el selector.

## Ejecutar en local

Necesitás un JDK 21. Para enviar mensajes a Gemini, configurá la clave antes de iniciar la aplicación. Podés hacerlo de dos maneras:

- **Variable de entorno:** definí `GEMINI_API_KEY` en el entorno desde el que ejecutás la aplicación. En Eclipse, podés agregarla en la pestaña **Environment** de la configuración de ejecución.
- **Archivo de configuración:** editá `src/main/resources/application.properties` y cambiá el valor de `gemini.api.key` por tu clave para pruebas locales. Evitá incluir la clave en un commit.

Iniciá la aplicación desde tu IDE o ejecutá el Maven Wrapper (`mvnw.cmd spring-boot:run` en Windows o `./mvnw spring-boot:run` en Linux y macOS).

Abrí [http://localhost:8080](http://localhost:8080) y elegí un negocio. Podés arrancar sin clave para probar la interfaz y la selección de perfiles.

## Configurar negocios

1. Copiá **src/main/resources/businesses.yml** a **config/businesses.local.yml**, junto al pom.xml.
2. Editá o duplicá los perfiles. Cada uno necesita un **id** único en minúsculas, **name** (nombre), **industry** (rubro), **tone** (tono), **welcome** (saludo) y **knowledge** (información para responder).
3. Agregá a **knowledge** los horarios, servicios, preguntas frecuentes y canales de contacto que el asistente puede comunicar. Reiniciá la aplicación para aplicar los cambios.

El archivo local reemplaza la lista de ejemplo. Dejá un solo perfil para una instalación dedicada. Si hay varios, todos aparecen en el selector y el primero es el predeterminado. Podés compartir un enlace como [http://localhost:8080/?business=cafeteria-demo](http://localhost:8080/?business=cafeteria-demo) para preseleccionar un negocio.

El historial se guarda en memoria y se separa por negocio y sesión. Cambiar el negocio desde el chat inicia una conversación nueva. Los perfiles del selector son públicos para quien visite la instalación. Usá instalaciones separadas si cada cliente necesita su propia lista, credenciales o cuotas.

## Modelos Gemini

El modo **Automático** empieza por el modelo principal y prueba alternativas ante saturación, límite de cuota o fallos transitorios. También podés elegir un modelo preferido. El chat muestra qué modelo respondió.

Podés configurar el modelo principal con `GEMINI_MODEL` o con la propiedad `gemini.api.model`. Para las alternativas, usá `GEMINI_FALLBACK_MODELS` o la propiedad `gemini.api.fallback-models` con una lista separada por comas. La disponibilidad de cada modelo depende del proyecto de Google y su cuota.

## Pruebas

~~~powershell
.\mvnw.cmd test
~~~

Las pruebas de selección y respaldo usan un servidor local que simula a Gemini. No requieren una clave ni consumen cuota.

## Licencia

El código de la aplicación se distribuye bajo la [licencia MIT](LICENSE). Los scripts de Apache Maven Wrapper se distribuyen bajo [Apache License 2.0](third-party/maven-wrapper/LICENSE) con su [aviso de atribución](third-party/maven-wrapper/NOTICE).
