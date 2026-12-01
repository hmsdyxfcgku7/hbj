TenPagesBackpack - personal backpack, 10 pages of double chests
================================================================

Craft it:  chest in the middle of a crafting table, 8 leather around it.
           Right-click the brown "Backpack" to open YOUR backpack.
Command:   /backpack [page]   (aliases: /bp, /backpacks)
Permission: tenpages.use      (everyone by default)

Each page is a 54-slot double chest. The top 5 rows (45 slots) hold items,
the bottom row has Previous / Page / Next buttons. 10 pages = 450 slots.
Contents belong to the player, not the item, so losing the item loses nothing:
just craft another.

Config (plugins/TenPagesBackpack/config.yml):
  pages                    how many pages (lowering never deletes items)
  require-item-for-command true = /backpack only works while carrying the item

Player data: plugins/TenPagesBackpack/data/<uuid>.yml

BUILD OPTION A - on your PC (Windows)
1. Install JDK 25 (e.g. Eclipse Temurin 25) and Gradle (e.g. "winget install Gradle.Gradle").
2. Open a terminal in this folder and run:   gradle build
3. Take build/libs/TenPagesBackpack-1.0.0.jar and put it in your server's plugins folder.
4. Restart the server (needs Paper 26.3 and Java 25).

BUILD OPTION B - no installs, using GitHub
1. Make a free GitHub account and a new repository.
2. Upload everything in this folder (including the .github folder).
3. Open the Actions tab, wait for "Build jar" to finish, open the run and
   download the "TenPagesBackpack-jar" artifact (a zip containing the .jar).

IntelliJ IDEA also works: File > Open this folder, let Gradle sync, run the "build" task.
