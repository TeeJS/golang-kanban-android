#!/bin/bash

# Download gradle-wrapper.jar
# This script downloads the required gradle wrapper jar file

echo "Downloading gradle-wrapper.jar..."

# Check if curl is available
if command -v curl &> /dev/null; then
    curl -L -o gradle/wrapper/gradle-wrapper.jar \
        "https://raw.githubusercontent.com/gradle/gradle/v8.5/gradle/wrapper/gradle-wrapper.jar"
else
    echo "Error: curl not found. Please install curl or download the file manually."
    echo "Download URL: https://github.com/gradle/gradle/raw/v8.5/gradle/wrapper/gradle-wrapper.jar"
    exit 1
fi

if [ -f gradle/wrapper/gradle-wrapper.jar ]; then
    echo "gradle-wrapper.jar downloaded successfully!"
    echo "You can now build the project with Android Studio or gradlew."
else
    echo "Failed to download gradle-wrapper.jar."
    exit 1
fi