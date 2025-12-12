## web java приложение

---
Приложение разработано в соответствии с 
[Техническим тестовым заданием](JAVA_TestTask.pdf).

- Приложение запускается на Java 17 версии.
- Для сборки приложения используется Maven.
- Для работы и тестирования приложения необходимо использовать БД PostgresQL.
- Для хранения секретов используется локальный файл `.env`
- Для проверки работы запущенного приложения можно использовать OpenAPI : http://localhost:8080/swagger-ui.html
- Для проверки уровня покрытия кода тестами используется [Jacoco](http://localhost:63342/web-java-app/target/site/jacoco/index.html?_ijt=augkfale9siav1mig5o4ft8d25&_ij_reload=RELOAD_ON_SAVE)
- Для проверки метрик используйте `actuator` : http://localhost:8080/actuator
- Список метрик: http://localhost:8080/actuator/metrics формат ввода "http://localhost:8080/actuator/metrics/{requiredMetricName}"


Для конфигурации приложения используется файл [application.yml](src/main/resources/application.yml).

Проведение Unit-тестирования осуществляется на фазе `test` при сборке проекта, а интеграционные тесты на фазе `verify`.

Точкой входа в приложение является метод `main` класса WebJavaAppApplication.




