@echo off
if defined JAVA_HOME goto findJava
set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
:findJava
"%JAVA_HOME%\bin\java.exe" -jar "%~dp0gradle\wrapper\gradle-wrapper.jar" %*

