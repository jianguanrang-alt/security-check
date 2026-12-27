@rem Minimal Gradle Wrapper launcher for Windows
@rem Requires gradle\wrapper\gradle-wrapper.jar in the same repository.
@echo off
setlocal
set APP_HOME=%~dp0
set JAR=%APP_HOME%gradle\wrapper\gradle-wrapper.jar

if not exist "%JAR%" (
  echo Missing gradle\wrapper\gradle-wrapper.jar
  echo Run from the project root: gradle wrapper --gradle-version 8.2
  exit /b 1
)

if defined JAVA_HOME (
  set JAVACMD=%JAVA_HOME%\bin\java.exe
) else (
  set JAVACMD=java
)

"%JAVACMD%" -Xmx64m -Xms64m -Dorg.gradle.appname=gradlew -classpath "%JAR%" org.gradle.wrapper.GradleWrapperMain %*
