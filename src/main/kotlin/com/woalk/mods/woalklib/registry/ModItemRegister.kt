package com.woalk.mods.woalklib.registry

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.Item
import com.woalk.mods.woalklib.registry.ModItemRegister.PreItemRegister
import com.woalk.mods.woalklib.registry.ModItemRegister.RegisteredItem
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents

/**
 * A base class for classes that register [Item]s into the built-in `ITEMS` registry.
 */
abstract class ModItemRegister: ModRegister<PreItemRegister<out Item>, RegisteredItem<out Item>, Item>(BuiltInRegistries.ITEM) {
    fun interface ItemFactory<T: Item> {
        operator fun invoke(properties: Item.Properties): T
    }

    /**
     * A representation of an [Item] that is queued to be registered.
     *
     * @param itemFactory An [Item] constructor.
     * @param itemProperties The [Item.Properties] to assign to the [Item] when it is instantiated.
     * @param group The optional [CreativeModeTab] to add this item to.
     */
    data class PreItemRegister <T: Item> (
        val itemFactory: ItemFactory<T>,
        val itemProperties: Item.Properties,
        val group: ResourceKey<CreativeModeTab>? = null,
    )

    /**
     * A representation of an [Item] that is to be registered.
     *
     * @param item The [Item] instance to register.
     * @param group The optional [CreativeModeTab] to add this item to
     */
    data class RegisteredItem<T: Item>(
        val item: T,
        val group: ResourceKey<CreativeModeTab>? = null,
    )

    /**
     * Generate a new instance of the [Item.Properties] used as default for items registered in this class.
     */
    protected open fun defaultItemSettings() = Item.Properties()

    /**
     * Register the given item.
     *
     * This method properly sets the [ResourceKey] to the [Item.Properties] so that Minecraft does not crash.
     * In other `register` methods that do not explicitly say that they do, you will have to do it yourself.
     *
     * @param id The path of the [Identifier] to use. The namespace will be taken from [getNamespace].
     * @param itemFactory A function that can supply a new instance of the [Item] to be registered.
     * @param itemSettings A function that can supply the [Item.Properties] to use for this item.
     * @param group The optional [CreativeModeTab] to add this item to.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T : Item> register(
        id: String,
        itemFactory: ItemFactory<T>,
        itemSettings: Item.Properties = defaultItemSettings(),
        group: ResourceKey<CreativeModeTab>? = null,
    ): T = register(id, PreItemRegister(itemFactory, itemSettings, group)).item as T

    /**
     * Register the given item.
     *
     * This method properly sets the [ResourceKey] to the [Item.Properties] so that Minecraft does not crash.
     * In other `register` methods that do not explicitly say that they do, you will have to do it yourself.
     *
     * @param key The [ResourceKey] to use for this item as-is.
     * @param itemFactory A function that can supply a new instance of the [Item] to be registered.
     * @param itemSettings A function that can supply the [Item.Properties] to use for this item.
     * @param group The optional [CreativeModeTab] to add this item to.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T : Item> register(
        key: ResourceKey<Item>,
        itemFactory: ItemFactory<T>,
        itemSettings: Item.Properties = defaultItemSettings(),
        group: ResourceKey<CreativeModeTab>? = null,
    ): T = register(key, PreItemRegister(itemFactory, itemSettings, group)).item as T

    override fun registerWithKey(key: ResourceKey<Item>, toRegister: PreItemRegister<out Item>): RegisteredItem<out Item> =
        RegisteredItem(toRegister.itemFactory(toRegister.itemProperties.setId(key)), toRegister.group)

    override fun onRegister(toRegister: RegisteredItem<out Item>): Item = toRegister.item

    override fun registerNow(key: ResourceKey<Item>, toRegister: RegisteredItem<out Item>) {
        super.registerNow(key, toRegister)
        if (toRegister.group != null) {
            CreativeModeTabEvents.modifyOutputEvent(toRegister.group).register { it.accept(toRegister.item) }
        }
    }
}