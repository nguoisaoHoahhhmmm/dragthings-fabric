![DRAGTHINGS](https://cdn.modrinth.com/data/cached_images/d6c79fe979f4c5b4348579922d1a68cd6cd3c8f8.png)

<div align="center">

[![Modrinth Downloads](https://img.shields.io/modrinth/dt/drag-things?style=for-the-badge&logo=modrinth)](https://modrinth.com/mod/drag-things)
[![Source Code](https://img.shields.io/badge/Source%20Code-GitHub-181717?style=for-the-badge&logo=github)](https://github.com/nguoisaoHoahhhmmm/dragthings-fabric)

[![Issues](https://img.shields.io/github/issues/nguoisaoHoahhhmmm/dragthings-fabric?style=for-the-badge&logo=github&label=Report%20Issues)](https://github.com/nguoisaoHoahhhmmm/dragthings-fabric/issues)

</div>

![Divider](https://cdn.modrinth.com/data/cached_images/d33b5cad4268c366f6a01d3c99a578e1a61adadd.png)

# ABOUT

I've always liked how games like Half-Life, R.E.P.O, Dead Rails, and A Dusty Trip let you pick up and move objects around.

I wanted to bring something similar to Minecraft, so I made Drag Things.

With this mod, you can grab dropped items, move them around, throw them, and interact with the world in a different way. It also adds a few extra features to make these interactions more useful.

![Divider](https://cdn.modrinth.com/data/cached_images/d33b5cad4268c366f6a01d3c99a578e1a61adadd.png)

![FEATURES](https://cdn.modrinth.com/data/cached_images/8592038a6cee08199fc146adf80e160c01108c21.png)

![Divider2](https://cdn.modrinth.com/data/cached_images/046f84f77bfc85d61fc689a56918f56666546ba7.png)

## Main Features

- **Interactive Dragging:** Hold **Right Click** to grab dropped items or blocks, then move them by looking around.
- **Throwing:** Flick your mouse and release **Right Click** to throw an item. The throwing force depends on your movement.
- **Weight System:** Different items have different weights. Heavy objects like anvils move more slowly, while lighter items are easier to handle. Item weights can be customized through Cloth Config.
- **Multi-Drag:** Chain up to **3 items** together and move them as a group (adjustable in `physics.json`).
- **Block Placement:** Drag a placeable block onto a surface, then release to place it directly into the world. Paintings and item frames mount on walls, and other items can be released into an empty item frame.

## Automated Rituals & Block Functions

- **Storage:** Drop items near storage blocks (such as Chests or Barrels) to deposit them automatically.
- **Crafting:** Bring a Crafting Table near nearby items to craft automatically. *(Currently supports shapeless recipes only.)*
- **Enchanting:** Place an Enchanting Table near Lapis Lazuli, an enchantable item, and XP orbs. The table collects nearby XP and enchants the item. A HUD displays the stored XP.
- **Smithing:** Bring a Smithing Table near the required template, base item, and addition item to perform smithing automatically.
- **Grindstone:** Repair two matching items, or remove enchantments from a single enchanted item while returning experience.

## Tool & Weapon Interactions

- **Weapon Damage:** Swing Swords, Axes, or Tridents by dragging them. Faster swings deal more damage.
- **World Interaction:** Drag tools over blocks to interact with them. Hold **Shift** for secondary actions.

  - **Hoe:** Till farmland
  - **Shovel:** Create dirt paths
  - **Axe:** Strip logs
  - **Pickaxe:** Mine blocks progressively (mining progress resets after about 2 seconds of inactivity)

Supports both **Fortune** and **Silk Touch**.

![Divider2](https://cdn.modrinth.com/data/cached_images/046f84f77bfc85d61fc689a56918f56666546ba7.png)

![HOW TO USE](https://cdn.modrinth.com/data/cached_images/f31094f8e0e7218384fd5c5acd0fe27db6458e0e.png)

![Divider3](https://cdn.modrinth.com/data/cached_images/2c0fd1512a4a8322281a151e90f7f82baaca0d22.png)

- **Pick Up & Move:** Look at a dropped item, then hold **Right Click** to grab it. Move your camera to drag it around.
- **Throw:** Flick your camera and release **Right Click** to throw the item. The faster you move, the farther it goes.
- **Chain Items (Multi-Drag):** While dragging an item, look at another item and press **G** *(default keybind, configurable in Controls)* to chain them together. You can chain up to **3 items**.
- **Place Blocks:** Drag a placeable block onto a solid surface, then release **Right Click** to place it. The same release mounts paintings and item frames on walls, or puts an item into an empty item frame.

If you're not sure how something works, take a look at the videos in the **Gallery** section.

> **Note:** A few videos are a little outdated and may not include the newest features.

![Divider3](https://cdn.modrinth.com/data/cached_images/2c0fd1512a4a8322281a151e90f7f82baaca0d22.png)

![Requirements](https://cdn.modrinth.com/data/cached_images/1f424fa685692b0fa572fbdfe85ef15a6aeae5e1.png)

<div align="center">

[![Fabric API](https://cdn.modrinth.com/data/cached_images/0905fecb0229c97b28ee35cd0bba4090e621de49_0.webp)](https://modrinth.com/mod/fabric-api) [![Mod Menu](https://cdn.modrinth.com/data/cached_images/921e26d74982fd5df88dc5807bcbdefb3da3518e.png)](https://modrinth.com/mod/modmenu) [![Cloth Config API](https://cdn.modrinth.com/data/cached_images/de6b4ffa89bdcff0fbb408ff81fbaede98f50b1f.png)](https://modrinth.com/mod/cloth-config)

</div>

![Divider7](https://cdn.modrinth.com/data/cached_images/d42ef044051d358f1f0e65577f2845069902bfe1_0.webp)

To run Drag Things smoothly, please ensure you have the following mods installed:
1. [Fabric API](https://modrinth.com/mod/fabric-api): Core dependency. The mod will not launch without it. 
2. [Cloth Config API](https://modrinth.com/mod/cloth-config): Bundled inside the jar; you do not need to install it separately. 
3. [Mod Menu](https://modrinth.com/mod/modmenu): (Highly Recommended) Allows you to open the configuration screen directly in-game to rebind keys and adjust settings.

You can definitely have other things to improve the visual:
1. [Smooth Glowing Resource Pack](https://modrinth.com/shader/smoother-glowing): Enhances Minecraft's default glowing outline effect, making chained or targeted items look much cleaner and smoother.
2. [Item Physic Lite](https://modrinth.com/mod/itemphysic-lite): (Highly Recommended) Adds realistic 3D physics to dropped items, making the dragging experience feel even more immersive. 

![Divider7](https://cdn.modrinth.com/data/cached_images/d42ef044051d358f1f0e65577f2845069902bfe1_0.webp)

![Known Issues](https://cdn.modrinth.com/data/cached_images/720cbd5a7b773247a4fe56280ae8add4636bfc2e_0.webp)

![Divider4](https://cdn.modrinth.com/data/cached_images/f7e7beff5d36c7b93c1d29f69e826818cdec14a1.png)

## Known Issues

- **OptiFine Compatibility:** Using **OptiFine (OptiFabric)** may cause rendering glitches or visual desynchronization while dragging items. For the best compatibility, consider using **Sodium** and **Iris** instead.
- **Network Latency:** On multiplayer servers with high ping, dragged items may appear to stutter due to network latency.
- **Mod Compatibility:** Mods that significantly change item physics or inventory behaviour may not work correctly alongside Drag Things.

Found a bug that's not listed here? Feel free to open an issue on my [GitHub page](https://github.com/nguoisaoHoahhhmmm/dragthings-fabric/issues)

![Divider5](https://cdn.modrinth.com/data/cached_images/3ac3bec295f9246008fe09ca0c006a7763f227b1.png)

## Credits

This project includes code and assets copied and adapted from [Visuality](https://modrinth.com/mod/visuality) by PinkGoosik, used under the MIT License.
See [LICENSE-THIRD_PARTY.md](https://github.com/nguoisaoHoahhhmmm/dragthings-fabric/blob/1.21.1/LICENSE-THIRD-PARTY.md) for details.