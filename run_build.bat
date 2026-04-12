@echo off
cd /d "c:\Users\90538\Desktop\02_Yazilim_Projeleri\city-quiz-app"
echo Current directory: %cd%
gradlew.bat assembleDebug --no-daemon
echo Build finished with exit code: %errorlevel%
