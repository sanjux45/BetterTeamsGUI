==================================================
BetterTeamsGUI - Ready-to-Build Minecraft Plugin
==================================================

HOW TO GET THE .JAR FILE (2 EASY WAYS):

METHOD 1: 1-Click GitHub Build (No Java/PC needed!)
1. Create a free repository on GitHub.com.
2. Upload all files from this ZIP to that repository.
3. Click the "Actions" tab -> "Build BetterTeamsGUI JAR" -> Download "BetterTeamsGUI-JAR".
4. Drop BetterTeamsGUI-1.0.0.jar into your server's /plugins/ folder and restart!

METHOD 2: Build on PC (if Maven is installed)
1. Extract this ZIP.
2. Open terminal/CMD in the folder and run:
   mvn clean package
3. Your ready-to-upload plugin will be at:
   target/BetterTeamsGUI-1.0.0.jar

DEPENDENCIES:
- BetterTeams (Required)
- Vault + any Economy plugin (EssentialsX, CMI, etc.)
- PlaceholderAPI (Optional - gives you %teamgui_balance_short% for $1T/$30.5M format!)
