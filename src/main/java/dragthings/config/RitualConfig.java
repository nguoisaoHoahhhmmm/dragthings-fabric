package dragthings.config;

/**
 * rituals.json: one section per ritual.
 *
 * radius: blocks around the dragged block that count as "nearby".
 * cooldownTicks: 20 ticks = 1 second.
 */
public final class RitualConfig {

    public Enchant enchant = new Enchant();
    public Smithing smithing = new Smithing();
    public Grindstone grindstone = new Grindstone();
    public Furnace furnace = new Furnace();
    public Anvil anvil = new Anvil();
    public Crafting crafting = new Crafting();
    public ChestLoot chestLoot = new ChestLoot();
    public EnderChest enderChest = new EnderChest();
    public Bundle bundle = new Bundle();
    public FluidFill fluidFill = new FluidFill();
    public VillagerTrade villagerTrade = new VillagerTrade();
    public DyeBlock dyeBlock = new DyeBlock();
    public Bow bow = new Bow();
    public Fishing fishing = new Fishing();

    /** Enchanting table: pays the player's XP LEVELS, 1 lapis, enchants an unenchanted item. */
    public static final class Enchant {
        public boolean enabled = true;
        public double radius = 1.5;      // 0.5-5
        public int levelCost = 3;        // 0-30 XP levels (creative pays nothing)
        public int enchantPower = 30;    // 1-30, like the table's top slot
        public int lapisCost = 1;        // 1-5
        public int cooldownTicks = 20;   // 5-100
    }

    public static final class Smithing {
        public boolean enabled = true;
        public double radius = 1.0;
        public int cooldownTicks = 20;
    }

    public static final class Grindstone {
        public boolean enabled = true;
        public double radius = 1;
        public int cooldownTicks = 20;
    }

    public static final class Furnace {
        public boolean enabled = true;
        public double radius = 1;
        public int fuelSearchCooldownTicks = 10; // 5-60
    }

    public static final class Anvil {
        public boolean enabled = true;
        public double radius = 1;
        public int cooldownTicks = 30;
        /** Raw XP per enchantment level or repair step (about 7 = one vanilla level). */
        public int xpPerLevel = 7;       // 1-20
    }

    /** Crafting table: crafts a shapeless recipe from the items around it. */
    public static final class Crafting {
        public boolean enabled = true;
        public double radius = 1.0;
        public int cooldownTicks = 20;
        /** A recipe needs at least this many ingredients, so one stray item cannot craft by accident. */
        public int minIngredients = 2;   // 1-9
    }

    public static final class ChestLoot {
        public boolean enabled = true;
        public double radius = 1.0;
        public int cooldownTicks = 5;    // 1-40
    }

    /** Ender chest: pulls nearby items into the dragging player's own ender chest. */
    public static final class EnderChest {
        public boolean enabled = true;
        public double radius = 1.0;
        public int cooldownTicks = 5;    // 1-40
    }

    /** Bundle: pulls nearby items into its own contents (64 weight, like vanilla). */
    public static final class Bundle {
        public boolean enabled = true;
        public double radius = 1.0;
        public int cooldownTicks = 4;    // 1-40
    }
    /** Drag a bucket, glass bottle or cauldron through water, lava or powder snow to fill it. */
    public static final class FluidFill {
        public boolean enabled = true;
        public int cooldownTicks = 10;   // 2-100
        public boolean bucket = true;
        public boolean bottle = true;
        public boolean cauldron = true;
        /** true: filling a bucket from water leaves the source block (infinite water). */
        public boolean infiniteWater = false;
    }
    public static final class DyeBlock {
        public boolean enabled = true;
        public int cooldownTicks = 8;        // 2-100
        /** How far (blocks) the dye may be from a block and still touch it. */
        public double touchDistance = 0.15;  // 0-1
    }
    /** Pick a trade in the trade screen, then drag the cost items next to the villager. */
    public static final class VillagerTrade {
        public boolean enabled = true;
        public double radius = 1.5;        // 0.5-5
        public int memoryTicks = 2400;     // 200-24000
        /** "paper", "result" (the item it sells) or "none". */
        public String heldItem = "paper";
        public boolean keepAfterTrade = true;
    }
    /** Drag a bow or crossbow, bring an arrow close to nock it, hold R to draw or load, left-click to shoot. */
    public static final class Bow {
        public boolean enabled = true;
        /** How close (blocks) an arrow on the ground must be to the bow to be nocked. */
        public double nockRadius = 0.9;        // 0.3-3
        /** How often (ticks) the bow looks for an arrow to nock. */
        public int nockCheckTicks = 2;         // 1-20
        /** Holding the string longer than this (20 ticks = 1 s) pushes the arrow out. */
        public int overdrawTicks = 100;        // 25-600
        /** Crossbow: how long (ticks) the load key must be held to load it. Vanilla is 25. */
        public int crossbowLoadTicks = 25;     // 5-100
        /** Shots weaker than this (0-1, vanilla uses 0.1) are ignored. */
        public double minPower = 0.1;          // 0-1
        public double velocityMultiplier = 1.0; // 0.2-2
        public double inaccuracy = 1.0;        // 0-5 (vanilla bow uses 1)
        /** Widest angle (degrees) between the player's view and the shot. */
        public double maxAimAngle = 85;        // 20-170
        public int fireCooldownTicks = 4;      // 0-40
        /** true: every shot costs the bow 1 durability, like in vanilla. */
        public boolean damageBow = true;
    }
    /** Drag a fishing rod, hold R to wind up and left-click to cast; hold R to reel the bobber back in. */
    public static final class Fishing {
        public boolean enabled = true;
        /** Ticks the key must be held before a cast counts (20 ticks = 1 s). */
        public int windupTicks = 4;          // 0-40
        /** Speed of the cast (vanilla is about 0.6). */
        public double castSpeed = 0.9;       // 0.2-2
        public double inaccuracy = 1.0;      // 0-5
        /** The bobber is removed when it gets this far (blocks) from the player. */
        public double maxDistance = 40.0;    // 4-128
        public int cooldownTicks = 6;        // 0-40
        /** How fast the line comes back in while the key is held (blocks/tick, vanilla is instant). */
        public double reelSpeed = 0.35;      // 0.05-1
        /** Extra pull (blocks/tick of velocity) added to whatever is on the hook when reeling. */
        public double reelStrength = 0.2;    // 0-0.6
        /** true: every successful reel costs the rod 1 durability or more, like in vanilla. */
        public boolean damageRod = true;
    }

    void sanitize() {
        if (enchant == null) enchant = new Enchant();
        if (smithing == null) smithing = new Smithing();
        if (grindstone == null) grindstone = new Grindstone();
        if (furnace == null) furnace = new Furnace();
        if (anvil == null) anvil = new Anvil();
        if (crafting == null) crafting = new Crafting();
        if (chestLoot == null) chestLoot = new ChestLoot();
        if (enderChest == null) enderChest = new EnderChest();
        if (bundle == null) bundle = new Bundle();
        if (fluidFill == null) fluidFill = new FluidFill();
        if (villagerTrade == null) villagerTrade = new VillagerTrade();
        if (dyeBlock == null) dyeBlock = new DyeBlock();
        if (bow == null) bow = new Bow();
        if (fishing == null) fishing = new Fishing();


        enchant.radius = ConfigFiles.clamp(enchant.radius, 0.5, 5);
        enchant.levelCost = ConfigFiles.clamp(enchant.levelCost, 0, 30);
        enchant.enchantPower = ConfigFiles.clamp(enchant.enchantPower, 1, 30);
        enchant.lapisCost = ConfigFiles.clamp(enchant.lapisCost, 1, 5);
        enchant.cooldownTicks = ConfigFiles.clamp(enchant.cooldownTicks, 5, 100);

        smithing.radius = ConfigFiles.clamp(smithing.radius, 0.5, 5);
        smithing.cooldownTicks = ConfigFiles.clamp(smithing.cooldownTicks, 5, 100);
        grindstone.radius = ConfigFiles.clamp(grindstone.radius, 0.5, 5);
        grindstone.cooldownTicks = ConfigFiles.clamp(grindstone.cooldownTicks, 5, 100);
        furnace.radius = ConfigFiles.clamp(furnace.radius, 0.5, 5);
        furnace.fuelSearchCooldownTicks = ConfigFiles.clamp(furnace.fuelSearchCooldownTicks, 5, 60);
        anvil.radius = ConfigFiles.clamp(anvil.radius, 0.5, 5);
        anvil.cooldownTicks = ConfigFiles.clamp(anvil.cooldownTicks, 5, 100);
        anvil.xpPerLevel = ConfigFiles.clamp(anvil.xpPerLevel, 1, 20);
        crafting.radius = ConfigFiles.clamp(crafting.radius, 0.5, 5);
        crafting.cooldownTicks = ConfigFiles.clamp(crafting.cooldownTicks, 5, 100);
        crafting.minIngredients = ConfigFiles.clamp(crafting.minIngredients, 1, 9);
        chestLoot.radius = ConfigFiles.clamp(chestLoot.radius, 0.5, 5);
        chestLoot.cooldownTicks = ConfigFiles.clamp(chestLoot.cooldownTicks, 1, 40);
        enderChest.radius = ConfigFiles.clamp(enderChest.radius, 0.5, 5);
        enderChest.cooldownTicks = ConfigFiles.clamp(enderChest.cooldownTicks, 1, 40);
        bundle.radius = ConfigFiles.clamp(bundle.radius, 0.5, 5);
        bundle.cooldownTicks = ConfigFiles.clamp(bundle.cooldownTicks, 1, 40);
        fluidFill.cooldownTicks = ConfigFiles.clamp(fluidFill.cooldownTicks, 2, 100);
        dyeBlock.cooldownTicks = ConfigFiles.clamp(dyeBlock.cooldownTicks, 2, 100);
        dyeBlock.touchDistance = ConfigFiles.clamp(dyeBlock.touchDistance, 0, 1);
        bow.nockRadius = ConfigFiles.clamp(bow.nockRadius, 0.3, 3);
        bow.nockCheckTicks = ConfigFiles.clamp(bow.nockCheckTicks, 1, 20);
        bow.overdrawTicks = ConfigFiles.clamp(bow.overdrawTicks, 25, 600);
        bow.crossbowLoadTicks = ConfigFiles.clamp(bow.crossbowLoadTicks, 5, 100);
        bow.minPower = ConfigFiles.clamp(bow.minPower, 0, 1);
        bow.velocityMultiplier = ConfigFiles.clamp(bow.velocityMultiplier, 0.2, 2);
        bow.inaccuracy = ConfigFiles.clamp(bow.inaccuracy, 0, 5);
        bow.maxAimAngle = ConfigFiles.clamp(bow.maxAimAngle, 20, 170);
        bow.fireCooldownTicks = ConfigFiles.clamp(bow.fireCooldownTicks, 0, 40);
        fishing.windupTicks = ConfigFiles.clamp(fishing.windupTicks, 0, 40);
        fishing.castSpeed = ConfigFiles.clamp(fishing.castSpeed, 0.2, 2);
        fishing.inaccuracy = ConfigFiles.clamp(fishing.inaccuracy, 0, 5);
        fishing.maxDistance = ConfigFiles.clamp(fishing.maxDistance, 4, 128);
        fishing.cooldownTicks = ConfigFiles.clamp(fishing.cooldownTicks, 0, 40);
        fishing.reelSpeed = ConfigFiles.clamp(fishing.reelSpeed, 0.05, 1.0);
        fishing.reelStrength = ConfigFiles.clamp(fishing.reelStrength, 0, 0.6);
        villagerTrade.radius = ConfigFiles.clamp(villagerTrade.radius, 0.5, 5);
        villagerTrade.memoryTicks = ConfigFiles.clamp(villagerTrade.memoryTicks, 200, 24000);
        if (villagerTrade.heldItem == null) villagerTrade.heldItem = "paper";
        villagerTrade.heldItem = villagerTrade.heldItem.toLowerCase(java.util.Locale.ROOT);
        if (!villagerTrade.heldItem.equals("paper") && !villagerTrade.heldItem.equals("result")
                && !villagerTrade.heldItem.equals("none")) {
            villagerTrade.heldItem = "paper";
        }
    }
}