# AI Chatbot Platform

A customer support chatbot built with Java 21 and Spring Boot. It supports configurable business profiles and multiple Google Gemini models. A fictional real estate agency and café are included so you can try switching between businesses.

## Run locally

You need JDK 21. To send messages to Gemini, get an API key and configure it before starting the application.

### Get a Gemini API key

1. Open [API Keys in Google AI Studio](https://aistudio.google.com/apikey) and sign in with your Google account.
2. If you already have a key, copy it from the list. To generate a new one, choose **Create API key**.
3. Select a Google Cloud project. If your project is missing, import it or create a new one in AI Studio.
4. Choose **Create key**, copy the key, and use one of the configuration options below.

![API Keys page in Google AI Studio showing the Create API key button](https://codelabs.developers.google.com/static/multi-tool-ai-agent-adk/img/756b6b8d31f27b86.png)

![Google AI Studio dialog for creating an API key and selecting a project](https://codelabs.developers.google.com/static/ai-mcp-dk-csql/img/683940deabde2975.jpeg)

Screenshots from [Google Codelabs](https://codelabs.developers.google.com/multi-tool-ai-agent-adk#3) and its [Gemini setup guide](https://codelabs.developers.google.com/ai-mcp-dk-csql#3). For more details, see the [official Gemini API key documentation](https://ai.google.dev/gemini-api/docs/api-key).

### Configure the key

- **Environment variable.** Set `GEMINI_API_KEY` in the environment where the application runs. In Eclipse, add it on the **Environment** tab of the run configuration.
- **Configuration file.** For local testing, set `gemini.api.key` in `src/main/resources/application.properties`. Keep the key out of commits.

Start the application from your IDE or use the Maven Wrapper. Run `mvnw.cmd spring-boot:run` on Windows or `./mvnw spring-boot:run` on Linux and macOS.

Open [http://localhost:8080](http://localhost:8080) and choose a business. You can start the app without a key to try the interface and switch between profiles.

## Configure business profiles

1. At the project root, copy `src/main/resources/businesses.yml` to `config/businesses.local.yml`.
2. Edit or duplicate the profiles. Each profile needs a unique lowercase `id`, along with its `name`, `industry`, `tone`, `welcome` message, and `knowledge` for the assistant to use.
3. In `knowledge`, add the business hours, services, FAQs, and contact details the assistant can share. Restart the application to apply your changes.

The local file replaces the sample profiles. Use one profile for a dedicated deployment. If you configure multiple profiles, they all appear in the selector, and the first is selected by default. To preselect a profile, share a link such as [http://localhost:8080/?business=cafeteria-demo](http://localhost:8080/?business=cafeteria-demo).

Conversation history is stored in memory and kept separate by business and session. Switching businesses starts a new conversation. Anyone visiting the deployment can see the profiles in the selector. Use separate deployments for customers who need their own profiles, credentials, or quotas.

## Gemini models

Automatic mode (**Automático** in the chat) starts with the primary model and tries alternatives if it is overloaded, hits a quota limit, or encounters a temporary error. You can also select a preferred model. The chat shows which model answered.

Set the primary model with `GEMINI_MODEL` or `gemini.api.model`. For alternatives, set `GEMINI_FALLBACK_MODELS` or `gemini.api.fallback-models` to a comma-separated list. Model availability depends on your Google project and its quota.

## Tests

~~~powershell
.\mvnw.cmd test
~~~

The model selection and fallback tests use a local server that simulates Gemini. They require no API key and use no quota.

## License

The application code is distributed under the [MIT License](LICENSE). The Apache Maven Wrapper scripts are distributed under the [Apache License 2.0](third-party/maven-wrapper/LICENSE) with their [attribution notice](third-party/maven-wrapper/NOTICE).
