package com.woalk.mods.woalklib.registry

import com.woalk.mods.woalklib.WoalklibMod
import net.minecraft.core.Registry
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.TagKey
import net.minecraft.world.level.block.Block

/**
 * Tags for use in all of Woalk's mods.
 */
object LibWideTags {
    /**
     * A [ModTagRegistry] with default [getModId] of [WoalklibMod.MOD_ID].
     */
    abstract class LibTagRegistry<T: Any>(registry: ResourceKey<Registry<T>>) : ModTagRegistry<T>(registry) {
        override fun getModId(): String = WoalklibMod.MOD_ID
    }

    /**
     * Block tags for use in all of Woalk's mods.
     */
    object Blocks: LibTagRegistry<Block>(Registries.BLOCK) {
        /**
         * Contains all items that are considered Nether soil.
         */
        val netherSoil = create("nether_soil")
    }
}