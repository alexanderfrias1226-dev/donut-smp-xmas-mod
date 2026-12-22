# Christmas Donut Helper (Fabric, Minecraft 26.3)

## Build the .jar
Easiest: create a GitHub repository, upload everything in this folder (including the hidden .github folder),
open the Actions tab, run "build", then download "mod-jar".
Or on your PC: install JDK 25 and Gradle 9.6, then run `gradle build`. The jar is in build/libs.

## Install
Install Fabric Loader 0.19.5+ for 26.3. Put Fabric API and this jar in your mods folder.

## Commands
/xmas giveaway <seconds> <prize>          players type !join
/xmas auction <seconds> <startbid> <item> players type !bid 500k
/xmas end | reroll | cancel
/xmas reset | hud | snow

## Menu and mini games
Press Insert for the menu (rebind it in Controls).
Mini games: Number, Scramble, Math, Trivia. First correct `!g <answer>` wins.

You still hand over prizes and collect payment yourself.
