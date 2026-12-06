package com.woalk.mods.woalklib.registry

import net.minecraft.core.Registry
import net.minecraft.resources.ResourceKey

/**
 * A [ModRegister] instance for simple registries where the pre-register, queued and registered type are the same.
 *
 * @param T The type of object that will be registered by [targetRegistry].
 *
 * @param targetRegistry The vanilla registry that the objects of type `T` will be registered to.
 */
abstract class SimpleModRegister<T: Any>(targetRegistry: Registry<T>) : ModRegister<T, T, T>(targetRegistry) {
    override fun registerWithKey(key: ResourceKey<T>, toRegister: T): T = toRegister

    override fun onRegister(toRegister: T): T = toRegister
}