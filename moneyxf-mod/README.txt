MoneyFX - payment animations for DonutSMP (Fabric, Minecraft 1.21.11)

1M+ fireworks | 10M+ rocket | 100M+ black hole | 1B+ nuke
A top-right popup shows who paid you, their skin head and how much.

BUILD THE JAR (free, no programs to install)
1. Make a free account on github.com, then make a new repository.
2. Unzip this folder. On the repo page use "uploading an existing file" and drag in
   the "src" folder, build.gradle and settings.gradle. Commit.
3. Click "Add file" > "Create new file". Name it exactly
      .github/workflows/build.yml
   paste in the contents of build.yml (in this zip), and commit.
4. Open the "Actions" tab and wait for the green check (a few minutes).
5. Click the finished run, download "moneyfx-jar" and unzip it.
   You want moneyfx-1.0.0.jar (not a -sources one).

INSTALL
1. Install Fabric Loader for 1.21.11 (fabricmc.net/use).
2. Put moneyfx-1.0.0.jar AND Fabric API for 1.21.11 in your mods folder.

MENU
Press Right Shift or type /moneyfx menu. Turn the mod, animations, popups and
sounds on or off, and pick whether two payments take turns or play at once.
Also: volume, smallest popup amount, popup side and time, a counter of money
received since you started the game, and "Only on DonutSMP" (on by default).

AUCTION
Menu > Auction..., or /moneyfx auction. Search any item in the game, set the
timer and press Start. The item floats and spins 3 blocks in front of you (only
you see it). Every payment adds to that person's total. A payment in the last
10 seconds resets the timer. Pick who wins: paid the most, or last to pay.
The mod does not send money or items: hand over the item yourself, and use the
list in chat to pay people back.
Practise with: /moneyfx bid Steve 1m

TEST (nobody has to pay you)
   /moneyfx 1m    /moneyfx 10m    /moneyfx 100m    /moneyfx 1b
   /moneyfx test   (two payments at the same time)

If the test works but a real payment does nothing, copy the exact chat line
you got and send it to me.
