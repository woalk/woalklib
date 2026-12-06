package com.woalk.mods.woalklib.registry

import net.minecraft.core.Registry
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.TagKey

/**
 * A class to easily hold [TagKey]s.
 */
abstract class ModTagRegistry<T : Any>(private val registry: ResourceKey<Registry<T>>) {
    /**
     * The Mod ID of the mod that this register belongs to.
     * Will be used as default for [getNamespace] in case no other implementation is given.
     */
    protected abstract fun getModId(): String

    /**
     * The namespace to use for [create]`(String)`.
     * By default, calls [getModId].
     *
     * @param path The path for the identifier that will be assigned into the returned namespace.
     * This can be used to assign some items a different namespace based on string patterns.
     */
    protected open fun getNamespace(path: String): String = getModId()

    /**
     * Create a [TagKey] with Identifier `<`[registry]`>/woalklib:<`[path]`>`.
     */
    protected open fun create(path: String) =
        TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(getNamespace(path), path))

    /**
     * Create a [TagKey] with Identifier `<`[registry]`>/<`[namespace]`>:<`[path]`>`.
     */
    protected open fun create(namespace: String, path: String) =
        TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(namespace, path))

    /**
     * Create a [TagKey] with Identifier `<`[registry]`>/<`[identifier]`>`.
     */
    protected open fun create(identifier: Identifier) = TagKey.create(Registries.BLOCK, identifier)
}