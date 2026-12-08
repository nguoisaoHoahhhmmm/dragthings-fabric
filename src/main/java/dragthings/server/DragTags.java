package dragthings.server;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import static dragthings.Dragthings.MOD_ID;

/**
 * Tags that server owners, datapacks and addon mods can fill to change what
 * Drag Things allows, without touching this mod. All start empty.
 *
 *   data/dragthings/tags/item/undraggable.json        items that cannot be grabbed
 *   data/dragthings/tags/item/unplaceable.json        block items that cannot be drag-placed
 *   data/dragthings/tags/item/uneatable.json          items that cannot be eaten / drunk by hand
 *   data/dragthings/tags/entity_type/undraggable.json mobs that cannot be grabbed (beats every
 *                                                     other mob rule, including the allowlist)
 *
 * Example (a datapack that makes diamonds too precious to carry):
 *   { "replace": false, "values": ["minecraft:diamond"] }
 */
public final class DragTags {

    public static final TagKey<Item> UNDRAGGABLE_ITEMS = item("undraggable");
    public static final TagKey<Item> UNPLACEABLE_ITEMS = item("unplaceable");
    public static final TagKey<Item> UNEATABLE_ITEMS = item("uneatable");
    public static final TagKey<EntityType<?>> UNDRAGGABLE_MOBS =
            TagKey.create(Registries.ENTITY_TYPE, id("undraggable"));

    private DragTags() {}

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, id(name));
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, name);
    }
}
