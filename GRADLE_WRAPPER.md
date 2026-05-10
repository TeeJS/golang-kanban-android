# Gradle Wrapper Instructions

This project requires the Gradle wrapper jar file to build. To obtain it:

1. Download the gradle-wrapper.jar from the Gradle GitHub repository:
   https://github.com/gradle/gradle/raw/v8.5/gradle/wrapper/gradle-wrapper.jar

2. Place the downloaded file at: `gradle/wrapper/gradle-wrapper.jar`

3. Alternatively, you can run Android Studio and it will automatically download the required files.

4. For automated download, you can run:
   - Linux/Mac: `bash download-gradle-wrapper.sh`
   - Windows: Use the Gradle wrapper download feature in Android Studio

Once the wrapper jar is in place, you can build the project using:
- Android Studio (recommended)
- Command line: `./gradlew build` (Linux/Mac) or `gradlew.bat build` (Windows)