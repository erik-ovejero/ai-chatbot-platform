# AI Chatbot Platform

Chat de atención en Java 21 y Spring Boot con perfiles de negocio y modelos de Google Gemini. Incluye una inmobiliaria y una cafetería ficticias para probar el selector.

## Ejecutar en local

Necesitás un JDK 21 y una clave de Gemini. En PowerShell, desde la carpeta que contiene el pom.xml:

~~~powershell
$env:GEMINI_API_KEY = '<tu-clave>'
.\mvnw.cmd spring-boot:run
~~~

Abrí [http://localhost:8080](http://localhost:8080) y elegí un negocio. También podés arrancar sin clave para probar la interfaz y la selección de perfiles. Para enviar mensajes a Gemini, configurá la variable de entorno antes de iniciar el servidor. En Eclipse podés agregarla en la pestaña **Environment** de la configuración de ejecución.

## Configurar negocios

1. Copiá **src/main/resources/businesses.yml** a **config/businesses.local.yml**, junto al pom.xml.
2. Editá o duplicá los perfiles. Cada uno necesita un **id** único en minúsculas, **name** (nombre), **industry** (rubro), **tone** (tono), **welcome** (saludo) y **knowledge** (información para responder).
3. Agregá a **knowledge** los horarios, servicios, preguntas frecuentes y canales de contacto que el asistente puede comunicar. Reiniciá la aplicación para aplicar los cambios.

El archivo local reemplaza la lista de ejemplo. Dejá un solo perfil para una instalación dedicada. Si hay varios, todos aparecen en el selector y el primero es el predeterminado. Podés compartir un enlace como [http://localhost:8080/?business=cafeteria-demo](http://localhost:8080/?business=cafeteria-demo) para preseleccionar un negocio.

El historial se guarda en memoria y se separa por negocio y sesión. Cambiar el negocio desde el chat inicia una conversación nueva. Los perfiles del selector son públicos para quien visite la instalación. Usá instalaciones separadas si cada cliente necesita su propia lista, credenciales o cuotas.

## Modelos Gemini

El modo **Automático** empieza por el modelo principal y prueba alternativas ante saturación, límite de cuota o fallos transitorios. También podés elegir un modelo preferido. El chat muestra qué modelo respondió.

Configurá **GEMINI_MODEL** para cambiar el principal o **GEMINI_FALLBACK_MODELS** con una lista de alternativas separadas por comas. La disponibilidad de cada modelo depende del proyecto de Google y su cuota.

## Pruebas

~~~powershell
.\mvnw.cmd test
~~~

Las pruebas de selección y respaldo usan un servidor local que simula a Gemini. No requieren una clave ni consumen cuota.

## Publicar en GitHub

Guardá la clave en la variable de entorno **GEMINI_API_KEY**. El archivo de perfiles locales y los archivos **.env** están excluidos por **.gitignore**. Commiteá solo los perfiles ficticios si el repositorio es público.

## Licencia

El código de la aplicación se distribuye bajo la [licencia MIT](LICENSE). Los scripts de Apache Maven Wrapper se distribuyen bajo [Apache License 2.0](third-party/maven-wrapper/LICENSE) con su [aviso de atribución](third-party/maven-wrapper/NOTICE).
