# Event Ticketing System

Computer Programming 2 final project, IE University.

Team: Irakli Sulamanidze, Nikol Danyi-Sárdy, Owen Alderson, Bryan Van Gent

## How to run

You need JDK 21 (Temurin). Newer versions like 24 or 26 do not work with the Mockito and JaCoCo versions that come with Spring Boot 3.3, so the tests fail or print errors. In IntelliJ set the project SDK to 21 in File, Project Structure.

On a Mac you can see your JDKs and switch to 21 for the current terminal like this:

```
/usr/libexec/java_home -V
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

Then build, run the tests and start the app:

```
./mvnw verify
java -jar target/EventTicketing.jar
```

On Windows use `mvnw.cmd verify` instead. The app runs at http://localhost:8080
